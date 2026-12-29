package com.virtualsphere.attendance.model;

import java.util.Map;

/** The signed-in user, from {@code POST /api/auth/login}. */
public record Session(String token, String username, String fullName, String role) {

	public static Session from(Map<?, ?> m) {
		return new Session(Fields.str(m, "token"), Fields.str(m, "username"), Fields.str(m, "fullName"),
				Fields.str(m, "role"));
	}

	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}

	public String displayName() {
		return fullName != null && !fullName.isBlank() ? fullName : username;
	}

	/** Up to two initials for the avatar circle. */
	public String initials() {
		String[] parts = displayName().trim().split("\\s+");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (!part.isEmpty() && sb.length() < 2) {
				sb.append(Character.toUpperCase(part.charAt(0)));
			}
		}
		return sb.isEmpty() ? "?" : sb.toString();
	}
}
