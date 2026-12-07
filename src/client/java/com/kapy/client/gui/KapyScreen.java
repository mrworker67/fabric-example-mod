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

/**
 * Kapy's premium three-column ClickGUI.
 *
 * <p>The columns are deliberately live views over the existing module and
 * setting objects: the sidebar selects a category, the centre list searches and
 * toggles real modules, and the right panel edits the exact setting instances
 * used by the client. No preference or module state is duplicated in the GUI.</p>
 */
public class KapyScreen extends Screen {
	private static final int PANEL_MARGIN = 8;
	private static final int COLUMN_GAP = 7;
	private static final int CARD_HEIGHT = 54;
	private static final int CARD_GAP = 6;
	private static final int TOGGLE_WIDTH = 30;
	private static final int TOGGLE_HEIGHT = 14;
	private static final int SETTING_GAP = 5;
	private static final long OPEN_NANOS = 180_000_000L;
	private static final long CLOSE_NANOS = 140_000_000L;
	private static final int[] PRESETS = {
			0xFF4D7CFF, 0xFF6B92FF, 0xFF8B7BFF, 0xFFE06BFF,
			0xFFFF6B9A, 0xFFFFA35C, 0xFFF5D76E, 0xFF62D9A0,
			0xFF4DD9FF, 0xFFFFFFFF, 0xFFB8BCCB, 0xFF5F6272
	};

	private final KapyCategory[] categories = KapyCategory.values();
	private final Map<String, Float> animations = new HashMap<>();
	private final Map<String, Float> toggles = new HashMap<>();
	private final Map<String, Float> dropdownAnimations = new HashMap<>();

	private KapyCategory selected = KapyCategory.VISUALS;
	private KapyModule openModule;
	private ColorSetting editingColor;
	private TextSetting editingText;
	private NameListSetting editingNames;
	private String nameBuffer = "";
	private String searchQuery = "";
	private boolean searchFocused;
	private EnumSetting<?> openDropdown;
	private NumberSetting draggingNumber;
	private int draggingRgb = -1;
	private boolean editingHex;
	private boolean hexFresh;
	private String hexBuffer = "#FFFFFF";
	private int pickerOriginalColor = 0xFFFFFFFF;
	private PickerTarget pickerTarget = PickerTarget.NONE;
	private float pickerHue;
	private double moduleScroll;
	private double moduleScrollTarget;
	private double settingsScroll;
	private double settingsScrollTarget;
	private long lastFrameNanos;
	private float deltaSeconds = 0.016F;
	private long openStartNanos = System.nanoTime();
	private long closeStartNanos;
	private boolean closing;
	private boolean closeDispatched;
	private float categoryTransition = 1.0F;
	private float settingsReveal = 1.0F;
	private List<Setting<?>> frameSettings = List.of();
	private List<KapyModule> frameModules = List.of();
	private boolean modulesDirty = true;

	private int panelX;
	private int panelY;
	private int panelWidth;
	private int panelHeight;
	private int innerX;
	private int innerY;
	private int innerWidth;
	private int innerHeight;
	private int sidebarX;
	private int sidebarY;
	private int sidebarWidth;
	private int sidebarHeight;
	private int sidebarHeaderHeight;
	private int categoryHeight;
	private int centerX;
	private int centerY;
	private int centerWidth;
	private int centerHeight;
	private int centerHeaderHeight;
	private int settingsX;
	private int settingsY;
	private int settingsWidth;
	private int settingsHeight;
	private int settingsHeaderHeight;

	private enum PickerTarget {
		NONE,
		SATURATION_VALUE,
		HUE
	}

	private record PickerLayout(int x, int y, int width, int height, int squareX, int squareY,
			int squareSize, int hueX, int hueY, int hueWidth, int hueHeight, int infoX, int infoWidth) {
	}

	public KapyScreen() {
		super(Component.literal(Kapy.NAME));
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - PANEL_MARGIN * 2,
				Math.max(300, Math.round(this.width * 0.77F)));
		this.panelHeight = Math.min(this.height - PANEL_MARGIN * 2,
				Math.max(220, Math.round(this.height * 0.80F)));
		this.panelX = (this.width - this.panelWidth) / 2;
		this.panelY = (this.height - this.panelHeight) / 2;

		this.innerX = this.panelX + PANEL_MARGIN;
		this.innerY = this.panelY + PANEL_MARGIN;
		this.innerWidth = Math.max(1, this.panelWidth - PANEL_MARGIN * 2);
		this.innerHeight = Math.max(1, this.panelHeight - PANEL_MARGIN * 2);

		this.sidebarWidth = Math.max(44, Math.min(Math.round(this.innerWidth * 0.19F),
				Math.max(44, this.innerWidth - 80)));
		this.sidebarX = this.innerX;
		this.sidebarY = this.innerY;
		this.sidebarHeight = this.innerHeight;
		this.centerY = this.innerY;
		this.centerHeight = this.innerHeight;
		this.settingsY = this.innerY;
		this.settingsHeight = this.innerHeight;

		this.sidebarHeaderHeight = Math.min(58, Math.max(43, this.sidebarHeight / 4));
		this.categoryHeight = Math.max(16, Math.min(29,
				(this.sidebarHeight - this.sidebarHeaderHeight - 18 - (this.categories.length - 1) * 3)
						/ this.categories.length));
		this.centerHeaderHeight = Math.max(66, Math.min(82, Math.round(this.centerHeight * 0.34F)));
		this.settingsHeaderHeight = Math.max(62, Math.min(76, Math.round(this.settingsHeight * 0.32F)));
		this.layoutColumns();

