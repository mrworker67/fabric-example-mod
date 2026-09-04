package com.donutsmp.client.gui;

/**
 * Donut flavoured palette + tiny drawing helpers shared by the click GUI and
 * the in-game HUD overlay.
 *
 * <p>The accent colors are mutable so the GUI can switch between the pink
 * theme (default) and the glaze-orange theme at runtime. {@link #apply}
 * must be called once at startup with the saved setting.</p>
 */
public final class GuiTheme {
	// Accent gradient (theme dependent).
	public static int ACCENT_1;
	public static int ACCENT_2;

	// Text (theme independent).
	public static final int TEXT = 0xFFF2E7DD;
	public static final int TEXT_DIM = 0xFFB0A3B0;
	public static final int TEXT_FAINT = 0xFF6E6374;

	// Surfaces.
	public static final int OVERLAY = 0x6606040A;
	public static final int PANEL = 0xF016101F;
	public static final int PANEL_HEADER = 0xFF1D1629;
	public static final int ROW_HOVER = 0x332A2138;
	public static final int BORDER = 0xFF352B3D;

	// Status dots.
	public static final int GOOD = 0xFF7FE08A;
	public static final int OFF = 0xFF4A4150;

	// Sprinkle colors (theme dependent).
	public static int[] SPRINKLES;

	private static final int[] PINK_SPRINKLES = {
		0xFFFF6FAA, 0xFFC49BFF, 0xFFFFA8CF, 0xFFFFD1E8, 0xFFE6B0FF, 0xFFFFF2F9
	};
	private static final int[] GLAZE_SPRINKLES = {
		0xFFFF5D8F, 0xFFFFA94D, 0xFFFFE66D, 0xFFB8F26B, 0xFF8FE3FF, 0xFFE6B0FF
	};

	private GuiTheme() {
	}

	static {
		apply(true);
	}

	/** Applies the given theme to the shared accent colors and sprinkles. */
	public static void apply(boolean pink) {
		if (pink) {
			ACCENT_1 = 0xFFFF6FAA; // hot pink
			ACCENT_2 = 0xFFC49BFF; // lavender
			SPRINKLES = PINK_SPRINKLES;
		} else {
			ACCENT_1 = 0xFFFFA94D; // glaze orange
			ACCENT_2 = 0xFFFF5D8F; // sprinkle pink
			SPRINKLES = GLAZE_SPRINKLES;
		}
	}

	/** Lerp between two ARGB colors. */
	public static int lerpColor(int from, int to, float t) {
		if (t <= 0.0f) {
			return from;
		}
		if (t >= 1.0f) {
			return to;
		}
		int fa = (from >> 24) & 0xFF, fr = (from >> 16) & 0xFF, fg = (from >> 8) & 0xFF, fb = from & 0xFF;
		int ta = (to >> 24) & 0xFF, tr = (to >> 16) & 0xFF, tg = (to >> 8) & 0xFF, tb = to & 0xFF;
		int a = (int) (fa + (ta - fa) * t);
		int r = (int) (fr + (tr - fr) * t);
		int g = (int) (fg + (tg - fg) * t);
		int b = (int) (fb + (tb - fb) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
