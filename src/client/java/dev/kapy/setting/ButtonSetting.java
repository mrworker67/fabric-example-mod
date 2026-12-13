package dev.kapy.setting;

/**
 * A clickable setting with no persistent value: pressing it in the ClickGUI
 * runs an action (e.g. AntiVanishAlert's "Vanish Test"). Buttons are never
 * written to the config file.
 */
public class ButtonSetting extends Setting {
	private final Runnable action;

	public ButtonSetting(String name, Runnable action) {
		super(name);
		this.action = action;
	}

	public void press() {
		action.run();
		fireChanged();
	}

	@Override
	public void reset() {
		// Buttons have no value to reset.
	}
}
