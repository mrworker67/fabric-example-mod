package dev.krypton.setting;

/** HUD element anchor, in screen-relative units (original: PositionSetting). */
public class PositionSetting extends Setting {
	private final double defaultX;
	private final double defaultY;
	private double x;
	private double y;

	public PositionSetting(String name, double defaultX, double defaultY) {
		super(name);
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.x = defaultX;
		this.y = defaultY;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	public void set(double x, double y) {
		if (Double.compare(this.x, x) != 0 || Double.compare(this.y, y) != 0) {
			this.x = x;
			this.y = y;
			fireChanged();
		}
	}

	@Override
	public void reset() {
		set(defaultX, defaultY);
	}
}
