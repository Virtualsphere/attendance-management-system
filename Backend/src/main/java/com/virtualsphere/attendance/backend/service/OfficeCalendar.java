package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.model.Holiday;
import com.virtualsphere.attendance.backend.model.OfficeHours;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Office hours and holidays loaded once, to look up many days without a query for each. */
public record OfficeCalendar(List<OfficeHours> hours, Map<LocalDate, String> holidays) {

    public static OfficeCalendar of(List<OfficeHours> ascending, List<Holiday> holidays) {
        return new OfficeCalendar(ascending,
                holidays.stream().collect(Collectors.toMap(Holiday::getDate, Holiday::getName)));
    }

    /** The timings valid on {@code date}; days before the first entry use the first one. */
    public OfficeHours on(LocalDate date) {
        OfficeHours match = hours.isEmpty() ? new OfficeHours() : hours.get(0);
        for (OfficeHours candidate : hours) {
            if (!candidate.getEffectiveFrom().isAfter(date)) {
                match = candidate;
            }
        }
        return match;
    }

    public String holiday(LocalDate date) {
        return holidays.get(date);
    }

    /** The working day a moment belongs to: before the day-start time it is still the previous day. */
    public LocalDate workDate(LocalDateTime time) {
        LocalDate date = time.toLocalDate();
        return time.toLocalTime().isBefore(on(date).getDayStartsAt()) ? date.minusDays(1) : date;
    }
}
