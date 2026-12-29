package com.virtualsphere.attendance.backend;

import com.virtualsphere.attendance.backend.model.OfficeHours;
import com.virtualsphere.attendance.backend.model.Pass;
import com.virtualsphere.attendance.backend.service.DayCalculator;
import com.virtualsphere.attendance.backend.service.DayCalculator.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Office hours 09:30 - 18:30, 10 minutes grace, Sunday off. */
class DayCalculatorTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 13);
    private final OfficeHours hours = new OfficeHours();

    private DayResult past(LocalDate date, String... times) {
        LocalDate later = date.plusDays(3);
        return DayCalculator.calculate(date, passes(date, times), hours, null, true, later.atTime(12, 0), later);
    }

    private DayResult today(String now, String... times) {
        LocalDateTime at = MONDAY.atTime(LocalTime.parse(now));
        return DayCalculator.calculate(MONDAY, passes(MONDAY, times), hours, null, true, at, MONDAY);
    }

    private static List<Pass> passes(LocalDate date, String... times) {
        List<Pass> list = new ArrayList<>();
        for (String t : times) {
            Pass p = new Pass();
            p.setId((long) list.size() + 1);
            p.setPassTime(date.atTime(LocalTime.parse(t)));
            list.add(p);
        }
        return list;
    }

    @Test
    void fullDayWithATripOutside() {
        DayResult d = past(MONDAY, "09:25", "13:00", "14:00", "18:35");
        assertEquals(Status.PRESENT, d.status());
        assertEquals(LocalTime.of(9, 25), d.firstIn().toLocalTime());
        assertEquals(LocalTime.of(18, 35), d.lastOut().toLocalTime());
        assertEquals(215 + 275, d.workedMinutes());
        assertEquals(60, d.outsideMinutes());
        assertEquals(1, d.movements().size());
        assertEquals(MovementKind.TRIP, d.movements().get(0).kind());
        assertEquals(0, d.earlyMinutes());
        assertFalse(d.exitMissing());
    }

    @Test
    void graceDecidesLateButLatenessCountsFromInTime() {
        assertEquals(Status.PRESENT, past(MONDAY, "09:40:30", "18:30").status());
        DayResult late = past(MONDAY, "09:41", "18:30");
        assertEquals(Status.LATE, late.status());
        assertEquals(11, late.lateMinutes());
    }

    @Test
    void leavingEarlyIsNotATrip() {
        DayResult d = past(MONDAY, "09:30", "16:00");
        assertEquals(150, d.earlyMinutes());
        assertEquals(MovementKind.LEFT_EARLY, d.movements().get(0).kind());
        assertEquals(0, d.outsideMinutes());
    }

    @Test
    void missingExitIsFlaggedAndNotGuessed() {
        DayResult d = past(MONDAY, "09:30", "13:00", "14:00");
        assertTrue(d.exitMissing());
        assertNull(d.lastOut());
        assertEquals(210, d.workedMinutes());
    }

    @Test
    void daysWithoutPasses() {
        assertEquals(Status.ABSENT, past(MONDAY).status());
        assertEquals(Status.WEEKLY_OFF, past(SUNDAY).status());
        assertEquals(Status.NOT_IN, today("11:00").status());
        assertEquals(Status.ABSENT, today("18:30").status());
        LocalDate later = MONDAY.plusDays(1);
        assertEquals(Status.HOLIDAY, DayCalculator.calculate(MONDAY, List.of(), hours, "Diwali", true,
                later.atTime(9, 0), later).status());
        assertEquals(Status.NOT_COUNTED, DayCalculator.calculate(MONDAY, List.of(), hours, null, false,
                later.atTime(9, 0), later).status());
        assertEquals(Status.NOT_COUNTED, DayCalculator.calculate(later, List.of(), hours, null, true,
                MONDAY.atTime(9, 0), MONDAY).status());
    }

    @Test
    void whereSomebodyIsRightNow() {
        DayResult inside = today("11:30", "09:30");
        assertEquals(Presence.INSIDE, inside.presence());
        assertEquals(120, inside.workedMinutes());
        assertFalse(inside.exitMissing());

        DayResult outside = today("13:20", "09:30", "13:00");
        assertEquals(Presence.OUTSIDE, outside.presence());
        assertEquals(MovementKind.OUT_NOW, outside.movements().get(0).kind());
        assertEquals(20, outside.outsideMinutes());
        assertEquals(0, outside.earlyMinutes());

        assertEquals(Presence.LEFT, today("19:00", "09:30", "18:32").presence());
    }

    @Test
    void workingOnADayOffIsNeverLateOrEarly() {
        DayResult d = past(SUNDAY, "11:00", "14:00");
        assertEquals(Status.PRESENT, d.status());
        assertTrue(d.dayOff());
        assertEquals(0, d.lateMinutes() + d.earlyMinutes());
        assertTrue(d.movements().isEmpty());
    }
}
