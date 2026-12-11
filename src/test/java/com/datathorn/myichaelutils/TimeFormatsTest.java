package com.datathorn.myichaelutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class TimeFormatsTest {
	private static final LocalTime TIME = LocalTime.of(14, 5, 9);

	@Test void preset24h() { assertEquals("14:05", TimeFormats.resolve("24h").format(TIME)); }
	@Test void preset24hSeconds() { assertEquals("14:05:09", TimeFormats.resolve("24h_seconds").format(TIME)); }
	@Test void preset12h() { assertEquals("2:05", TimeFormats.resolve("12h").format(TIME)); }
	@Test void preset12hAmpm() { assertEquals("2:05 PM", TimeFormats.resolve("12h_ampm").format(TIME)); }
	@Test void preset12hAmpmMidnight() { assertEquals("12:30 AM", TimeFormats.resolve("12h_ampm").format(LocalTime.of(0, 30))); }
	@Test void customPattern() { assertEquals("02:05:09 PM", TimeFormats.resolve("hh:mm:ss a").format(TIME)); }
	@Test void reservedCharacterThrows() { assertThrows(IllegalArgumentException.class, () -> TimeFormats.resolve("{oops}")); }
	@Test void dateFieldThrows() { assertThrows(IllegalArgumentException.class, () -> TimeFormats.resolve("yyyy")); }
	@Test void nullThrows() { assertThrows(IllegalArgumentException.class, () -> TimeFormats.resolve(null)); }
	@Test void emptyThrows() { assertThrows(IllegalArgumentException.class, () -> TimeFormats.resolve("")); }
	@Test void blankThrows() { assertThrows(IllegalArgumentException.class, () -> TimeFormats.resolve("   ")); }
	@Test void stampWrapsInBrackets() { assertEquals("[14:05] ", TimeFormats.stamp(TIME, TimeFormats.resolve("24h"))); }
}
