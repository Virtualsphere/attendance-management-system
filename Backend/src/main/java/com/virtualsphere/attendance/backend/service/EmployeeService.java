package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.dto.EmployeeRequest;
import com.virtualsphere.attendance.backend.exception.DuplicateResourceException;
import com.virtualsphere.attendance.backend.exception.ResourceNotFoundException;
import com.virtualsphere.attendance.backend.model.Employee;
import com.virtualsphere.attendance.backend.repository.EmployeeRepository;
import com.virtualsphere.attendance.backend.repository.PassRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PassRepository passRepository;

    public List<Employee> findAll() {
        return employeeRepository.findAll().stream()
                .sorted(Comparator.comparing(Employee::getFullName, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional
    public Employee create(EmployeeRequest request) {
        return apply(new Employee(), request);
    }

    @Transactional
    public Employee update(Long id, EmployeeRequest request) {
        return apply(find(id), request);
    }

    private Employee apply(Employee e, EmployeeRequest r) {
        String code = r.employeeCode().trim();
        employeeRepository.findByEmployeeCodeIgnoreCase(code).filter(other -> !other.getId().equals(e.getId()))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Employee ID " + code + " already belongs to "
                            + other.getFullName() + ".");
                });
        String epc = r.epc() == null || r.epc().isBlank() ? null : r.epc().trim().toUpperCase();
        if (epc == null && r.active()) {
            throw new IllegalArgumentException("Scan the employee's RFID tag; an active employee needs one.");
        }
        if (epc != null) {
            employeeRepository.findByEpc(epc).filter(other -> !other.getId().equals(e.getId())).ifPresent(other -> {
                if (other.isActive()) {
                    throw new DuplicateResourceException("This tag is already registered to " + other.getFullName()
                            + " (" + other.getEmployeeCode() + ").");
                }
                // The former owner no longer works here: the tag can be reused.
                other.setEpc(null);
                employeeRepository.saveAndFlush(other);
            });
        }
        e.setEmployeeCode(code);
        e.setFullName(r.fullName().trim());
        e.setDepartment(blankToNull(r.department()));
        e.setDesignation(blankToNull(r.designation()));
        e.setPhone(blankToNull(r.phone()));
        e.setEmail(blankToNull(r.email()));
        e.setEpc(epc);
        e.setJoiningDate(r.joiningDate() != null ? r.joiningDate()
                : e.getJoiningDate() != null ? e.getJoiningDate() : LocalDate.now());
        if (r.active()) {
            e.setLeftOn(null);
        } else if (e.getLeftOn() == null) {
            e.setLeftOn(LocalDate.now());
        }
        e.setActive(r.active());
        return employeeRepository.save(e);
    }

    @Transactional
    public void delete(Long id) {
        Employee e = find(id);
        if (passRepository.existsByEmployeeId(id)) {
            throw new DuplicateResourceException(e.getFullName() + " has attendance records, which would be lost."
                    + " Make the employee inactive instead.");
        }
        employeeRepository.delete(e);
    }

    private Employee find(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
