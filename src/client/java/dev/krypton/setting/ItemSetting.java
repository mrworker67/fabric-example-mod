package dev.krypton.setting;

/** A single item registry id, e.g. "minecraft:totem_of_undying". */
public class ItemSetting extends Setting {
	private final String defaultValue;
	private String value;

	public ItemSetting(String name, String defaultValue) {
		super(name);
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String getValue() {
		return value;
	}

	public String getDefaultValue() {
		return defaultValue;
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
