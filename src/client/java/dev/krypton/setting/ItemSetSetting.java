package dev.krypton.setting;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Set of item registry ids, e.g. "minecraft:totem_of_undying". */
public class ItemSetSetting extends Setting {
	private final Set<String> value = new LinkedHashSet<>();

	public ItemSetSetting(String name, List<String> defaultValue) {
		super(name);
		value.addAll(defaultValue);
	}

	public Set<String> getValue() {
		return value;
	}

	public boolean toggle(String itemId) {
		boolean added = value.add(itemId);
		if (!added) {
			value.remove(itemId);
		}
		fireChanged();
		return added;
	}

	public boolean contains(String itemId) {
		return value.contains(itemId);
	}

	@Override
	public void reset() {
		value.clear();
		fireChanged();
	}
}
