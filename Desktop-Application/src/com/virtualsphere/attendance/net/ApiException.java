package com.virtualsphere.attendance.net;

/** A failed backend call: {@code status} is the HTTP status, or 0 when the server could not be reached. */
public final class ApiException extends Exception {

	private static final long serialVersionUID = 1L;

	private final int status;

	public ApiException(int status, String message) {
		super(message);
		this.status = status;
	}

	public int getStatus() {
		return status;
	}

	public boolean isUnauthorized() {
		return status == 401;
	}

	public boolean isOffline() {
		return status == 0;
	}
}
