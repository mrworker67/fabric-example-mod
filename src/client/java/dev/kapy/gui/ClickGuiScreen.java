package dev.kapy.gui;

import dev.kapy.KapyClient;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.module.impl.AdminList;
import dev.kapy.module.impl.ClickGUI;
import dev.kapy.module.impl.support.StaffScanner;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ButtonSetting;
import dev.kapy.setting.ColorPaletteSetting;
import dev.kapy.setting.EnumSetting;
import dev.kapy.setting.ItemSetting;
import dev.kapy.setting.KeybindSetting;
import dev.kapy.setting.NumberRangeSetting;
import dev.kapy.setting.NumberSetting;
import dev.kapy.setting.PositionSetting;
import dev.kapy.setting.Setting;
import dev.kapy.setting.StringListSetting;
import dev.kapy.setting.StringSetting;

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
 * ClickGUI, modelled on dev.kapy.gui.ClickGuiScreen:
 * category tabs on the left, the selected category's modules in the middle,
 * settings of the selected module on the right.
 *
 * <p>Controls: left-click module = toggle, right-click = show settings,
 * click a setting to edit it (booleans toggle, enums cycle,
 * numbers click = +step / shift-click = -step, keybind/string = type a key).
 */
public class ClickGuiScreen extends Screen {
	private static final int ROW_H = 16;
	private static final int GAP = 6;

	// Layout is computed in init() from the actual screen size so the GUI
	// fits phone screens (Pojav/Zalith portrait or small landscape), instead
	// of overflowing off-screen with the old fixed 482px-wide desktop layout.
	private int panelX = 8;
	private int panelY = 16;
	private int catW = 110;
	private int midW = 150;
	private int rightW = 180;
	private int moduleScroll;
	private double lastDragY = -1;
	private Module pendingToggleModule;
	private double pendingToggleY;
	private boolean keyNameBroken;
	private Setting expandedList;

	private ModuleCategory selectedCategory = ModuleCategory.COMBAT;
	private Module selectedModule;
	private final Set<Module> expanded = new HashSet<>();
	private Setting listeningKeybind;
	private StringSetting editingText;
	private String textDraft = "";
	private String search = "";
	private boolean editingSearch;

	public ClickGuiScreen() {
		super(Component.literal("Kapy"));
	}

	@Override
	protected void init() {
		computeLayout();
		List<Module> combat = KapyClient.getInstance().getModuleManager().getModulesInCategory(selectedCategory);
		if (selectedModule == null && !combat.isEmpty()) {
			selectedModule = combat.get(0);
		}
	}

