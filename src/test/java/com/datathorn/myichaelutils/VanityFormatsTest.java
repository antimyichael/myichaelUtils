package com.datathorn.myichaelutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VanityFormatsTest {
	@Test void emptyAliasesNeverMatch() {
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(Map.of());
		assertTrue(aliases.isEmpty());
		assertFalse(aliases.mightMatch("Notch"));
		assertTrue(aliases.split("Hello Notch").isEmpty());
	}

	@Test void wordBoundaryAndCaseInsensitiveMatch() {
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(Map.of("Notch", "Mr. Minecraft"));
		assertFalse(aliases.mightMatch("notched"));
		assertFalse(aliases.mightMatch("reNotch2"));
		List<VanityFormats.MatchPart> parts = aliases.split("Hey notch, welcome!");
		assertEquals(3, parts.size());
		assertEquals("Hey ", parts.get(0).text());
		assertFalse(parts.get(0).isAlias());
		assertEquals("notch", parts.get(1).text());
		assertEquals("Mr. Minecraft", parts.get(1).aliasValue());
		assertEquals(", welcome!", parts.get(2).text());
	}

	@Test void longestKeyWins() {
		Map<String, String> map = new LinkedHashMap<>();
		map.put("Bob", "Short");
		map.put("Bob_", "Long");
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(map);
		List<VanityFormats.MatchPart> parts = aliases.split("Bob_ and Bob");
		assertEquals("Long", parts.get(0).aliasValue());
		assertEquals("Short", parts.get(2).aliasValue());
	}

	@Test void lookupIsCaseInsensitive() {
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(Map.of("Notch", "Mr. Minecraft"));
		assertEquals("Mr. Minecraft", aliases.lookup("notch"));
		assertEquals("Mr. Minecraft", aliases.lookup("NOTCH"));
		assertNull(aliases.lookup("Alex"));
	}

	@Test void specialRegexCharactersInAliasArePreserved() {
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(Map.of("Notch", "$1\\test"));
		List<VanityFormats.MatchPart> parts = aliases.split("<Notch>");
		assertEquals(3, parts.size());
		assertEquals("$1\\test", parts.get(1).aliasValue());
	}

	@Test void parseFormattedHandlesColorsStylesAndReset() {
		List<VanityFormats.StyledSpan> spans = VanityFormats.parseFormatted("Hi &6&lMr. &aMinecraft&r!");
		assertEquals(4, spans.size());
		assertEquals("Hi ", spans.get(0).text());
		assertTrue(spans.get(0).style().isPlainInherit());

		assertEquals("Mr. ", spans.get(1).text());
		assertEquals('6', spans.get(1).style().color());
		assertTrue(spans.get(1).style().bold());
		assertTrue(spans.get(1).style().reset());

		assertEquals("Minecraft", spans.get(2).text());
		assertEquals('a', spans.get(2).style().color());
		assertFalse(spans.get(2).style().bold());

		assertEquals("!", spans.get(3).text());
		assertEquals(VanityFormats.TextStyle.RESET, spans.get(3).style());
	}

	@Test void parseFormattedHandlesSectionSignAndUnknownCodes() {
		List<VanityFormats.StyledSpan> spans = VanityFormats.parseFormatted("\u00A7c&gTest&");
		assertEquals(1, spans.size());
		assertEquals("&gTest&", spans.get(0).text());
		assertEquals('c', spans.get(0).style().color());
	}

	@Test void parseFormattedAllStyleFlags() {
		List<VanityFormats.StyledSpan> spans = VanityFormats.parseFormatted("&k&l&m&n&oX");
		assertEquals(1, spans.size());
		VanityFormats.TextStyle s = spans.get(0).style();
		assertTrue(s.obfuscated());
		assertTrue(s.bold());
		assertTrue(s.strikethrough());
		assertTrue(s.underlined());
		assertTrue(s.italic());
	}

	@Test void matchesAfterLegacyColorCode() {
		VanityFormats.CompiledAliases aliases = VanityFormats.CompiledAliases.compile(Map.of("Notch", "Mr. Minecraft"));
		List<VanityFormats.MatchPart> parts = aliases.split("\u00A7cNotch joined");
		assertEquals(3, parts.size());
		assertEquals("\u00A7c", parts.get(0).text());
		assertEquals("Mr. Minecraft", parts.get(1).aliasValue());
		assertEquals(" joined", parts.get(2).text());
	}
}
