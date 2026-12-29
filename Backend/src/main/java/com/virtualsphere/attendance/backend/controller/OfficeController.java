package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.dto.HolidayDto;
import com.virtualsphere.attendance.backend.dto.OfficeHoursRequest;
import com.virtualsphere.attendance.backend.dto.OfficeHoursResponse;
import com.virtualsphere.attendance.backend.model.Holiday;
import com.virtualsphere.attendance.backend.service.OfficeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Office in / out time and holidays. Changes are admin only (SecurityConfig). */
@RestController
@RequestMapping("/api/office")
@RequiredArgsConstructor
public class OfficeController {

    private final OfficeService officeService;

    @GetMapping("/hours")
    public OfficeHoursResponse current() {
        return OfficeHoursResponse.from(officeService.current());
    }

    @GetMapping("/hours/history")
    public List<OfficeHoursResponse> history() {
        return officeService.history().stream().map(OfficeHoursResponse::from).toList();
    }

    @PutMapping("/hours")
    public OfficeHoursResponse save(@Valid @RequestBody OfficeHoursRequest request) {
        return OfficeHoursResponse.from(officeService.save(request));
    }

    @GetMapping("/holidays")
    public List<HolidayDto> holidays() {
        return officeService.holidays().stream().map(h -> new HolidayDto(h.getDate(), h.getName())).toList();
    }

    @PutMapping("/holidays")
    public HolidayDto saveHoliday(@Valid @RequestBody HolidayDto request) {
        Holiday h = officeService.saveHoliday(request.date(), request.name());
        return new HolidayDto(h.getDate(), h.getName());
    }

    @DeleteMapping("/holidays/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHoliday(@PathVariable LocalDate date) {
        officeService.deleteHoliday(date);
    }
}
