package dev.krypton.setting;

/** A min/max pair edited as one setting (original: NumberRangeSetting). */
public class NumberRangeSetting extends Setting {
	private final double minimum;
	private final double maximum;
	private final double step;
	private final double defaultMin;
	private final double defaultMax;
	private double minValue;
	private double maxValue;

	public NumberRangeSetting(String name, double defaultMin, double defaultMax, double minimum, double maximum, double step) {
		super(name);
		this.minimum = minimum;
		this.maximum = maximum;
		this.step = step == 0 ? 1.0 : step;
		this.defaultMin = clamp(defaultMin);
		this.defaultMax = clamp(Math.max(defaultMin, defaultMax));
		this.minValue = this.defaultMin;
		this.maxValue = this.defaultMax;
	}

	private double clamp(double v) {
		return Math.max(minimum, Math.min(maximum, v));
	}

	public double getMinValue() {
		return minValue;
	}

	public double getMaxValue() {
		return maxValue;
	}

	public double getMinimum() {
		return minimum;
	}

	public double getMaximum() {
		return maximum;
	}

	public double getStep() {
		return step;
	}

	public double getDefaultMin() {
		return defaultMin;
	}

	public double getDefaultMax() {
		return defaultMax;
	}

	public void setValues(double min, double max) {
		double lo = clamp(Math.min(min, max));
		double hi = clamp(Math.max(min, max));
		if (Double.compare(minValue, lo) != 0 || Double.compare(maxValue, hi) != 0) {
			minValue = lo;
			maxValue = hi;
			fireChanged();
		}
	}

	public void setMinValue(double min) {
		setValues(min, maxValue);
	}

	public void setMaxValue(double max) {
		setValues(minValue, max);
	}

	@Override
	public void reset() {
		setValues(defaultMin, defaultMax);
	}
}
