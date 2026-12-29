package com.virtualsphere.attendance.net;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thin JSON-over-HTTP client for the attendance backend. Holds the base URL and the JWT
 * from login, sends it as a Bearer token on every call, and turns error responses into
 * {@link ApiException}s carrying the backend's own message. Calls block, so run them off
 * the Swing thread (see {@code ui.Async}).
 */
public final class ApiClient {

	/** A downloaded file: its bytes plus the name the server suggested. */
	public record Download(byte[] bytes, String filename) {
	}

	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
	private static final Pattern FILENAME = Pattern.compile("filename=\"?([^\";]+)\"?");

	private final HttpClient http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.build();
	private final List<Consumer<ApiException>> unauthorizedListeners = new CopyOnWriteArrayList<>();

	private volatile String baseUrl;
	private volatile String token;

	public ApiClient(String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public String getBaseUrl() {
		return baseUrl;
	}

	public void setBaseUrl(String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public boolean hasToken() {
		return token != null;
	}

	/** Called (on the calling thread) whenever an authenticated call comes back 401, i.e. the session expired. */
	public void addUnauthorizedListener(Consumer<ApiException> listener) {
		unauthorizedListeners.add(listener);
	}

	public Object get(String path, Map<String, ?> query) throws ApiException {
		return parse(send("GET", path + queryString(query), null));
	}

	public Object post(String path, Object body) throws ApiException {
		return parse(send("POST", path, body));
	}

	public Object put(String path, Object body) throws ApiException {
		return parse(send("PUT", path, body));
	}

	public void delete(String path) throws ApiException {
		send("DELETE", path, null);
	}

	public Download download(String method, String path, Map<String, ?> query, Object body) throws ApiException {
		HttpResponse<byte[]> response = send(method, path + queryString(query), body);
		String disposition = response.headers().firstValue("Content-Disposition").orElse("");
		Matcher m = FILENAME.matcher(disposition);
		return new Download(response.body(), m.find() ? m.group(1) : "export");
	}

	private HttpResponse<byte[]> send(String method, String path, Object body) throws ApiException {
		if (body != null) {
			return send(method, path, HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8),
					"application/json");
		}
		return send(method, path, null, null);
	}

	private HttpResponse<byte[]> send(String method, String path, HttpRequest.BodyPublisher body, String contentType)
			throws ApiException {
		String url = baseUrl + path;
		HttpRequest.Builder builder;
		try {
			builder = HttpRequest.newBuilder(URI.create(url)).timeout(REQUEST_TIMEOUT);
		} catch (IllegalArgumentException e) {
			throw new ApiException(0, "Invalid server address: " + baseUrl);
		}
		builder.header("Accept", "application/json, */*");
		if (token != null) {
			builder.header("Authorization", "Bearer " + token);
		}
		if (body != null) {
			builder.header("Content-Type", contentType);
			builder.method(method, body);
		} else {
			builder.method(method, HttpRequest.BodyPublishers.noBody());
		}

		HttpResponse<byte[]> response;
		try {
			response = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
		} catch (HttpConnectTimeoutException | ConnectException e) {
			throw new ApiException(0, "Cannot reach the server at " + baseUrl + ". Check that the backend is running.");
		} catch (HttpTimeoutException e) {
			throw new ApiException(0, "The server at " + baseUrl + " did not respond in time.");
		} catch (IOException e) {
			throw new ApiException(0, "Network error talking to " + baseUrl + ": " + e.getMessage());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new ApiException(0, "Request cancelled");
		}

		int status = response.statusCode();
		if (status >= 200 && status < 300) {
			return response;
		}
		ApiException error = new ApiException(status, errorMessage(status, response.body()));
		if (status == 401 && token != null && !path.startsWith("/api/auth/login")) {
			unauthorizedListeners.forEach(l -> l.accept(error));
		}
		throw error;
	}

	private static Object parse(HttpResponse<byte[]> response) throws ApiException {
		byte[] bytes = response.body();
		if (bytes == null || bytes.length == 0) {
			return null;
		}
		try {
			return Json.parse(new String(bytes, StandardCharsets.UTF_8));
		} catch (IllegalArgumentException e) {
			throw new ApiException(response.statusCode(), "Unexpected response from server: " + e.getMessage());
		}
	}

	/** Prefers the backend's ApiErrorResponse message (plus any field errors) over a generic status text. */
	@SuppressWarnings("unchecked")
	private static String errorMessage(int status, byte[] body) {
		if (body != null && body.length > 0) {
			try {
				if (Json.parse(new String(body, StandardCharsets.UTF_8)) instanceof Map<?, ?> map) {
					Object message = map.get("message");
					StringBuilder text = new StringBuilder(message != null ? message.toString() : "");
					if (map.get("fieldErrors") instanceof Map<?, ?> fields && !fields.isEmpty()) {
						((Map<String, Object>) fields).forEach((field, err) -> text.append("\n• ").append(field).append(": ").append(err));
					}
					if (!text.isEmpty()) {
						return text.toString();
					}
				}
			} catch (IllegalArgumentException ignored) {
				// not JSON - fall through to the status text
			}
		}
		return switch (status) {
			case 400 -> "The server rejected the request (400).";
			case 401 -> "Your session has expired. Please sign in again.";
			case 403 -> "You do not have permission to perform this action.";
			case 404 -> "Not found (404).";
			case 409 -> "That record already exists.";
			default -> "Server error (" + status + ").";
		};
	}

	private static String queryString(Map<String, ?> query) {
		if (query == null || query.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, ?> entry : query.entrySet()) {
			Object value = entry.getValue();
			if (value == null || value.toString().isBlank()) {
				continue;
			}
			sb.append(sb.isEmpty() ? '?' : '&')
					.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
					.append('=')
					.append(URLEncoder.encode(value.toString(), StandardCharsets.UTF_8));
		}
		return sb.toString();
	}
}
