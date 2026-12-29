package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.dto.MonthlySummary;
import com.virtualsphere.attendance.backend.service.AttendanceService;
import com.virtualsphere.attendance.backend.service.ExcelReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AttendanceService attendanceService;
    private final ExcelReportService excelReportService;

    @GetMapping("/monthly")
    public List<MonthlySummary> monthly(@RequestParam YearMonth month) {
        return attendanceService.monthlySummaries(month);
    }

    /** The month as an Excel workbook, for everybody or one employee. */
    @GetMapping("/monthly/export")
    public ResponseEntity<byte[]> export(@RequestParam YearMonth month, @RequestParam(required = false) Long employeeId) {
        byte[] workbook = excelReportService.monthly(month, attendanceService.month(month, employeeId));
        String name = "Attendance-" + month + (employeeId == null ? "" : "-employee-" + employeeId) + ".xlsx";
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"").body(workbook);
    }
}
