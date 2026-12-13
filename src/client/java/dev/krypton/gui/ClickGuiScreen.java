package dev.krypton.gui;

import dev.krypton.KryptonClient;
import dev.krypton.module.Module;
import dev.krypton.module.ModuleCategory;
import dev.krypton.module.impl.ClickGUI;
import dev.krypton.setting.BooleanSetting;
import dev.krypton.setting.ColorPaletteSetting;
import dev.krypton.setting.EnumSetting;
import dev.krypton.setting.ItemSetting;
import dev.krypton.setting.KeybindSetting;
import dev.krypton.setting.NumberRangeSetting;
import dev.krypton.setting.NumberSetting;
import dev.krypton.setting.PositionSetting;
import dev.krypton.setting.Setting;
import dev.krypton.setting.StringListSetting;
import dev.krypton.setting.StringSetting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * ClickGUI, modelled on dev.krypton.gui.ClickGuiScreen:
 * category tabs on the left, the selected category's modules in the middle,
 * settings of the selected module on the right.
 *
 * <p>Controls: left-click module = toggle, right-click = show settings,
 * click a setting to edit it (booleans toggle, enums cycle,
 * numbers click = +step / shift-click = -step, keybind/string = type a key).
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_X = 20;
	private static final int PANEL_Y = 20;
	private static final int CAT_W = 110;
	private static final int MID_W = 150;
	private static final int RIGHT_W = 180;
	private static final int ROW_H = 16;

	private ModuleCategory selectedCategory = ModuleCategory.COMBAT;
	private Module selectedModule;
	private final Set<Module> expanded = new HashSet<>();
	private Setting listeningKeybind;
	private StringSetting editingText;
	private String textDraft = "";
	private String search = "";
	private boolean editingSearch;

	public ClickGuiScreen() {
		super(Component.literal("Krypton"));
	}

	@Override
	protected void init() {
		List<Module> combat = KryptonClient.getInstance().getModuleManager().getModulesInCategory(selectedCategory);
		if (selectedModule == null && !combat.isEmpty()) {
			selectedModule = combat.get(0);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		ClickGUI clickGui = KryptonClient.getInstance().getModuleManager().getModule(ClickGUI.class);
		int accent = clickGui != null ? clickGui.getAccentArgb() : 0xFF7A5CFF;

		graphics.fill(0, 0, width, height, 0x66000000);
		int x = PANEL_X;
		int y = PANEL_Y;
		int panelH = height - PANEL_Y * 2;

		drawPanel(graphics, x, y, CAT_W, 16, accent);
		graphics.drawString(font, Component.literal("Krypton 5.9"), x + 6, y + 4, accent, false);
		int cy = y + 20;
		for (ModuleCategory category : ModuleCategory.values()) {
			boolean selected = category == selectedCategory;
			if (selected) {
				graphics.fill(x + 2, cy, x + CAT_W - 2, cy + ROW_H, accent & 0x33FFFFFF | 0x33000000);
			}
			graphics.drawString(font, Component.literal(category.displayName), x + 6, cy + 4,
					selected ? accent : 0xFFE8E8F0, false);
			cy += ROW_H;
		}

		x += CAT_W + 6;
		drawPanel(graphics, x, y, MID_W, panelH, accent);
		graphics.drawString(font, Component.literal(editingSearch ? "> " + search : "Search..."), x + 6, y + 4, 0xFFAAAAAA, false);
		int my = y + 20;
		for (Module module : visibleModules()) {
			boolean active = module.isEnabled();
			boolean selected = module == selectedModule;
			if (selected) {
				graphics.fill(x + 2, my, x + MID_W - 2, my + ROW_H, 0x22FFFFFF);
			}
			int color = active ? accent : 0xFFCCCCCC;
			String label = (active ? "§a● " : "○ ") + module.getName();
			graphics.drawString(font, Component.literal(label), x + 6, my + 4, color, false);
			my += ROW_H;
		}

		x += MID_W + 6;
		drawPanel(graphics, x, y, RIGHT_W, panelH, accent);
		int ry = y + 6;
		if (selectedModule != null) {
			graphics.drawString(font, Component.literal(selectedModule.getName()), x + 6, ry, accent, false);
			ry += 10;
			if (!selectedModule.getDescription().isEmpty()) {
				for (var line : font.split(Component.literal(selectedModule.getDescription()), RIGHT_W - 12)) {
					graphics.drawString(font, line, x + 6, ry, 0xFF999999, false);
					ry += 9;
				}
				ry += 2;
			}
			for (Setting setting : selectedModule.getSettings()) {
				if (!setting.meetsVisibilityCondition()) {
					continue;
				}
				renderSetting(graphics, setting, x + 6, ry, RIGHT_W - 12, mouseX, mouseY);
				ry += ROW_H + 2;
				if (ry > y + panelH - ROW_H) {
					break;
				}
			}
		}
		graphics.drawString(font, Component.literal("Right Shift: close | LMB module: toggle | RMB: settings"), PANEL_X, height - 14, 0xFFAAAAAA, false);
	}

	private List<Module> visibleModules() {
		List<Module> all = KryptonClient.getInstance().getModuleManager().getModulesInCategory(selectedCategory);
		if (search.isEmpty()) {
			return all;
		}
		List<Module> result = new ArrayList<>();
		for (Module module : all) {
			if (module.getName().toLowerCase().contains(search.toLowerCase())) {
				result.add(module);
			}
		}
		return result;
	}

	private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int accent) {
		graphics.fill(x, y, x + w, y + h, 0xE6111118);
		graphics.fill(x, y, x + w, y + 1, accent);
	}

	private void renderSetting(GuiGraphics graphics, Setting setting, int x, int y, int w, int mouseX, int mouseY) {
		String value = formatValue(setting);
		graphics.drawString(font, Component.literal(setting.getLabel()), x, y + 4, 0xFFE8E8F0, false);
		int valueW = font.width(value);
		graphics.drawString(font, Component.literal(value), x + w - valueW, y + 4, 0xFFAAAAAA, false);
		if (setting instanceof NumberSetting number) {
			int barW = w;
			float fraction = (float) ((number.getValue() - number.getMinimum()) / (number.getMaximum() - number.getMinimum()));
			graphics.fill(x, y + 13, x + barW, y + 15, 0xFF333340);
			graphics.fill(x, y + 13, x + (int) (barW * fraction), y + 15, 0xFF7A5CFF);
		}
		if (setting instanceof ColorPaletteSetting color) {
			graphics.fill(x + w - 14, y + 2, x + w, y + 12, color.getValue() | 0xFF000000);
		}
	}

	private String formatValue(Setting setting) {
		if (setting == listeningKeybind) {
			return "...";
		}
		if (setting == editingText) {
			return textDraft + "_";
		}
		if (setting instanceof BooleanSetting s) {
			return s.isValue() ? "true" : "false";
		}
		if (setting instanceof NumberSetting s) {
			return trimNumber(s.getValue());
		}
		if (setting instanceof NumberRangeSetting s) {
			return trimNumber(s.getMinValue()) + " - " + trimNumber(s.getMaxValue());
		}
		if (setting instanceof EnumSetting<?> s) {
			return String.valueOf(s.getValue());
		}
		if (setting instanceof ColorPaletteSetting s) {
			return String.format("#%06X", s.getValue() & 0xFFFFFF);
		}
		if (setting instanceof KeybindSetting s) {
			return s.getKey() < 0 ? "Mouse " + (-s.getKey() - 1) : keyName(s.getKey());
		}
		if (setting instanceof StringSetting s) {
			return s.getValue();
		}
		if (setting instanceof ItemSetting s) {
			return s.getValue();
		}
		if (setting instanceof PositionSetting s) {
			return trimNumber(s.getX()) + ", " + trimNumber(s.getY());
		}
		if (setting instanceof StringListSetting s) {
			return s.getValue().size() + " entries";
		}
		return "";
	}

	private String trimNumber(double v) {
		if (v == Math.floor(v)) {
			return String.valueOf((long) v);
		}
		return String.format("%.2f", v);
	}

	private String keyName(int key) {
		if (key == 0) {
			return "None";
		}
		String name = GLFW.glfwGetKeyName(key, 0);
		return name != null ? name.toUpperCase() : "Key " + key;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = PANEL_X;
		int y = PANEL_Y;

		// Category column
		int cy = y + 20;
		for (ModuleCategory category : ModuleCategory.values()) {
			if (in(mx, my, x, cy, CAT_W, ROW_H)) {
				selectedCategory = category;
				List<Module> modules = visibleModules();
				selectedModule = modules.isEmpty() ? null : modules.get(0);
				return true;
			}
			cy += ROW_H;
		}

		// Search box
		x += CAT_W + 6;
		if (in(mx, my, x, y, MID_W, 16)) {
			editingSearch = true;
			editingText = null;
			return true;
		}
		editingSearch = false;

		// Module column
		int myRow = y + 20;
		for (Module module : visibleModules()) {
			if (in(mx, my, myRow > 0 ? x : x, myRow, MID_W, ROW_H)) {
				selectedModule = module;
				if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
					module.toggle();
				} else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
					expanded.add(module);
				}
				return true;
			}
			myRow += ROW_H;
		}

		// Settings column
		x += MID_W + 6;
		if (selectedModule != null) {
			int ry = y + 6;
			ry += 10;
			if (!selectedModule.getDescription().isEmpty()) {
				ry += font.split(Component.literal(selectedModule.getDescription()), RIGHT_W - 12).size() * 9 + 2;
			}
			for (Setting setting : selectedModule.getSettings()) {
				if (!setting.meetsVisibilityCondition()) {
					continue;
				}
				if (in(mx, my, x + 6, ry, RIGHT_W - 12, ROW_H)) {
					handleSettingClick(setting, button, mx);
					return true;
				}
				ry += ROW_H + 2;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void handleSettingClick(Setting setting, int button, double mx) {
		listeningKeybind = null;
		editingText = null;
		if (setting instanceof BooleanSetting s) {
			s.toggle();
		} else if (setting instanceof EnumSetting<?> s) {
			if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
				s.previous();
			} else {
				s.next();
			}
		} else if (setting instanceof NumberSetting s) {
			double delta = s.getStep();
			s.setValue(s.getValue() + (button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? delta : -delta));
		} else if (setting instanceof NumberRangeSetting s) {
			double delta = s.getStep();
			if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
				s.setMinValue(s.getMinValue() + delta);
			} else {
				s.setMaxValue(s.getMaxValue() - delta);
			}
		} else if (setting instanceof KeybindSetting s) {
			listeningKeybind = s;
			s.setListening(true);
		} else if (setting instanceof StringSetting s) {
			editingText = s;
			textDraft = s.getValue();
		} else if (setting instanceof ColorPaletteSetting s) {
			s.setValue(cycleColor(s.getValue()));
		} else if (setting instanceof PositionSetting s) {
			s.set(s.getX(), s.getY());
		}
		KryptonClient.getInstance().saveConfigSoon();
	}

	private int cycleColor(int argb) {
		int[] palette = {0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF55FFFF, 0xFF5555FF, 0xFFFF55FF, 0xFFFFFFFF, 0xFF7A5CFF};
		for (int i = 0; i < palette.length; i++) {
			if (palette[i] == argb) {
				return palette[(i + 1) % palette.length];
			}
		}
		return palette[0];
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (listeningKeybind instanceof KeybindSetting keybind) {
			keybind.setKey(key == GLFW.GLFW_KEY_DELETE ? 0 : key);
			keybind.setListening(false);
			listeningKeybind = null;
			KryptonClient.getInstance().saveConfigSoon();
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE && editingText != null && !textDraft.isEmpty()) {
			textDraft = textDraft.substring(0, textDraft.length() - 1);
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE && editingSearch && !search.isEmpty()) {
			search = search.substring(0, search.length() - 1);
			return true;
		}
		if (key == GLFW.GLFW_KEY_ENTER) {
			if (editingText != null) {
				editingText.setValue(textDraft);
				editingText = null;
			}
			editingSearch = false;
			return true;
		}
		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		String typed = String.valueOf((char) event.codepoint());
		if (editingText != null) {
			textDraft += typed;
			return true;
		}
		if (editingSearch) {
			search += typed;
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		ClickGUI clickGui = KryptonClient.getInstance().getModuleManager().getModule(ClickGUI.class);
		super.onClose();
		if (clickGui != null && clickGui.isEnabled()) {
			clickGui.setEnabled(false);
		}
		KryptonClient.getInstance().saveConfigSoon();
	}

	private boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
