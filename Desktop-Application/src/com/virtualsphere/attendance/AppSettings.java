package com.virtualsphere.attendance;

import java.util.prefs.Preferences;

/** Preferences of this computer that survive restarts: backend URL, remembered username, desk reader range. */
public final class AppSettings {

	public static final String APP_NAME = "Virtualsphere Attendance";
	public static final String APP_VERSION = "1.0.0";
	public static final String DEFAULT_SERVER_URL = "http://localhost:8090";

	private static final Preferences PREFS = Preferences.userNodeForPackage(AppSettings.class);

	public static String serverUrl() {
		return System.getProperty("vsphere.server", PREFS.get("serverUrl", DEFAULT_SERVER_URL));
	}

	public static void setServerUrl(String url) {
		PREFS.put("serverUrl", normalizeUrl(url));
	}

	public static String rememberedUsername() {
		return PREFS.get("username", "");
	}

	public static void setRememberedUsername(String username) {
		if (username == null || username.isBlank()) {
			PREFS.remove("username");
		} else {
			PREFS.put("username", username);
		}
	}

	/** RF power of the UDR-105 in dBm; low by default so only the tag held at the reader is read. */
	public static int deskPower() {
		return PREFS.getInt("desk.power", 5);
	}

	public static void setDeskPower(int dbm) {
		PREFS.putInt("desk.power", dbm);
	}

	/** Trims whitespace and trailing slashes, and adds http:// when no scheme was typed. */
	public static String normalizeUrl(String url) {
		String value = url == null ? "" : url.trim();
		while (value.endsWith("/")) {
			value = value.substring(0, value.length() - 1);
		}
		if (!value.isEmpty() && !value.matches("(?i)^https?://.*")) {
			value = "http://" + value;
		}
		return value;
	}

	private AppSettings() {
	}
}
