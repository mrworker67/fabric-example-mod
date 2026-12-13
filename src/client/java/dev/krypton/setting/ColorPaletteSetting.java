package dev.krypton.setting;

/** ARGB colour taken from a palette (original: ColorPaletteSetting). */
public class ColorPaletteSetting extends Setting {
	private final int defaultValue;
	private int value;

	public ColorPaletteSetting(String name, int defaultValue) {
		super(name);
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public int getValue() {
		return value;
	}

	public void setValue(int value) {
		if (this.value != value) {
			this.value = value;
			fireChanged();
		}
	}

	public int getDefaultValue() {
		return defaultValue;
	}

	public int getRed() {
		return (value >> 16) & 0xFF;
	}

	public int getGreen() {
		return (value >> 8) & 0xFF;
	}

	public int getBlue() {
		return value & 0xFF;
	}

	public int getAlpha() {
		return (value >> 24) & 0xFF;
	}

	@Override
	public void reset() {
		setValue(defaultValue);
	}
}
