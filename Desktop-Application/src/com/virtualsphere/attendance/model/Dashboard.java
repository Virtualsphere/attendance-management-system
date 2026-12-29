package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Today at a glance ({@code /api/attendance/dashboard}). */
public record Dashboard(LocalDate date, LocalDateTime serverTime, boolean dayOff, String holiday, OfficeHours officeHours,
		boolean doorOnline, LocalDateTime doorLastMessageAt, int employees, int inside, int outside, int left, int late,
		int notIn, int absent, List<EmployeeDay> days, List<RecentPass> recent) {

	public record RecentPass(LocalDateTime time, String fullName, String department, String direction, String source,
			String reason) {
	}

	public static Dashboard from(Map<?, ?> m) {
		return new Dashboard(Fields.localDate(m, "date"), Fields.dateTime(m, "serverTime"), Fields.bool(m, "dayOff"),
				Fields.str(m, "holiday"), OfficeHours.from(Fields.map(m.get("officeHours"))), Fields.bool(m, "doorOnline"),
				Fields.dateTime(m, "doorLastMessageAt"), Fields.integer(m, "employees"), Fields.integer(m, "inside"),
				Fields.integer(m, "outside"), Fields.integer(m, "left"), Fields.integer(m, "late"),
				Fields.integer(m, "notIn"), Fields.integer(m, "absent"), Fields.list(m.get("days"), EmployeeDay::from),
				Fields.list(m.get("recent"), r -> new RecentPass(Fields.dateTime(r, "time"), Fields.str(r, "fullName"),
						Fields.str(r, "department"), Fields.str(r, "direction"), Fields.str(r, "source"),
						Fields.str(r, "reason"))));
	}
}
