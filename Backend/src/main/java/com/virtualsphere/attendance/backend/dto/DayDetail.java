package com.virtualsphere.attendance.backend.dto;

import java.util.List;

/** Everything about one employee's day, including every pass (ignored ones too). */
public record DayDetail(EmployeeDay summary, List<PassResponse> passes) {
}
