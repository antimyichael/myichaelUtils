package com.datathorn.myichaelutils;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class TimeFormats {
	public static final String DEFAULT = "24h";

	private TimeFormats() {
	}

	public static DateTimeFormatter resolve(String format) {
		if (format == null || format.isBlank()) {
			throw new IllegalArgumentException("Time format is null or blank");
		}
		String pattern = switch (format) {
			case "24h" -> "HH:mm";
			case "24h_seconds" -> "HH:mm:ss";
			case "12h" -> "h:mm";
			case "12h_ampm" -> "h:mm a";
			default -> format;
		};
		try {
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, Locale.ROOT);
			formatter.format(LocalTime.NOON);
			return formatter;
		} catch (IllegalArgumentException | DateTimeException e) {
			throw new IllegalArgumentException("Invalid time format: " + format, e);
		}
	}

	public static String stamp(LocalTime time, DateTimeFormatter formatter) {
		return "[" + formatter.format(time) + "] ";
	}
}
