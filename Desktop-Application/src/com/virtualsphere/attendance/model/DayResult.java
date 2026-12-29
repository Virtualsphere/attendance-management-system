package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** One day of one employee as calculated by the backend. {@code presence} is set for today only. */
public record DayResult(LocalDate date, String status, String presence, String holiday, LocalDateTime firstIn,
		LocalDateTime lastOut, int workedMinutes, int outsideMinutes, int lateMinutes, int earlyMinutes,
		boolean exitMissing, boolean dayOff, List<Movement> movements) {

	/** A time outside; {@code kind} is TRIP, OUT_NOW or LEFT_EARLY. */
	public record Movement(LocalDateTime outAt, LocalDateTime backAt, int minutes, String kind, String reason) {
	}

	public static DayResult from(Map<?, ?> m) {
		return new DayResult(Fields.localDate(m, "date"), Fields.str(m, "status"), Fields.str(m, "presence"),
				Fields.str(m, "holiday"), Fields.dateTime(m, "firstIn"), Fields.dateTime(m, "lastOut"),
				Fields.integer(m, "workedMinutes"), Fields.integer(m, "outsideMinutes"), Fields.integer(m, "lateMinutes"),
				Fields.integer(m, "earlyMinutes"), Fields.bool(m, "exitMissing"), Fields.bool(m, "dayOff"),
				Fields.list(m.get("movements"), x -> new Movement(Fields.dateTime(x, "outAt"), Fields.dateTime(x, "backAt"),
						Fields.integer(x, "minutes"), Fields.str(x, "kind"), Fields.str(x, "reason"))));
	}

	/** Short remark for tables: holiday name, missing exit, late / early minutes and reasons. */
	public String remarks() {
		List<String> parts = new java.util.ArrayList<>();
		if (holiday != null) {
			parts.add(holiday);
		}
		if (lateMinutes > 0) {
			parts.add("Late by " + Fields.minutes(lateMinutes));
		}
		if (earlyMinutes > 0) {
			parts.add("Left " + Fields.minutes(earlyMinutes) + " early");
		}
		if (exitMissing) {
			parts.add("Exit not recorded");
		}
		movements.stream().map(Movement::reason).filter(r -> r != null).forEach(parts::add);
		return String.join("  ·  ", parts);
	}
}
