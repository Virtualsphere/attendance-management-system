package com.virtualsphere.attendance.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Office timings valid from a date until the next entry. Keeping the old entries means a change of
 * office hours does not turn past days into late or early ones.
 */
@Entity
@Table(name = "office_hours")
@Getter
@Setter
@NoArgsConstructor
public class OfficeHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "effective_from", nullable = false, unique = true)
    private LocalDate effectiveFrom;

    @Column(name = "in_time", nullable = false)
    private LocalTime inTime = LocalTime.of(9, 30);

    @Column(name = "out_time", nullable = false)
    private LocalTime outTime = LocalTime.of(18, 30);

    /** Arriving up to this many minutes after inTime is still on time. */
    @Column(name = "grace_minutes", nullable = false)
    private int graceMinutes = 10;

    /** Comma-separated DayOfWeek names. */
    @Column(name = "weekly_offs", nullable = false, length = 80)
    private String weeklyOffs = "SUNDAY";

    /** Reads of a tag count as the same walk until it was out of range for this long. */
    @Column(name = "repeat_seconds", nullable = false)
    private int repeatSeconds = 60;

    /** Passes before this time of night belong to the previous day. */
    @Column(name = "day_starts_at", nullable = false)
    private LocalTime dayStartsAt = LocalTime.of(4, 0);

    public Set<DayOfWeek> weeklyOffDays() {
        return Arrays.stream(weeklyOffs.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(DayOfWeek::valueOf).collect(Collectors.toSet());
    }
}
