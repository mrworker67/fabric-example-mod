package com.donutsmp.client.config;

import com.donutsmp.Donutsmp;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Persisted settings for Donutsmp Client, stored as JSON in the config dir.
 *
 * <p>Bindings are stored as raw GLFW key codes (same values as
 * {@link net.minecraft.client.input.KeyEvent#key()} and the
 * {@code InputConstants.KEY_*} constants).</p>
 */
public class ModConfig {
	/** Key that opens/closes the click GUI. Default: Right Shift. */
	public int clickGuiKey = InputConstants.KEY_RSHIFT;
	/** Key shown next to Freecam in the GUI (display-only - modules are toggled from the GUI). Default: F6. */
	public int freecamKey = InputConstants.KEY_F6;
	/** Key shown next to Fly in the GUI (display-only - modules are toggled from the GUI). Default: F7. */
	public int flyKey = InputConstants.KEY_F7;

	/** Freecam horizontal flight speed (clamped 1-5). */
	public double freecamHorizontalSpeed = 2.0;
	/** Freecam vertical flight speed (clamped 1-5). */
	public double freecamVerticalSpeed = 2.0;
	/** Fly module speed (clamped 1-10). */
	public double flySpeed = 3.0;

	/** Whether the GUI uses the pink theme ({@code true}) or the glaze-orange one. */
	public boolean themePink = true;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static ModConfig load() {
		ModConfig config = new ModConfig();
		Path path = getConfigPath();
		if (Files.isRegularFile(path)) {
			try {
				String text = Files.readString(path);
				config = GSON.fromJson(text, ModConfig.class);
			} catch (Exception e) {
				Donutsmp.LOGGER.warn("Could not read donutsmp config, using defaults", e);
				config = new ModConfig();
			}
		}
		config.sanitize();
		return config;
	}

	public void save() {
		sanitize();
		try {
			Path path = getConfigPath();
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(this));
		} catch (IOException e) {
			Donutsmp.LOGGER.warn("Could not save donutsmp config", e);
		}
	}

	private void sanitize() {
		if (clickGuiKey == 0) {
			clickGuiKey = InputConstants.KEY_RSHIFT;
		}
		if (freecamKey == 0) {
			freecamKey = InputConstants.KEY_F6;
		}
		if (flyKey == 0) {
			flyKey = InputConstants.KEY_F7;
		}
		freecamHorizontalSpeed = clamp(freecamHorizontalSpeed, 1.0, 5.0, 2.0);
		freecamVerticalSpeed = clamp(freecamVerticalSpeed, 1.0, 5.0, 2.0);
		flySpeed = clamp(flySpeed, 1.0, 10.0, 3.0);
	}

	public static double clampFreecamSpeed(double value) {
		return clamp(value, 1.0, 5.0, 2.0);
	}

	public static double clampFlySpeed(double value) {
		return clamp(value, 1.0, 10.0, 3.0);
	}

	private static double clamp(double value, double min, double max, double fallback) {
		if (!Double.isFinite(value)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, value));
	}

	private static Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("donutsmp.json");
	}
}
