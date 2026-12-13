package dev.krypton.setting;

/**
 * A key captured to drive a module action. {@code moduleKeybind} settings are
 * bound to Module#setEnabled in KryptonClient#onKeybindChanged.
 * Key codes are GLFW key codes; -1 means unbound.
 */
public class KeybindSetting extends Setting {
	private final boolean moduleKeybind;
	private final int defaultKey;
	private int key;
	private boolean listening;

	public KeybindSetting(String name, int defaultKey, boolean moduleKeybind) {
		super(name);
		this.moduleKeybind = moduleKeybind;
		this.defaultKey = defaultKey;
		this.key = defaultKey;
	}

	public boolean isModuleKeybind() {
		return moduleKeybind;
	}

	public boolean isListening() {
		return listening;
	}

	public void setListening(boolean listening) {
		this.listening = listening;
	}

	public int getDefaultKey() {
		return defaultKey;
	}

	public int getKey() {
		return key;
	}

	public void setKey(int key) {
		if (this.key != key) {
			this.key = key;
			fireChanged();
		}
	}

	public void toggleListening() {
		this.listening = !this.listening;
	}

	@Override
	public void reset() {
		setKey(defaultKey);
	}
}
