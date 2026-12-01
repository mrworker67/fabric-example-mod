package com.kapi.client.gui;

import com.kapi.Kapi;
import com.kapi.client.KapiClient;
import com.kapi.client.module.KapiModule;
import com.kapi.client.module.ModuleManager;
import com.kapi.client.module.Modules;
import com.kapi.client.module.setting.BooleanSetting;
import com.kapi.client.module.setting.ColorSetting;
import com.kapi.client.module.setting.NumberSetting;
import com.kapi.client.module.setting.Setting;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

import java.util.List;
import java.util.Locale;

public class KapiScreen extends Screen {
	private static final int BASE_WIDTH = 600;
	private static final int BASE_HEIGHT = 380;
	private static final int SCREEN_MARGIN = 12;
	private static final int CATEGORY_HEIGHT = 28;
	private static final int CATEGORY_GAP = 6;
	private static final int MODULE_HEIGHT = 28;
	private static final int MODULE_GAP = 3;
	private static final int SETTING_HEIGHT = 42;
	private static final int SETTING_GAP = 5;
	private static final int PRESET_SIZE = 18;
	private static final int PRESET_GAP = 6;
	private static final int[] PRESETS = {
			0xFFFFFFFF, 0xFFBFC3CC, 0xFF5A5A63, 0xFF17171C,
			0xFFFF5C5C, 0xFFFF9F43, 0xFFFFE066, 0xFF7BFF8A,
			0xFF4DD9FF, 0xFF5C7CFF, 0xFFB388FF, 0xFFFF7BD5
	};

	private final KapiCategory[] categories = KapiCategory.values();
	private KapiCategory selected = KapiCategory.VISUALS;
	private KapiModule openModule;
	private ColorSetting editingColor;
	private float pickerHue;
	private double scroll;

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

	public KapiScreen() {
		super(Component.literal(Kapi.NAME));
	}

	@Override
	protected void init() {
		this.panelWidth = Math.max(280, Math.min(BASE_WIDTH, this.width - SCREEN_MARGIN * 2));
		this.panelHeight = Math.max(200, Math.min(BASE_HEIGHT, this.height - SCREEN_MARGIN * 2));
		this.panelX = (this.width - this.panelWidth) / 2;
		this.panelY = (this.height - this.panelHeight) / 2;

		this.sidebarX = this.panelX + 8;
		this.sidebarY = this.panelY + 8;
		this.sidebarWidth = Math.max(124, Math.min(152, this.panelWidth / 3));
		this.sidebarHeight = this.panelHeight - 16;

		this.contentX = this.sidebarX + this.sidebarWidth + 16;
		this.contentWidth = Math.max(80, this.panelX + this.panelWidth - 16 - this.contentX);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Kapi paints its own backdrop in render().
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, KapiTheme.BACKDROP);

		KapiTheme.roundedRect(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight, 10, KapiTheme.PANEL_BORDER);
		KapiTheme.roundedRect(graphics, this.panelX + 1, this.panelY + 1, this.panelWidth - 2, this.panelHeight - 2, 9, KapiTheme.PANEL);

		this.renderSidebar(graphics, mouseX, mouseY);

