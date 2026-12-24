package com.datathorn.myichaelutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("myichaelutils");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public boolean timestamps = true;
	public String format = TimeFormats.DEFAULT;
	public boolean vanityEnabled = true;
	public Map<String, String> vanityNames = new LinkedHashMap<>();

	public static ModConfig INSTANCE = new ModConfig();
	public static DateTimeFormatter formatter = TimeFormats.resolve(TimeFormats.DEFAULT);
	public static VanityFormats.CompiledAliases compiledVanity = VanityFormats.CompiledAliases.EMPTY;

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("myichaelutils.json");
	}

	public static void load() {
		Path path = configPath();
		if (!Files.exists(path)) {
			try {
				Files.writeString(path, GSON.toJson(INSTANCE));
			} catch (IOException e) {
				LOGGER.warn("Could not write default config to {}", path, e);
			}
		} else {
			try {
				ModConfig loaded = GSON.fromJson(Files.readString(path), ModConfig.class);
				if (loaded != null) {
					if (loaded.format == null) {
						loaded.format = TimeFormats.DEFAULT;
					}
					if (loaded.vanityNames == null) {
						loaded.vanityNames = new LinkedHashMap<>();
					}
					INSTANCE = loaded;
				}
			} catch (IOException | JsonParseException e) {
				LOGGER.warn("Could not read {}, using default settings (file left unchanged)", path, e);
			}
		}

		try {
			formatter = TimeFormats.resolve(INSTANCE.format);
		} catch (IllegalArgumentException e) {
			LOGGER.warn("Invalid timestamp format '{}' in myichaelutils.json, using {}", INSTANCE.format, TimeFormats.DEFAULT);
			formatter = TimeFormats.resolve(TimeFormats.DEFAULT);
		}
		rebuildVanity();
	}

	public static void save() {
		Path path = configPath();
		try {
			Files.writeString(path, GSON.toJson(INSTANCE));
		} catch (IOException e) {
			LOGGER.warn("Could not save config to {}", path, e);
		}
	}

	public static void apply(boolean timestamps, String format) {
		DateTimeFormatter resolved = TimeFormats.resolve(format);
		INSTANCE.timestamps = timestamps;
		INSTANCE.format = format;
		formatter = resolved;
		save();
	}

	public static void rebuildVanity() {
		compiledVanity = VanityFormats.CompiledAliases.compile(INSTANCE.vanityNames);
	}

	public static void setVanityEnabled(boolean enabled) {
		INSTANCE.vanityEnabled = enabled;
		save();
	}

	public static void setVanityAlias(String username, String alias) {
		String trimmedUser = username.trim();
		removeKeyIgnoreCase(INSTANCE.vanityNames, trimmedUser);
		INSTANCE.vanityNames.put(trimmedUser, alias);
		rebuildVanity();
		save();
	}

	public static String removeVanityAlias(String username) {
		String removedKey = removeKeyIgnoreCase(INSTANCE.vanityNames, username.trim());
		if (removedKey != null) {
			rebuildVanity();
			save();
		}
		return removedKey;
	}

	public static int clearVanityAliases() {
		int count = INSTANCE.vanityNames.size();
		INSTANCE.vanityNames.clear();
		rebuildVanity();
		save();
		return count;
	}

	public static void applyVanity(boolean enabled, Map<String, String> names) {
		Map<String, String> cleaned = new LinkedHashMap<>();
		for (Map.Entry<String, String> entry : names.entrySet()) {
			String key = entry.getKey() == null ? "" : entry.getKey().trim();
			String val = entry.getValue() == null ? "" : entry.getValue();
			if (!key.isEmpty() && !val.isEmpty()) {
				removeKeyIgnoreCase(cleaned, key);
				cleaned.put(key, val);
			}
		}
		INSTANCE.vanityEnabled = enabled;
		INSTANCE.vanityNames = cleaned;
		rebuildVanity();
		save();
	}

	private static String removeKeyIgnoreCase(Map<String, String> map, String target) {
		String lower = target.toLowerCase(Locale.ROOT);
		String found = null;
		for (String key : map.keySet()) {
			if (key.toLowerCase(Locale.ROOT).equals(lower)) {
				found = key;
				break;
			}
		}
		if (found != null) {
			map.remove(found);
		}
		return found;
	}
}
