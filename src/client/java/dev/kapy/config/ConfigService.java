package dev.kapy.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.kapy.module.Module;
import dev.kapy.module.ModuleManager;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ColorPaletteSetting;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.ItemSetting;
import dev.kapy.setting.KeybindSetting;
import dev.kapy.setting.NumberRangeSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.setting.PositionSetting;
import dev.kapy.setting.Setting;
import dev.kapy.setting.StringListSetting;
import dev.kapy.setting.StringSetting;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Persists module state to config/kapy.json:
 * { "modules": { "&lt;name&gt;": { "enabled": bool, "keybind": int,
 *   "settings": { "&lt;setting label&gt;": value } } } }
 */
public class ConfigService {
	private static final Logger LOGGER = LoggerFactory.getLogger("kapy");

	private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
	private final Path file = FabricLoader.getInstance().getConfigDir().resolve("kapy.json");

	public void load(ModuleManager manager) {
		if (!Files.exists(file)) {
			return;
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
			for (String name : modules.keySet()) {
				Module module = manager.getModule(name);
				if (module == null) {
					continue;
				}
				JsonObject data = modules.getAsJsonObject(name);
				if (data.has("keybind")) {
					module.setKeybind(data.get("keybind").getAsInt());
				}
				if (data.has("settings")) {
					applySettings(module, data.getAsJsonObject("settings"));
				}
				// Enabled last, so onEnable() observes loaded settings.
				if (data.has("enabled") && data.get("enabled").getAsBoolean()) {
					module.setEnabledSilently(true);
				}
			}
		} catch (Exception e) {
			LOGGER.warn("Failed to load kapy config, using defaults", e);
		}
	}

	public void save(ModuleManager manager) {
		JsonObject modules = new JsonObject();
		for (Module module : manager.getModules()) {
			JsonObject data = new JsonObject();
			data.addProperty("enabled", module.isEnabled());
			data.addProperty("keybind", module.getKeybind());
			JsonObject settings = new JsonObject();
			for (Setting setting : module.getSettings()) {
				JsonElement value = serialize(setting);
				if (value != null) {
					settings.add(setting.getLabel(), value);
				}
			}
			data.add("settings", settings);
			modules.add(module.getName(), data);
		}
		JsonObject root = new JsonObject();
		root.add("modules", modules);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, gson.toJson(root));
		} catch (Exception e) {
			// IOException plus e.g. SecurityException on restricted Android
			// storage: a failed config save must never crash the game loop.
			LOGGER.warn("Failed to save kapy config", e);
		}
	}

	private JsonElement serialize(Setting setting) {
		if (setting instanceof BooleanSetting s) {
			return new com.google.gson.JsonPrimitive(s.isValue());
		}
		if (setting instanceof NumberSetting s) {
			return new com.google.gson.JsonPrimitive(s.getValue());
		}
		if (setting instanceof NumberRangeSetting s) {
			JsonArray array = new JsonArray();
			array.add(s.getMinValue());
			array.add(s.getMaxValue());
			return array;
		}
		if (setting instanceof EnumSetting<?> s) {
			return new com.google.gson.JsonPrimitive(s.getValue().name());
		}
		if (setting instanceof StringSetting s) {
			return new com.google.gson.JsonPrimitive(s.getValue());
		}
		if (setting instanceof ColorPaletteSetting s) {
			return new com.google.gson.JsonPrimitive(s.getValue());
		}
		if (setting instanceof KeybindSetting s) {
			return new com.google.gson.JsonPrimitive(s.getKey());
		}
		if (setting instanceof ItemSetting s) {
			return new com.google.gson.JsonPrimitive(s.getValue());
		}
		if (setting instanceof PositionSetting s) {
			JsonArray array = new JsonArray();
			array.add(s.getX());
			array.add(s.getY());
			return array;
		}
		if (setting instanceof StringListSetting s) {
			JsonArray array = new JsonArray();
			for (String entry : s.getValue()) {
				array.add(entry);
			}
			return array;
		}
		return null; // maps / item sets are edited in-GUI only for now
	}

	private void applySettings(Module module, JsonObject settings) {
		for (Setting setting : module.getSettings()) {
			if (!settings.has(setting.getLabel())) {
				continue;
			}
			JsonElement value = settings.get(setting.getLabel());
			try {
				apply(setting, value);
			} catch (Exception e) {
				LOGGER.warn("Ignoring bad config value for {}.{}", module.getName(), setting.getLabel(), e);
			}
		}
	}

	private void apply(Setting setting, JsonElement value) {
		if (setting instanceof BooleanSetting s) {
			s.setValue(value.getAsBoolean());
		} else if (setting instanceof NumberSetting s) {
			s.setValue(value.getAsDouble());
		} else if (setting instanceof NumberRangeSetting s && value.isJsonArray()) {
			s.setValues(value.getAsJsonArray().get(0).getAsDouble(), value.getAsJsonArray().get(1).getAsDouble());
		} else if (setting instanceof EnumSetting<?> s) {
			for (Enum<?> constant : s.getValues()) {
				if (constant.name().equals(value.getAsString())) {
					s.setValue(constant);
					break;
				}
			}
		} else if (setting instanceof StringSetting s) {
			s.setValue(value.getAsString());
		} else if (setting instanceof ColorPaletteSetting s) {
			s.setValue(value.getAsInt());
		} else if (setting instanceof KeybindSetting s) {
			s.setKey(value.getAsInt());
		} else if (setting instanceof ItemSetting s) {
			s.setValue(value.getAsString());
		} else if (setting instanceof PositionSetting s && value.isJsonArray()) {
			s.set(value.getAsJsonArray().get(0).getAsDouble(), value.getAsJsonArray().get(1).getAsDouble());
		} else if (setting instanceof StringListSetting s && value.isJsonArray()) {
			List<String> entries = new ArrayList<>();
			for (JsonElement entry : value.getAsJsonArray()) {
				entries.add(entry.getAsString());
			}
			s.setValue(entries);
		}
	}
}
