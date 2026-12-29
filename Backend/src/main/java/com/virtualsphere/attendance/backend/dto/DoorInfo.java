package com.virtualsphere.attendance.backend.dto;

import com.virtualsphere.attendance.backend.service.DoorService;

import java.util.List;

/** {@code path} goes after the server address; {@code lanAddresses} are this server's own network addresses. */
public record DoorInfo(String path, int port, List<String> lanAddresses, DoorService.Status status,
                       List<DoorService.RecentRead> recentReads) {
}
