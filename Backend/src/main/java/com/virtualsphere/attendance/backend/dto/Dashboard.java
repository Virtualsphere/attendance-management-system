package com.virtualsphere.attendance.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record Dashboard(LocalDate date, LocalDateTime serverTime, boolean dayOff, String holiday,
                        OfficeHoursResponse officeHours, boolean doorOnline, LocalDateTime doorLastMessageAt,
                        int employees, int inside, int outside, int left, int late, int notIn, int absent,
                        List<EmployeeDay> days, List<RecentPass> recent) {

    public record RecentPass(LocalDateTime time, String fullName, String department, String direction, String source,
                             String reason) {
    }
}
