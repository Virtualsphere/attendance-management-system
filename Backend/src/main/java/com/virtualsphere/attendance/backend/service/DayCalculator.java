package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.model.OfficeHours;
import com.virtualsphere.attendance.backend.model.Pass;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns one employee's passes of one day into attendance: arrival, leaving, time inside, trips
 * outside, late / early. Pure logic without a database, so every rule here is unit-tested.
 */
public final class DayCalculator {

    public enum Status {
        PRESENT, LATE, ABSENT, WEEKLY_OFF, HOLIDAY,
        /** Today, not seen yet, and the office is still open. */
        NOT_IN,
        /** Before joining, after leaving, or in the future: not counted at all. */
        NOT_COUNTED
    }

    /** Where the employee is right now (today only). LEFT = outside after office hours. */
    public enum Presence { INSIDE, OUTSIDE, LEFT, NOT_IN }

    public enum MovementKind {
        /** Went out and came back. */
        TRIP,
        /** Outside right now, during office hours. */
        OUT_NOW,
        /** Left before the office out time and did not return. */
        LEFT_EARLY
    }

    public record Movement(Long passId, LocalDateTime outAt, LocalDateTime backAt, Integer minutes,
                           MovementKind kind, String reason) {
    }

    public record DayResult(LocalDate date, Status status, Presence presence, String holiday,
                            LocalDateTime firstIn, LocalDateTime lastOut, int workedMinutes, int outsideMinutes,
                            int lateMinutes, int earlyMinutes, boolean exitMissing, boolean dayOff,
                            List<Movement> movements) {
        public boolean attended() {
            return firstIn != null;
        }
    }

    /**
     * @param passes  the day's passes in time order, without ignored ones
     * @param holiday holiday name, or null
     * @param counted false outside the employee's time with the company
     * @param now     current time; {@code today} is the working day it belongs to
     */
    public static DayResult calculate(LocalDate date, List<Pass> passes, OfficeHours hours, String holiday,
                                      boolean counted, LocalDateTime now, LocalDate today) {
        boolean isToday = date.equals(today);
        boolean dayOff = holiday != null || hours.weeklyOffDays().contains(date.getDayOfWeek());
        LocalDateTime officeIn = date.atTime(hours.getInTime());
        LocalDateTime officeOut = date.atTime(hours.getOutTime());
        boolean officeClosed = !isToday || !now.isBefore(officeOut);

        if (passes.isEmpty()) {
            Status status;
            if (!counted || date.isAfter(today)) {
                status = Status.NOT_COUNTED;
            } else if (holiday != null) {
                status = Status.HOLIDAY;
            } else if (dayOff) {
                status = Status.WEEKLY_OFF;
            } else {
                status = officeClosed ? Status.ABSENT : Status.NOT_IN;
            }
            return new DayResult(date, status, isToday ? Presence.NOT_IN : null, holiday, null, null, 0, 0, 0, 0,
                    false, dayOff, List.of());
        }

        LocalDateTime firstIn = passes.get(0).getPassTime();
        boolean inside = passes.size() % 2 == 1;
        long workedSeconds = 0;
        long outsideSeconds = 0;
        int early = 0;
        List<Movement> movements = new ArrayList<>();

        for (int i = 0; i < passes.size(); i++) {
            Pass pass = passes.get(i);
            LocalDateTime at = pass.getPassTime();
            LocalDateTime next = i + 1 < passes.size() ? passes.get(i + 1).getPassTime() : null;
            boolean entry = i % 2 == 0;
            if (entry) {
                if (next != null) {
                    workedSeconds += seconds(at, next);
                } else if (isToday) {
                    workedSeconds += seconds(at, now);
                }
            } else if (next != null) {
                outsideSeconds += seconds(at, next);
                movements.add(new Movement(pass.getId(), at, next, minutes(seconds(at, next)), MovementKind.TRIP,
                        pass.getReason()));
            } else if (!officeClosed && !dayOff) {
                outsideSeconds += seconds(at, now);
                movements.add(new Movement(pass.getId(), at, null, minutes(seconds(at, now)), MovementKind.OUT_NOW,
                        pass.getReason()));
            } else if (!dayOff && at.isBefore(officeOut)) {
                early = minutes(seconds(at, officeOut));
                movements.add(new Movement(pass.getId(), at, null, null, MovementKind.LEFT_EARLY, pass.getReason()));
            }
        }

        boolean late = !dayOff && firstIn.isAfter(officeIn.plusMinutes(hours.getGraceMinutes()).plusSeconds(59));
        Presence presence = !isToday ? null : inside ? Presence.INSIDE : officeClosed ? Presence.LEFT : Presence.OUTSIDE;
        LocalDateTime lastOut = inside ? null : passes.get(passes.size() - 1).getPassTime();
        return new DayResult(date, late ? Status.LATE : Status.PRESENT, presence, holiday, firstIn, lastOut,
                minutes(workedSeconds), minutes(outsideSeconds), late ? minutes(seconds(officeIn, firstIn)) : 0, early,
                inside && !isToday, dayOff, List.copyOf(movements));
    }

    private static long seconds(LocalDateTime from, LocalDateTime to) {
        return Math.max(0, Duration.between(from, to).getSeconds());
    }

    private static int minutes(long seconds) {
        return (int) (seconds / 60);
    }

    private DayCalculator() {
    }
}
