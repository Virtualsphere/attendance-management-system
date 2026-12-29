package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.util.Map;

/** A day the office is closed. */
public record Holiday(LocalDate date, String name) {

	public static Holiday from(Map<?, ?> m) {
		return new Holiday(Fields.localDate(m, "date"), Fields.str(m, "name"));
	}
}
