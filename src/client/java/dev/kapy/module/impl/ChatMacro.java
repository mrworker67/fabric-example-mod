package dev.kapy.module.impl;

import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ChatMacroSetting;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;

/**
 * Chat Macro - Bind chat messages and commands to keys
 * Category: CLIENT (modules.json categoryOrdinal=5, original dataValue=0).
 * Settings below are the fields of the original class (recovered with javap);
 * their defaults are sensible starting points - tune in init().
 * TODO: port the tick/render logic from the original module here. While
 * enabled this module currently only registers on the EventBus.
 */
public class ChatMacro extends Module {
	private final ChatMacroSetting macros = new ChatMacroSetting("Macros", java.util.List.of());
	private final BooleanSetting workInGuis = new BooleanSetting("Work In Guis", false);

	public ChatMacro() {
		super("Chat Macro", "Bind chat messages and commands to keys", ModuleCategory.CLIENT, 0L);
	}
	@Override
	public void init() {
		addSetting(macros);
		addSetting(workInGuis);
	}

}
