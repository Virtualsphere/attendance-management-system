package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Employee;

import java.time.LocalDate;

public record EmployeeResponse(Long id, String employeeCode, String fullName, String department, String designation,
                               String phone, String email, String epc, LocalDate joiningDate, boolean active,
                               LocalDate leftOn) {
    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getDepartment(),
                e.getDesignation(), e.getPhone(), e.getEmail(), e.getEpc(), e.getJoiningDate(), e.isActive(),
                e.getLeftOn());
    }
}
