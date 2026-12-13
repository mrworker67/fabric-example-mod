package dev.krypton.module;

/**
 * Module categories. Ordinals and names are identical to the Krypton 5.9 jar
 * (dev.krypton.module.ModuleCategory @ modules.json "categoryOrdinal").
 */
public enum ModuleCategory {
	COMBAT("Combat", "swords"),
	MISC("Misc", "misc"),
	DONUT("Donut", "donut"),
	BASEFINDING("BaseFinding", "basefinder"),
	RENDER("Render", "render"),
	CLIENT("Client", "client"),
	VISUAL("Visual", "render");

	public final String displayName;
	public final String iconName;

	ModuleCategory(String displayName, String iconName) {
		this.displayName = displayName;
		this.iconName = iconName;
	}

	@Override
	public String toString() {
		return displayName;
	}
}
