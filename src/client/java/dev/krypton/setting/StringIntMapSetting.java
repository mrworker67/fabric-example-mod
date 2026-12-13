package dev.krypton.setting;

import java.util.LinkedHashMap;
import java.util.Map;

/** Base for the *ColorMap settings: id (item/block/entity) -> ARGB colour. */
public abstract class StringIntMapSetting extends Setting {
	private final Map<String, Integer> value = new LinkedHashMap<>();

	protected StringIntMapSetting(String name) {
		super(name);
	}

	public Map<String, Integer> getValue() {
		return value;
	}

	public void put(String key, int argb) {
		value.put(key, argb);
		fireChanged();
	}

	public Integer get(String key) {
		return value.get(key);
	}

	@Override
	public void reset() {
		value.clear();
		fireChanged();
	}
}
