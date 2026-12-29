package com.virtualsphere.attendance.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** The door reader's URL path, status and latest reads ({@code /api/door}). */
public record DoorInfo(String path, int port, List<String> lanAddresses, boolean online, LocalDateTime lastMessageAt,
		String lastIp, String readerName, List<Read> reads) {

	public record Read(LocalDateTime time, String epc, String employee, int antenna, String outcome) {
	}

	public static DoorInfo from(Map<?, ?> m) {
		Map<?, ?> s = Fields.map(m.get("status"));
		return new DoorInfo(Fields.str(m, "path"), Fields.integer(m, "port"), Fields.strings(m, "lanAddresses"),
				Fields.bool(s, "online"), Fields.dateTime(s, "lastMessageAt"), Fields.str(s, "lastIp"),
				Fields.str(s, "readerName"), Fields.list(m.get("recentReads"), r -> new Read(Fields.dateTime(r, "time"),
						Fields.str(r, "epc"), Fields.str(r, "employee"), Fields.integer(r, "antenna"),
						Fields.str(r, "outcome"))));
	}
}
