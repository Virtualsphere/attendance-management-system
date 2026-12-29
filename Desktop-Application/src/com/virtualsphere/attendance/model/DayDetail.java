package com.virtualsphere.attendance.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** An employee's day with every single pass through the door. */
public record DayDetail(EmployeeDay summary, List<Pass> passes) {

	/** {@code direction} is IN or OUT, null when the pass is ignored; {@code source} is READER or MANUAL. */
	public record Pass(long id, LocalDateTime time, String direction, String source, String reason, boolean ignored,
			String editedBy, LocalDateTime editedAt) {

		static Pass from(Map<?, ?> m) {
			return new Pass(Fields.lng(m, "id"), Fields.dateTime(m, "time"), Fields.str(m, "direction"),
					Fields.str(m, "source"), Fields.str(m, "reason"), Fields.bool(m, "ignored"), Fields.str(m, "editedBy"),
					Fields.dateTime(m, "editedAt"));
		}
	}

	public static DayDetail from(Map<?, ?> m) {
		return new DayDetail(EmployeeDay.from(Fields.map(m.get("summary"))), Fields.list(m.get("passes"), Pass::from));
	}
}
