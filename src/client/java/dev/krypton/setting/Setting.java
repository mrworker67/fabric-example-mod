package dev.krypton.setting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Base class for module settings, modelled on dev.krypton.setting.Setting.
 * In the original jar each setting carries a byte id and its label/description
 * is resolved from data/setting-labels.json (keys like "00f2"); here the label
 * is simply stored on the setting itself, which is the same data in source form.
 */
public abstract class Setting {
	private final String name;
	private String description = "";
	private final List<Runnable> changeListeners = new ArrayList<>();
	private Supplier<Boolean> visibilityCondition = () -> true;
	private boolean shareable = true;

	protected Setting(String name) {
		this.name = name;
	}

	public abstract void reset();

	public String getName() {
		return name;
	}

	/** Original jar called this getLabel(). */
	public String getLabel() {
		return name;
	}

	public Setting setDescription(String description) {
		this.description = description;
		return this;
	}

	public String getDescription() {
		return description;
	}

	public boolean meetsVisibilityCondition() {
		return visibilityCondition.get();
	}

	public Setting setVisibility(Supplier<Boolean> condition) {
		this.visibilityCondition = condition;
		return this;
	}

	public boolean isShareable() {
		return shareable;
	}

	public Setting excludeFromSharing() {
		this.shareable = false;
		return this;
	}

	public Setting onChanged(Runnable listener) {
		changeListeners.add(listener);
		return this;
	}

	protected void fireChanged() {
		for (Runnable listener : changeListeners) {
			listener.run();
		}
	}
}
