package com.kapy.client.gui;

/**
 * Categories shown in the Kapy interface. Modules will be attached later.
 */
public enum KapyCategory {
	VISUALS("Visuals", "Sky, glint and world visuals."),
	COMBAT("Combat", "Combat helpers and PvP utilities."),
	DONUTSMP("DonutSMP", "DonutSMP-specific helpers."),
	MISC("Misc", "Small quality-of-life tools."),
	BASEFINDING("Basefinding", "Base and structure finding tools."),
	HUD("HUD", "On-screen overlays and HUD elements.");

	private final String displayName;
	private final String description;

	KapyCategory(String displayName, String description) {
		this.displayName = displayName;
		this.description = description;
	}

	public String displayName() {
		return this.displayName;
	}

	public String description() {
		return this.description;
	}
}
