package dev.krypton.gui;

/** Colour themes from the original jar (names kept, accents simplified to one ARGB each). */
public enum ThemePalette {
	GRAPHITE(0xFF8E8E9E),
	MIDNIGHT(0xFF6C8CFF),
	SLATE(0xFF7D9BBF),
	CATPPUCCIN(0xFFCBA6F7),
	DRACULA(0xFFFF79C6),
	NORD(0xFF88C0D0),
	GRUVBOX(0xFFFE8019),
	TOKYONIGHT(0xFF7AA2F7),
	ONEDARK(0xFF61AFEF),
	ROSEPINE(0xFFEBBCBA),
	EVERFOREST(0xFFA7C080);

	private final int accentArgb;

	ThemePalette(int accentArgb) {
		this.accentArgb = accentArgb;
	}

	public int getAccentArgb() {
		return accentArgb;
	}
}
