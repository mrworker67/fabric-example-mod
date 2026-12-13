package dev.krypton;

import dev.krypton.config.ConfigService;
import dev.krypton.event.EventBus;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleManager;
import dev.krypton.module.impl.ModuleRegistry;
import dev.krypton.setting.KeybindSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entry state, modelled on dev.krypton.KryptonClient in the 5.9 jar:
 * owns the EventBus + ModuleManager, initialises every module, then applies
 * the saved config.
 */
public class KryptonClient {
	public static final String MOD_ID = "krypton";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KryptonClient instance;

	private final EventBus eventBus = new EventBus();
	private final ModuleManager moduleManager = new ModuleManager();
	private final ConfigService configService = new ConfigService();
	private boolean initialized;
	private boolean saveQueued;

	public static KryptonClient getInstance() {
		return instance;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public EventBus getEventBus() {
		return eventBus;
	}

	public ModuleManager getModuleManager() {
		return moduleManager;
	}

	public ConfigService getConfigService() {
		return configService;
	}

	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		instance = this;

		for (Module module : ModuleRegistry.createAll()) {
			moduleManager.register(module);
		}
		for (Module module : moduleManager.getModules()) {
			module.client = Minecraft.getInstance();
			module.init();
			// Module-keybind settings (KeybindSetting with moduleKeybind=true)
			// drive Module#setKeybind, as in the original client.
			for (dev.krypton.setting.Setting setting : module.getSettings()) {
				if (setting instanceof KeybindSetting keybind && keybind.isModuleKeybind()) {
					keybind.onChanged(() -> module.setKeybind(keybind.getKey()));
					module.setKeybind(keybind.getKey());
				}
			}
		}
		EventBus.post(new dev.krypton.event.ClientTickEvent());
		eventBus.register(moduleManager);
		configService.load(moduleManager);
		LOGGER.info("Krypton initialised with {} modules", moduleManager.getModules().size());
	}

	/** Modules call this on toggle; the write is flushed on the next client tick. */
	public void saveConfigSoon() {
		saveQueued = true;
	}

	public void flushConfigIfQueued() {
		if (saveQueued) {
			saveQueued = false;
			configService.save(moduleManager);
		}
	}
}
