package dev.krypton.setting;

public class BooleanSetting extends Setting {
	private final boolean defaultValue;
	private boolean value;

	public BooleanSetting(String name, boolean defaultValue) {
		super(name);
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public void toggle() {
		setValue(!value);
	}

	public boolean isDefaultValue() {
		return value == defaultValue;
	}

	public boolean isValue() {
		return value;
	}

	public boolean getValue() {
		return value;
	}

	public void setValue(boolean value) {
		if (this.value != value) {
			this.value = value;
			fireChanged();
		}
	}

	@Override
	public void reset() {
		setValue(defaultValue);
	}
}
