package com.virtualsphere.attendance.model;

import java.util.Map;

/** One employee's totals for a month ({@code /api/reports/monthly}). */
public record MonthlySummary(long employeeId, String employeeCode, String fullName, String department, int workingDays,
		int presentDays, int absentDays, int lateDays, int leftEarlyDays, int missingExitDays, int extraDays, int trips,
		int workedMinutes, int averageMinutes, int outsideMinutes) {

	public static MonthlySummary from(Map<?, ?> m) {
		return new MonthlySummary(Fields.lng(m, "employeeId"), Fields.str(m, "employeeCode"), Fields.str(m, "fullName"),
				Fields.str(m, "department"), Fields.integer(m, "workingDays"), Fields.integer(m, "presentDays"),
				Fields.integer(m, "absentDays"), Fields.integer(m, "lateDays"), Fields.integer(m, "leftEarlyDays"),
				Fields.integer(m, "missingExitDays"), Fields.integer(m, "extraDays"), Fields.integer(m, "trips"),
				Fields.integer(m, "workedMinutes"), Fields.integer(m, "averageMinutes"), Fields.integer(m, "outsideMinutes"));
	}
}
