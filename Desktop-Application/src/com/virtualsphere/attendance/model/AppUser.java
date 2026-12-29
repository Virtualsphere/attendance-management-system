package com.virtualsphere.attendance.model;

import java.time.LocalDateTime;
import java.util.Map;

/** A login for this app ({@code /api/users}). {@code role} is ADMIN or VIEWER (sees everything, changes nothing). */
public record AppUser(Long id, String username, String fullName, String role, boolean active, LocalDateTime createdAt) {

	public static final String[] ROLES = { "VIEWER", "ADMIN" };

	public static AppUser from(Map<?, ?> m) {
		return new AppUser(Fields.lng(m, "id"), Fields.str(m, "username"), Fields.str(m, "fullName"),
				Fields.str(m, "role"), Fields.bool(m, "active"), Fields.dateTime(m, "createdAt"));
	}
}
