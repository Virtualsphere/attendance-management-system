package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.model.Pass;

import java.time.LocalDateTime;

/** {@code direction} is IN or OUT, or null for an ignored pass. */
public record PassResponse(Long id, LocalDateTime time, String direction, String source, String reason, boolean ignored,
                           String editedBy, LocalDateTime editedAt) {
    public static PassResponse of(Pass p, String direction) {
        return new PassResponse(p.getId(), p.getPassTime(), direction, p.getSource().name(), p.getReason(),
                p.isIgnored(), p.getEditedBy(), p.getEditedAt());
    }
}
