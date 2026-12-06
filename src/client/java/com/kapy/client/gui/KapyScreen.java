package com.kapy.client.gui;

import com.kapy.Kapy;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.ModuleManager;
import com.kapy.client.module.Modules;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ButtonSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NameListSetting;
import com.kapy.client.module.setting.NumberSetting;
import com.kapy.client.module.setting.Setting;
import com.kapy.client.module.setting.TextSetting;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KapyScreen extends Screen {
	private static final int BASE_WIDTH = 430;
	private static final int BASE_HEIGHT = 264;
	private static final int SCREEN_MARGIN = 10;
	private static final int CATEGORY_HEIGHT = 22;
	private static final int CATEGORY_GAP = 4;
	private static final int MODULE_HEIGHT = 22;
	private static final int MODULE_GAP = 3;
	private static final int SETTING_HEIGHT = 34;
	private static final int SETTING_GAP = 4;
	private static final int TOGGLE_WIDTH = 26;
	private static final int TOGGLE_HEIGHT = 13;
	private static final int PRESET_SIZE = 14;
	private static final int PRESET_GAP = 5;
	private static final float TITLE_SCALE = 1.1F;
	private static final int[] PRESETS = {
			0xFFFFFFFF, 0xFFBFC3CC, 0xFF5A5A63, 0xFF17171C,
			0xFFFF5C5C, 0xFFFF9F43, 0xFFFFE066, 0xFF7BFF8A,
			0xFF4DD9FF, 0xFF5C7CFF, 0xFFB388FF, 0xFFFF7BD5
	};

	private final KapyCategory[] categories = KapyCategory.values();
	private final Map<String, Float> animations = new HashMap<>();
	private final Map<String, Float> toggles = new HashMap<>();

	private KapyCategory selected = KapyCategory.VISUALS;
	private KapyModule openModule;
	private ColorSetting editingColor;
	private TextSetting editingText;
	private NameListSetting editingNames;
	private String nameBuffer = "";
	private NumberSetting draggingNumber;
	private PickerTarget pickerTarget = PickerTarget.NONE;
	private float pickerHue;
	private double scroll;
	private double scrollTarget;
	private long lastFrameNanos;
	private float deltaSeconds = 0.016F;

	private int panelX;
	private int panelY;
	private int panelWidth;
	private int panelHeight;
	private int sidebarX;
	private int sidebarY;
	private int sidebarWidth;
	private int sidebarHeight;
	private int contentX;
	private int contentWidth;

	private enum PickerTarget {
		NONE,
		SATURATION_VALUE,
		HUE
	}

	public KapyScreen() {
		super(Component.literal(Kapy.NAME));
	}

	@Override
	protected void init() {
		this.panelWidth = Math.max(310, Math.min(BASE_WIDTH, this.width - SCREEN_MARGIN * 2));
		this.panelHeight = Math.max(216, Math.min(BASE_HEIGHT, this.height - SCREEN_MARGIN * 2));
		this.panelX = (this.width - this.panelWidth) / 2;
		this.panelY = (this.height - this.panelHeight) / 2;

		this.sidebarX = this.panelX + 7;
		this.sidebarY = this.panelY + 7;
		this.sidebarWidth = Math.max(92, Math.min(104, this.panelWidth / 4));
		this.sidebarHeight = this.panelHeight - 14;

		this.contentX = this.sidebarX + this.sidebarWidth + 13;
		this.contentWidth = Math.max(80, this.panelX + this.panelWidth - 13 - this.contentX);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Kapy paints its own backdrop in render().
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.beginFrame();

		// A soft vertical wash keeps the pure black from feeling flat.
		graphics.fillGradient(0, 0, this.width, this.height, 0xC6000000, 0xD4020204);

		KapyTheme.roundedRect(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, 9, KapyTheme.PANEL_BORDER);
		KapyTheme.roundedRect(graphics, this.panelX + 1, this.panelY + 1, this.panelWidth - 2, this.panelHeight - 2, 8, KapyTheme.PANEL);

		this.renderSidebar(graphics, mouseX, mouseY);

		if (this.editingColor != null) {
			this.renderColorPicker(graphics, mouseX, mouseY);
		} else if (this.openModule != null) {
			this.renderSettings(graphics, mouseX, mouseY);
		} else {
			this.renderModuleList(graphics, mouseX, mouseY);
		}
	}

	private void beginFrame() {
		long now = System.nanoTime();
		if (this.lastFrameNanos != 0L) {
			this.deltaSeconds = Math.min(0.05F, (now - this.lastFrameNanos) / 1_000_000_000.0F);
		}
		this.lastFrameNanos = now;
	}

	private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
		KapyTheme.roundedRect(graphics, this.sidebarX, this.sidebarY, this.sidebarWidth, this.sidebarHeight, 7, KapyTheme.SIDEBAR_BORDER);
		KapyTheme.roundedRect(graphics, this.sidebarX + 1, this.sidebarY + 1, this.sidebarWidth - 2, this.sidebarHeight - 2, 6, KapyTheme.SIDEBAR);

		int logoX = this.sidebarX + 10;
		int logoY = this.sidebarY + 9;
		int logoWidth = Math.max(64, this.sidebarWidth - 20);
		int logoHeight = Math.max(20, Math.round(logoWidth * 30.0F / 84.0F));
		graphics.blit(RenderPipelines.GUI_TEXTURED, Kapy.id("textures/gui/logo.png"),
				logoX, logoY, 0.0F, 0.0F, logoWidth, logoHeight, 84, 30);

		graphics.fill(this.sidebarX + 10, this.sidebarY + 44, this.sidebarX + this.sidebarWidth - 10, this.sidebarY + 45, KapyTheme.DIVIDER);

		for (int i = 0; i < this.categories.length; i++) {
			this.renderCategory(graphics, i, mouseX, mouseY);
		}

		int infoY = this.sidebarY + this.sidebarHeight - 17;
		int lastCategoryBottom = this.categoryY(this.categories.length - 1) + CATEGORY_HEIGHT;
		if (infoY >= lastCategoryBottom + 2) {
			KapyTheme.trackedText(graphics, this.font, "V" + Kapy.version(), this.sidebarX + 10, infoY, KapyTheme.TEXT_DIM, 1);
		}
	}

	private void renderCategory(GuiGraphics graphics, int index, int mouseX, int mouseY) {
		KapyCategory category = this.categories[index];
		int x = this.sidebarX + 7;
		int y = this.categoryY(index);
		int width = this.sidebarWidth - 14;
		boolean hovered = this.isOver(mouseX, mouseY, x, y, width, CATEGORY_HEIGHT);
		boolean active = category == this.selected;
		float hover = this.animation("category:" + index, hovered, 15.0F);

		if (active) {
			KapyTheme.roundedRect(graphics, x, y, width, CATEGORY_HEIGHT, 5, KapyTheme.SELECTED);
			graphics.fill(x + 6, y + 7, x + 8, y + CATEGORY_HEIGHT - 7, KapyTheme.TEXT);
		} else if (hover > 0.01F) {
			KapyTheme.roundedRect(graphics, x, y, width, CATEGORY_HEIGHT, 5, KapyTheme.blend(KapyTheme.SIDEBAR, KapyTheme.HOVER, hover));
		}

		int textColor = active ? KapyTheme.TEXT : KapyTheme.blend(KapyTheme.TEXT_MUTED, KapyTheme.TEXT, hover);
		graphics.drawString(this.font, category.displayName(), x + 13, y + 7, textColor, false);
	}

	private void renderModuleList(GuiGraphics graphics, int mouseX, int mouseY) {
		String title = this.selected.displayName().toUpperCase(Locale.ROOT);
		KapyTheme.scaledTrackedText(graphics, this.font, title, this.contentX, this.panelY + 14, TITLE_SCALE, KapyTheme.TEXT, 2);

		if (this.selected == KapyCategory.HUD) {
			String label = "EDIT HUD";
			int labelWidth = KapyTheme.trackedWidth(this.font, label, 1);
			KapyTheme.trackedText(graphics, this.font, label,
					this.contentX + this.contentWidth - labelWidth, this.panelY + 16,
					this.isHudEditorOver(mouseX, mouseY) ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, 1);
		} else {
			String version = "v" + Kapy.version();
			int versionWidth = KapyTheme.trackedWidth(this.font, version, 1);
			KapyTheme.trackedText(graphics, this.font, version,
					this.contentX + this.contentWidth - versionWidth, this.panelY + 16, KapyTheme.TEXT_DIM, 1);
		}

		graphics.fill(this.contentX, this.panelY + 31, this.contentX + this.contentWidth, this.panelY + 32, KapyTheme.DIVIDER);

		int top = this.listTop();
		int bottom = this.listBottom();
		List<KapyModule> modules = this.selectedModules();
		this.easeScroll(this.maxListScroll());

		if (modules.isEmpty()) {
			int cardY = top + 8;
			KapyTheme.roundedRect(graphics, this.contentX, cardY, this.contentWidth, 52, 7, KapyTheme.CARD);
			int centerX = this.contentX + this.contentWidth / 2;
			KapyTheme.trackedCentered(graphics, this.font, "NO MODULES", centerX, cardY + 16, KapyTheme.TEXT, 2);
			graphics.drawCenteredString(this.font, "This category is empty for now.", centerX, cardY + 32, KapyTheme.TEXT_DIM);
			return;
		}

		graphics.enableScissor(this.contentX, top, this.contentX + this.contentWidth, bottom);
		for (int i = 0; i < modules.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + MODULE_HEIGHT < top || y > bottom) {
				continue;
			}
			this.renderModuleRow(graphics, modules.get(i), i, y, mouseX, mouseY);
		}
		graphics.disableScissor();

		this.renderScrollbar(graphics, top, bottom, this.listContentHeight());
	}

	private List<KapyModule> selectedModules() {
		return Modules.ALL.stream().filter(module -> module.category() == this.selected).toList();
	}

	private void renderModuleRow(GuiGraphics graphics, KapyModule module, int index, int y, int mouseX, int mouseY) {
		boolean hovered = this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, MODULE_HEIGHT)
				&& mouseY >= this.listTop() && mouseY < this.listBottom();
		float hover = this.animation("hover:module:" + module.id(), hovered, 16.0F);
		float toggle = this.animateToggle(module);

		KapyTheme.roundedRect(graphics, this.contentX, y, this.contentWidth, MODULE_HEIGHT, 5,
				KapyTheme.blend(KapyTheme.CARD, KapyTheme.HOVER, hover));
		graphics.fill(this.contentX + 7, y + 6, this.contentX + 9, y + MODULE_HEIGHT - 6,
				KapyTheme.blend(KapyTheme.DIVIDER, KapyTheme.TEXT, Math.max(hover, toggle * 0.7F)));

		graphics.drawString(this.font, module.name(), this.contentX + 15, y + 7,
				KapyTheme.blend(KapyTheme.TEXT_MUTED, KapyTheme.TEXT, Math.max(hover, toggle)), false);

		this.drawToggle(graphics, this.contentX + this.contentWidth - TOGGLE_WIDTH - 12, y + (MODULE_HEIGHT - TOGGLE_HEIGHT) / 2, toggle);
	}

	private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
		boolean backHovered = this.isOver(mouseX, mouseY, this.contentX, this.panelY + 10, 54, 16);
		KapyTheme.trackedText(graphics, this.font, "< BACK", this.contentX, this.panelY + 14,
				backHovered ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, 1);

		String title = this.openModule.name().toUpperCase(Locale.ROOT);
		KapyTheme.scaledTrackedText(graphics, this.font, title, this.contentX, this.panelY + 26, TITLE_SCALE, KapyTheme.TEXT, 2);

		graphics.fill(this.contentX, this.panelY + 42, this.contentX + this.contentWidth, this.panelY + 43, KapyTheme.DIVIDER);

		List<Setting<?>> settings = this.openModule.settings();
		int top = this.settingsTop();
		int bottom = this.settingsBottom();
		this.easeScroll(this.maxSettingsScroll());

		if (settings.isEmpty()) {
			int cardY = top + 8;
			KapyTheme.roundedRect(graphics, this.contentX, cardY, this.contentWidth, 52, 7, KapyTheme.CARD);
			int centerX = this.contentX + this.contentWidth / 2;
			KapyTheme.trackedCentered(graphics, this.font, "NO SETTINGS", centerX, cardY + 16, KapyTheme.TEXT, 2);
			graphics.drawCenteredString(this.font, "This module is a simple toggle.", centerX, cardY + 32, KapyTheme.TEXT_DIM);
		} else {
			graphics.enableScissor(this.contentX, top, this.contentX + this.contentWidth, bottom);
			for (int i = 0; i < settings.size(); i++) {
				int y = this.settingRowY(i);
				if (y + this.settingRowHeight(settings.get(i)) < top || y > bottom) {
					continue;
				}
				this.renderSettingRow(graphics, settings.get(i), i, y, mouseX, mouseY);
			}
			graphics.disableScissor();
		}

		this.renderScrollbar(graphics, top, bottom, this.settingsContentHeight());
	}

	private void renderSettingRow(GuiGraphics graphics, Setting<?> setting, int index, int y, int mouseX, int mouseY) {
		int height = this.settingRowHeight(setting);
		boolean hovered = this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, height)
				&& mouseY >= this.settingsTop() && mouseY < this.settingsBottom();
		float hover = this.animation("hover:setting:" + this.openModule.id() + ":" + setting.id(), hovered, 16.0F);

		KapyTheme.roundedRect(graphics, this.contentX, y, this.contentWidth, height, 5,
				KapyTheme.blend(KapyTheme.CARD, KapyTheme.HOVER, hover));

		if (setting instanceof BooleanSetting bool) {
			graphics.drawString(this.font, bool.name(), this.contentX + 10, y + 7, KapyTheme.TEXT, false);
			graphics.drawString(this.font, bool.value() ? "Enabled" : "Disabled", this.contentX + 10, y + 18, KapyTheme.TEXT_DIM, false);
			this.drawToggle(graphics, this.contentX + this.contentWidth - TOGGLE_WIDTH - 10,
					y + (SETTING_HEIGHT - TOGGLE_HEIGHT) / 2, this.animateToggle(this.openModule, bool));
		} else if (setting instanceof NumberSetting number) {
			graphics.drawString(this.font, number.name(), this.contentX + 10, y + 6, KapyTheme.TEXT, false);
			String value = this.formatNumber(number);
			graphics.drawString(this.font, value, this.contentX + this.contentWidth - 10 - this.font.width(value),
					y + 6, KapyTheme.TEXT_MUTED, false);

			int trackX = this.contentX + 10;
			int trackY = y + 23;
			int trackWidth = Math.max(1, this.contentWidth - 20);
			graphics.fill(trackX, trackY, trackX + trackWidth, trackY + 3, 0xFF232329);

			double progress = (number.value() - number.min()) / (number.max() - number.min());
			int filled = (int) Math.round(trackWidth * Math.max(0.0, Math.min(1.0, progress)));
			graphics.fill(trackX, trackY, trackX + filled, trackY + 3, KapyTheme.TEXT);
			KapyTheme.roundedRect(graphics, trackX + filled - 3, trackY - 2, 7, 7, 3, KapyTheme.TEXT);
		} else if (setting instanceof ColorSetting color) {
			graphics.drawString(this.font, color.name(), this.contentX + 10, y + 6, KapyTheme.TEXT, false);
			graphics.drawString(this.font, this.hex(color.value()), this.contentX + 10, y + 18, KapyTheme.TEXT_DIM, false);

			int swatchX = this.contentX + this.contentWidth - 28;
			int swatchY = y + (SETTING_HEIGHT - 18) / 2;
			KapyTheme.roundedRect(graphics, swatchX, swatchY, 18, 18, 4, 0xFF3A3A42);
			KapyTheme.roundedRect(graphics, swatchX + 1, swatchY + 1, 16, 16, 3, color.value());
		} else if (setting instanceof EnumSetting<?> choice) {
			graphics.drawString(this.font, choice.name(), this.contentX + 10, y + 13, KapyTheme.TEXT, false);

			String value = this.displayOption(choice.value());
			int valueWidth = this.font.width(value);
			graphics.drawString(this.font, value, this.contentX + this.contentWidth - 26 - valueWidth,
					y + 13, KapyTheme.TEXT_MUTED, false);
			graphics.drawString(this.font, ">", this.contentX + this.contentWidth - 14, y + 13,
					hover > 0.3F ? KapyTheme.TEXT : KapyTheme.TEXT_DIM, false);
		} else if (setting instanceof TextSetting text) {
			graphics.drawString(this.font, text.name(), this.contentX + 10, y + 5, KapyTheme.TEXT, false);

			boolean editing = this.editingText == text;
			int boxX = this.contentX + 10;
			int boxY = y + 17;
			int boxWidth = this.contentWidth - 20;
			int boxHeight = 13;
			KapyTheme.roundedRect(graphics, boxX, boxY, boxWidth, boxHeight, 3,
					editing ? 0xFF232329 : 0xFF151519);
			if (editing) {
				graphics.renderOutline(boxX, boxY, boxWidth, boxHeight, 0xFF3A3A42);
			}

			String value = text.value();
			if (value.isEmpty()) {
				value = editing ? "" : "click to type a name";
			}
			int maxWidth = boxWidth - 12;
			while (this.font.width(value) > maxWidth && value.length() > 1) {
				value = value.substring(0, value.length() - 1);
			}
			graphics.drawString(this.font, value + (editing ? "_" : ""), boxX + 5, boxY + 3,
					editing ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, false);
		} else if (setting instanceof NameListSetting names) {
			this.renderNameList(graphics, names, y, height, mouseX, mouseY);
		} else if (setting instanceof ButtonSetting button) {
			int buttonX = this.contentX + 10;
			int buttonY = y + 8;
			int buttonWidth = this.contentWidth - 20;
			int buttonHeight = 18;
			KapyTheme.roundedRect(graphics, buttonX, buttonY, buttonWidth, buttonHeight, 4,
					hover > 0.1F ? 0xFF232329 : 0xFF1A1A1F);
			graphics.drawCenteredString(this.font, button.name(), buttonX + buttonWidth / 2, buttonY + 5,
					hover > 0.1F ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED);
		}
	}

	/**
	 * Settings are not all the same height: the name list grows a chip row for
	 * every few names that are added.
	 */
	private int settingRowHeight(Setting<?> setting) {
		if (setting instanceof NameListSetting names) {
			return 38 + this.chipRows(names) * 14;
		}
		return SETTING_HEIGHT;
	}

	private int chipRows(NameListSetting setting) {
		int available = Math.max(24, this.contentWidth - 20);
		int rows = 1;
		int x = 0;
		for (String name : setting.names()) {
			int width = this.font.width(name) + 14;
			if (x > 0 && x + width > available) {
				rows++;
				x = 0;
			}
			x += width + 4;
		}
		return rows;
	}

	private void renderNameList(GuiGraphics graphics, NameListSetting setting, int y, int height,
			int mouseX, int mouseY) {
		graphics.drawString(this.font, setting.name(), this.contentX + 10, y + 5, KapyTheme.TEXT, false);

		String counter = setting.names().size() + "/" + setting.limit();
		graphics.drawString(this.font, counter, this.contentX + this.contentWidth - 10 - this.font.width(counter),
				y + 5, KapyTheme.TEXT_DIM, false);

		int startX = this.contentX + 10;
		int available = this.contentWidth - 20;
		int chipX = startX;
		int chipY = y + 16;
		for (String name : setting.names()) {
			int width = this.font.width(name) + 14;
			if (chipX > startX && chipX + width > startX + available) {
				chipX = startX;
				chipY += 14;
			}
			boolean hover = this.isOver(mouseX, mouseY, chipX, chipY, width, 12);
			KapyTheme.roundedRect(graphics, chipX, chipY, width, 12, 3, hover ? 0xFF3A1A22 : 0xFF1D1D24);
			graphics.drawString(this.font, name, chipX + 4, chipY + 2,
					hover ? 0xFFFF9AA0 : KapyTheme.TEXT_MUTED, false);
			chipX += width + 4;
		}

		boolean editing = this.editingNames == setting;
		int boxY = y + height - 16;
		KapyTheme.roundedRect(graphics, startX, boxY, available, 13, 3, editing ? 0xFF232329 : 0xFF151519);
		if (editing) {
			graphics.renderOutline(startX, boxY, available, 13, 0xFF3A3A42);
		}

		String text = editing ? this.nameBuffer : "click, type a name, press Enter";
		int maxWidth = available - 12;
		while (this.font.width(text) > maxWidth && text.length() > 1) {
			text = text.substring(0, text.length() - 1);
		}
		graphics.drawString(this.font, editing ? text + "_" : text, startX + 5, boxY + 3,
				editing ? KapyTheme.TEXT : KapyTheme.TEXT_DIM, false);
	}

	/**
	 * The chip under the cursor, or null. Mirrors the layout in renderNameList.
	 */
	private String chipAt(NameListSetting setting, int y, double mouseX, double mouseY) {
		int startX = this.contentX + 10;
		int available = this.contentWidth - 20;
		int chipX = startX;
		int chipY = y + 16;
		for (String name : setting.names()) {
			int width = this.font.width(name) + 14;
			if (chipX > startX && chipX + width > startX + available) {
				chipX = startX;
				chipY += 14;
			}
			if (this.isOver(mouseX, mouseY, chipX, chipY, width, 12)) {
				return name;
			}
			chipX += width + 4;
		}
		return null;
	}

	private void renderColorPicker(GuiGraphics graphics, int mouseX, int mouseY) {
		KapyTheme.scaledTrackedText(graphics, this.font, "COLOUR", this.contentX, this.panelY + 14, TITLE_SCALE, KapyTheme.TEXT, 2);

		int doneX = this.contentX + this.contentWidth - 40;
		boolean doneHovered = this.isOver(mouseX, mouseY, doneX, this.panelY + 10, 40, 16);
		KapyTheme.trackedText(graphics, this.font, "DONE", doneX, this.panelY + 14,
				doneHovered ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, 1);

		graphics.fill(this.contentX, this.panelY + 30, this.contentX + this.contentWidth, this.panelY + 31, KapyTheme.DIVIDER);

		int squareX = this.contentX;
		int squareY = this.squareY();
		int squareWidth = this.pickerSquareWidth();
		int squareHeight = this.pickerSquareHeight();

		int strips = 40;
		for (int i = 0; i < strips; i++) {
			float saturation = i / (float) (strips - 1);
			int topColor = hsvToRgb(this.pickerHue, saturation, 1.0F);
			int x0 = squareX + i * squareWidth / strips;
			int x1 = squareX + (i + 1) * squareWidth / strips;
			graphics.fillGradient(x0, squareY, x1, squareY + squareHeight, topColor, 0xFF000000);
		}
		graphics.renderOutline(squareX - 1, squareY - 1, squareWidth + 2, squareHeight + 2, 0xFF26262C);

		float[] hsv = rgbToHsv(this.editingColor.value());
		int markerX = squareX + Math.round(hsv[1] * squareWidth);
		int markerY = squareY + Math.round((1.0F - hsv[2]) * squareHeight);
		this.drawPickerMarker(graphics, markerX, markerY);

		int hueY = squareY + squareHeight + 10;
		for (int i = 0; i < strips; i++) {
			int color = hsvToRgb(i / (float) strips, 1.0F, 1.0F);
			int x0 = squareX + i * squareWidth / strips;
			int x1 = squareX + (i + 1) * squareWidth / strips;
			graphics.fill(x0, hueY, x1, hueY + 8, color);
		}
		graphics.renderOutline(squareX - 1, hueY - 1, squareWidth + 2, 10, 0xFF26262C);
		int hueMarkerX = squareX + Math.round(this.pickerHue * squareWidth);
		graphics.fill(hueMarkerX - 1, hueY - 2, hueMarkerX + 2, hueY + 10, 0xFFFFFFFF);

		int infoY = hueY + 16;
		if (infoY + 18 < this.panelY + this.panelHeight - 20) {
			KapyTheme.roundedRect(graphics, squareX, infoY, 18, 18, 4, 0xFF3A3A42);
			KapyTheme.roundedRect(graphics, squareX + 1, infoY + 1, 16, 16, 3, this.editingColor.value());
			graphics.drawString(this.font, this.hex(this.editingColor.value()), squareX + 24, infoY + 5, KapyTheme.TEXT_MUTED, false);
		}

		if (this.contentWidth >= 240) {
			int presetX = this.presetX();
			int presetY = this.presetY();
			int columns = this.presetColumns();
			for (int i = 0; i < PRESETS.length; i++) {
				int x = presetX + (i % columns) * (PRESET_SIZE + PRESET_GAP);
				int y = presetY + (i / columns) * (PRESET_SIZE + PRESET_GAP);
				if (x + PRESET_SIZE > this.contentX + this.contentWidth || y + PRESET_SIZE > this.panelY + this.panelHeight - 24) {
					continue;
				}

				KapyTheme.roundedRect(graphics, x, y, PRESET_SIZE, PRESET_SIZE, 3, 0xFF2A2A31);
				KapyTheme.roundedRect(graphics, x + 1, y + 1, PRESET_SIZE - 2, PRESET_SIZE - 2, 2, PRESETS[i]);
				if ((PRESETS[i] & 0xFFFFFF) == (this.editingColor.value() & 0xFFFFFF)) {
					graphics.renderOutline(x - 1, y - 1, PRESET_SIZE + 2, PRESET_SIZE + 2, 0xFFFFFFFF);
				}
			}
		}

		graphics.fill(this.contentX, this.panelY + this.panelHeight - 20, this.contentX + this.contentWidth,
				this.panelY + this.panelHeight - 19, KapyTheme.DIVIDER);
	}

	private void drawPickerMarker(GuiGraphics graphics, int x, int y) {
		graphics.fill(x - 3, y - 3, x + 3, y - 2, 0xFFFFFFFF);
		graphics.fill(x - 3, y + 2, x + 3, y + 3, 0xFFFFFFFF);
		graphics.fill(x - 3, y - 2, x - 2, y + 2, 0xFFFFFFFF);
		graphics.fill(x + 2, y - 2, x + 3, y + 2, 0xFFFFFFFF);
	}

	private void drawToggle(GuiGraphics graphics, int x, int y, float progress) {
		int background = KapyTheme.blend(0xFF202026, KapyTheme.TEXT, progress);
		KapyTheme.roundedRect(graphics, x, y, TOGGLE_WIDTH, TOGGLE_HEIGHT, TOGGLE_HEIGHT / 2, background);

		int knobSize = TOGGLE_HEIGHT - 4;
		int travel = TOGGLE_WIDTH - knobSize - 4;
		int knobX = x + 2 + Math.round(travel * progress);
		KapyTheme.roundedRect(graphics, knobX, y + 2, knobSize, knobSize, knobSize / 2,
				KapyTheme.blend(0xFF8C8C96, 0xFF0A0A0C, progress));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (click.button() != 0) {
			return super.mouseClicked(click, doubled);
		}

		double mouseX = click.x();
		double mouseY = click.y();

		if (this.editingText != null) {
			this.editingText = null;
			// Leaving the field commits what was typed; the text itself is already
			// live, but this keeps the config on disk without writing on each key.
			ModuleManager.save();
		}
		if (this.editingNames != null) {
			this.editingNames = null;
			this.nameBuffer = "";
		}

		if (this.editingColor != null) {
			return this.clickColorPicker(mouseX, mouseY);
		}

		for (int i = 0; i < this.categories.length; i++) {
			int x = this.sidebarX + 7;
			int y = this.categoryY(i);
			int width = this.sidebarWidth - 14;
			if (this.isOver(mouseX, mouseY, x, y, width, CATEGORY_HEIGHT)) {
				this.selected = this.categories[i];
				this.openModule = null;
				this.resetScroll();
				return true;
			}
		}

		if (this.openModule != null) {
			if (this.isOver(mouseX, mouseY, this.contentX, this.panelY + 10, 54, 16)) {
				this.openModule = null;
				this.resetScroll();
				return true;
			}

			List<Setting<?>> settings = this.openModule.settings();
			for (int i = 0; i < settings.size(); i++) {
				int y = this.settingRowY(i);
				int height = this.settingRowHeight(settings.get(i));
				if (y + height < this.settingsTop() || y > this.settingsBottom()) {
					continue;
				}
				if (!this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, height)) {
					continue;
				}

				Setting<?> setting = settings.get(i);
				if (setting instanceof BooleanSetting bool) {
					bool.set(!bool.value());
					ModuleManager.save();
					return true;
				}
				if (setting instanceof NumberSetting number) {
					this.draggingNumber = number;
					this.updateNumber(number, mouseX);
					return true;
				}
				if (setting instanceof ColorSetting color) {
					this.editingColor = color;
					this.pickerHue = rgbToHsv(color.value())[0];
					this.pickerTarget = PickerTarget.NONE;
					return true;
				}
				if (setting instanceof EnumSetting<?> choice) {
					choice.cycle();
					ModuleManager.save();
					return true;
				}
				if (setting instanceof NameListSetting names) {
					String chip = this.chipAt(names, y, mouseX, mouseY);
					if (chip != null) {
						names.remove(chip);
						ModuleManager.save();
						return true;
					}
					this.editingNames = names;
					this.nameBuffer = "";
					return true;
				}
				if (setting instanceof TextSetting text) {
					this.editingText = text;
					return true;
				}
				if (setting instanceof ButtonSetting button) {
					button.run();
					return true;
				}
			}

			if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
				this.onClose();
			}
			return true;
		}

		if (this.selected == KapyCategory.HUD && this.isHudEditorOver(mouseX, mouseY)) {
			ModuleManager.save();
			this.minecraft.setScreen(new HudEditorScreen());
			return true;
		}

		List<KapyModule> modules = this.selectedModules();
		for (int i = 0; i < modules.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + MODULE_HEIGHT < this.listTop() || y > this.listBottom()) {
				continue;
			}
			if (!this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, MODULE_HEIGHT)) {
				continue;
			}

			boolean toggleHit = mouseX >= this.contentX + this.contentWidth - TOGGLE_WIDTH - 12
					&& mouseX < this.contentX + this.contentWidth - 12
					&& mouseY >= y + (MODULE_HEIGHT - TOGGLE_HEIGHT) / 2
					&& mouseY < y + (MODULE_HEIGHT + TOGGLE_HEIGHT) / 2;
			KapyModule module = modules.get(i);
			if (toggleHit) {
				module.setEnabled(!module.isEnabled());
			} else {
				this.openModule = module;
				this.resetScroll();
			}
			return true;
		}

		if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
			this.onClose();
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double dragX, double dragY) {
		if (click.button() == 0) {
			if (this.draggingNumber != null) {
				this.updateNumber(this.draggingNumber, click.x());
				return true;
			}
			if (this.editingColor != null && this.pickerTarget != PickerTarget.NONE) {
				this.updatePickerColor(click.x(), click.y());
				return true;
			}
		}
		return super.mouseDragged(click, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (click.button() == 0) {
			if (this.draggingNumber != null) {
				this.draggingNumber = null;
				ModuleManager.save();
				return true;
			}
			if (this.pickerTarget != PickerTarget.NONE) {
				this.pickerTarget = PickerTarget.NONE;
				ModuleManager.save();
				return true;
			}
		}
		return super.mouseReleased(click);
	}

	private boolean clickColorPicker(double mouseX, double mouseY) {
		int doneX = this.contentX + this.contentWidth - 40;
		if (this.isOver(mouseX, mouseY, doneX, this.panelY + 10, 40, 16)) {
			this.editingColor = null;
			this.pickerTarget = PickerTarget.NONE;
			ModuleManager.save();
			return true;
		}

		int squareX = this.contentX;
		int squareY = this.squareY();
		int squareWidth = this.pickerSquareWidth();
		int squareHeight = this.pickerSquareHeight();

		if (this.isOver(mouseX, mouseY, squareX, squareY, squareWidth, squareHeight)) {
			this.pickerTarget = PickerTarget.SATURATION_VALUE;
			this.updatePickerColor(mouseX, mouseY);
			return true;
		}

		int hueY = squareY + squareHeight + 10;
		if (this.isOver(mouseX, mouseY, squareX - 2, hueY - 4, squareWidth + 4, 16)) {
			this.pickerTarget = PickerTarget.HUE;
			this.updatePickerColor(mouseX, mouseY);
			return true;
		}

		int preset = this.presetAt(mouseX, mouseY);
		if (preset >= 0) {
			int color = PRESETS[preset];
			this.editingColor.set(color);
			this.pickerHue = rgbToHsv(color)[0];
			ModuleManager.save();
			return true;
		}

		if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
			this.onClose();
		}
		return true;
	}

	private void updatePickerColor(double mouseX, double mouseY) {
		if (this.editingColor == null) {
			return;
		}

		int squareX = this.contentX;
		int squareY = this.squareY();
		int squareWidth = Math.max(1, this.pickerSquareWidth());
		int squareHeight = Math.max(1, this.pickerSquareHeight());

		if (this.pickerTarget == PickerTarget.SATURATION_VALUE) {
			float saturation = (float) Math.max(0.0, Math.min(1.0, (mouseX - squareX) / squareWidth));
			float value = 1.0F - (float) Math.max(0.0, Math.min(1.0, (mouseY - squareY) / squareHeight));
			this.applyPickerColor(hsvToRgb(this.pickerHue, saturation, value));
		} else if (this.pickerTarget == PickerTarget.HUE) {
			this.pickerHue = (float) Math.max(0.0, Math.min(1.0, (mouseX - squareX) / squareWidth));
			float[] hsv = rgbToHsv(this.editingColor.value());
			this.applyPickerColor(hsvToRgb(this.pickerHue, hsv[1], hsv[2]));
		}
	}

	private void updateNumber(NumberSetting number, double mouseX) {
		int trackX = this.contentX + 10;
		int trackWidth = Math.max(1, this.contentWidth - 20);
		double progress = (mouseX - trackX) / (double) trackWidth;
		progress = Math.max(0.0, Math.min(1.0, progress));
		number.set(number.min() + progress * (number.max() - number.min()));
	}

	private void applyPickerColor(int color) {
		this.editingColor.set(0xFF000000 | (color & 0xFFFFFF));
	}

	private int presetAt(double mouseX, double mouseY) {
		if (this.contentWidth < 240) {
			return -1;
		}

		int columns = this.presetColumns();
		for (int i = 0; i < PRESETS.length; i++) {
			int x = this.presetX() + (i % columns) * (PRESET_SIZE + PRESET_GAP);
			int y = this.presetY() + (i / columns) * (PRESET_SIZE + PRESET_GAP);
			if (x + PRESET_SIZE > this.contentX + this.contentWidth || y + PRESET_SIZE > this.panelY + this.panelHeight - 24) {
				continue;
			}
			if (this.isOver(mouseX, mouseY, x, y, PRESET_SIZE, PRESET_SIZE)) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.editingColor == null
				&& this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
			double max = this.openModule == null ? this.maxListScroll() : this.maxSettingsScroll();
			if (max > 0.0) {
				this.scrollTarget = Math.max(0.0, Math.min(this.scrollTarget - verticalAmount * 20.0, max));
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.editingNames != null) {
			if (event.isEscape()) {
				this.editingNames = null;
				this.nameBuffer = "";
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				// Enter commits the name and keeps the field open, so another can follow.
				if (this.nameBuffer.isEmpty()) {
					this.editingNames = null;
				} else {
					this.editingNames.add(this.nameBuffer);
					this.nameBuffer = "";
					ModuleManager.save();
				}
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
				if (!this.nameBuffer.isEmpty()) {
					this.nameBuffer = this.nameBuffer.substring(0, this.nameBuffer.length() - 1);
				}
				return true;
			}
			return true;
		}

		if (this.editingText != null) {
			if (event.isEscape() || event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				this.editingText = null;
				ModuleManager.save();
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
				String value = this.editingText.value();
				if (!value.isEmpty()) {
					this.editingText.set(value.substring(0, value.length() - 1));
				}
				return true;
			}
			return true;
		}

		if (event.isEscape() && this.openModule != null) {
			if (this.editingColor != null) {
				this.editingColor = null;
				this.pickerTarget = PickerTarget.NONE;
				this.draggingNumber = null;
			} else {
				this.openModule = null;
				this.draggingNumber = null;
				this.resetScroll();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.editingNames != null) {
			int codepoint = event.codepoint();
			boolean allowed = (codepoint >= 'a' && codepoint <= 'z')
					|| (codepoint >= 'A' && codepoint <= 'Z')
					|| (codepoint >= '0' && codepoint <= '9')
					|| codepoint == '_';
			if (allowed && this.nameBuffer.length() < NameListSetting.MAX_NAME_LENGTH) {
				this.nameBuffer = this.nameBuffer + (char) codepoint;
			}
			return true;
		}

		if (this.editingText != null) {
			int codepoint = event.codepoint();
			boolean allowed = (codepoint >= 'a' && codepoint <= 'z')
					|| (codepoint >= 'A' && codepoint <= 'Z')
					|| (codepoint >= '0' && codepoint <= '9')
					|| codepoint == '_';
			if (allowed && this.editingText.value().length() < this.editingText.maxLength()) {
				this.editingText.set(this.editingText.value() + (char) codepoint);
			}
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		ModuleManager.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float animation(String key, boolean active, float speed) {
		float goal = active ? 1.0F : 0.0F;
		float current = this.animations.getOrDefault(key, goal == 0.0F ? 0.0F : 1.0F);
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * speed);
		float value = current + (goal - current) * factor;
		if (Math.abs(goal - value) < 0.002F) {
			value = goal;
		}
		this.animations.put(key, value);
		return value;
	}

	private float animateToggle(KapyModule module) {
		return this.animateToggle("toggle:module:" + module.id(), module.isEnabled());
	}

	/**
	 * Setting ids repeat across modules (every HUD card has "background", all
	 * three DonutSMP modules have "tracers"), so the module id has to be part of
	 * the key or their knobs share one animation value.
	 */
	private float animateToggle(KapyModule module, BooleanSetting setting) {
		return this.animateToggle("toggle:setting:" + module.id() + ":" + setting.id(), setting.value());
	}

	private float animateToggle(String key, boolean enabled) {
		float goal = enabled ? 1.0F : 0.0F;
		float current = this.toggles.getOrDefault(key, goal);
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * 17.0F);
		float value = current + (goal - current) * factor;
		if (Math.abs(goal - value) < 0.002F) {
			value = goal;
		}
		this.toggles.put(key, value);
		return value;
	}

	private void easeScroll(double max) {
		if (this.scrollTarget < 0.0) {
			this.scrollTarget = 0.0;
		}
		if (this.scrollTarget > max) {
			this.scrollTarget = max;
		}
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * 16.0F);
		this.scroll += (this.scrollTarget - this.scroll) * factor;
		if (Math.abs(this.scrollTarget - this.scroll) < 0.05) {
			this.scroll = this.scrollTarget;
		}
	}

	private void resetScroll() {
		this.scroll = 0.0;
		this.scrollTarget = 0.0;
	}

	private void renderScrollbar(GuiGraphics graphics, int top, int bottom, int contentHeight) {
		int viewport = bottom - top;
		if (contentHeight <= viewport) {
			return;
		}

		double max = contentHeight - viewport;
		double visible = viewport / (double) contentHeight;
		int thumbHeight = Math.max(10, (int) Math.round(viewport * visible));
		int travel = viewport - thumbHeight;
		int thumbY = top + (int) Math.round(travel * (this.scroll / max));

		int x = this.contentX + this.contentWidth - 2;
		graphics.fill(x, top, x + 2, bottom, 0x2EFFFFFF);
		KapyTheme.roundedRect(graphics, x, thumbY, 2, thumbHeight, 1, 0x73F4F4F6);
	}

	private int categoryY(int index) {
		return this.sidebarY + 51 + index * (CATEGORY_HEIGHT + CATEGORY_GAP);
	}

	private int listTop() {
		return this.panelY + 39;
	}

	private int listBottom() {
		return this.panelY + this.panelHeight - 25;
	}

	private int listContentHeight() {
		int count = this.selectedModules().size();
		return count == 0 ? 0 : count * (MODULE_HEIGHT + MODULE_GAP) - MODULE_GAP;
	}

	private int listStartY() {
		return this.listTop() + Math.max(0, (this.listBottom() - this.listTop() - this.listContentHeight()) / 2);
	}

	private int moduleRowY(int index) {
		return this.listStartY() + index * (MODULE_HEIGHT + MODULE_GAP) - (int) this.scroll;
	}

	private double maxListScroll() {
		return Math.max(0, this.listContentHeight() - (this.listBottom() - this.listTop()));
	}

	private int settingsTop() {
		return this.panelY + 48;
	}

	private int settingsBottom() {
		return this.panelY + this.panelHeight - 25;
	}

	private int settingsContentHeight() {
		if (this.openModule == null || this.openModule.settings().isEmpty()) {
			return 0;
		}
		int height = 0;
		for (Setting<?> setting : this.openModule.settings()) {
			height += this.settingRowHeight(setting) + SETTING_GAP;
		}
		return height - SETTING_GAP;
	}

	private int settingsStartY() {
		return this.settingsTop() + Math.max(0, (this.settingsBottom() - this.settingsTop() - this.settingsContentHeight()) / 2);
	}

	private int settingRowY(int index) {
		int y = this.settingsStartY() - (int) this.scroll;
		List<Setting<?>> settings = this.openModule.settings();
		for (int i = 0; i < index && i < settings.size(); i++) {
			y += this.settingRowHeight(settings.get(i)) + SETTING_GAP;
		}
		return y;
	}

	private double maxSettingsScroll() {
		return Math.max(0, this.settingsContentHeight() - (this.settingsBottom() - this.settingsTop()));
	}

	private int squareY() {
		return this.panelY + 38;
	}

	private int pickerSquareHeight() {
		return 96;
	}

	private int pickerSquareWidth() {
		int reserved = this.contentWidth >= 240 ? 132 : 18;
		return Math.min(140, Math.max(70, this.contentWidth - reserved));
	}

	private int presetX() {
		return this.contentX + this.pickerSquareWidth() + 14;
	}

	private int presetY() {
		return this.squareY();
	}

	private int presetColumns() {
		int available = this.contentX + this.contentWidth - this.presetX();
		return Math.max(1, available / (PRESET_SIZE + PRESET_GAP));
	}

	private boolean isHudEditorOver(double mouseX, double mouseY) {
		String label = "EDIT HUD";
		int labelWidth = KapyTheme.trackedWidth(this.font, label, 1);
		int labelX = this.contentX + this.contentWidth - labelWidth;
		return this.isOver(mouseX, mouseY, labelX - 6, this.panelY + 10, labelWidth + 12, 18);
	}

	private boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	private String formatNumber(NumberSetting setting) {
		double value = setting.value();
		if (Math.abs(value - Math.rint(value)) < 0.001) {
			return String.valueOf((int) Math.rint(value));
		}
		return String.format(Locale.ROOT, "%.2f", value);
	}

	private String hex(int color) {
		return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
	}

	private String displayOption(Enum<?> value) {
		String text = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
		if (text.isEmpty()) {
			return text;
		}
		return Character.toUpperCase(text.charAt(0)) + text.substring(1);
	}

	private static int hsvToRgb(float hue, float saturation, float value) {
		int index = (int) Math.floor(hue * 6.0F);
		float fraction = hue * 6.0F - index;
		float p = value * (1.0F - saturation);
		float q = value * (1.0F - fraction * saturation);
		float t = value * (1.0F - (1.0F - fraction) * saturation);

		float red;
		float green;
		float blue;
		switch (index % 6) {
			case 0 -> {
				red = value;
				green = t;
				blue = p;
			}
			case 1 -> {
				red = q;
				green = value;
				blue = p;
			}
			case 2 -> {
				red = p;
				green = value;
				blue = t;
			}
			case 3 -> {
				red = p;
				green = q;
				blue = value;
			}
			case 4 -> {
				red = t;
				green = p;
				blue = value;
			}
			default -> {
				red = value;
				green = p;
				blue = q;
			}
		}

		return 0xFF000000
				| (Math.round(red * 255.0F) << 16)
				| (Math.round(green * 255.0F) << 8)
				| Math.round(blue * 255.0F);
	}

	private static float[] rgbToHsv(int color) {
		float red = ARGB.red(color) / 255.0F;
		float green = ARGB.green(color) / 255.0F;
		float blue = ARGB.blue(color) / 255.0F;

		float max = Math.max(red, Math.max(green, blue));
		float min = Math.min(red, Math.min(green, blue));
		float delta = max - min;

		float hue = 0.0F;
		if (delta > 0.0001F) {
			if (max == red) {
				hue = ((green - blue) / delta) % 6.0F;
			} else if (max == green) {
				hue = (blue - red) / delta + 2.0F;
			} else {
				hue = (red - green) / delta + 4.0F;
			}
			hue /= 6.0F;
			if (hue < 0.0F) {
				hue += 1.0F;
			}
		}

		float saturation = max <= 0.0F ? 0.0F : delta / max;
		return new float[]{hue, saturation, max};
	}
}
