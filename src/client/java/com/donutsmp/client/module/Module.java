package com.donutsmp.client.module;

/**
 * A single toggleable feature of the client.
 */
public abstract class Module {
	private final String name;
	private final Category category;
	private boolean enabled;

	protected Module(String name, Category category) {
		this.name = name;
		this.category = category;
	}

	public String getName() {
		return this.name;
	}

	public Category getCategory() {
		return this.category;
	}

	/** Raw GLFW key code that toggles this module, or {@code -1} when unbound. */
	public abstract int getKeyCode();

	/** Sets the raw GLFW key code used to toggle this module. */
	public abstract void setKeyCode(int keyCode);

	public boolean isEnabled() {
		return this.enabled;
	}

	/**
	 * Tries to change the enabled state.
	 *
	 * @return {@code true} if the state changed (or already matched), {@code false} if
	 *         {@link #onEnable()} refused the activation (e.g. not in a world).
	 */
	public final boolean setEnabled(boolean on) {
		if (this.enabled == on) {
			return true;
		}
		boolean ok = on ? this.onEnable() : this.onDisable();
		if (ok) {
			this.enabled = on;
		}
		return ok;
	}

	public final boolean toggle() {
		return setEnabled(!this.enabled);
	}

	/** Called when the module is activated. Return {@code false} to refuse. */
	protected abstract boolean onEnable();

	/** Called when the module is deactivated. Return {@code false} to keep it enabled. */
	protected abstract boolean onDisable();

	/** Categories shown in the click GUI. */
	public enum Category {
		RENDER("Render"),
		WORLD("World"),
		MISC("Misc"),
		DONUTSMP("Donutsmp");

		private final String label;

		Category(String label) {
			this.label = label;
		}

		public String getLabel() {
			return this.label;
		}
	}
}
