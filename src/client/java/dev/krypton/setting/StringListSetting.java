package dev.krypton.setting;

import java.util.ArrayList;
import java.util.List;

public class StringListSetting extends Setting {
	private final List<String> defaultValue;
	private final List<String> value;

	public StringListSetting(String name, List<String> defaultValue) {
		super(name);
		this.defaultValue = List.copyOf(defaultValue);
		this.value = new ArrayList<>(defaultValue);
	}

	public List<String> getValue() {
		return value;
	}

	public List<String> getDefaultValue() {
		return defaultValue;
	}

	public void setValue(List<String> newValue) {
		value.clear();
		value.addAll(newValue);
		fireChanged();
	}

	@Override
	public void reset() {
		setValue(defaultValue);
	}
}
