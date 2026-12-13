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
			LOGGER.info("No kapy config found at {}, using defaults", file);
			return;
		}
		JsonObject modules;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
		} catch (Exception e) {
			LOGGER.warn("Failed to parse kapy config {}, using defaults", file, e);
			return;
		}
		// Phase 1: settings + keybinds for every module, isolated per module so
		// one broken entry can never abort loading (and later wipe) the rest.
		List<Module> toEnable = new ArrayList<>();
		for (String name : modules.keySet()) {
			Module module = manager.getModule(name);
			if (module == null) {
				continue;
			}
			try {
				JsonObject data = modules.getAsJsonObject(name);
				if (data.has("keybind")) {
					module.setKeybind(data.get("keybind").getAsInt());
				}
				if (data.has("settings")) {
					applySettings(module, data.getAsJsonObject("settings"));
				}
				// ClickGUI is transient: never auto-open it from config (its
				// onEnable opens a screen, which must not run during init).
				boolean wantsEnabled = data.has("enabled") && data.get("enabled").getAsBoolean();
				if (wantsEnabled && !(module instanceof dev.kapy.module.impl.ClickGUI)) {
					toEnable.add(module);
				}
			} catch (Exception e) {
				LOGGER.warn("Ignoring broken kapy config entry for module {}", name, e);
			}
		}
		// Phase 2: enable, isolated per module, so onEnable() observes settings.
		int enabledCount = 0;
		for (Module module : toEnable) {
			try {
				module.setEnabledSilently(true);
				enabledCount++;
			} catch (Exception e) {
				LOGGER.warn("Failed to restore enabled module {}", module.getName(), e);
			}
		}
		LOGGER.info("Loaded kapy config {}: {} modules restored, {} enabled", file, modules.size(), enabledCount);
	}

	public void save(ModuleManager manager) {
		try {
			JsonObject modules = new JsonObject();
			for (Module module : manager.getModules()) {
				JsonObject data = new JsonObject();
				data.addProperty("enabled", module.isEnabled());
				data.addProperty("keybind", module.getKeybind());
				JsonObject settings = new JsonObject();
				for (Setting setting : module.getSettings()) {
					try {
						JsonElement value = serialize(setting);
						if (value != null) {
							settings.add(setting.getLabel(), value);
						}
					} catch (Exception e) {
						LOGGER.warn("Skipping unserializable setting {}.{}", module.getName(), setting.getLabel(), e);
					}
				}
				data.add("settings", settings);
				modules.add(module.getName(), data);
			}
			JsonObject root = new JsonObject();
			root.add("modules", modules);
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