		this.moduleScroll = 0.0;
		this.moduleScrollTarget = 0.0;
		this.settingsScroll = 0.0;
		this.settingsScrollTarget = 0.0;
		this.modulesDirty = true;
	}

	/**
	 * The centre column takes the whole workspace until a module is selected.
	 * Configuration is a settings view, not permanent chrome.
	 */
	private void layoutColumns() {
		this.centerX = this.sidebarX + this.sidebarWidth + COLUMN_GAP;
		this.centerY = this.innerY;
		this.centerHeight = this.innerHeight;
		this.centerWidth = Math.max(1, this.innerWidth - this.sidebarWidth - COLUMN_GAP);
		this.settingsY = this.innerY;
		this.settingsHeight = this.innerHeight;

		int available = this.centerWidth;
		if (this.openModule == null || available < 170) {
			this.settingsWidth = 0;
			this.settingsX = this.centerX + this.centerWidth + COLUMN_GAP;
			return;
		}

		int maxSettings = Math.max(0, available - COLUMN_GAP - 70);
		int preferred = Math.max(76, Math.round(this.innerWidth * 0.42F));
		this.settingsWidth = Math.min(preferred, maxSettings);
		if (this.settingsWidth < 60) {
			this.settingsWidth = 0;
			this.settingsX = this.centerX + available + COLUMN_GAP;
			return;
		}

		this.centerWidth = Math.max(1, available - COLUMN_GAP - this.settingsWidth);
		this.settingsX = this.centerX + this.centerWidth + COLUMN_GAP;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// Kapy paints its own backdrop in render().
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.beginFrame();
		long now = System.nanoTime();

		if (this.closing) {
			long elapsed = now - this.closeStartNanos;
			if (elapsed >= CLOSE_NANOS) {
				if (!this.closeDispatched) {
					this.closeDispatched = true;
					this.minecraft.setScreen(null);
				}
				return;
			}
			float fade = 1.0F - Math.min(1.0F, elapsed / (float) CLOSE_NANOS);
			graphics.fillGradient(0, 0, this.width, this.height,
					KapyTheme.withAlpha(0x07080C, Math.round(170.0F * fade)),
					KapyTheme.withAlpha(0x11131A, Math.round(205.0F * fade)));
			return;
		}

		float open = this.easeOut(Math.min(1.0F, (now - this.openStartNanos) / (float) OPEN_NANOS));
		graphics.fillGradient(0, 0, this.width, this.height,
				KapyTheme.withAlpha(0x07080C, Math.round(170.0F * open)),
				KapyTheme.withAlpha(0x11131A, Math.round(205.0F * open)));

		// No slide offset: hit-testing and scissor rectangles must match exactly.
		KapyTheme.panel(graphics, this.panelX, this.panelY, this.panelWidth, this.panelHeight,
				10, KapyTheme.WINDOW, KapyTheme.WINDOW_EDGE);
		graphics.fillGradient(this.panelX + 2, this.panelY + 2, this.panelX + this.panelWidth - 2,
				this.panelY + 25, 0x164D7CFF, 0x00000000);

		this.renderSidebar(graphics, mouseX, mouseY);
		this.renderCenter(graphics, mouseX, mouseY);
		this.renderSettingsPanel(graphics, mouseX, mouseY);

		if (this.editingColor != null) {
			this.renderColorPicker(graphics, mouseX, mouseY);
		}
	}

	private void beginFrame() {
		long now = System.nanoTime();
		if (this.lastFrameNanos != 0L) {
			this.deltaSeconds = Math.min(0.05F, (now - this.lastFrameNanos) / 1_000_000_000.0F);
		}
		this.lastFrameNanos = now;
		this.categoryTransition = Math.min(1.0F, this.categoryTransition + this.deltaSeconds * 7.0F);
		this.settingsReveal = Math.min(1.0F, this.settingsReveal + this.deltaSeconds * 8.0F);
		if (this.modulesDirty) {
			this.refreshModules();
		}
		this.frameSettings = this.openModule == null ? List.of() : this.openModule.visibleSettings();
		if (this.openDropdown != null && !this.frameSettings.contains(this.openDropdown)) {
			this.openDropdown = null;
		}
		this.easeScroll();
	}

	private void setOpenModule(KapyModule module) {
		if (this.openModule == module) {
			return;
		}
		this.openModule = module;
		this.openDropdown = null;
		this.settingsReveal = module == null ? 1.0F : 0.0F;
		this.resetSettingsScroll();
		this.layoutColumns();
	}

	private void refreshModules() {
		this.modulesDirty = false;
		String query = this.searchQuery.trim().toLowerCase(Locale.ROOT);
		if (query.isEmpty()) {
			this.frameModules = Modules.ALL.stream()
					.filter(module -> module.category() == this.selected)
					.toList();
			return;
		}
		this.frameModules = Modules.ALL.stream()
				.filter(module -> module.name().toLowerCase(Locale.ROOT).contains(query)
						|| module.id().toLowerCase(Locale.ROOT).contains(query)
						|| module.description().toLowerCase(Locale.ROOT).contains(query))
				.toList();
	}

	private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
		KapyTheme.panel(graphics, this.sidebarX, this.sidebarY, this.sidebarWidth, this.sidebarHeight,
				7, KapyTheme.SIDEBAR, KapyTheme.SIDEBAR_BORDER);
		graphics.fillGradient(this.sidebarX + 1, this.sidebarY + 1, this.sidebarX + this.sidebarWidth - 1,
				this.sidebarY + 42, 0x10131B24, 0x00000000);

		this.renderLogo(graphics);

		int dividerY = this.sidebarY + this.sidebarHeaderHeight - 7;
		graphics.fill(this.sidebarX + 10, dividerY, this.sidebarX + this.sidebarWidth - 10,
				dividerY + 1, KapyTheme.DIVIDER);

		for (int i = 0; i < this.categories.length; i++) {
			this.renderCategory(graphics, i, mouseX, mouseY);
		}

		String version = "V" + Kapy.version();
		int versionWidth = this.font.width(version);
		int versionY = this.sidebarY + this.sidebarHeight - 14;
		int lastCategoryBottom = this.categoryY(this.categories.length - 1) + this.categoryHeight;
		if (versionY >= lastCategoryBottom + 3 && versionWidth < this.sidebarWidth - 18) {
			graphics.drawString(this.font, version, this.sidebarX + this.sidebarWidth - versionWidth - 10,
					versionY, KapyTheme.TEXT_DIM, false);
		}
	}

	private void renderLogo(GuiGraphics graphics) {
		int logoX = this.sidebarX + 10;
		int logoY = this.sidebarY + 10;
		int logoWidth = Math.min(82, this.sidebarWidth - 20);
		if (logoWidth < 10) {
			return;
		}
		int logoHeight = Math.max(1, Math.round(logoWidth * 30.0F / 84.0F));
		graphics.blit(RenderPipelines.GUI_TEXTURED, Kapy.id("textures/gui/logo.png"),
				logoX, logoY, 0.0F, 0.0F, logoWidth, logoHeight, 84, 30);
	}

	private void renderCategory(GuiGraphics graphics, int index, int mouseX, int mouseY) {
		KapyCategory category = this.categories[index];
		int x = this.sidebarX + 6;
		int y = this.categoryY(index);
		int width = this.sidebarWidth - 12;
		boolean hovered = this.isOver(mouseX, mouseY, x, y, width, this.categoryHeight);
		boolean active = category == this.selected && this.searchQuery.isBlank();
		float hover = this.animation("category:" + index, hovered, 16.0F);

		if (active) {
			KapyTheme.roundedRect(graphics, x, y, width, this.categoryHeight, 5, KapyTheme.CARD_SELECTED);
			KapyTheme.accentBar(graphics, x + 3, y + 4, this.categoryHeight - 8, KapyTheme.ACCENT);
		} else if (hover > 0.01F) {
			KapyTheme.roundedRect(graphics, x, y, width, this.categoryHeight, 5,
					KapyTheme.blend(KapyTheme.SIDEBAR, KapyTheme.CARD_HOVER, hover));
		}

		int iconColor = active ? KapyTheme.ACCENT_HOVER : KapyTheme.blend(KapyTheme.TEXT_DIM, KapyTheme.TEXT_MUTED, hover);
		int textColor = active ? KapyTheme.TEXT : KapyTheme.blend(KapyTheme.TEXT_MUTED, KapyTheme.TEXT, hover);
		int iconSize = Math.max(10, this.categoryHeight - 10);
		int iconY = y + (this.categoryHeight - iconSize) / 2;
		KapyIcons.draw(graphics, category, x + 10, iconY, iconSize, iconColor);
		graphics.drawString(this.font, KapyTheme.fit(this.font, category.displayName(), width - 34),
				x + 28, y + (this.categoryHeight - 8) / 2, textColor, false);
	}

	private int categoryY(int index) {
		return this.sidebarY + this.sidebarHeaderHeight + index * (this.categoryHeight + 3);
	}

	private void renderCenter(GuiGraphics graphics, int mouseX, int mouseY) {
		KapyTheme.panel(graphics, this.centerX, this.centerY, this.centerWidth, this.centerHeight,
				7, KapyTheme.PANEL, KapyTheme.PANEL_BORDER);
		this.renderCenterHeader(graphics, mouseX, mouseY);
		this.renderModuleList(graphics, mouseX, mouseY);
	}

	private void renderCenterHeader(GuiGraphics graphics, int mouseX, int mouseY) {
		boolean search = !this.searchQuery.isBlank();
		String title = search ? "SEARCH" : this.selected.displayName().toUpperCase(Locale.ROOT);
		String description = search
				? this.visibleModules().size() + " modules across every category"
				: this.selected.description();
		boolean hud = !search && this.selected == KapyCategory.HUD;
		int titleMax = this.centerWidth - 20 - (hud && this.centerWidth >= 70 ? 55 : 0);
		KapyTheme.scaledTrackedText(graphics, this.font, KapyTheme.fit(this.font, title, Math.max(18, titleMax)),
				this.centerX + 10, this.centerY + 12, 1.1F, KapyTheme.TEXT, 1);
		graphics.drawString(this.font, KapyTheme.fit(this.font, description, this.centerWidth - 20),
				this.centerX + 10, this.centerY + 28, KapyTheme.TEXT_MUTED, false);

		if (hud && this.centerWidth >= 70) {
			int buttonX = this.centerX + this.centerWidth - 53;
			int buttonY = this.centerY + 10;
			boolean hover = this.isOver(mouseX, mouseY, buttonX, buttonY, 43, 16);
			KapyTheme.roundedRect(graphics, buttonX, buttonY, 43, 16, 4,
					hover ? KapyTheme.ACCENT : KapyTheme.ACCENT_SOFT);
			graphics.drawString(this.font, "EDIT HUD", buttonX + 6, buttonY + 4,
					hover ? 0xFFFFFFFF : KapyTheme.ACCENT_HOVER, false);
		}

		this.renderSearchField(graphics, mouseX, mouseY);
	}

	private void renderSearchField(GuiGraphics graphics, int mouseX, int mouseY) {
		int fieldY = this.centerY + this.centerHeaderHeight - 26;
		boolean hover = this.isOver(mouseX, mouseY, this.searchFieldX(), fieldY, this.searchFieldWidth(), 18);
		int border = this.searchFocused ? KapyTheme.ACCENT : hover ? KapyTheme.CARD_HOVER : KapyTheme.DIVIDER;
		KapyTheme.roundedRect(graphics, this.searchFieldX(), fieldY, this.searchFieldWidth(), 18, 4,
				this.searchFocused ? 0xFF151A27 : 0xFF15161D);
		graphics.renderOutline(this.searchFieldX(), fieldY, this.searchFieldWidth(), 18, border);

		int iconColor = this.searchFocused ? KapyTheme.ACCENT_HOVER : KapyTheme.TEXT_DIM;
		this.drawSearchIcon(graphics, this.searchFieldX() + 6, fieldY + 6, iconColor);

		String text = this.searchQuery.isEmpty() ? "Search modules..." : this.searchQuery;
		int textColor = this.searchQuery.isEmpty() ? KapyTheme.TEXT_DIM : KapyTheme.TEXT;
		int textX = this.searchFieldX() + 19;
		int textWidth = this.searchFieldWidth() - 29;
		String fitted = KapyTheme.fit(this.font, text, textWidth);
		graphics.drawString(this.font, fitted, textX, fieldY + 5, textColor, false);
		if (this.searchFocused) {
			int cursorX = textX + this.font.width(fitted);
			if (cursorX < textX + textWidth) {
				graphics.fill(cursorX, fieldY + 4, cursorX + 1, fieldY + 14, KapyTheme.ACCENT_HOVER);
			}
		}

		if (!this.searchQuery.isEmpty()) {
			int clearX = this.searchFieldX() + this.searchFieldWidth() - 15;
			boolean clearHover = this.isOver(mouseX, mouseY, clearX - 2, fieldY + 2, 14, 14);
			graphics.drawString(this.font, "x", clearX, fieldY + 5,
					clearHover ? KapyTheme.TEXT : KapyTheme.TEXT_DIM, false);
		}
	}

	private void drawSearchIcon(GuiGraphics graphics, int x, int y, int color) {
		graphics.renderOutline(x, y, 7, 7, color);
		graphics.fill(x + 6, y + 6, x + 10, y + 7, color);
		graphics.fill(x + 7, y + 7, x + 9, y + 8, color);
	}

	private void renderModuleList(GuiGraphics graphics, int mouseX, int mouseY) {
		List<KapyModule> modules = this.visibleModules();
		int top = this.moduleListTop();
		int bottom = this.moduleListBottom();
		if (bottom <= top) {
			return;
		}

		if (modules.isEmpty()) {
			int cardY = top + 8;
			int cardWidth = Math.max(1, this.centerWidth - 16);
			KapyTheme.roundedRect(graphics, this.centerX + 8, cardY, cardWidth, 54, 7, KapyTheme.CARD);
			KapyTheme.diamond(graphics, this.centerX + this.centerWidth / 2, cardY + 17, 10, KapyTheme.TEXT_DIM);
			graphics.drawCenteredString(this.font,
					KapyTheme.fit(this.font, this.searchQuery.isBlank() ? "NO MODULES" : "NO MATCHES",
							Math.max(1, cardWidth - 12)),
					this.centerX + this.centerWidth / 2, cardY + 29, KapyTheme.TEXT_MUTED);
			graphics.drawCenteredString(this.font,
					KapyTheme.fit(this.font, this.searchQuery.isBlank() ? "This category is empty."
							: "Try a different name.", Math.max(1, cardWidth - 12)),
					this.centerX + this.centerWidth / 2, cardY + 40, KapyTheme.TEXT_DIM);
			return;
		}

		graphics.enableScissor(this.centerX + 1, top, this.centerX + this.centerWidth - 1, bottom);
		for (int i = 0; i < modules.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + CARD_HEIGHT < top || y > bottom) {
				continue;
			}
			this.renderModuleCard(graphics, modules.get(i), i, y, mouseX, mouseY);
		}
		graphics.disableScissor();
		this.renderScrollbar(graphics, this.centerX + this.centerWidth - 3, top, bottom,
				this.moduleContentHeight(), this.moduleScroll);
	}

	private void renderModuleCard(GuiGraphics graphics, KapyModule module, int index, int y,
			int mouseX, int mouseY) {
		int x = this.centerX + 8;
		int width = this.centerWidth - 16;
		boolean hovered = this.isOver(mouseX, mouseY, x, y, width, CARD_HEIGHT)
				&& mouseY >= this.moduleListTop() && mouseY < this.moduleListBottom();
		boolean selectedModule = module == this.openModule;
		float hover = this.animation("module:" + module.id(), hovered, 15.0F);
		float toggle = this.animateToggle("module-toggle:" + module.id(), module.isEnabled());

		int fill = selectedModule
				? KapyTheme.CARD_SELECTED
				: KapyTheme.blend(KapyTheme.CARD, KapyTheme.CARD_HOVER, hover);
		if (selectedModule) {
			graphics.fillGradient(x, y, x + width, y + CARD_HEIGHT, 0x264D7CFF, 0x00191A22);
		}
		KapyTheme.roundedRect(graphics, x, y, width, CARD_HEIGHT, 7, fill);
		if (selectedModule) {
			graphics.renderOutline(x, y, width, CARD_HEIGHT, KapyTheme.ACCENT);
			KapyTheme.accentBar(graphics, x + 3, y + 8, CARD_HEIGHT - 16, KapyTheme.ACCENT);
		}

		int iconSize = 16;
		KapyIcons.draw(graphics, module.category(), x + 10, y + 10, iconSize,
				selectedModule ? KapyTheme.ACCENT_HOVER : KapyTheme.TEXT_DIM);
		int textX = x + 31;
		boolean showToggle = width >= 96;
		int textWidth = Math.max(18, width - 45 - (showToggle ? TOGGLE_WIDTH : 0));
		graphics.drawString(this.font, KapyTheme.fit(this.font, module.name(), textWidth),
				textX, y + 9, KapyTheme.TEXT, false);
		graphics.drawString(this.font, KapyTheme.fit(this.font, module.description(), Math.max(18, textWidth - 2)),
				textX, y + 23, KapyTheme.TEXT_MUTED, false);
		if (!this.searchQuery.isBlank()) {
			graphics.drawString(this.font, KapyTheme.fit(this.font,
					module.category().displayName().toUpperCase(Locale.ROOT), textWidth),
					textX, y + 38, KapyTheme.ACCENT_HOVER, false);
		} else if (module.settings().isEmpty()) {
			graphics.drawString(this.font, KapyTheme.fit(this.font, "NO SETTINGS", textWidth),
					textX, y + 38, KapyTheme.TEXT_DIM, false);
		} else {
			graphics.drawString(this.font, KapyTheme.fit(this.font,
					module.visibleSettingCount() + " SETTINGS", textWidth),
					textX, y + 38, KapyTheme.TEXT_DIM, false);
		}

		if (showToggle) {
			this.drawToggle(graphics, x + width - TOGGLE_WIDTH - 10, y + 19, toggle);
		}
	}

	private void renderSettingsPanel(GuiGraphics graphics, int mouseX, int mouseY) {
		// Configuration is a settings mode: no module selected, no right panel.
		if (this.openModule == null || this.settingsWidth <= 0) {
			return;
		}
		KapyTheme.panel(graphics, this.settingsX, this.settingsY, this.settingsWidth, this.settingsHeight,
				7, KapyTheme.PANEL, KapyTheme.PANEL_BORDER);
		this.renderSettingsHeader(graphics, mouseX, mouseY);

		List<Setting<?>> settings = this.frameSettings;
		int top = this.settingsListTop();
		int bottom = this.settingsListBottom();
		if (bottom <= top) {
			return;
		}

		if (settings.isEmpty()) {
			graphics.drawString(this.font,
					KapyTheme.fit(this.font, "No visible settings.", Math.max(1, this.settingsWidth - 20)),
					this.settingsX + 10, top + 12, KapyTheme.TEXT_MUTED, false);
			return;
		}

		graphics.enableScissor(this.settingsX + 1, top, this.settingsX + this.settingsWidth - 1, bottom);
		for (int i = 0; i < settings.size(); i++) {
			int y = this.settingRowY(i);
			int height = this.settingRowHeight(settings.get(i));
			if (y + height < top || y > bottom) {
				continue;
			}
			this.renderSettingRow(graphics, settings.get(i), i, y, mouseX, mouseY);
		}
		graphics.disableScissor();
		this.renderScrollbar(graphics, this.settingsX + this.settingsWidth - 3, top, bottom,
				this.settingsContentHeight(), this.settingsScroll);
	}

	private void renderSettingsHeader(GuiGraphics graphics, int mouseX, int mouseY) {
		if (this.openModule == null) {
			return;
		}

		int x = this.settingsX + 10;
		boolean showToggle = this.settingsWidth >= 100;
		int maxName = Math.max(10, this.settingsWidth - 20 - (showToggle ? TOGGLE_WIDTH + 8 : 0));
		graphics.drawString(this.font, KapyTheme.fit(this.font, this.openModule.name(), maxName),
				x, this.settingsY + 12, KapyTheme.TEXT, false);
		if (showToggle) {
			float toggle = this.animateToggle("module-toggle:" + this.openModule.id(), this.openModule.isEnabled());
			this.drawToggle(graphics, this.settingsX + this.settingsWidth - TOGGLE_WIDTH - 10,
					this.settingsY + 10, toggle);
		}

		String category = this.openModule.category().displayName().toUpperCase(Locale.ROOT);
		int categoryWidth = this.font.width(category);
		int descriptionWidth = Math.max(10, this.settingsWidth - 20 - categoryWidth - 8);
		graphics.drawString(this.font, KapyTheme.fit(this.font, this.openModule.description(), descriptionWidth),
				x, this.settingsY + 27, KapyTheme.TEXT_MUTED, false);
		graphics.fill(x, this.settingsY + 41, this.settingsX + this.settingsWidth - 10,
				this.settingsY + 42, KapyTheme.DIVIDER);
		graphics.drawString(this.font, this.openModule.isEnabled() ? "ACTIVE" : "INACTIVE",
				x, this.settingsY + 48, this.openModule.isEnabled() ? KapyTheme.ACCENT_HOVER : KapyTheme.TEXT_DIM,
				false);
		if (categoryWidth + this.font.width(this.openModule.isEnabled() ? "ACTIVE" : "INACTIVE") + 20
				<= this.settingsWidth) {
			graphics.drawString(this.font, category,
					this.settingsX + this.settingsWidth - 10 - categoryWidth,
					this.settingsY + 48, KapyTheme.TEXT_DIM, false);
		}
	}

	private void renderSettingRow(GuiGraphics graphics, Setting<?> setting, int index, int y,
			int mouseX, int mouseY) {
		int x = this.settingsRowX();
		int width = this.settingsRowWidth();
		int height = this.settingRowHeight(setting);
		boolean hovered = this.isOver(mouseX, mouseY, x, y, width, height)
				&& mouseY >= this.settingsListTop() && mouseY < this.settingsListBottom();
		float hover = this.animation("setting:" + this.openModule.id() + ":" + setting.id(), hovered, 14.0F);

		int fill = KapyTheme.blend(KapyTheme.CARD, KapyTheme.CARD_HOVER, hover);
		KapyTheme.roundedRect(graphics, x, y, width, height, 5, fill);
		graphics.fill(x + 7, y + height - 1, x + width - 7, y + height, KapyTheme.DIVIDER);

		int labelColor = KapyTheme.TEXT;
		int pad = 8;
		int labelWidth = Math.max(1, width - pad * 2);
		if (setting instanceof BooleanSetting bool) {
			graphics.drawString(this.font, KapyTheme.fit(this.font, bool.name(),
					Math.max(1, labelWidth - TOGGLE_WIDTH - 8)), x + pad, y + 7, labelColor, false);
			graphics.drawString(this.font,
					KapyTheme.fit(this.font, bool.value() ? "Enabled" : "Disabled",
							Math.max(1, labelWidth - TOGGLE_WIDTH - 8)),
					x + pad, y + 20,
					bool.value() ? KapyTheme.ACCENT_HOVER : KapyTheme.TEXT_DIM, false);
			this.drawToggle(graphics, x + width - TOGGLE_WIDTH - pad, y + 11,
					this.animateToggle("setting-toggle:" + this.openModule.id() + ":" + bool.id(), bool.value()));
		} else if (setting instanceof NumberSetting number) {
			String value = this.formatNumber(number);
			int valueWidth = this.font.width(value);
			graphics.drawString(this.font, KapyTheme.fit(this.font, number.name(),
					Math.max(1, labelWidth - valueWidth - 6)), x + pad, y + 7, labelColor, false);
			graphics.drawString(this.font, value, x + width - pad - valueWidth, y + 7,
					KapyTheme.ACCENT_HOVER, false);
			int trackX = x + pad;
			int trackY = y + 28;
			int trackWidth = Math.max(1, width - pad * 2);
			this.drawSlider(graphics, trackX, trackY, trackWidth, number);
		} else if (setting instanceof ColorSetting color) {
			int swatchSize = 20;
			int swatchX = x + width - swatchSize - pad;
			int textWidth = Math.max(1, swatchX - (x + pad) - 6);
			graphics.drawString(this.font, KapyTheme.fit(this.font, color.name(), textWidth),
					x + pad, y + 7, labelColor, false);
			graphics.drawString(this.font, KapyTheme.fit(this.font, this.hex(color.value()), textWidth),
					x + pad, y + 21, KapyTheme.TEXT_MUTED, false);
			KapyTheme.roundedRect(graphics, swatchX, y + 10, swatchSize, swatchSize, 4, KapyTheme.CARD_BORDER);
			KapyTheme.roundedRect(graphics, swatchX + 1, y + 11, swatchSize - 2, swatchSize - 2, 3,
					color.value());
		} else if (setting instanceof EnumSetting<?> choice) {
			graphics.drawString(this.font, KapyTheme.fit(this.font, choice.name(), labelWidth),
					x + pad, y + 7, labelColor, false);
			this.renderEnumControl(graphics, choice, x + pad, y + 19, width - pad * 2, y, mouseX, mouseY);
		} else if (setting instanceof TextSetting text) {
			graphics.drawString(this.font, KapyTheme.fit(this.font, text.name(), labelWidth),
					x + pad, y + 6, labelColor, false);
			boolean editing = this.editingText == text;
			this.drawTextField(graphics, x + pad, y + 20, width - pad * 2, 16,
					editing ? text.value() + "_" : text.value(),
					editing ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, editing);
		} else if (setting instanceof NameListSetting names) {
			this.renderNameList(graphics, names, x, y, width, height, mouseX, mouseY);
		} else if (setting instanceof ButtonSetting button) {
			int buttonX = x + pad;
			int buttonY = y + 9;
			int buttonWidth = width - pad * 2;
			boolean buttonHover = hovered;
			KapyTheme.roundedRect(graphics, buttonX, buttonY, buttonWidth, 20, 4,
					buttonHover ? KapyTheme.ACCENT : KapyTheme.ACCENT_SOFT);
			graphics.drawCenteredString(this.font,
					KapyTheme.fit(this.font, button.name(), Math.max(1, buttonWidth - 8)),
					buttonX + buttonWidth / 2, buttonY + 6,
					buttonHover ? 0xFFFFFFFF : KapyTheme.ACCENT_HOVER);
		}
	}

	private void renderEnumControl(GuiGraphics graphics, EnumSetting<?> setting, int x, int y, int width,
			int rowY, int mouseX, int mouseY) {
		boolean open = this.openDropdown == setting;
		boolean hover = this.isOver(mouseX, mouseY, x, y, width, 15);
		KapyTheme.roundedRect(graphics, x, y, width, 15, 4,
				hover ? KapyTheme.CARD_HOVER : 0xFF151720);
		graphics.renderOutline(x, y, width, 15, open ? KapyTheme.ACCENT : KapyTheme.DIVIDER);
		String value = this.enumLabel(setting, setting.value());
		graphics.drawString(this.font, KapyTheme.fit(this.font, value, width - 17), x + 6, y + 4,
				open ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, false);
		this.drawChevron(graphics, x + width - 11, y + 6, open, KapyTheme.TEXT_MUTED);

		if (!open) {
			return;
		}

		float progress = this.dropdownAnimation(setting);
		int optionsTop = rowY + 37;
		Enum<?>[] values = setting.values();
		int panelHeight = values.length * 16 + 4;
		graphics.fill(x, optionsTop - Math.round((1.0F - progress) * 4.0F), x + width,
				optionsTop + panelHeight, KapyTheme.withAlpha(0xFF101218, Math.round(235 * progress)));
		for (int i = 0; i < values.length; i++) {
			int optionY = optionsTop + 2 + i * 16;
			boolean optionHover = this.isOver(mouseX, mouseY, x, optionY, width, 16);
			if (optionHover) {
				KapyTheme.roundedRect(graphics, x + 2, optionY, width - 4, 15, 3,
						KapyTheme.withAlpha(KapyTheme.ACCENT, Math.round(55 * progress)));
			}
			boolean active = values[i] == setting.value();
			graphics.drawString(this.font, KapyTheme.fit(this.font, this.enumLabel(setting, values[i]), width - 12),
					x + 7, optionY + 4, active ? KapyTheme.ACCENT_HOVER : KapyTheme.TEXT_MUTED,
					false);
		}
	}

	private void renderNameList(GuiGraphics graphics, NameListSetting setting, int x, int y, int width,
			int height, int mouseX, int mouseY) {
		int pad = 8;
		String counter = setting.names().size() + "/" + setting.limit();
		int counterWidth = this.font.width(counter);
		graphics.drawString(this.font, KapyTheme.fit(this.font, setting.name(),
				Math.max(1, width - pad * 2 - counterWidth - 6)), x + pad, y + 6, KapyTheme.TEXT, false);
		graphics.drawString(this.font, counter, x + width - pad - counterWidth, y + 6,
				KapyTheme.TEXT_DIM, false);

		int chipX = x + pad;
		int chipY = y + 19;
		int available = width - pad * 2;
		for (String name : setting.names()) {
			int chipWidth = this.nameChipWidth(name);
			if (chipX > x + pad && chipX + chipWidth > x + pad + available) {
				chipX = x + pad;
				chipY += 14;
			}
			boolean hover = this.isOver(mouseX, mouseY, chipX, chipY, chipWidth, 12);
			KapyTheme.roundedRect(graphics, chipX, chipY, chipWidth, 12, 3,
					hover ? 0x33FF6B7D : 0xFF1D1F29);
			graphics.drawString(this.font, KapyTheme.fit(this.font, name, Math.max(1, chipWidth - 8)),
					chipX + 4, chipY + 2, hover ? KapyTheme.DANGER : KapyTheme.TEXT_MUTED, false);
			chipX += chipWidth + 4;
		}

		boolean editing = this.editingNames == setting;
		int fieldY = y + 20 + this.chipRows(setting) * 14;
		this.drawTextField(graphics, x + pad, fieldY, available, 15,
				editing ? this.nameBuffer + "_" : "Add name...",
				editing ? KapyTheme.TEXT : KapyTheme.TEXT_DIM, editing);
	}

	private void drawTextField(GuiGraphics graphics, int x, int y, int width, int height, String text,
			int color, boolean focused) {
		KapyTheme.roundedRect(graphics, x, y, width, height, 3,
				focused ? 0xFF151A27 : 0xFF151720);
		if (focused) {
			graphics.renderOutline(x, y, width, height, KapyTheme.ACCENT);
		}
		graphics.drawString(this.font, KapyTheme.fit(this.font, text, width - 10), x + 5, y + 4, color, false);
	}

	private void drawSlider(GuiGraphics graphics, int x, int y, int width, NumberSetting setting) {
		graphics.fill(x, y, x + width, y + 4, 0xFF252733);
		double progress = (setting.value() - setting.min()) / (setting.max() - setting.min());
		progress = Math.max(0.0, Math.min(1.0, progress));
		int filled = (int) Math.round(width * progress);
		KapyTheme.roundedRect(graphics, x, y, Math.max(1, filled), 4, 2, KapyTheme.ACCENT);
		int knobX = Math.max(x, Math.min(x + width - 7, x + filled - 3));
		KapyTheme.roundedRect(graphics, knobX, y - 3, 7, 10, 3, KapyTheme.ACCENT_HOVER);
		graphics.renderOutline(knobX, y - 3, 7, 10, 0xFF8EA8FF);
	}

	private void drawToggle(GuiGraphics graphics, int x, int y, float progress) {
		int background = KapyTheme.blend(KapyTheme.TOGGLE_OFF, KapyTheme.ACCENT, progress);
		KapyTheme.roundedRect(graphics, x, y, TOGGLE_WIDTH, TOGGLE_HEIGHT, TOGGLE_HEIGHT / 2, background);
		int knobSize = TOGGLE_HEIGHT - 4;
		int travel = TOGGLE_WIDTH - knobSize - 4;
		int knobX = x + 2 + Math.round(travel * progress);
		KapyTheme.roundedRect(graphics, knobX, y + 2, knobSize, knobSize, knobSize / 2,
				KapyTheme.blend(0xFF9295A5, 0xFFFFFFFF, progress));
	}

	private void drawChevron(GuiGraphics graphics, int x, int y, boolean open, int color) {
		if (open) {
			graphics.fill(x, y + 1, x + 5, y + 2, color);
			graphics.fill(x + 1, y, x + 4, y + 1, color);
		} else {
			graphics.fill(x, y, x + 5, y + 1, color);
			graphics.fill(x + 1, y + 1, x + 4, y + 2, color);
		}
	}

	private void renderScrollbar(GuiGraphics graphics, int x, int top, int bottom, int contentHeight, double scroll) {
		int viewport = bottom - top;
		if (viewport <= 0 || contentHeight <= viewport) {
			return;
		}
		int max = contentHeight - viewport;
		int thumbHeight = Math.max(10, Math.round(viewport * (viewport / (float) contentHeight)));
		int travel = viewport - thumbHeight;
		int thumbY = top + Math.round(travel * (float) (scroll / Math.max(1.0, max)));
		graphics.fill(x, top, x + 2, bottom, 0x334D7CFF);
		KapyTheme.roundedRect(graphics, x, thumbY, 2, thumbHeight, 1, KapyTheme.ACCENT);
	}

	private void renderColorPicker(GuiGraphics graphics, int mouseX, int mouseY) {
		if (this.editingColor == null) {
			return;
		}

		PickerLayout layout = this.pickerLayout();
		float progress = this.animation("picker", true, 18.0F);
		graphics.fill(0, 0, this.width, this.height,
				KapyTheme.withAlpha(0x05070C, Math.round(205 * progress)));
		KapyTheme.panel(graphics, layout.x(), layout.y(), layout.width(), layout.height(), 9,
				KapyTheme.PANEL, KapyTheme.ACCENT_DARK);

		KapyTheme.trackedText(graphics, this.font, "COLOR PICKER", layout.x() + 14, layout.y() + 12,
				KapyTheme.TEXT, 1);
		String moduleName = this.openModule == null ? "" : "  /  " + this.openModule.name();
		graphics.drawString(this.font, KapyTheme.fit(this.font,
						this.editingColor.name() + moduleName, layout.width() - 82),
				layout.x() + 14, layout.y() + 26, KapyTheme.TEXT_MUTED, false);
		int doneX = layout.x() + layout.width() - 46;
		boolean doneHover = this.isOver(mouseX, mouseY, doneX, layout.y() + 10, 36, 17);
		KapyTheme.roundedRect(graphics, doneX, layout.y() + 10, 36, 17, 4,
				doneHover ? KapyTheme.ACCENT : KapyTheme.ACCENT_SOFT);
		graphics.drawString(this.font, "DONE", doneX + 8, layout.y() + 15,
				doneHover ? 0xFFFFFFFF : KapyTheme.ACCENT_HOVER, false);

		this.renderSaturationValue(graphics, layout);
		this.renderHue(graphics, layout);
		this.renderColorInfo(graphics, layout, mouseX, mouseY);
	}

	private PickerLayout pickerLayout() {
		int width = Math.min(this.width - 24, Math.max(276, this.panelWidth + 12));
		int height = Math.min(this.height - 24, Math.max(196, this.panelHeight + 4));
		int x = (this.width - width) / 2;
		int y = (this.height - height) / 2;
		int squareSize = Math.max(54, Math.min(height - 74, Math.round(width * 0.40F)));
		int squareX = x + 14;
		int squareY = y + 43;
		int hueX = squareX + squareSize + 8;
		int hueY = squareY;
		int hueWidth = 12;
		int infoX = hueX + hueWidth + 14;
		int infoWidth = x + width - 14 - infoX;
		return new PickerLayout(x, y, width, height, squareX, squareY, squareSize,
				hueX, hueY, hueWidth, squareSize, infoX, Math.max(48, infoWidth));
	}

	private void renderSaturationValue(GuiGraphics graphics, PickerLayout layout) {
		float[] hsv = rgbToHsv(this.editingColor.value());
		int strips = 64;
		for (int i = 0; i < strips; i++) {
			float saturation = i / (float) (strips - 1);
			int top = hsvToRgb(this.pickerHue, saturation, 1.0F);
			int x0 = layout.squareX() + i * layout.squareSize() / strips;
			int x1 = layout.squareX() + (i + 1) * layout.squareSize() / strips;
			graphics.fillGradient(x0, layout.squareY(), Math.max(x0 + 1, x1),
					layout.squareY() + layout.squareSize(), top, 0xFF000000);
		}
		graphics.renderOutline(layout.squareX() - 1, layout.squareY() - 1,
				layout.squareSize() + 2, layout.squareSize() + 2, KapyTheme.CARD_BORDER);
		int markerX = layout.squareX() + Math.round(hsv[1] * layout.squareSize());
		int markerY = layout.squareY() + Math.round((1.0F - hsv[2]) * layout.squareSize());
		this.drawPickerMarker(graphics, markerX, markerY);
	}

	private void renderHue(GuiGraphics graphics, PickerLayout layout) {
		int strips = 64;
		for (int i = 0; i < strips; i++) {
			int y0 = layout.hueY() + i * layout.hueHeight() / strips;
			int y1 = layout.hueY() + (i + 1) * layout.hueHeight() / strips;
			graphics.fill(layout.hueX(), y0, layout.hueX() + layout.hueWidth(), Math.max(y0 + 1, y1),
					hsvToRgb(i / (float) strips, 1.0F, 1.0F));
		}
		graphics.renderOutline(layout.hueX() - 1, layout.hueY() - 1,
				layout.hueWidth() + 2, layout.hueHeight() + 2, KapyTheme.CARD_BORDER);
		int markerY = layout.hueY() + Math.round(this.pickerHue * layout.hueHeight());
		graphics.fill(layout.hueX() - 2, markerY - 1, layout.hueX() + layout.hueWidth() + 2,
				markerY + 1, 0xFFFFFFFF);
	}

	private void renderColorInfo(GuiGraphics graphics, PickerLayout layout, int mouseX, int mouseY) {
		int x = layout.infoX();
		int width = layout.infoWidth();
		int y = layout.squareY();
		int swatchWidth = Math.min(48, width);
		KapyTheme.roundedRect(graphics, x, y, swatchWidth, 20, 4, KapyTheme.CARD_BORDER);
		KapyTheme.roundedRect(graphics, x + 1, y + 1, swatchWidth - 2, 18, 3,
				this.editingColor.value());

		int hexY = y + 27;
		this.drawTextField(graphics, x, hexY, width, 16,
				this.editingHex ? this.hexBuffer + "_" : this.hex(this.editingColor.value()),
				this.editingHex ? KapyTheme.TEXT : KapyTheme.TEXT_MUTED, this.editingHex);

		int channelStart = hexY + 24;
		int rgb = this.editingColor.value();
		for (int channel = 0; channel < 3; channel++) {
			int rowY = channelStart + channel * 23;
			String label = channel == 0 ? "R" : channel == 1 ? "G" : "B";
			int value = channel == 0 ? ARGB.red(rgb) : channel == 1 ? ARGB.green(rgb) : ARGB.blue(rgb);
			graphics.drawString(this.font, label, x, rowY, KapyTheme.TEXT_MUTED, false);
			String number = String.valueOf(value);
			graphics.drawString(this.font, number, x + width - this.font.width(number), rowY,
					KapyTheme.TEXT_DIM, false);
			int trackY = rowY + 10;
			for (int i = 0; i < 28; i++) {
				int stripX0 = x + i * width / 28;
				int stripX1 = x + (i + 1) * width / 28;
				int stripValue = Math.round(255 * i / 27.0F);
				graphics.fill(stripX0, trackY, Math.max(stripX0 + 1, stripX1), trackY + 4,
						channelColor(rgb, channel, stripValue));
			}
			graphics.renderOutline(x, trackY - 1, width, 6, KapyTheme.CARD_BORDER);
			int knobX = x + Math.round(value / 255.0F * width);
			KapyTheme.roundedRect(graphics, knobX - 2, trackY - 3, 4, 10, 2, KapyTheme.TEXT);
		}

		int presetY = channelStart + 3 * 23 + 4;
		int presetColumns = Math.max(1, width / 17);
		if (presetY + 14 < layout.y() + layout.height() - 12) {
			for (int i = 0; i < PRESETS.length; i++) {
				int column = i % presetColumns;
				int row = i / presetColumns;
				int presetX = x + column * 17;
				int presetRow = presetY + row * 17;
				if (presetX + 14 > x + width || presetRow + 14 > layout.y() + layout.height() - 4) {
					break;
				}
				KapyTheme.roundedRect(graphics, presetX, presetRow, 14, 14, 3, KapyTheme.CARD_BORDER);
				KapyTheme.roundedRect(graphics, presetX + 1, presetRow + 1, 12, 12, 2, PRESETS[i]);
			}
		}
	}

	private void drawPickerMarker(GuiGraphics graphics, int x, int y) {
		graphics.renderOutline(x - 4, y - 4, 9, 9, 0xFF000000);
		graphics.renderOutline(x - 3, y - 3, 7, 7, 0xFFFFFFFF);
		graphics.fill(x - 1, y - 6, x + 1, y - 3, 0xFFFFFFFF);
		graphics.fill(x - 1, y + 4, x + 1, y + 7, 0xFFFFFFFF);
		graphics.fill(x - 6, y - 1, x - 3, y + 1, 0xFFFFFFFF);
		graphics.fill(x + 4, y - 1, x + 7, y + 1, 0xFFFFFFFF);
	}

	private List<KapyModule> visibleModules() {
		if (this.modulesDirty) {
			this.refreshModules();
		}
		return this.frameModules;
	}

	private int moduleListTop() {
		return this.centerY + this.centerHeaderHeight;
	}

	private int moduleListBottom() {
		return this.centerY + this.centerHeight - 10;
	}

	private int moduleContentHeight() {
		int count = this.visibleModules().size();
		return count == 0 ? 0 : count * (CARD_HEIGHT + CARD_GAP) - CARD_GAP;
	}

	private int moduleRowY(int index) {
		// The category reveal shifts the rows themselves, so the draw and the hit
		// test always agree while the list slides into place.
		int reveal = Math.round((1.0F - this.categoryTransition) * 5.0F);
		return this.moduleListTop() - (int) this.moduleScroll + index * (CARD_HEIGHT + CARD_GAP) + reveal;
	}

	private double maxModuleScroll() {
		return Math.max(0, this.moduleContentHeight() - (this.moduleListBottom() - this.moduleListTop()));
	}

	private int settingsRowX() {
		return this.settingsX + 8;
	}

	private int settingsRowWidth() {
		return Math.max(48, this.settingsWidth - 16);
	}

	private int settingsListTop() {
		return this.settingsY + this.settingsHeaderHeight;
	}

	private int settingsListBottom() {
		return this.settingsY + this.settingsHeight - 9;
	}

	private int settingsContentHeight() {
		if (this.openModule == null) {
			return 0;
		}
		int height = 0;
		for (Setting<?> setting : this.frameSettings) {
			height += this.settingRowHeight(setting) + SETTING_GAP;
		}
		return Math.max(0, height - SETTING_GAP);
	}

	private int settingRowY(int index) {
		int y = this.settingsListTop() - (int) this.settingsScroll
				+ Math.round((1.0F - this.easeOut(this.settingsReveal)) * 4.0F);
		for (int i = 0; i < index && i < this.frameSettings.size(); i++) {
			y += this.settingRowHeight(this.frameSettings.get(i)) + SETTING_GAP;
		}
		return y;
	}

	private double maxSettingsScroll() {
		return Math.max(0, this.settingsContentHeight() - (this.settingsListBottom() - this.settingsListTop()));
	}

	private int settingRowHeight(Setting<?> setting) {
		if (setting instanceof NameListSetting names) {
			return 37 + this.chipRows(names) * 14;
		}
		if (setting instanceof EnumSetting<?> choice && this.openDropdown == choice) {
			return 44 + choice.values().length * 16;
		}
		if (setting instanceof TextSetting) {
			return 44;
		}
		if (setting instanceof NumberSetting) {
			return 40;
		}
		return 38;
	}

	private int nameChipWidth(String name) {
		int available = Math.max(20, this.settingsRowWidth() - 16);
		return Math.min(available, this.font.width(name) + 13);
	}

	private int chipRows(NameListSetting setting) {
		int available = Math.max(20, this.settingsRowWidth() - 16);
		int rows = 1;
		int width = 0;
		for (String name : setting.names()) {
			int chip = this.nameChipWidth(name) + 4;
			if (width > 0 && width + chip > available) {
				rows++;
				width = 0;
			}
			width += chip;
		}
		return rows;
	}

	private String chipAt(NameListSetting setting, int rowY, double mouseX, double mouseY) {
		int x = this.settingsRowX() + 8;
		int available = this.settingsRowWidth() - 16;
		int chipX = x;
		int chipY = rowY + 19;
		for (String name : setting.names()) {
			int chipWidth = this.nameChipWidth(name);
			if (chipX > x && chipX + chipWidth > x + available) {
				chipX = x;
				chipY += 14;
			}
			if (this.isOver(mouseX, mouseY, chipX, chipY, chipWidth, 12)) {
				return name;
			}
			chipX += chipWidth + 4;
		}
		return null;
	}

	private int searchFieldX() {
		return this.centerX + 10;
	}

	private int searchFieldWidth() {
		return Math.max(36, this.centerWidth - 20);
	}

	private int searchFieldY() {
		return this.centerY + this.centerHeaderHeight - 26;
	}

	private int hudButtonX() {
		return this.centerX + this.centerWidth - 53;
	}

	private int hudButtonY() {
		return this.centerY + 10;
	}

	private boolean hudButtonOver(double mouseX, double mouseY) {
		return this.centerWidth >= 70 && this.selected == KapyCategory.HUD && this.searchQuery.isBlank()
				&& this.isOver(mouseX, mouseY, this.hudButtonX(), this.hudButtonY(), 43, 16);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.closing) {
			return true;
		}
		if (click.button() != 0) {
			return super.mouseClicked(click, doubled);
		}
		double mouseX = click.x();
		double mouseY = click.y();

		if (this.editingColor != null) {
			return this.clickColorPicker(mouseX, mouseY);
		}

		if (!this.searchQuery.isEmpty() || this.searchFocused) {
			int clearX = this.searchFieldX() + this.searchFieldWidth() - 15;
			if (this.isOver(mouseX, mouseY, clearX - 2, this.searchFieldY() + 2, 14, 14)) {
				this.searchQuery = "";
				this.searchFocused = true;
				this.modulesDirty = true;
				this.resetModuleScroll();
				return true;
			}
		}

		if (this.isOver(mouseX, mouseY, this.searchFieldX(), this.searchFieldY(),
				this.searchFieldWidth(), 18)) {
			this.clearInlineEditors();
			this.openDropdown = null;
			this.searchFocused = true;
			return true;
		}

		this.clearInlineEditors();
		this.searchFocused = false;

		for (int i = 0; i < this.categories.length; i++) {
			int x = this.sidebarX + 6;
			int y = this.categoryY(i);
			if (this.isOver(mouseX, mouseY, x, y, this.sidebarWidth - 12, this.categoryHeight)) {
				if (this.selected != this.categories[i] || !this.searchQuery.isBlank()) {
					this.selected = this.categories[i];
					this.searchQuery = "";
					this.modulesDirty = true;
					this.categoryTransition = 0.0F;
					this.resetModuleScroll();
					this.frameSettings = List.of();
					this.setOpenModule(null);
				}
				return true;
			}
		}

		if (this.hudButtonOver(mouseX, mouseY)) {
			ModuleManager.save();
			this.minecraft.setScreen(new HudEditorScreen());
			return true;
		}

		List<KapyModule> modules = this.visibleModules();
		int cardTop = this.moduleListTop();
		int cardBottom = this.moduleListBottom();
		for (int i = 0; i < modules.size(); i++) {
			int y = this.moduleRowY(i);
			if (y + CARD_HEIGHT < cardTop || y > cardBottom) {
				continue;
			}
			int x = this.centerX + 8;
			int width = this.centerWidth - 16;
			if (!this.isOver(mouseX, mouseY, x, y, width, CARD_HEIGHT)) {
				continue;
			}

			KapyModule module = modules.get(i);
			int toggleX = x + width - TOGGLE_WIDTH - 10;
			int toggleY = y + (CARD_HEIGHT - TOGGLE_HEIGHT) / 2;
			boolean toggleHit = width >= 96
					&& this.isOver(mouseX, mouseY, toggleX, toggleY, TOGGLE_WIDTH, TOGGLE_HEIGHT);
			if (toggleHit) {
				module.setEnabled(!module.isEnabled());
			} else {
				if (!this.searchQuery.isBlank()) {
					this.selected = module.category();
					this.searchQuery = "";
					this.modulesDirty = true;
					this.categoryTransition = 0.0F;
					this.resetModuleScroll();
				}
				this.setOpenModule(module);
			}
			return true;
		}

		if (this.openModule != null && this.settingsWidth > 0) {
			int toggleX = this.settingsX + this.settingsWidth - TOGGLE_WIDTH - 10;
			if (this.settingsWidth >= 100
					&& this.isOver(mouseX, mouseY, toggleX, this.settingsY + 10, TOGGLE_WIDTH, TOGGLE_HEIGHT)) {
				this.openModule.setEnabled(!this.openModule.isEnabled());
				return true;
			}

			List<Setting<?>> settings = this.frameSettings;
			for (int i = 0; i < settings.size(); i++) {
				int y = this.settingRowY(i);
				int height = this.settingRowHeight(settings.get(i));
				if (y + height < this.settingsListTop() || y > this.settingsListBottom()) {
					continue;
				}
				if (!this.isOver(mouseX, mouseY, this.settingsRowX(), y, this.settingsRowWidth(), height)) {
					continue;
				}
				return this.clickSetting(settings.get(i), y, mouseX, mouseY);
			}
		}

		if (!this.isOver(mouseX, mouseY, this.panelX, this.panelY, this.panelWidth, this.panelHeight)) {
			this.openDropdown = null;
			this.onClose();
		}
		return true;
	}

	private boolean clickSetting(Setting<?> setting, int rowY, double mouseX, double mouseY) {
		if (this.openDropdown != null && (!(setting instanceof EnumSetting<?> choice) || this.openDropdown != choice)) {
			this.openDropdown = null;
		}
		int x = this.settingsRowX();
		int width = this.settingsRowWidth();
		int pad = 8;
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
			this.openColorPicker(color);
			return true;
		}
		if (setting instanceof EnumSetting<?> choice) {
			if (this.openDropdown == choice) {
				int optionsTop = rowY + 37;
				Enum<?>[] values = choice.values();
				for (int i = 0; i < values.length; i++) {
					if (this.isOver(mouseX, mouseY, x, optionsTop + 2 + i * 16, width, 16)) {
						this.setEnumValue(choice, values[i]);
						return true;
					}
				}
			}
			if (this.isOver(mouseX, mouseY, x + pad, rowY + 19, width - pad * 2, 15)
					|| this.openDropdown == choice) {
				if (this.openDropdown == choice) {
					this.openDropdown = null;
				} else {
					this.openDropdown = choice;
					this.dropdownAnimations.put(this.dropdownKey(choice), 0.0F);
				}
				return true;
			}
			return true;
		}
		if (setting instanceof TextSetting text) {
			this.editingText = text;
			this.searchFocused = false;
			return true;
		}
		if (setting instanceof NameListSetting names) {
			String chip = this.chipAt(names, rowY, mouseX, mouseY);
			if (chip != null) {
				names.remove(chip);
				ModuleManager.save();
				return true;
			}
			int fieldY = rowY + 20 + this.chipRows(names) * 14;
			if (this.isOver(mouseX, mouseY, x + pad, fieldY, width - pad * 2, 15)) {
				this.editingNames = names;
				this.nameBuffer = "";
				this.searchFocused = false;
				return true;
			}
			return true;
		}
		if (setting instanceof ButtonSetting button) {
			button.run();
			return true;
		}
		return true;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private void setEnumValue(EnumSetting<?> setting, Enum<?> value) {
		((EnumSetting) setting).set(value);
		this.openDropdown = null;
		ModuleManager.save();
	}

	private void openColorPicker(ColorSetting color) {
		this.editingColor = color;
		this.pickerOriginalColor = color.value();
		this.pickerHue = rgbToHsv(color.value())[0];
		this.hexBuffer = this.hex(color.value());
		this.editingHex = false;
		this.hexFresh = false;
		this.pickerTarget = PickerTarget.NONE;
		this.draggingRgb = -1;
		this.animations.put("picker", 0.0F);
	}

	private boolean clickColorPicker(double mouseX, double mouseY) {
		PickerLayout layout = this.pickerLayout();
		int doneX = layout.x() + layout.width() - 46;
		if (this.isOver(mouseX, mouseY, doneX, layout.y() + 10, 36, 17)) {
			if (this.editingHex) {
				this.commitHex();
				this.editingHex = false;
			}
			this.finishColorPicker();
			return true;
		}

		if (this.isOver(mouseX, mouseY, layout.squareX(), layout.squareY(),
				layout.squareSize(), layout.squareSize())) {
			this.pickerTarget = PickerTarget.SATURATION_VALUE;
			this.editingHex = false;
			this.updatePickerColor(mouseX, mouseY);
			return true;
		}
		if (this.isOver(mouseX, mouseY, layout.hueX() - 2, layout.hueY() - 2,
				layout.hueWidth() + 4, layout.hueHeight() + 4)) {
			this.pickerTarget = PickerTarget.HUE;
			this.editingHex = false;
			this.updatePickerColor(mouseX, mouseY);
			return true;
		}

		int hexY = layout.squareY() + 27;
		if (this.isOver(mouseX, mouseY, layout.infoX(), hexY, layout.infoWidth(), 16)) {
			this.editingHex = true;
			this.hexFresh = true;
			this.hexBuffer = this.hex(this.editingColor.value());
			return true;
		}

		int channelStart = hexY + 24;
		for (int channel = 0; channel < 3; channel++) {
			int trackY = channelStart + channel * 23 + 10;
			if (this.isOver(mouseX, mouseY, layout.infoX(), trackY - 4, layout.infoWidth(), 12)) {
				this.draggingRgb = channel;
				this.editingHex = false;
				this.updateRgbChannel(channel, mouseX);
				return true;
			}
		}

		int presetY = channelStart + 3 * 23 + 4;
		int presetColumns = Math.max(1, layout.infoWidth() / 17);
		if (presetY + 14 < layout.y() + layout.height() - 12) {
			for (int i = 0; i < PRESETS.length; i++) {
				int presetX = layout.infoX() + (i % presetColumns) * 17;
				int presetRow = presetY + (i / presetColumns) * 17;
				if (presetX + 14 > layout.infoX() + layout.infoWidth()
						|| presetRow + 14 > layout.y() + layout.height() - 4) {
					break;
				}
				if (this.isOver(mouseX, mouseY, presetX, presetRow, 14, 14)) {
					this.applyPickerColor(PRESETS[i]);
					this.pickerHue = rgbToHsv(PRESETS[i])[0];
					this.editingHex = false;
					return true;
				}
			}
		}

		if (this.isOver(mouseX, mouseY, layout.x(), layout.y(), layout.width(), layout.height())) {
			return true;
		}
		if (this.editingHex) {
			this.commitHex();
			this.editingHex = false;
		}
		this.finishColorPicker();
		return true;
	}

	private void finishColorPicker() {
		this.editingColor = null;
		this.pickerTarget = PickerTarget.NONE;
		this.draggingRgb = -1;
		this.editingHex = false;
		this.hexFresh = false;
		ModuleManager.save();
	}

	private void cancelColorPicker() {
		if (this.editingColor != null) {
			this.editingColor.set(this.pickerOriginalColor);
		}
		this.editingColor = null;
		this.pickerTarget = PickerTarget.NONE;
		this.draggingRgb = -1;
		this.editingHex = false;
		this.hexFresh = false;
	}

	private void updatePickerColor(double mouseX, double mouseY) {
		if (this.editingColor == null) {
			return;
		}
		PickerLayout layout = this.pickerLayout();
		if (this.pickerTarget == PickerTarget.SATURATION_VALUE) {
			float saturation = (float) Math.max(0.0, Math.min(1.0,
					(mouseX - layout.squareX()) / Math.max(1.0, layout.squareSize())));
			float value = 1.0F - (float) Math.max(0.0, Math.min(1.0,
					(mouseY - layout.squareY()) / Math.max(1.0, layout.squareSize())));
			this.applyPickerColor(hsvToRgb(this.pickerHue, saturation, value));
		} else if (this.pickerTarget == PickerTarget.HUE) {
			this.pickerHue = (float) Math.max(0.0, Math.min(1.0,
					(mouseY - layout.hueY()) / Math.max(1.0, layout.hueHeight())));
			float[] hsv = rgbToHsv(this.editingColor.value());
			this.applyPickerColor(hsvToRgb(this.pickerHue, hsv[1], hsv[2]));
		}
	}

	private void updateRgbChannel(int channel, double mouseX) {
		if (this.editingColor == null) {
			return;
		}
		PickerLayout layout = this.pickerLayout();
		double progress = (mouseX - layout.infoX()) / Math.max(1.0, layout.infoWidth());
		progress = Math.max(0.0, Math.min(1.0, progress));
		int value = (int) Math.round(progress * 255.0);
		int color = this.editingColor.value();
		int red = channel == 0 ? value : ARGB.red(color);
		int green = channel == 1 ? value : ARGB.green(color);
		int blue = channel == 2 ? value : ARGB.blue(color);
		this.applyPickerColor(0xFF000000 | (red << 16) | (green << 8) | blue);
		this.pickerHue = rgbToHsv(this.editingColor.value())[0];
	}

	private void applyPickerColor(int color) {
		if (this.editingColor == null) {
			return;
		}
		this.editingColor.set(0xFF000000 | (color & 0xFFFFFF));
		this.hexBuffer = this.hex(this.editingColor.value());
	}

	private void updateNumber(NumberSetting number, double mouseX) {
		int trackX = this.settingsRowX() + 8;
		int trackWidth = Math.max(1, this.settingsRowWidth() - 16);
		double progress = (mouseX - trackX) / (double) trackWidth;
		progress = Math.max(0.0, Math.min(1.0, progress));
		number.set(number.min() + progress * (number.max() - number.min()));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double dragX, double dragY) {
		if (this.closing) {
			return true;
		}
		if (click.button() == 0) {
			if (this.editingColor != null) {
				if (this.pickerTarget != PickerTarget.NONE) {
					this.updatePickerColor(click.x(), click.y());
				} else if (this.draggingRgb >= 0) {
					this.updateRgbChannel(this.draggingRgb, click.x());
				}
				return true;
			}
			if (this.draggingNumber != null) {
				this.updateNumber(this.draggingNumber, click.x());
				return true;
			}
		}
		return super.mouseDragged(click, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (this.closing) {
			return true;
		}
		if (click.button() == 0) {
			if (this.draggingNumber != null) {
				this.draggingNumber = null;
				ModuleManager.save();
				return true;
			}
			if (this.editingColor != null && (this.pickerTarget != PickerTarget.NONE || this.draggingRgb >= 0)) {
				this.pickerTarget = PickerTarget.NONE;
				this.draggingRgb = -1;
				ModuleManager.save();
				return true;
			}
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.closing || this.editingColor != null || verticalAmount == 0.0) {
			return true;
		}
		if (this.isOver(mouseX, mouseY, this.centerX, this.moduleListTop(), this.centerWidth,
				this.moduleListBottom() - this.moduleListTop())) {
			this.moduleScrollTarget = Math.max(0.0, Math.min(this.moduleScrollTarget - verticalAmount * 26.0,
					this.maxModuleScroll()));
			return true;
		}
		if (this.settingsWidth > 0 && this.isOver(mouseX, mouseY, this.settingsX, this.settingsListTop(),
				this.settingsWidth, this.settingsListBottom() - this.settingsListTop())) {
			this.settingsScrollTarget = Math.max(0.0, Math.min(this.settingsScrollTarget - verticalAmount * 24.0,
					this.maxSettingsScroll()));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.closing) {
			return true;
		}
		if (this.editingColor != null && event.isEscape()) {
			if (this.editingHex) {
				this.editingHex = false;
				this.hexBuffer = this.hex(this.editingColor.value());
			} else {
				this.cancelColorPicker();
			}
			return true;
		}

		if (this.editingHex) {
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				this.commitHex();
				this.editingHex = false;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
				if (this.hexFresh) {
					this.hexBuffer = "";
					this.hexFresh = false;
				} else if (!this.hexBuffer.isEmpty()) {
					this.hexBuffer = this.hexBuffer.substring(0, this.hexBuffer.length() - 1);
				}
				return true;
			}
			return true;
		}
		if (this.editingColor != null) {
			return true;
		}

		if (this.editingNames != null) {
			if (event.isEscape()) {
				this.editingNames = null;
				this.nameBuffer = "";
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				if (this.nameBuffer.isEmpty()) {
					this.editingNames = null;
				} else if (this.editingNames.add(this.nameBuffer)) {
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

		if (this.searchFocused) {
			if (event.isEscape()) {
				if (this.searchQuery.isEmpty()) {
					this.searchFocused = false;
				} else {
					this.searchQuery = "";
					this.modulesDirty = true;
					this.resetModuleScroll();
				}
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
				if (!this.searchQuery.isEmpty()) {
					this.searchQuery = this.searchQuery.substring(0, this.searchQuery.length() - 1);
					this.modulesDirty = true;
					this.resetModuleScroll();
				}
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				this.searchFocused = false;
				return true;
			}
			return true;
		}

		if (event.isEscape()) {
			if (this.openModule != null) {
				this.setOpenModule(null);
			} else if (!this.searchQuery.isEmpty()) {
				this.searchQuery = "";
				this.modulesDirty = true;
				this.resetModuleScroll();
			} else {
				this.onClose();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.closing) {
			return true;
		}
		int codepoint = event.codepoint();
		if (this.editingHex) {
			char character = (char) codepoint;
			boolean allowed = Character.digit(character, 16) >= 0 || character == '#';
			if (allowed) {
				if (this.hexFresh) {
					// First keystroke replaces the current value rather than appending
					// to a field that is already full.
					this.hexBuffer = "";
					this.hexFresh = false;
				}
				if (this.hexBuffer.length() < 7) {
					this.hexBuffer += character;
					if (this.hexBuffer.replace("#", "").length() == 6) {
						this.commitHex();
						this.editingHex = false;
					}
				}
			}
			return true;
		}
		if (this.editingColor != null) {
			return true;
		}
		if (this.editingNames != null) {
			boolean allowed = (codepoint >= 'a' && codepoint <= 'z')
					|| (codepoint >= 'A' && codepoint <= 'Z')
					|| (codepoint >= '0' && codepoint <= '9')
					|| codepoint == '_';
			if (allowed && this.nameBuffer.length() < NameListSetting.MAX_NAME_LENGTH) {
				this.nameBuffer += (char) codepoint;
			}
			return true;
		}
		if (this.editingText != null) {
			boolean allowed = (codepoint >= 'a' && codepoint <= 'z')
					|| (codepoint >= 'A' && codepoint <= 'Z')
					|| (codepoint >= '0' && codepoint <= '9')
					|| codepoint == '_';
			if (allowed && this.editingText.value().length() < this.editingText.maxLength()) {
				this.editingText.set(this.editingText.value() + (char) codepoint);
			}
			return true;
		}
		if (this.searchFocused && codepoint >= 32 && codepoint != 127 && this.searchQuery.length() < 48) {
			this.searchQuery += (char) codepoint;
			this.modulesDirty = true;
			this.resetModuleScroll();
			return true;
		}
		return super.charTyped(event);
	}

	private void commitHex() {
		if (this.editingColor == null) {
			return;
		}
		String value = this.hexBuffer.replace("#", "");
		if (value.length() == 6) {
			try {
				int color = Integer.parseInt(value, 16);
				this.applyPickerColor(0xFF000000 | color);
				this.pickerHue = rgbToHsv(color)[0];
			} catch (NumberFormatException ignored) {
				// Keep the last valid colour.
			}
		}
		this.hexBuffer = this.hex(this.editingColor.value());
	}

	private void clearInlineEditors() {
		if (this.editingText != null) {
			this.editingText = null;
			ModuleManager.save();
		}
		if (this.editingNames != null) {
			this.editingNames = null;
			this.nameBuffer = "";
		}
	}

	private void resetModuleScroll() {
		this.moduleScroll = 0.0;
		this.moduleScrollTarget = 0.0;
	}

	private void resetSettingsScroll() {
		this.settingsScroll = 0.0;
		this.settingsScrollTarget = 0.0;
	}

	private void easeScroll() {
		this.moduleScrollTarget = Math.max(0.0, Math.min(this.moduleScrollTarget, this.maxModuleScroll()));
		this.settingsScrollTarget = Math.max(0.0, Math.min(this.settingsScrollTarget, this.maxSettingsScroll()));
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * 17.0F);
		this.moduleScroll += (this.moduleScrollTarget - this.moduleScroll) * factor;
		this.settingsScroll += (this.settingsScrollTarget - this.settingsScroll) * factor;
		if (Math.abs(this.moduleScrollTarget - this.moduleScroll) < 0.05) {
			this.moduleScroll = this.moduleScrollTarget;
		}
		if (Math.abs(this.settingsScrollTarget - this.settingsScroll) < 0.05) {
			this.settingsScroll = this.settingsScrollTarget;
		}
	}

	@Override
	public void onClose() {
		if (this.closing) {
			return;
		}
		ModuleManager.save();
		this.closing = true;
		this.closeStartNanos = System.nanoTime();
		this.searchFocused = false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float animation(String key, boolean active, float speed) {
		float goal = active ? 1.0F : 0.0F;
		float current = this.animations.getOrDefault(key, goal);
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * speed);
		float value = current + (goal - current) * factor;
		if (Math.abs(goal - value) < 0.002F) {
			value = goal;
		}
		this.animations.put(key, value);
		return value;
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

	private float dropdownAnimation(EnumSetting<?> setting) {
		String key = this.dropdownKey(setting);
		float current = this.dropdownAnimations.getOrDefault(key, 0.0F);
		float factor = 1.0F - (float) Math.exp(-this.deltaSeconds * 18.0F);
		float value = current + (1.0F - current) * factor;
		if (1.0F - value < 0.002F) {
			value = 1.0F;
		}
		this.dropdownAnimations.put(key, value);
		return value;
	}

	private String dropdownKey(EnumSetting<?> setting) {
		return this.openModule == null ? setting.id() : this.openModule.id() + ":" + setting.id();
	}

	private float easeOut(float value) {
		float clamped = Math.max(0.0F, Math.min(1.0F, value));
		float inverse = 1.0F - clamped;
		return 1.0F - inverse * inverse * inverse;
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

	@SuppressWarnings({"rawtypes", "unchecked"})
	private String enumLabel(EnumSetting<?> setting, Enum<?> value) {
		String custom = ((EnumSetting) setting).label(value);
		return custom == null ? this.displayOption(value) : custom;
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

	private static int channelColor(int color, int channel, int value) {
		int red = channel == 0 ? value : ARGB.red(color);
		int green = channel == 1 ? value : ARGB.green(color);
		int blue = channel == 2 ? value : ARGB.blue(color);
		return 0xFF000000 | (red << 16) | (green << 8) | blue;
	}

	private boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
