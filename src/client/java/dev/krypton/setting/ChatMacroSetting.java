package dev.krypton.setting;

import java.util.List;

/** Chat macros, stored as "trigger:message" entries. */
public class ChatMacroSetting extends StringListSetting {
	public ChatMacroSetting(String name, List<String> defaultValue) {
		super(name, defaultValue);
	}
}
