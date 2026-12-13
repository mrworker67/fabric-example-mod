package dev.krypton.module.impl;

import dev.krypton.music.MediaSource;
import dev.krypton.music.MusicVisualizerStyle;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;

/**
 * Music HUD - Shows current track title, artwork and playback progress with adjustable overall Scale (0.5x–2x), lyric display and optional playback controls.
 * Category: RENDER (modules.json categoryOrdinal=4, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class MusicHUD extends Module {
	private final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFFFFFFFF);
	private final ColorPaletteSetting lyricColor = new ColorPaletteSetting("Lyric Color", 0xFFFFFFFF);
	private final EnumSetting<MediaSource> platform = new EnumSetting<>("Platform", MediaSource.Spotify, MediaSource.class);
	private final BooleanSetting dynamicIsland = new BooleanSetting("Dynamic Island", false);
	private final NumberSetting hudScale = new NumberSetting("Hud Scale", 1, 0.5, 3, 0.25);
	private final BooleanSetting controls = new BooleanSetting("Controls", false);
	private final EnumSetting<MusicVisualizerStyle> progressStyle = new EnumSetting<>("Progress Style", MusicVisualizerStyle.Bar, MusicVisualizerStyle.class);
	private final BooleanSetting showLyrics = new BooleanSetting("Show Lyrics", false);
	private final PositionSetting position = new PositionSetting("Position", 10, 10);

	public MusicHUD() {
		super("Music HUD", "Shows current track title, artwork and playback progress with adjustable overall Scale (0.5x–2x), lyric display and optional playback controls.", ModuleCategory.RENDER, 0L);
	}
	@Override
	public void init() {
		addSetting(accentColor);
		addSetting(lyricColor);
		addSetting(platform);
		addSetting(dynamicIsland);
		addSetting(hudScale);
		addSetting(controls);
		addSetting(progressStyle);
		addSetting(showLyrics);
		addSetting(position);
	}

}
