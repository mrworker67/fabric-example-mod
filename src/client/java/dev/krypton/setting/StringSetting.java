package dev.krypton.setting;

public class StringSetting extends Setting {
	private final String defaultValue;
	public String value;

	public StringSetting(String name, String defaultValue) {
		super(name);
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String getDefaultValue() {
		return defaultValue;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		String v = value == null ? "" : value;
		if (!this.value.equals(v)) {
			this.value = v;
			fireChanged();
		}
	}

	@Override
	public void reset() {
		setValue(defaultValue);
	}
}
