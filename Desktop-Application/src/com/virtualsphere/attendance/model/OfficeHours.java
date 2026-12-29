package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Office timings, valid from {@code effectiveFrom} ({@code /api/office/hours}). */
public record OfficeHours(LocalDate effectiveFrom, LocalTime inTime, LocalTime outTime, int graceMinutes,
		List<String> weeklyOffs, int repeatSeconds, LocalTime dayStartsAt) {

	public static OfficeHours from(Map<?, ?> m) {
		return new OfficeHours(Fields.localDate(m, "effectiveFrom"), Fields.localTime(m, "inTime"),
				Fields.localTime(m, "outTime"), Fields.integer(m, "graceMinutes"), Fields.strings(m, "weeklyOffs"),
				Fields.integer(m, "repeatSeconds"), Fields.localTime(m, "dayStartsAt"));
	}

	public Map<String, Object> toRequest() {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("effectiveFrom", effectiveFrom.toString());
		body.put("inTime", inTime.toString());
		body.put("outTime", outTime.toString());
		body.put("graceMinutes", graceMinutes);
		body.put("weeklyOffs", weeklyOffs);
		body.put("repeatSeconds", repeatSeconds);
		body.put("dayStartsAt", dayStartsAt.toString());
		return body;
	}
}
