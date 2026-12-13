package dev.krypton.setting;

public class NumberSetting extends Setting {
	private final double minimum;
	private final double maximum;
	private final double step;
	private final double defaultValue;
	private double value;

	public NumberSetting(String name, double defaultValue, double minimum, double maximum, double step) {
		super(name);
		this.defaultValue = clamp(defaultValue, minimum, maximum);
		this.minimum = minimum;
		this.maximum = maximum;
		this.step = step == 0 ? 1.0 : step;
		this.value = this.defaultValue;
	}

	private static double clamp(double v, double min, double max) {
		return Math.max(min, Math.min(max, v));
	}

	public double getValue() {
		return value;
	}

	public void setValue(double value) {
		double clamped = clamp(value, minimum, maximum);
		if (Double.compare(this.value, clamped) != 0) {
			this.value = clamped;
			fireChanged();
		}
	}

	public double getDefaultValue() {
		return defaultValue;
	}

	public double getStep() {
		return step;
	}

	public double getMinimum() {
		return minimum;
	}

	public double getMaximum() {
		return maximum;
	}

	public int getInt() {
		return (int) value;
	}

	public float getFloat() {
		return (float) value;
	}

	public long getLongValue() {
		return (long) value;
	}

	@Override
	public void reset() {
		setValue(defaultValue);
	}
}