		if (this.editingColor != null) {
			this.renderColorPicker(graphics, mouseX, mouseY);
		} else if (this.openModule != null) {
			this.renderSettings(graphics, mouseX, mouseY);
		} else {
			this.renderModuleList(graphics, mouseX, mouseY);
		}
	}

	private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
		KapiTheme.roundedRect(graphics, this.sidebarX, this.sidebarY, this.sidebarWidth, this.sidebarHeight, 8, KapiTheme.SIDEBAR_BORDER);
		KapiTheme.roundedRect(graphics, this.sidebarX + 1, this.sidebarY + 1, this.sidebarWidth - 2, this.sidebarHeight - 2, 7, KapiTheme.SIDEBAR);

		int badgeX = this.sidebarX + 13;
		int badgeY = this.sidebarY + 14;
		KapiTheme.roundedRect(graphics, badgeX, badgeY, 20, 20, 5, KapiTheme.TEXT);
		graphics.drawString(this.font, "K", badgeX + (20 - this.font.width("K")) / 2, badgeY + 6, 0xFF0A0A0C, false);

		KapiTheme.scaledTrackedText(graphics, this.font, "KAPI", this.sidebarX + 41, this.sidebarY + 15, 2.0F, KapiTheme.TEXT, 1);
		KapiTheme.trackedText(graphics, this.font, "CLIENT", this.sidebarX + 41, this.sidebarY + 39, KapiTheme.TEXT_DIM, 2);

		graphics.fill(this.sidebarX + 13, this.sidebarY + 56, this.sidebarX + this.sidebarWidth - 13, this.sidebarY + 57, KapiTheme.DIVIDER);
		KapiTheme.trackedText(graphics, this.font, "CATEGORIES", this.sidebarX + 13, this.sidebarY + 68, KapiTheme.TEXT_DIM, 1);

		for (int i = 0; i < this.categories.length; i++) {
			this.renderCategory(graphics, i, mouseX, mouseY);
		}

		int infoY = this.sidebarY + this.sidebarHeight - 28;
		KapiTheme.trackedText(graphics, this.font, "VERSION " + Kapi.version(), this.sidebarX + 13, infoY, KapiTheme.TEXT_DIM, 1);
		KapiTheme.trackedText(graphics, this.font, "FABRIC 1.21.11", this.sidebarX + 13, infoY + 12, KapiTheme.TEXT_DIM, 1);
	}

	private void renderCategory(GuiGraphics graphics, int index, int mouseX, int mouseY) {
		KapiCategory category = this.categories[index];
		int x = this.sidebarX + 9;
		int y = this.categoryY(index);
		int width = this.sidebarWidth - 18;
		boolean hovered = this.isOver(mouseX, mouseY, x, y, width, CATEGORY_HEIGHT);
		boolean active = category == this.selected;

		if (active) {
			KapiTheme.roundedRect(graphics, x, y, width, CATEGORY_HEIGHT, 6, KapiTheme.SELECTED);
			graphics.fill(x + 8, y + 8, x + 10, y + CATEGORY_HEIGHT - 8, KapiTheme.ACCENT);
		} else if (hovered) {
			KapiTheme.roundedRect(graphics, x, y, width, CATEGORY_HEIGHT, 6, KapiTheme.HOVER);
		}

		int textColor = active || hovered ? KapiTheme.TEXT : KapiTheme.TEXT_MUTED;
		graphics.drawString(this.font, category.displayName(), x + 16, y + 10, textColor, false);

		String count = String.valueOf(Modules.ALL.size());
		graphics.drawString(this.font, count, x + width - 11 - this.font.width(count), y + 10, KapiTheme.TEXT_DIM, false);
	}

	private void renderModuleList(GuiGraphics graphics, int mouseX, int mouseY) {
		String title = this.selected.displayName().toUpperCase(Locale.ROOT);
		KapiTheme.scaledTrackedText(graphics, this.font, title, this.contentX, this.panelY + 22, 1.5F, KapiTheme.TEXT, 2);

		String version = "v" + Kapi.version();
		int versionWidth = KapiTheme.trackedWidth(this.font, version, 1);
		int titleWidth = Math.round(KapiTheme.trackedWidth(this.font, title, 2) * 1.5F);
		if (titleWidth + versionWidth + 24 <= this.contentWidth) {
			KapiTheme.trackedText(graphics, this.font, version,
					this.contentX + this.contentWidth - versionWidth, this.panelY + 27, KapiTheme.TEXT_DIM, 1);
			graphics.fill(this.contentX + this.contentWidth - versionWidth - 9, this.panelY + 30,
					this.contentX + this.contentWidth - versionWidth - 7, this.panelY + 32, KapiTheme.TEXT_DIM);
		}

		graphics.fill(this.contentX, this.panelY + 46, this.contentX + this.contentWidth, this.panelY + 47, KapiTheme.DIVIDER);
		if (this.font.width(this.selected.description()) <= this.contentWidth) {
			graphics.drawString(this.font, this.selected.description(), this.contentX, this.panelY + 58, KapiTheme.TEXT_MUTED, false);
		}

		int top = this.listTop();
		int bottom = this.listBottom();
		this.scroll = Math.max(0.0, Math.min(this.scroll, this.maxListScroll()));

		graphics.enableScissor(this.contentX, top, this.contentX + this.contentWidth, bottom);
		for (int i = 0; i < Modules.ALL.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + MODULE_HEIGHT < top || y > bottom) {
				continue;
			}
			this.renderModuleRow(graphics, Modules.ALL.get(i), y, mouseX, mouseY);
		}
		graphics.disableScissor();

		graphics.fill(this.contentX, bottom + 5, this.contentX + this.contentWidth, bottom + 6, KapiTheme.DIVIDER);
		KapiTheme.trackedText(graphics, this.font, "CLICK TO CONFIGURE", this.contentX, bottom + 11, KapiTheme.TEXT_DIM, 1);
		String close = "ESC  CLOSE";
		int closeWidth = KapiTheme.trackedWidth(this.font, close, 1);
		if (this.contentWidth > 220) {
			KapiTheme.trackedText(graphics, this.font, close, this.contentX + this.contentWidth - closeWidth, bottom + 11, KapiTheme.TEXT_DIM, 1);
		}
	}

	private void renderModuleRow(GuiGraphics graphics, KapiModule module, int y, int mouseX, int mouseY) {
		boolean hovered = this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, MODULE_HEIGHT)
				&& mouseY >= this.listTop() && mouseY < this.listBottom();

		KapiTheme.roundedRect(graphics, this.contentX, y, this.contentWidth, MODULE_HEIGHT, 6, hovered ? KapiTheme.HOVER : KapiTheme.CARD);
		graphics.fill(this.contentX + 8, y + 6, this.contentX + 10, y + MODULE_HEIGHT - 6, hovered ? KapiTheme.ACCENT : KapiTheme.DIVIDER);

		graphics.drawString(this.font, module.name(), this.contentX + 16, y + 5, KapiTheme.TEXT, false);
		graphics.drawString(this.font, this.trim(module.description(), this.contentWidth - 76),
				this.contentX + 16, y + 15, KapiTheme.TEXT_DIM, false);

		this.drawToggle(graphics, this.contentX + this.contentWidth - 40, y + 7, 28, 14, module.isEnabled());
	}

	private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
		boolean backHovered = this.isOver(mouseX, mouseY, this.contentX, this.panelY + 14, 64, 18);
		KapiTheme.trackedText(graphics, this.font, "< BACK", this.contentX, this.panelY + 19, backHovered ? KapiTheme.TEXT : KapiTheme.TEXT_MUTED, 1);

		String title = this.openModule.name().toUpperCase(Locale.ROOT);
		KapiTheme.scaledTrackedText(graphics, this.font, title, this.contentX, this.panelY + 34, 1.5F, KapiTheme.TEXT, 2);

		graphics.fill(this.contentX, this.panelY + 56, this.contentX + this.contentWidth, this.panelY + 57, KapiTheme.DIVIDER);
		if (this.font.width(this.openModule.description()) <= this.contentWidth) {
			graphics.drawString(this.font, this.openModule.description(), this.contentX, this.panelY + 64, KapiTheme.TEXT_MUTED, false);
		}

		List<Setting<?>> settings = this.openModule.settings();
		int top = this.settingsTop();
		int bottom = this.settingsBottom();
		this.scroll = Math.max(0.0, Math.min(this.scroll, this.maxSettingsScroll()));

		if (settings.isEmpty()) {
			int cardY = top + 8;
			KapiTheme.roundedRect(graphics, this.contentX, cardY, this.contentWidth, 58, 8, KapiTheme.CARD);
			int centerX = this.contentX + this.contentWidth / 2;
			KapiTheme.trackedCentered(graphics, this.font, "NO SETTINGS", centerX, cardY + 20, KapiTheme.TEXT, 2);
			String message = "This module is a simple toggle.";
			if (this.font.width(message) <= this.contentWidth - 16) {
				graphics.drawCenteredString(this.font, message, centerX, cardY + 36, KapiTheme.TEXT_DIM);
			}
		} else {
			graphics.enableScissor(this.contentX, top, this.contentX + this.contentWidth, bottom);
			for (int i = 0; i < settings.size(); i++) {
				int y = this.settingRowY(i);
				if (y + SETTING_HEIGHT < top || y > bottom) {
					continue;
				}
				this.renderSettingRow(graphics, settings.get(i), y, mouseX, mouseY);
			}
			graphics.disableScissor();
		}

		graphics.fill(this.contentX, bottom + 5, this.contentX + this.contentWidth, bottom + 6, KapiTheme.DIVIDER);
		KapiTheme.trackedText(graphics, this.font, "ESC  BACK", this.contentX, bottom + 11, KapiTheme.TEXT_DIM, 1);
		String close = this.guiKeyName() + "  CLOSE";
		int closeWidth = KapiTheme.trackedWidth(this.font, close, 1);
		if (this.contentWidth > 240) {
			KapiTheme.trackedText(graphics, this.font, close, this.contentX + this.contentWidth - closeWidth, bottom + 11, KapiTheme.TEXT_DIM, 1);
		}
	}

	private void renderSettingRow(GuiGraphics graphics, Setting<?> setting, int y, int mouseX, int mouseY) {
		boolean hovered = this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, SETTING_HEIGHT)
				&& mouseY >= this.settingsTop() && mouseY < this.settingsBottom();
		KapiTheme.roundedRect(graphics, this.contentX, y, this.contentWidth, SETTING_HEIGHT, 6, hovered ? KapiTheme.HOVER : KapiTheme.CARD);

		if (setting instanceof BooleanSetting bool) {
			graphics.drawString(this.font, bool.name(), this.contentX + 12, y + 8, KapiTheme.TEXT, false);
			graphics.drawString(this.font, bool.value() ? "Enabled" : "Disabled", this.contentX + 12, y + 19, KapiTheme.TEXT_DIM, false);
			this.drawToggle(graphics, this.contentX + this.contentWidth - 40, y + 14, 28, 14, bool.value());
		} else if (setting instanceof NumberSetting number) {
			graphics.drawString(this.font, number.name(), this.contentX + 12, y + 8, KapiTheme.TEXT, false);
			String value = this.formatNumber(number);
			graphics.drawString(this.font, value, this.contentX + this.contentWidth - 12 - this.font.width(value), y + 8, KapiTheme.TEXT_MUTED, false);

			int trackX = this.contentX + 12;
			int trackY = y + 29;
			int trackWidth = Math.max(1, this.contentWidth - 24);
			graphics.fill(trackX, trackY, trackX + trackWidth, trackY + 3, 0xFF232329);

			double progress = (number.value() - number.min()) / (number.max() - number.min());
			int filled = (int) Math.round(trackWidth * Math.max(0.0, Math.min(1.0, progress)));
			graphics.fill(trackX, trackY, trackX + filled, trackY + 3, KapiTheme.ACCENT);
			KapiTheme.roundedRect(graphics, trackX + filled - 3, trackY - 2, 7, 7, 3, KapiTheme.ACCENT);
		} else if (setting instanceof ColorSetting color) {
			graphics.drawString(this.font, color.name(), this.contentX + 12, y + 8, KapiTheme.TEXT, false);
			graphics.drawString(this.font, this.hex(color.value()), this.contentX + 12, y + 19, KapiTheme.TEXT_DIM, false);

			int swatchX = this.contentX + this.contentWidth - 32;
			int swatchY = y + 11;
			KapiTheme.roundedRect(graphics, swatchX, swatchY, 20, 20, 4, 0xFF3A3A42);
			KapiTheme.roundedRect(graphics, swatchX + 1, swatchY + 1, 18, 18, 3, color.value());
		}
	}

	private void renderColorPicker(GuiGraphics graphics, int mouseX, int mouseY) {
		KapiTheme.trackedText(graphics, this.font, "PICK A COLOUR", this.contentX, this.panelY + 20, KapiTheme.TEXT, 1);

		int doneX = this.contentX + this.contentWidth - 44;
		boolean doneHovered = this.isOver(mouseX, mouseY, doneX, this.panelY + 14, 44, 18);
		KapiTheme.trackedText(graphics, this.font, "DONE", doneX, this.panelY + 20, doneHovered ? KapiTheme.TEXT : KapiTheme.TEXT_MUTED, 1);

		graphics.fill(this.contentX, this.panelY + 36, this.contentX + this.contentWidth, this.panelY + 37, KapiTheme.DIVIDER);

		int squareX = this.contentX;
		int squareY = this.panelY + 50;
		int squareWidth = this.pickerSquareWidth();
		int squareHeight = 96;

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

		int hueY = squareY + squareHeight + 14;
		for (int i = 0; i < strips; i++) {
			int color = hsvToRgb(i / (float) strips, 1.0F, 1.0F);
			int x0 = squareX + i * squareWidth / strips;
			int x1 = squareX + (i + 1) * squareWidth / strips;
			graphics.fill(x0, hueY, x1, hueY + 10, color);
		}
		graphics.renderOutline(squareX - 1, hueY - 1, squareWidth + 2, 12, 0xFF26262C);
		int hueMarkerX = squareX + Math.round(this.pickerHue * squareWidth);
		graphics.fill(hueMarkerX - 1, hueY - 2, hueMarkerX + 2, hueY + 12, 0xFFFFFFFF);

		int infoY = hueY + 20;
		if (infoY + 24 < this.panelY + this.panelHeight - 26) {
			KapiTheme.roundedRect(graphics, squareX, infoY, 22, 22, 4, 0xFF3A3A42);
			KapiTheme.roundedRect(graphics, squareX + 1, infoY + 1, 20, 20, 3, this.editingColor.value());
			graphics.drawString(this.font, this.hex(this.editingColor.value()), squareX + 30, infoY + 7, KapiTheme.TEXT_MUTED, false);
		}

		if (this.contentWidth >= 260) {
			int presetX = this.presetX();
			int presetY = this.presetY();
			int columns = this.presetColumns();
			for (int i = 0; i < PRESETS.length; i++) {
				int x = presetX + (i % columns) * (PRESET_SIZE + PRESET_GAP);
				int y = presetY + (i / columns) * (PRESET_SIZE + PRESET_GAP);
				if (x + PRESET_SIZE > this.contentX + this.contentWidth || y + PRESET_SIZE > this.panelY + this.panelHeight - 30) {
					continue;
				}

				KapiTheme.roundedRect(graphics, x, y, PRESET_SIZE, PRESET_SIZE, 4, 0xFF2A2A31);
				KapiTheme.roundedRect(graphics, x + 1, y + 1, PRESET_SIZE - 2, PRESET_SIZE - 2, 3, PRESETS[i]);
				if ((PRESETS[i] & 0xFFFFFF) == (this.editingColor.value() & 0xFFFFFF)) {
					graphics.renderOutline(x - 1, y - 1, PRESET_SIZE + 2, PRESET_SIZE + 2, 0xFFFFFFFF);
				}
			}
		}

		graphics.fill(this.contentX, this.panelY + this.panelHeight - 24, this.contentX + this.contentWidth,
				this.panelY + this.panelHeight - 23, KapiTheme.DIVIDER);
		KapiTheme.trackedText(graphics, this.font, "CLICK TO PICK", this.contentX, this.panelY + this.panelHeight - 18, KapiTheme.TEXT_DIM, 1);
	}

	private void drawPickerMarker(GuiGraphics graphics, int x, int y) {
		graphics.fill(x - 3, y - 3, x + 3, y - 2, 0xFFFFFFFF);
		graphics.fill(x - 3, y + 2, x + 3, y + 3, 0xFFFFFFFF);
		graphics.fill(x - 3, y - 2, x - 2, y + 2, 0xFFFFFFFF);
		graphics.fill(x + 2, y - 2, x + 3, y + 2, 0xFFFFFFFF);
	}

	private void drawToggle(GuiGraphics graphics, int x, int y, int width, int height, boolean enabled) {
		int background = enabled ? KapiTheme.TEXT : 0xFF202026;
		KapiTheme.roundedRect(graphics, x, y, width, height, height / 2, background);

		int knobSize = height - 4;
		int knobX = enabled ? x + width - knobSize - 2 : x + 2;
		KapiTheme.roundedRect(graphics, knobX, y + 2, knobSize, knobSize, knobSize / 2, enabled ? 0xFF0A0A0C : 0xFF8C8C96);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (click.button() != 0) {
			return super.mouseClicked(click, doubled);
		}

		double mouseX = click.x();
		double mouseY = click.y();

		if (this.editingColor != null) {
			return this.clickColorPicker(mouseX, mouseY);
		}

		if (this.openModule != null) {
			if (this.isOver(mouseX, mouseY, this.contentX, this.panelY + 14, 64, 18)) {
				this.openModule = null;
				this.scroll = 0;
				return true;
			}

			List<Setting<?>> settings = this.openModule.settings();
			for (int i = 0; i < settings.size(); i++) {
				int y = this.settingRowY(i);
				if (y + SETTING_HEIGHT < this.settingsTop() || y > this.settingsBottom()) {
					continue;
				}
				if (!this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, SETTING_HEIGHT)) {
					continue;
				}

				Setting<?> setting = settings.get(i);
				if (setting instanceof BooleanSetting bool) {
					bool.set(!bool.value());
					ModuleManager.save();
					return true;
				}
				if (setting instanceof NumberSetting number) {
					if (mouseY >= y + 20) {
						int trackX = this.contentX + 12;
						int trackWidth = Math.max(1, this.contentWidth - 24);
						double progress = (mouseX - trackX) / (double) trackWidth;
						progress = Math.max(0.0, Math.min(1.0, progress));
						number.set(number.min() + progress * (number.max() - number.min()));
						ModuleManager.save();
					}
					return true;
				}
				if (setting instanceof ColorSetting color) {
					this.editingColor = color;
					this.pickerHue = rgbToHsv(color.value())[0];
					return true;
				}
			}

			if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
				this.onClose();
			}
			return true;
		}

		for (int i = 0; i < Modules.ALL.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + MODULE_HEIGHT < this.listTop() || y > this.listBottom()) {
				continue;
			}
			if (!this.isOver(mouseX, mouseY, this.contentX, y, this.contentWidth, MODULE_HEIGHT)) {
				continue;
			}

			boolean toggleHit = mouseX >= this.contentX + this.contentWidth - 40
					&& mouseX < this.contentX + this.contentWidth - 12
					&& mouseY >= y + 7 && mouseY < y + 21;
			KapiModule module = Modules.ALL.get(i);
			if (toggleHit) {
				module.setEnabled(!module.isEnabled());
			} else {
				this.openModule = module;
				this.scroll = 0;
			}
			return true;
		}

		if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
			this.onClose();
		}
		return true;
	}

	private boolean clickColorPicker(double mouseX, double mouseY) {
		int doneX = this.contentX + this.contentWidth - 44;
		if (this.isOver(mouseX, mouseY, doneX, this.panelY + 14, 44, 18)) {
			this.editingColor = null;
			return true;
		}

		int squareX = this.contentX;
		int squareY = this.panelY + 50;
		int squareWidth = this.pickerSquareWidth();
		int squareHeight = 96;

		if (this.isOver(mouseX, mouseY, squareX, squareY, squareWidth, squareHeight)) {
			float saturation = (float) Math.max(0.0, Math.min(1.0, (mouseX - squareX) / squareWidth));
			float value = 1.0F - (float) Math.max(0.0, Math.min(1.0, (mouseY - squareY) / squareHeight));
			this.applyPickerColor(hsvToRgb(this.pickerHue, saturation, value));
			return true;
		}

		int hueY = squareY + squareHeight + 14;
		if (this.isOver(mouseX, mouseY, squareX - 2, hueY - 4, squareWidth + 4, 18)) {
			this.pickerHue = (float) Math.max(0.0, Math.min(1.0, (mouseX - squareX) / squareWidth));
			float[] hsv = rgbToHsv(this.editingColor.value());
			this.applyPickerColor(hsvToRgb(this.pickerHue, hsv[1], hsv[2]));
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

	private void applyPickerColor(int color) {
		this.editingColor.set(0xFF000000 | (color & 0xFFFFFF));
		ModuleManager.save();
	}

	private int presetAt(double mouseX, double mouseY) {
		if (this.contentWidth < 260) {
			return -1;
		}

		int columns = this.presetColumns();
		for (int i = 0; i < PRESETS.length; i++) {
			int x = this.presetX() + (i % columns) * (PRESET_SIZE + PRESET_GAP);
			int y = this.presetY() + (i / columns) * (PRESET_SIZE + PRESET_GAP);
			if (this.isOver(mouseX, mouseY, x, y, PRESET_SIZE, PRESET_SIZE)) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.editingColor == null && mouseX >= this.contentX && mouseX < this.contentX + this.contentWidth) {
			boolean list = this.openModule == null;
			int top = list ? this.listTop() : this.settingsTop();
			int bottom = list ? this.listBottom() : this.settingsBottom();
			if (mouseY >= top && mouseY < bottom) {
				this.scroll -= verticalAmount * 14.0;
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape() && this.openModule != null) {
			if (this.editingColor != null) {
				this.editingColor = null;
			} else {
				this.openModule = null;
				this.scroll = 0;
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int categoryY(int index) {
		return this.sidebarY + 86 + index * (CATEGORY_HEIGHT + CATEGORY_GAP);
	}

	private int listTop() {
		return this.panelY + 78;
	}

	private int listBottom() {
		return this.panelY + this.panelHeight - 30;
	}

	private int listContentHeight() {
		return Modules.ALL.size() * (MODULE_HEIGHT + MODULE_GAP) - MODULE_GAP;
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
		return this.panelY + 84;
	}

	private int settingsBottom() {
		return this.panelY + this.panelHeight - 30;
	}

	private int settingsContentHeight() {
		if (this.openModule == null || this.openModule.settings().isEmpty()) {
			return 0;
		}
		return this.openModule.settings().size() * (SETTING_HEIGHT + SETTING_GAP) - SETTING_GAP;
	}

	private int settingsStartY() {
		return this.settingsTop() + Math.max(0, (this.settingsBottom() - this.settingsTop() - this.settingsContentHeight()) / 2);
	}

	private int settingRowY(int index) {
		return this.settingsStartY() + index * (SETTING_HEIGHT + SETTING_GAP) - (int) this.scroll;
	}

	private double maxSettingsScroll() {
		return Math.max(0, this.settingsContentHeight() - (this.settingsBottom() - this.settingsTop()));
	}

	private int pickerSquareWidth() {
		int reserved = this.contentWidth >= 260 ? 150 : 24;
		return Math.min(170, Math.max(80, this.contentWidth - reserved));
	}

	private int presetX() {
		return this.contentX + this.pickerSquareWidth() + 16;
	}

	private int presetY() {
		return this.panelY + 50;
	}

	private int presetColumns() {
		int available = this.contentX + this.contentWidth - this.presetX();
		return Math.max(1, available / (PRESET_SIZE + PRESET_GAP));
	}

	private boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	private String trim(String text, int maxWidth) {
		if (this.font.width(text) <= maxWidth) {
			return text;
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			String candidate = builder.toString() + text.charAt(i) + "...";
			if (this.font.width(candidate) > maxWidth) {
				break;
			}
			builder.append(text.charAt(i));
		}
		return builder + "...";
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

	private String guiKeyName() {
		KeyMapping key = KapiClient.getOpenGuiKey();
		return key == null ? "GUI KEY" : key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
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
