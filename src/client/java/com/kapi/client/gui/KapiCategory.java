package com.kapi.client.gui;

/**
 * Categories shown in the Kapi interface. Modules will be attached later.
 */
public enum KapiCategory {
	VISUALS("Visuals", "Sky, glint and world visuals.");

	private final String displayName;
	private final String description;

	KapiCategory(String displayName, String description) {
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
