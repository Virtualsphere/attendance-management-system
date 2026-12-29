package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Employee;
import com.virtualsphere.attendance.backend.service.DayCalculator.DayResult;

/** One employee's attendance on one day. */
public record EmployeeDay(Long employeeId, String employeeCode, String fullName, String department, DayResult day) {
    public static EmployeeDay of(Employee e, DayResult day) {
        return new EmployeeDay(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getDepartment(), day);
    }
}
