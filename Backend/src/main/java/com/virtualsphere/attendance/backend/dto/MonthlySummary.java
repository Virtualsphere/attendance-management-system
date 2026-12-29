package com.virtualsphere.attendance.backend.dto;

/** One employee's totals for a month. Days still to come are not counted. */
public record MonthlySummary(Long employeeId, String employeeCode, String fullName, String department,
                             int workingDays, int presentDays, int absentDays, int lateDays, int leftEarlyDays,
                             int missingExitDays, int extraDays, int trips, int workedMinutes, int averageMinutes,
                             int outsideMinutes) {
}
