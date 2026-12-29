package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.dto.*;
import com.virtualsphere.attendance.backend.service.AttendanceService;
import com.virtualsphere.attendance.backend.service.DayCalculator.DayResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @GetMapping("/dashboard")
    public Dashboard dashboard() {
        return attendanceService.dashboard();
    }

    @GetMapping("/daily")
    public List<EmployeeDay> daily(@RequestParam LocalDate date) {
        return attendanceService.daily(date);
    }

    @GetMapping("/employees/{id}/day")
    public DayDetail day(@PathVariable Long id, @RequestParam LocalDate date) {
        return attendanceService.dayDetail(id, date);
    }

    @GetMapping("/employees/{id}/month")
    public List<DayResult> month(@PathVariable Long id, @RequestParam YearMonth month) {
        return attendanceService.month(month, id).get(0).days();
    }

    /** Adds a pass the reader missed (admin). */
    @PostMapping("/passes")
    public DayDetail addPass(@Valid @RequestBody AddPassRequest request, Principal principal) {
        return attendanceService.addPass(request, principal.getName());
    }

    /** Sets the reason for a pass, or ignores / restores it (admin). */
    @PutMapping("/passes/{id}")
    public DayDetail updatePass(@PathVariable Long id, @Valid @RequestBody UpdatePassRequest request,
                                Principal principal) {
        return attendanceService.updatePass(id, request, principal.getName());
    }
}
