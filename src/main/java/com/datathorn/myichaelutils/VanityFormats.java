package com.datathorn.myichaelutils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VanityFormats {
	private static final String VALID_COLOR_CODES = "0123456789abcdef";

	private VanityFormats() {
	}

	public record TextStyle(
		Character color,
		boolean bold,
		boolean italic,
		boolean underlined,
		boolean strikethrough,
		boolean obfuscated,
		boolean reset
	) {
		public static final TextStyle INHERIT = new TextStyle(null, false, false, false, false, false, false);
		public static final TextStyle RESET = new TextStyle(null, false, false, false, false, false, true);

		public boolean isPlainInherit() {
			return !this.reset && this.color == null
				&& !this.bold && !this.italic && !this.underlined && !this.strikethrough && !this.obfuscated;
		}
	}

	public record StyledSpan(String text, TextStyle style) {}

	public record MatchPart(String text, String aliasValue) {
		public boolean isAlias() {
			return this.aliasValue != null;
		}
	}

	public static final class CompiledAliases {
		public static final CompiledAliases EMPTY = new CompiledAliases(Map.of(), null);

		private final Map<String, String> lowerToAlias;
		private final Pattern pattern;

		private CompiledAliases(Map<String, String> lowerToAlias, Pattern pattern) {
			this.lowerToAlias = lowerToAlias;
			this.pattern = pattern;
		}

		public static CompiledAliases compile(Map<String, String> rawAliases) {
			if (rawAliases == null || rawAliases.isEmpty()) {
				return EMPTY;
			}
			Map<String, String> lowerToAlias = new LinkedHashMap<>();
			for (Map.Entry<String, String> entry : rawAliases.entrySet()) {
				String key = entry.getKey();
				String value = entry.getValue();
				if (key == null || value == null) {
					continue;
				}
				String trimmedKey = key.trim();
				if (trimmedKey.isEmpty() || value.isEmpty()) {
					continue;
				}
				lowerToAlias.put(trimmedKey.toLowerCase(Locale.ROOT), value);
			}
			if (lowerToAlias.isEmpty()) {
				return EMPTY;
			}
			List<String> keys = new ArrayList<>(lowerToAlias.keySet());
			keys.sort(Comparator.comparingInt(String::length).reversed());
			StringBuilder regex = new StringBuilder("(?:(?<![A-Za-z0-9_])|(?<=\u00A7[0-9a-fA-Fk-oK-OrR]))(?:");
			for (int i = 0; i < keys.size(); i++) {
				if (i > 0) {
					regex.append('|');
				}
				regex.append(Pattern.quote(keys.get(i)));
			}
			regex.append(")(?![A-Za-z0-9_])");
			return new CompiledAliases(Map.copyOf(lowerToAlias), Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE));
		}

		public boolean isEmpty() {
			return this.pattern == null;
		}

		public String lookup(String username) {
			if (username == null || this.lowerToAlias.isEmpty()) {
				return null;
			}
			return this.lowerToAlias.get(username.toLowerCase(Locale.ROOT));
		}

		public boolean mightMatch(String text) {
			if (this.pattern == null || text == null || text.isEmpty()) {
				return false;
			}
			return this.pattern.matcher(text).find();
		}

		public List<MatchPart> split(String text) {
			if (this.pattern == null || text == null || text.isEmpty()) {
				return List.of();
			}
			Matcher matcher = this.pattern.matcher(text);
			if (!matcher.find()) {
				return List.of();
			}
			List<MatchPart> parts = new ArrayList<>();
			int lastEnd = 0;
			do {
				if (matcher.start() > lastEnd) {
					parts.add(new MatchPart(text.substring(lastEnd, matcher.start()), null));
				}
				String matched = matcher.group();
				String alias = this.lowerToAlias.get(matched.toLowerCase(Locale.ROOT));
				parts.add(new MatchPart(matched, alias));
				lastEnd = matcher.end();
			} while (matcher.find());
			if (lastEnd < text.length()) {
				parts.add(new MatchPart(text.substring(lastEnd), null));
			}
			return parts;
		}
	}

	public static List<StyledSpan> parseFormatted(String input) {
		if (input == null || input.isEmpty()) {
			return List.of();
		}
		List<StyledSpan> spans = new ArrayList<>();
		StringBuilder buffer = new StringBuilder();
		TextStyle style = TextStyle.INHERIT;

		for (int i = 0; i < input.length(); i++) {
			char ch = input.charAt(i);
			if ((ch == '&' || ch == '\u00A7') && i + 1 < input.length()) {
				char code = Character.toLowerCase(input.charAt(i + 1));
				TextStyle next = applyCode(style, code);
				if (next != null) {
					if (!buffer.isEmpty()) {
						spans.add(new StyledSpan(buffer.toString(), style));
						buffer.setLength(0);
					}
					style = next;
					i++;
					continue;
				}
			}
			buffer.append(ch);
		}
		if (!buffer.isEmpty()) {
			spans.add(new StyledSpan(buffer.toString(), style));
		}
		return spans;
	}

	private static TextStyle applyCode(TextStyle current, char code) {
		if (VALID_COLOR_CODES.indexOf(code) >= 0) {
			return new TextStyle(code, false, false, false, false, false, true);
		}
		return switch (code) {
			case 'k' -> new TextStyle(current.color(), current.bold(), current.italic(), current.underlined(), current.strikethrough(), true, current.reset());
			case 'l' -> new TextStyle(current.color(), true, current.italic(), current.underlined(), current.strikethrough(), current.obfuscated(), current.reset());
			case 'm' -> new TextStyle(current.color(), current.bold(), current.italic(), current.underlined(), true, current.obfuscated(), current.reset());
			case 'n' -> new TextStyle(current.color(), current.bold(), current.italic(), true, current.strikethrough(), current.obfuscated(), current.reset());
			case 'o' -> new TextStyle(current.color(), current.bold(), true, current.underlined(), current.strikethrough(), current.obfuscated(), current.reset());
			case 'r' -> TextStyle.RESET;
			default -> null;
		};
	}
}
