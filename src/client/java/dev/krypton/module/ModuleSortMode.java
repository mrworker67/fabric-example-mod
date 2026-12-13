package dev.krypton.module;

public enum ModuleSortMode {
	LENGTH("Length"),
	ALPHABETICAL("Alphabetical"),
	CATEGORY("Category");

	private final String displayName;

	ModuleSortMode(String displayName) {
		this.displayName = displayName;
	}

	@Override
	public String toString() {
		return displayName;
	}
}
