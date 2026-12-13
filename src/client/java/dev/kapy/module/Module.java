package dev.kapy.module;

import dev.kapy.KapyClient;
import dev.kapy.setting.Setting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.client.Minecraft;

/**
 * Base class for every Kapy module, modelled on dev.kapy.module.Module
 * in the 5.9 jar.
 *
 * <p>How a module works:
 * <ol>
 *   <li>Constructor passes name / description / category / default data value
 *       (in the protected jar these were injected from data/modules.json by
 *       ModuleMetadata.prepare(); here they are plain source).</li>
 *   <li>{@link #init()} declares settings via {@link #addSetting}.</li>
 *   <li>{@link #setEnabled(boolean) setEnabled(true)} registers the module on
 *       the EventBus, then calls {@link #onEnable()}; disabling does the
 *       reverse. {@code @Subscribe} methods only receive events while enabled.</li>
 *   <li>{@link #toggle()} is driven by the module keybind (ModuleManager)
 *       or by clicking it in the ClickGUI.</li>
 * </ol>
 *
 * <p>{@code dataValue} mirrors the jar: modules.json carried one opaque long
 * per module used as that module's own default (e.g. AutoPot = 9, its hotbar
 * slot). It is NOT the keybind.
 */
public abstract class Module {
	private final List<Setting> settings = new ArrayList<>();
	private final List<BiConsumer<Module, Boolean>> toggleListeners = new ArrayList<>();

	public final String name;
	public final String description;
	public final ModuleCategory moduleCategory;
	public final long dataValue;

	public Minecraft client;

	private boolean enabled;
	private boolean hidden;
	private int keybind;

	protected Module(String name, String description, ModuleCategory category, long dataValue) {
		this.name = name;
		this.description = description;
		this.moduleCategory = category;
		this.dataValue = dataValue;
		this.keybind = 0; // unbound by default; set in config or ClickGUI
		// Minecraft.getInstance() is null before client init in tests, so
		// refresh it lazily instead of caching a possibly-null instance.
		this.client = Minecraft.getInstance();
	}

	/** Declares this module's settings. Called once by KapyClient. */
	public void init() {
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public ModuleCategory getModuleCategory() {
		return moduleCategory;
	}

	public int getKeybind() {
		return keybind;
	}

	public void setKeybind(int keybind) {
		this.keybind = keybind;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean isHidden() {
		return hidden;
	}

	public void setHidden(boolean hidden) {
		this.hidden = hidden;
	}

	/** Hold-mode modules are enabled only while their key is held. */
	public boolean isHoldMode() {
		return false;
	}

	public List<Setting> getSettings() {
		return settings;
	}

	public void addSetting(Setting setting) {
		settings.add(setting);
	}

	public void addSettings(Setting... settings) {
		this.settings.addAll(Arrays.asList(settings));
	}

	public void addToggleListener(BiConsumer<Module, Boolean> listener) {
		toggleListeners.add(listener);
	}

	/** Sets state without firing toggle listeners (used while loading config). */
	public void setEnabledSilently(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			KapyClient.getInstance().getEventBus().register(this);
			onEnable();
		} else {
			onDisable();
			KapyClient.getInstance().getEventBus().unregister(this);
		}
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			KapyClient.getInstance().getEventBus().register(this);
			onEnable();
		} else {
			onDisable();
			KapyClient.getInstance().getEventBus().unregister(this);
		}
		for (BiConsumer<Module, Boolean> listener : toggleListeners) {
			listener.accept(this, enabled);
		}
		// Persist immediately and synchronously: a queued/next-tick save can be
		// lost when the user closes the game right after toggling, which made
		// modules appear to reset on next launch.
		KapyClient kapy = KapyClient.getInstance();
		if (kapy != null) {
			kapy.saveConfigNow();
		}
	}

	/** Called after the module has been registered on the EventBus. */
	public void onEnable() {
	}

	/** Called before the module is unregistered from the EventBus. */
	public void onDisable() {
	}

	@Override
	public String toString() {
		return getName();
	}
}
