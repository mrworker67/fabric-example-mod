package dev.krypton.module.impl;

import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Player Cosmetics - Layered Angel or Dragon wings, flight-aware cape, 12 Christmas cosmetics and customizable avatar effects. Cherry blossoms, orbit stars, mist and aura have independent POV options.
 * Category: VISUAL (modules.json categoryOrdinal=6, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class PlayerCosmetics extends Module {
	private final BooleanSetting chinaHat = new BooleanSetting("China Hat", false);
	private final BooleanSetting wings = new BooleanSetting("Wings", false);
	private final BooleanSetting aura = new BooleanSetting("Aura", false);
	private final BooleanSetting fog = new BooleanSetting("Fog", false);
	private final BooleanSetting blossoms = new BooleanSetting("Blossoms", false);
	private final BooleanSetting cape = new BooleanSetting("Cape", false);
	private final BooleanSetting stepTiles = new BooleanSetting("Step Tiles", false);
	private final BooleanSetting firstPerson = new BooleanSetting("First Person", false);
	private final BooleanSetting halo = new BooleanSetting("Halo", false);
	private final BooleanSetting orbitStars = new BooleanSetting("Orbit Stars", false);
	private final ColorPaletteSetting hatColor = new ColorPaletteSetting("Hat Color", 0xFFFFFFFF);
	private final ColorPaletteSetting wingColor = new ColorPaletteSetting("Wing Color", 0xFFFFFFFF);
	private final ColorPaletteSetting capeColor = new ColorPaletteSetting("Cape Color", 0xFFFFFFFF);
	private final ColorPaletteSetting fogColor = new ColorPaletteSetting("Fog Color", 0xFFFFFFFF);
	private final ColorPaletteSetting haloColor = new ColorPaletteSetting("Halo Color", 0xFFFFFFFF);
	private final ColorPaletteSetting starColor = new ColorPaletteSetting("Star Color", 0xFFFFFFFF);
	private final ColorPaletteSetting blossomColor = new ColorPaletteSetting("Blossom Color", 0xFFFFFFFF);
	private final ColorPaletteSetting auraColor = new ColorPaletteSetting("Aura Color", 0xFFFFFFFF);
	private final BooleanSetting santaHat = new BooleanSetting("Santa Hat", false);
	private final BooleanSetting reindeerAntlers = new BooleanSetting("Reindeer Antlers", false);
	private final BooleanSetting snowmanAura = new BooleanSetting("Snowman Aura", false);
	private final BooleanSetting ornamentOrbit = new BooleanSetting("Ornament Orbit", false);
	private final BooleanSetting candyCaneHalo = new BooleanSetting("Candy Cane Halo", false);
	private final BooleanSetting snowfall = new BooleanSetting("Snowfall", false);
	private final BooleanSetting giftWings = new BooleanSetting("Gift Wings", false);
	private final BooleanSetting treeCrown = new BooleanSetting("Tree Crown", false);
	private final BooleanSetting elfEars = new BooleanSetting("Elf Ears", false);
	private final BooleanSetting hollyCrown = new BooleanSetting("Holly Crown", false);
	private final BooleanSetting frostCape = new BooleanSetting("Frost Cape", false);
	private final BooleanSetting gingerbreadAura = new BooleanSetting("Gingerbread Aura", false);

	public PlayerCosmetics() {
		super("Player Cosmetics", "Layered Angel or Dragon wings, flight-aware cape, 12 Christmas cosmetics and customizable avatar effects. Cherry blossoms, orbit stars, mist and aura have independent POV options.", ModuleCategory.VISUAL, 0L);
	}
	@Override
	public void init() {
		addSetting(chinaHat);
		addSetting(wings);
		addSetting(aura);
		addSetting(fog);
		addSetting(blossoms);
		addSetting(cape);
		addSetting(stepTiles);
		addSetting(firstPerson);
		addSetting(halo);
		addSetting(orbitStars);
		addSetting(hatColor);
		addSetting(wingColor);
		addSetting(capeColor);
		addSetting(fogColor);
		addSetting(haloColor);
		addSetting(starColor);
		addSetting(blossomColor);
		addSetting(auraColor);
		addSetting(santaHat);
		addSetting(reindeerAntlers);
		addSetting(snowmanAura);
		addSetting(ornamentOrbit);
		addSetting(candyCaneHalo);
		addSetting(snowfall);
		addSetting(giftWings);
		addSetting(treeCrown);
		addSetting(elfEars);
		addSetting(hollyCrown);
		addSetting(frostCape);
		addSetting(gingerbreadAura);
	}

}
