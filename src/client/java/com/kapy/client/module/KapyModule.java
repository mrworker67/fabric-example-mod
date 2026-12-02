package com.kapy.client.module;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class KapyModule {
	private final KapyCategory category;
	private final String id;
	private final String name;
	private final String description;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;

	protected KapyModule(String id, String name, String description) {
		this(KapyCategory.VISUALS, id, name, description);
	}

	protected KapyModule(KapyCategory category, String id, String name, String description) {
		this.category = category;
		this.id = id;
		this.name = name;
		this.description = description;
	}

	public KapyCategory category() {
		return this.category;
	}

	protected <T extends Setting<?>> T register(T setting) {
		this.settings.add(setting);
		return setting;
	}

	public String id() {
		return this.id;
	}

	public String name() {
		return this.name;
	}

	public String description() {
		return this.description;
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
		ModuleManager.save();
	}

	public void applyLoadedEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public List<Setting<?>> settings() {
		return Collections.unmodifiableList(this.settings);
	}

	/**
	 * Called once per client tick so modules can ease animated values toward their targets.
	 */
	public void tick() {
	}
}
