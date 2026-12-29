package com.virtualsphere.attendance.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One walk through the door. There is a single gate for both directions, so a pass does not store
 * whether it was an entry or an exit: that follows from its position in the day (1st = in, 2nd = out,
 * 3rd = in, ...). Adding a missed pass or ignoring a wrong one therefore corrects the whole day.
 */
@Entity
@Table(name = "passes", indexes = {
        @Index(name = "idx_passes_work_date", columnList = "work_date"),
        @Index(name = "idx_passes_employee_time", columnList = "employee_id, pass_time")})
@Getter
@Setter
@NoArgsConstructor
public class Pass {

    public enum Source { READER, MANUAL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pass_time", nullable = false)
    private LocalDateTime passTime;

    /** The working day this belongs to; a pass just after midnight still counts for the day before. */
    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Source source;

    /** Why the employee went out / came late, as entered by the admin. */
    @Column(length = 300)
    private String reason;

    /** Wrong passes are set aside instead of deleted, so corrections stay visible and reversible. */
    @Column(nullable = false)
    private boolean ignored;

    /** Who last added or corrected this pass (null = untouched reader pass). */
    @Column(name = "edited_by", length = 60)
    private String editedBy;

    @Column(name = "edited_at")
    private LocalDateTime editedAt;
}
