package com.virtualsphere.attendance.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmployeeRequest(@NotBlank @Size(max = 30) String employeeCode, @NotBlank @Size(max = 120) String fullName,
                              @Size(max = 80) String department, @Size(max = 80) String designation,
                              @Size(max = 30) String phone, @Size(max = 120) String email,
                              @Size(max = 128) @Pattern(regexp = "[0-9A-Fa-f]*", message = "must be hexadecimal (0-9, A-F)")
                              String epc,
                              LocalDate joiningDate, boolean active) {
}
