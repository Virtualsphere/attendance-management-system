package com.virtualsphere.attendance.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** Typed reads from the maps {@code net.Json} produces, tolerant of missing or null fields. */
public final class Fields {

	public static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
	public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

	private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

	public static Map<?, ?> map(Object value) {
		return value instanceof Map<?, ?> m ? m : Map.of();
	}

	public static String str(Map<?, ?> m, String key) {
		Object v = m.get(key);
		return v == null ? null : v.toString();
	}

	public static Long lng(Map<?, ?> m, String key) {
		return m.get(key) instanceof Number n ? n.longValue() : null;
	}

	public static int integer(Map<?, ?> m, String key) {
		return m.get(key) instanceof Number n ? n.intValue() : 0;
	}

	public static boolean bool(Map<?, ?> m, String key) {
		return Boolean.TRUE.equals(m.get(key));
	}

	public static LocalDateTime dateTime(Map<?, ?> m, String key) {
		Object v = m.get(key);
		if (v == null) {
			return null;
		}
		try {
			return LocalDateTime.parse(v.toString());
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	public static LocalDate localDate(Map<?, ?> m, String key) {
		Object v = m.get(key);
		return v == null ? null : LocalDate.parse(v.toString());
	}

	public static LocalTime localTime(Map<?, ?> m, String key) {
		Object v = m.get(key);
		return v == null ? null : LocalTime.parse(v.toString());
	}

	public static List<String> strings(Map<?, ?> m, String key) {
		List<String> out = new ArrayList<>();
		if (m.get(key) instanceof List<?> list) {
			list.forEach(v -> out.add(String.valueOf(v)));
		}
		return out;
	}

	public static <T> List<T> list(Object value, Function<Map<?, ?>, T> mapper) {
		List<T> out = new ArrayList<>();
		if (value instanceof List<?> list) {
			for (Object item : list) {
				out.add(mapper.apply(map(item)));
			}
		}
		return out;
	}

	public static String format(LocalDateTime value) {
		return value == null ? "—" : value.format(DISPLAY_DATE_TIME);
	}

	public static String date(LocalDate value) {
		return value == null ? "—" : value.format(DISPLAY_DATE);
	}

	/** e.g. "09:25 AM". */
	public static String time(LocalDateTime value) {
		return value == null ? "—" : value.format(DISPLAY_TIME);
	}

	public static String time(LocalTime value) {
		return value == null ? "—" : value.format(DISPLAY_TIME);
	}

	/** e.g. "8h 05m" or "45m". */
	public static String minutes(int total) {
		return total < 60 ? total + "m" : String.format("%dh %02dm", total / 60, total % 60);
	}

	public static String orDash(String value) {
		return value == null || value.isBlank() ? "—" : value;
	}

	private Fields() {
	}
}
