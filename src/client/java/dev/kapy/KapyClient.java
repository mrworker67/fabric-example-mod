package dev.kapy;

import dev.kapy.config.ConfigService;
import dev.kapy.event.EventBus;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleManager;
import dev.kapy.module.impl.ModuleRegistry;
import dev.kapy.setting.KeybindSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entry state, modelled on dev.kapy.KapyClient in the 5.9 jar:
 * owns the EventBus + ModuleManager, initialises every module, then applies
 * the saved config.
 */
public class KapyClient {
	public static final String MOD_ID = "kapy";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KapyClient instance;

	private final EventBus eventBus = new EventBus();
	private final ModuleManager moduleManager = new ModuleManager();
	private final ConfigService configService = new ConfigService();
	private boolean initialized;
	private boolean saveQueued;

	public static KapyClient getInstance() {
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
			for (dev.kapy.setting.Setting setting : module.getSettings()) {
				if (setting instanceof KeybindSetting keybind && keybind.isModuleKeybind()) {
					keybind.onChanged(() -> module.setKeybind(keybind.getKey()));
					module.setKeybind(keybind.getKey());
				}
			}
		}
		// Touch button (Android/Pojav/Zalith): always registered, not a module,
		// so it works before the user can open the ClickGUI to enable anything.
		dev.kapy.gui.TouchButtonHandler touchButton = new dev.kapy.gui.TouchButtonHandler();
		eventBus.register(touchButton);
		if (moduleManager.getModule(dev.kapy.module.impl.ClickGUI.class) instanceof dev.kapy.module.impl.ClickGUI clickGui) {
			clickGui.touchButton.onChanged(() -> dev.kapy.gui.TouchButtonHandler.setEnabled(clickGui.touchButton.isValue()));
			dev.kapy.gui.TouchButtonHandler.setEnabled(clickGui.touchButton.isValue());
		}
		EventBus.post(new dev.kapy.event.ClientTickEvent());
		eventBus.register(moduleManager);
		configService.load(moduleManager);
		LOGGER.info("Kapy initialised with {} modules", moduleManager.getModules().size());
	}

	/** Modules call this on toggle; the write is flushed on the next client tick. */
	public void saveConfigSoon() {
		saveQueued = true;
	}

	/** Writes the config to disk right now (used on toggle and on shutdown). */
	public void saveConfigNow() {
		saveQueued = false;
		configService.save(moduleManager);
	}

	public void flushConfigIfQueued() {
		if (saveQueued) {
			saveQueued = false;
			configService.save(moduleManager);
		}
	}
}
