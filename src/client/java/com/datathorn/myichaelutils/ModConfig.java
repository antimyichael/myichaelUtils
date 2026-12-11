package com.datathorn.myichaelutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("myichaelutils");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public boolean timestamps = true;
	public String format = TimeFormats.DEFAULT;

	public static ModConfig INSTANCE = new ModConfig();
	public static DateTimeFormatter formatter = TimeFormats.resolve(TimeFormats.DEFAULT);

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
	}

	public static void save() {
		Path path = configPath();
		try {
			Files.writeString(path, GSON.toJson(INSTANCE));
		} catch (IOException e) {
			LOGGER.warn("Could not save config to {}", path, e);
		}
	}

	// Resolves the format first, so an invalid format throws before anything changes.
	public static void apply(boolean timestamps, String format) {
		DateTimeFormatter resolved = TimeFormats.resolve(format);
		INSTANCE.timestamps = timestamps;
		INSTANCE.format = format;
		formatter = resolved;
		save();
	}
}
