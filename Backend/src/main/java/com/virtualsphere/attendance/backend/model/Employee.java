package com.virtualsphere.attendance.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A registered employee and the RFID tag (EPC) they carry through the door. */
@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", nullable = false, unique = true, length = 30)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(length = 80)
    private String department;

    @Column(length = 80)
    private String designation;

    @Column(length = 30)
    private String phone;

    @Column(length = 120)
    private String email;

    /** Upper-case hex. Null only once an inactive employee's tag was handed to somebody else. */
    @Column(unique = true, length = 128)
    private String epc;

    /** Days before this are never counted as absent. */
    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(nullable = false)
    private boolean active = true;

    /** Set when the employee is made inactive; later days are not counted as absent. */
    @Column(name = "left_on")
    private LocalDate leftOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
