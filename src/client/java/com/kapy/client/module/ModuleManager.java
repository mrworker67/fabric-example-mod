package com.kapy.client.module;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kapy.Kapy;
import com.kapy.client.module.setting.Setting;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ModuleManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ModuleManager() {
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("kapy.json");
	}

	public static void load() {
		Path path = configPath();
		if (!Files.isRegularFile(path)) {
			return;
		}

		try {
			JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
			JsonObject modules = root.getAsJsonObject("modules");
			if (modules == null) {
				return;
			}

			for (KapyModule module : Modules.ALL) {
				JsonObject data = modules.getAsJsonObject(module.id());
				if (data == null) {
					continue;
				}

				if (data.has("enabled")) {
					module.applyLoadedEnabled(data.get("enabled").getAsBoolean());
				}

				JsonObject settings = data.getAsJsonObject("settings");
				if (settings == null) {
					continue;
				}

				for (Setting<?> setting : module.settings()) {
					JsonElement element = settings.get(setting.id());
					if (element == null) {
						continue;
					}
					try {
						setting.fromJson(element);
					} catch (RuntimeException exception) {
						Kapy.LOGGER.warn("Invalid value for setting {}.{}", module.id(), setting.id(), exception);
					}
				}
			}
		} catch (Exception exception) {
			Kapy.LOGGER.warn("Failed to load Kapy config", exception);
		}
	}

	public static void save() {
		try {
			JsonObject root = new JsonObject();
			JsonObject modules = new JsonObject();

			for (KapyModule module : Modules.ALL) {
				JsonObject data = new JsonObject();
				data.addProperty("enabled", module.isEnabled());

				JsonObject settings = new JsonObject();
				for (Setting<?> setting : module.settings()) {
					settings.add(setting.id(), setting.toJson());
				}
				data.add("settings", settings);
				modules.add(module.id(), data);
			}

			root.add("modules", modules);
			Path path = configPath();
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(root));
		} catch (Exception exception) {
			Kapy.LOGGER.warn("Failed to save Kapy config", exception);
		}
	}
}
