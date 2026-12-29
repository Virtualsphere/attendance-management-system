package com.virtualsphere.attendance.model;

import java.util.Map;

/** One employee's row on the dashboard and the Daily Attendance page. */
public record EmployeeDay(long employeeId, String employeeCode, String fullName, String department, DayResult day) {

	public static EmployeeDay from(Map<?, ?> m) {
		return new EmployeeDay(Fields.lng(m, "employeeId"), Fields.str(m, "employeeCode"), Fields.str(m, "fullName"),
				Fields.str(m, "department"), DayResult.from(Fields.map(m.get("day"))));
	}
}
