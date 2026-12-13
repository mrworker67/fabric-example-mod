package dev.krypton.setting;

import java.util.List;

public class EnumSetting<E extends Enum<E>> extends Setting {
	private final List<E> values;
	private final int defaultIndex;
	public int index;

	public EnumSetting(String name, E defaultValue, Class<E> type) {
		super(name);
		this.values = List.of(type.getEnumConstants());
		this.defaultIndex = values.indexOf(defaultValue);
		this.index = Math.max(0, this.defaultIndex);
	}

	public E getValue() {
		return values.get(index);
	}

	@SuppressWarnings("unchecked")
	public void setValue(Object value) {
		if (value instanceof Enum<?> e && values.contains(value)) {
			setIndex(values.indexOf(value));
		}
	}

	public int getIndex() {
		return index;
	}

	public void setIndex(int index) {
		int clamped = Math.max(0, Math.min(values.size() - 1, index));
		if (this.index != clamped) {
			this.index = clamped;
			fireChanged();
		}
	}

	public int getDefaultIndex() {
		return defaultIndex;
	}

	public void next() {
		setIndex((index + 1) % values.size());
	}

	public void previous() {
		setIndex((index - 1 + values.size()) % values.size());
	}

	public boolean is(E value) {
		return getValue() == value;
	}

	public List<E> getValues() {
		return values;
	}

	@Override
	public void reset() {
		setIndex(defaultIndex);
	}
}
