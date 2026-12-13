package dev.krypton.module;

import dev.krypton.event.KeyInputEvent;
import dev.krypton.event.MouseButtonEvent;
import dev.krypton.event.Subscribe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Registry of all modules, modelled on dev.krypton.module.ModuleManager.
 * Owns keybind handling: press toggles (or holds, for hold-mode modules).
 */
public class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private final Map<Class<?>, Module> modulesByClass = new HashMap<>();
	private final Map<String, Module> modulesByName = new HashMap<>();

	public void register(Module module) {
		modules.add(module);
		modulesByClass.put(module.getClass(), module);
		modulesByName.put(module.getName(), module);
	}

	public List<Module> getModules() {
		return modules;
	}

	public List<Module> getEnabledModules() {
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			if (module.isEnabled()) {
				result.add(module);
			}
		}
		return result;
	}

	public List<Module> getModulesInCategory(ModuleCategory category) {
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			if (module.getModuleCategory() == category) {
				result.add(module);
			}
		}
		result.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		return result;
	}

	@SuppressWarnings("unchecked")
	public <T extends Module> T getModule(Class<T> clazz) {
		return (T) modulesByClass.get(clazz);
	}

	public Module getModule(String name) {
		return modulesByName.get(name);
	}

	@Subscribe
	public void onKeyInput(KeyInputEvent event) {
		Minecraft mc = Minecraft.getInstance();
		// Never toggle modules while a screen (chat, inventory, ...) is open.
		if (mc == null || mc.screen != null) {
			return;
		}
		int key = event.input.key();
		for (Module module : modules) {
			if (module.getKeybind() != key || key == 0) {
				continue;
			}
			if (module.isHoldMode()) {
				module.setEnabled(event.action == GLFW.GLFW_PRESS);
			} else if (event.action == GLFW.GLFW_PRESS) {
				module.toggle();
			}
		}
	}

	@Subscribe
	public void onMouseButton(MouseButtonEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.screen != null) {
			return;
		}
		// Mouse binds are encoded as -(button + 1) so they cannot clash with GLFW keys.
		int encoded = -(event.button + 1);
		for (Module module : modules) {
			if (module.getKeybind() != encoded) {
				continue;
			}
			if (module.isHoldMode()) {
				module.setEnabled(event.action == GLFW.GLFW_PRESS);
			} else if (event.action == GLFW.GLFW_PRESS) {
				module.toggle();
			}
		}
	}
}
