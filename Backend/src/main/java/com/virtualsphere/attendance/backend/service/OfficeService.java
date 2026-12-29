package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.dto.OfficeHoursRequest;
import com.virtualsphere.attendance.backend.model.Holiday;
import com.virtualsphere.attendance.backend.model.OfficeHours;
import com.virtualsphere.attendance.backend.repository.HolidayRepository;
import com.virtualsphere.attendance.backend.repository.OfficeHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OfficeService {

    private final OfficeHoursRepository hoursRepository;
    private final HolidayRepository holidayRepository;

    public OfficeCalendar calendar() {
        return OfficeCalendar.of(hoursRepository.findAllByOrderByEffectiveFromAsc(),
                holidayRepository.findAllByOrderByDateAsc());
    }

    public OfficeHours current() {
        OfficeCalendar calendar = calendar();
        return calendar.on(calendar.workDate(LocalDateTime.now()));
    }

    public List<OfficeHours> history() {
        return hoursRepository.findAllByOrderByEffectiveFromAsc();
    }

    @Transactional
    public OfficeHours save(OfficeHoursRequest r) {
        if (!r.outTime().isAfter(r.inTime())) {
            throw new IllegalArgumentException("The office out time must be after the in time.");
        }
        if (r.dayStartsAt().isAfter(r.inTime())) {
            throw new IllegalArgumentException("The new-day time must be before the office in time.");
        }
        LocalDate from = r.effectiveFrom() == null ? LocalDate.now() : r.effectiveFrom();
        List<OfficeHours> existing = hoursRepository.findAllByOrderByEffectiveFromAsc();
        if (existing.isEmpty() && from.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The first office hours must already be valid today.");
        }
        OfficeHours hours = hoursRepository.findByEffectiveFrom(from).orElseGet(OfficeHours::new);
        hours.setEffectiveFrom(from);
        hours.setInTime(r.inTime());
        hours.setOutTime(r.outTime());
        hours.setGraceMinutes(r.graceMinutes());
        hours.setWeeklyOffs(r.weeklyOffs().stream().distinct().sorted().map(DayOfWeek::name)
                .collect(Collectors.joining(",")));
        hours.setRepeatSeconds(r.repeatSeconds());
        hours.setDayStartsAt(r.dayStartsAt());
        return hoursRepository.save(hours);
    }

    public List<Holiday> holidays() {
        return holidayRepository.findAllByOrderByDateAsc();
    }

    @Transactional
    public Holiday saveHoliday(LocalDate date, String name) {
        Holiday holiday = holidayRepository.findById(date).orElseGet(Holiday::new);
        holiday.setDate(date);
        holiday.setName(name.trim());
        return holidayRepository.save(holiday);
    }

    @Transactional
    public void deleteHoliday(LocalDate date) {
        holidayRepository.deleteById(date);
    }
}
