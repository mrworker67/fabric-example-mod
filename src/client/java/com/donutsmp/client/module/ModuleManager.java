package com.donutsmp.client.module;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry of all modules shipped with the client.
 */
public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();

	public void register(Module module) {
		this.modules.add(module);
	}

	public List<Module> getModules() {
		return this.modules;
	}
}