	private void computeLayout() {
		panelY = height > 240 ? 16 : 6;
		int avail = Math.max(180, width - 16);
		int total = Math.min(avail, 560);
		catW = clamp(total * 20 / 100, 56, 110);
		midW = clamp(total * 28 / 100, 72, 170);
		rightW = Math.max(80, total - catW - midW - GAP * 2);
		panelX = Math.max(4, (width - (catW + midW + rightW + GAP * 2)) / 2);
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	private int panelHeight() {
		return Math.max(ROW_H * 3, height - panelY * 2);
	}

	private int maxModuleScroll() {
		int visibleRows = Math.max(1, (panelHeight() - 24) / ROW_H);
		return Math.max(0, visibleModules().size() - visibleRows);
	}

	private void clampScroll() {
		moduleScroll = Math.max(0, Math.min(moduleScroll, maxModuleScroll()));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		ClickGUI clickGui = KapyClient.getInstance().getModuleManager().getModule(ClickGUI.class);
		int accent = clickGui != null ? clickGui.getAccentArgb() : 0xFF7A5CFF;

		clampScroll();
		graphics.fill(0, 0, width, height, 0x66000000);
		int x = panelX;
		int y = panelY;
		int panelH = panelHeight();

		drawPanel(graphics, x, y, catW, 16, accent);
		graphics.drawString(font, Component.literal("Kapy 5.9"), x + 6, y + 4, accent, false);
		int cy = y + 20;
		for (ModuleCategory category : ModuleCategory.values()) {
			boolean selected = category == selectedCategory;
			if (selected) {
				graphics.fill(x + 2, cy, x + catW - 2, cy + ROW_H, accent & 0x33FFFFFF | 0x33000000);
			}
			graphics.drawString(font, Component.literal(category.displayName), x + 6, cy + 4,
					selected ? accent : 0xFFE8E8F0, false);
			cy += ROW_H;
		}

		x += catW + GAP;
		drawPanel(graphics, x, y, midW, panelH, accent);
		graphics.drawString(font, Component.literal(editingSearch ? "> " + search : "Search..."), x + 6, y + 4, 0xFFAAAAAA, false);
		int my = y + 20;
		List<Module> visible = visibleModules();
		for (int i = moduleScroll; i < visible.size(); i++) {
			if (my > y + panelH - ROW_H) {
				break;
			}
			Module module = visible.get(i);
			boolean active = module.isEnabled();
			boolean selected = module == selectedModule;
			if (selected) {
				graphics.fill(x + 2, my, x + midW - 2, my + ROW_H, 0x22FFFFFF);
			}
			int color = active ? accent : 0xFFCCCCCC;
			String label = (active ? "§a● " : "○ ") + module.getName();
			graphics.drawString(font, Component.literal(label), x + 6, my + 4, color, false);
			my += ROW_H;
		}
		if (maxModuleScroll() > 0) {
			graphics.drawString(font, Component.literal("▼"), x + midW - 12, y + panelH - 10, 0xFFAAAAAA, false);
		}

		x += midW + GAP;
		drawPanel(graphics, x, y, rightW, panelH, accent);
		int ry = y + 6;
		if (selectedModule != null) {
			graphics.drawString(font, Component.literal(selectedModule.getName()), x + 6, ry, accent, false);
			ry += 10;
			if (!selectedModule.getDescription().isEmpty()) {
				for (var line : font.split(Component.literal(selectedModule.getDescription()), rightW - 12)) {
					graphics.drawString(font, line, x + 6, ry, 0xFF999999, false);
					ry += 9;
				}
				ry += 2;
			}
			for (Setting setting : selectedModule.getSettings()) {
				if (!setting.meetsVisibilityCondition()) {
					continue;
				}
				renderSetting(graphics, setting, x + 6, ry, rightW - 12, mouseX, mouseY);
				ry += ROW_H + 2;
				// Expanded list settings show every entry (e.g. scanned staff names).
				if (setting == expandedList && setting instanceof StringListSetting listSetting) {
					for (String entry : listSetting.getValue()) {
						if (ry > y + panelH - ROW_H) {
							break;
						}
						graphics.drawString(font, Component.literal("- " + entry), x + 12, ry + 4, 0xFFFFAAAA, false);
						ry += ROW_H;
					}
				}
				if (ry > y + panelH - ROW_H) {
					break;
				}
			}
		}
		graphics.drawString(font, Component.literal("Shift/Kc: close | tap module: toggle | scroll/drag: browse"), panelX, height - 14, 0xFFAAAAAA, false);
	}

	private List<Module> visibleModules() {
		List<Module> all = KapyClient.getInstance().getModuleManager().getModulesInCategory(selectedCategory);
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
		if (setting instanceof ButtonSetting) {
			return "[Press]";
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
			return s.getValue().size() + " entries" + (setting == expandedList ? " [-]" : " [+]");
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
		if (keyNameBroken) {
			return "Key " + key;
		}
		try {
			// Native GLFW call: some mobile GLFW backends (Pojav/Zalith) have no
			// keyboard layout to query and can throw/fail here. Fall back to the
			// numeric code instead of crashing the GUI render.
			String name = GLFW.glfwGetKeyName(key, 0);
			return name != null ? name.toUpperCase() : "Key " + key;
		} catch (Throwable t) {
			keyNameBroken = true;
			return "Key " + key;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = panelX;
		int y = panelY;
		lastDragY = -1;

		// Category column
		int cy = y + 20;
		for (ModuleCategory category : ModuleCategory.values()) {
			if (in(mx, my, x, cy, catW, ROW_H)) {
				selectedCategory = category;
				moduleScroll = 0;
				List<Module> modules = visibleModules();
				selectedModule = modules.isEmpty() ? null : modules.get(0);
				return true;
			}
			cy += ROW_H;
		}

		// Search box
		x += catW + GAP;
		if (in(mx, my, x, y, midW, 16)) {
			editingSearch = true;
			editingText = null;
			return true;
		}
		editingSearch = false;

		// Module column (touch: tap selects + toggles; drag scrolls, see mouseDragged)
		int myRow = y + 20;
		List<Module> visible = visibleModules();
		for (int i = moduleScroll; i < visible.size(); i++) {
			if (myRow > y + panelHeight() - ROW_H) {
				break;
			}
			Module module = visible.get(i);
			if (in(mx, my, x, myRow, midW, ROW_H)) {
				selectedModule = module;
				if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
					// Toggle on RELEASE, not press: on touch screens a press
					// may be the start of a scroll-drag, which must not toggle.
					pendingToggleModule = module;
					pendingToggleY = my;
				} else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
					expanded.add(module);
				}
				lastDragY = my;
				return true;
			}
			myRow += ROW_H;
		}

		// Settings column
		x += midW + GAP;
		if (selectedModule != null) {
			int ry = y + 6;
			ry += 10;
			if (!selectedModule.getDescription().isEmpty()) {
				ry += font.split(Component.literal(selectedModule.getDescription()), rightW - 12).size() * 9 + 2;
			}
			for (Setting setting : selectedModule.getSettings()) {
				if (!setting.meetsVisibilityCondition()) {
					continue;
				}
				if (in(mx, my, x + 6, ry, rightW - 12, ROW_H)) {
					if (setting instanceof StringListSetting) {
						// Expand/collapse to SEE the entries (e.g. scanned staff names).
						expandedList = expandedList == setting ? null : setting;
					} else {
						handleSettingClick(setting, button, mx);
					}
					return true;
				}
				ry += ROW_H + 2;
				// Expanded entries: clicking a name removes it from the list.
				if (setting == expandedList && setting instanceof StringListSetting listSetting) {
					for (int i = 0; i < listSetting.getValue().size(); i++) {
						if (in(mx, my, x + 6, ry, rightW - 12, ROW_H)) {
							String removed = listSetting.getValue().get(i);
							List<String> updated = new ArrayList<>(listSetting.getValue());
							updated.remove(i);
							listSetting.setValue(updated);
							if (selectedModule instanceof AdminList adminList
									&& listSetting == adminList.getAdminsSetting()) {
								StaffScanner.ignoreName(removed);
							}
							if (selectedModule instanceof dev.kapy.module.impl.AntiVanishAlert antiVanish
									&& listSetting == antiVanish.getScannedPlayersSetting()) {
								StaffScanner.ignoreName(removed);
							}
							KapyClient.getInstance().saveConfigSoon();
							return true;
						}
						ry += ROW_H;
					}
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void handleSettingClick(Setting setting, int button, double mx) {
		listeningKeybind = null;
		editingText = null;
		if (setting instanceof ButtonSetting s) {
			s.press();
		} else if (setting instanceof BooleanSetting s) {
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
		KapyClient.getInstance().saveConfigSoon();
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
		// Mouse wheel on PC; some Android launchers map touch swipes to scroll too.
		moduleScroll += verticalAmount < 0 ? 2 : -2;
		clampScroll();
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		// Touch drag on the module column scrolls the list (no wheel on mobile).
		if (lastDragY >= 0 && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			double dy = event.y() - lastDragY;
			if (dy <= -ROW_H) {
				moduleScroll++;
				pendingToggleModule = null; // scrolling, not a tap: do not toggle on release
				lastDragY = event.y();
				clampScroll();
				return true;
			}
			if (dy >= ROW_H) {
				moduleScroll--;
				pendingToggleModule = null;
				lastDragY = event.y();
				clampScroll();
				return true;
			}
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (pendingToggleModule != null && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
				&& Math.abs(event.y() - pendingToggleY) < ROW_H) {
			pendingToggleModule.toggle();
		}
		pendingToggleModule = null;
		lastDragY = -1;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (listeningKeybind instanceof KeybindSetting keybind) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				// ESC cancels capturing instead of binding ESC itself.
				keybind.setListening(false);
				listeningKeybind = null;
				return true;
			}
			keybind.setKey(key == GLFW.GLFW_KEY_DELETE ? 0 : key);
			keybind.setListening(false);
			listeningKeybind = null;
			KapyClient.getInstance().saveConfigSoon();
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
		ClickGUI clickGui = KapyClient.getInstance().getModuleManager().getModule(ClickGUI.class);
		super.onClose();
		if (clickGui != null && clickGui.isEnabled()) {
			clickGui.setEnabled(false);
		}
		KapyClient.getInstance().saveConfigSoon();
	}

	private boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
