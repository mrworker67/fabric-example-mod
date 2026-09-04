package com.donutsmp.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.donutsmp.client.DonutsmpClient;
import com.donutsmp.client.config.ModConfig;
import com.donutsmp.client.input.Keys;
import com.donutsmp.client.module.FlyModule;
import com.donutsmp.client.module.FreecamModule;
import com.donutsmp.client.module.Module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The Donutsmp click GUI. Drawn fully from scratch (no vanilla widgets):
 * a translucent draggable panel listing the module categories
 * (Render / World / Misc / Donutsmp), plus a settings panel for the selected
 * module (or the Donutsmp client page with the theme + GUI key).
 *
 * <p>Clicking a module row toggles it and selects its settings page;
 * right-clicking a module row only selects it.</p>
 */
public class DonutsmpGui extends Screen {
	private static final int LEFT_W = 186;
	private static final int RIGHT_W = 268;

	// Generic row ids (meaning depends on the page shown).
	private static final int R_SWITCH = 0;
	private static final int R_KEY = 1;
	private static final int R_SLIDER_1 = 2;
	private static final int R_SLIDER_2 = 3;

	// What is waiting for a new key press.
	private static final int BINDING_NONE = 0;
	private static final int BINDING_MODULE = 1;
	private static final int BINDING_GUI = 2;

	private static final int PANEL_DRAG_LEFT = 1;
	private static final int PANEL_DRAG_RIGHT = 2;

	/** Selection: a module's settings page, or {@code null} for the client page. */
	private Module selectedModule;

	private final List<Sprinkle> sprinkles = new ArrayList<>();
	private final long openedAt = System.currentTimeMillis();

	private int leftX;
	private int leftY;
	private int rightX;
	private int rightY;

	private int dragPanel;
	private int dragOffsetX;
	private int dragOffsetY;
	private int dragSlider = -1;

	private int binding = BINDING_NONE;
	private Module bindingModule;
	private String notice = "";
	private long noticeUntil;

	private int hoverX = Integer.MIN_VALUE;
	private int hoverY = Integer.MIN_VALUE;

	public DonutsmpGui() {
		super(Component.literal("Donutsmp Click GUI"));
		Random random = new Random(0xD0A7); // fixed seed -> stable decoration
		for (int i = 0; i < 26; i++) {
			this.sprinkles.add(new Sprinkle(random.nextFloat(), random.nextFloat(),
				random.nextFloat() * (float) (Math.PI * 2), random.nextInt(64)));
		}
	}

	@Override
	protected void init() {
		this.layoutPanels();
		this.selectedModule = firstEnabledOrFirstModule();
		this.dragPanel = 0;
		this.dragSlider = -1;
	}

	@Override
	public void resize(int i, int j) {
		super.resize(i, j);
		this.layoutPanels();
	}

	/** Centers both panels for the current screen size. */
	private void layoutPanels() {
		int cx = this.width / 2;
		this.leftX = cx - (LEFT_W + 18 + RIGHT_W) / 2;
		this.rightX = this.leftX + LEFT_W + 18;
		this.leftY = Math.max(16, this.height / 2 - 140);
		this.rightY = this.leftY;
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		// Fully custom background.
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.hoverX = mouseX;
		this.hoverY = mouseY;
		long now = System.currentTimeMillis();
		float open = Math.min(1.0f, (now - this.openedAt) / 140.0f);
		float ease = 1.0f - (1.0f - open) * (1.0f - open) * (1.0f - open);
		int slide = (int) ((1.0f - ease) * 6.0f);

		int overlay = (GuiTheme.OVERLAY & 0xFFFFFF) | ((int) (ease * (GuiTheme.OVERLAY >>> 24)) << 24);
		graphics.fill(0, 0, this.width, this.height, overlay);

		this.drawTitle(graphics, ease);
		this.drawModulePanel(graphics, this.leftX, this.leftY + slide);
		this.drawPagePanel(graphics, this.rightX, this.rightY + slide, now);

		String hint = "drag the panels  •  " + Keys.displayName(DonutsmpClient.getConfig().clickGuiKey)
			+ " toggles this GUI  •  ESC closes";
		graphics.drawString(this.font, hint, this.width / 2 - this.font.width(hint) / 2, this.height - 14,
			GuiTheme.TEXT_FAINT, false);
	}

	// ------------------------------------------------------------- drawing

	private void drawTitle(GuiGraphics graphics, float ease) {
		int cx = this.width / 2;
		String title = "DONUTSMP";
		int letterW = 10;
		int startX = cx - (title.length() * letterW - 2) / 2;
		int y = 22;
		float time = System.currentTimeMillis() / 1000.0f;

		for (Sprinkle s : this.sprinkles) {
			float wobble = (float) Math.sin(time * 1.7f + s.phase);
			int px = (int) (cx - 150 + s.x * 300.0f);
			int py = (int) (y - 16 + s.y * 24.0f + wobble * 2.5f);
			// Colors are resolved from the live palette so a theme switch re-colors
			// the sprinkles immediately.
			int color = GuiTheme.SPRINKLES[s.colorIndex % GuiTheme.SPRINKLES.length];
			graphics.fill(px, py, px + 2, py + 2, color);
		}

		for (int i = 0; i < title.length(); i++) {
			float t = title.length() <= 1 ? 0.5f : (float) i / (title.length() - 1);
			int color = GuiTheme.lerpColor(GuiTheme.ACCENT_1, GuiTheme.ACCENT_2, t);
			float bob = (float) Math.sin(time * 1.4f + i * 0.55f) * 1.2f;
			graphics.drawString(this.font, String.valueOf(title.charAt(i)), startX + i * letterW, y + (int) bob,
				color, false);
		}

		int lineW = (int) (title.length() * letterW * ease);
		graphics.fill(cx - lineW / 2, y + 12, cx, y + 14, GuiTheme.ACCENT_1);
		graphics.fill(cx, y + 12, cx + lineW / 2, y + 14, GuiTheme.ACCENT_2);

		String sub = "click gui  -  " + (DonutsmpClient.getConfig().themePink ? "pink" : "glaze") + " edition";
		graphics.drawString(this.font, sub, cx - this.font.width(sub) / 2, y + 18, GuiTheme.TEXT_FAINT, false);
	}

	private void drawPanelFrame(GuiGraphics graphics, int x, int y, int w, int h, String header) {
		graphics.fill(x, y, x + w, y + h, GuiTheme.PANEL);
		graphics.fill(x + 1, y + 2, x + w / 2, y + 3, GuiTheme.ACCENT_1);
		graphics.fill(x + w / 2, y + 2, x + w - 1, y + 3, GuiTheme.ACCENT_2);
		graphics.fill(x, y, x + w, y + 1, GuiTheme.BORDER);
		graphics.fill(x, y + h - 1, x + w, y + h, GuiTheme.BORDER);
		graphics.fill(x, y, x + 1, y + h, GuiTheme.BORDER);
		graphics.fill(x + w - 1, y, x + w, y + h, GuiTheme.BORDER);
		graphics.drawString(this.font, header, x + 6, y + 5, GuiTheme.TEXT_DIM, false);
	}

	/** Builds the clickable rows of the left (modules/categories) panel. */
	private List<LeftRow> buildLeftRows(int x, int y) {
		List<LeftRow> rows = new ArrayList<>();
		int yy = y + 18;
		for (Module.Category category : Module.Category.values()) {
			List<Module> modules = modulesOf(category);
			boolean isClient = category == Module.Category.DONUTSMP;
			boolean clickable = !modules.isEmpty() || isClient;
			rows.add(new LeftRow(LeftRow.Kind.CATEGORY, category, null, x + 6, yy, LEFT_W - 12, 13, clickable));
			yy += 14;
			for (Module module : modules) {
				rows.add(new LeftRow(LeftRow.Kind.MODULE, category, module, x + 16, yy, LEFT_W - 22, 17, true));
				yy += 18;
			}
		}
		return rows;
	}

	private List<Module> modulesOf(Module.Category category) {
		List<Module> result = new ArrayList<>(2);
		for (Module module : DonutsmpClient.MODULES.getModules()) {
			if (module.getCategory() == category) {
				result.add(module);
			}
		}
		return result;
	}

	private void drawModulePanel(GuiGraphics graphics, int x, int y) {
		List<LeftRow> rows = buildLeftRows(x, y);
		int h = rows.get(rows.size() - 1).bottom() + 10 - y;
		this.drawPanelFrame(graphics, x, y, LEFT_W, h, "MODULES");

		for (LeftRow row : rows) {
			boolean hovered = this.hoverX >= row.x && this.hoverX <= row.x + row.w
				&& this.hoverY >= row.y && this.hoverY <= row.y + row.h;
			if (row.kind == LeftRow.Kind.CATEGORY) {
				int color = row.clickable ? GuiTheme.ACCENT_1 : GuiTheme.TEXT_FAINT;
				if (hovered && row.clickable) {
					graphics.fill(row.x - 2, row.y, row.x - 2 + 2, row.bottom(), GuiTheme.ACCENT_1);
				}
				String label = row.category.getLabel();
				if (!row.clickable) {
					label += "  (empty)";
				}
				graphics.drawString(this.font, label, row.x, row.y + 2, color, false);
			} else {
				Module module = row.module;
				boolean on = module.isEnabled();
				boolean selected = this.selectedModule == module;
				if (hovered || selected) {
					graphics.fill(row.x - 2, row.y, row.x + row.w, row.bottom(), GuiTheme.ROW_HOVER);
				}
				int dot = on ? GuiTheme.GOOD : GuiTheme.OFF;
				graphics.fill(row.x + 1, row.y + row.h / 2 - 2, row.x + 5, row.y + row.h / 2 + 2, dot);
				String name = module.getName();
				graphics.drawString(this.font, name, row.x + 10, row.y + 4, on ? GuiTheme.TEXT : GuiTheme.TEXT_DIM, false);
				String key = Keys.displayName(module.getKeyCode());
				graphics.drawString(this.font, key, row.x + row.w - this.font.width(key), row.y + 4,
					on ? GuiTheme.ACCENT_1 : GuiTheme.TEXT_FAINT, false);
			}
		}
	}

	private String pageHeader() {
		if (this.selectedModule == null) {
			return "DONUTSMP CLIENT";
		}
		return this.selectedModule.getName() + "  -  " + this.selectedModule.getCategory().getLabel();
	}

	private void drawPagePanel(GuiGraphics graphics, int x, int y, long now) {
		List<Row> rows = buildPageRows(x, y);
		int noteY = rows.isEmpty() ? y + 18 : rows.get(rows.size() - 1).bottom() + 7;
		int h = noteY + 13 - y;
		this.drawPanelFrame(graphics, x, y, RIGHT_W, h, this.pageHeader());

		boolean flash = (now / 300L) % 2 == 0;
		for (Row row : rows) {
			switch (row.id) {
				case R_SWITCH -> {
					graphics.drawString(this.font, row.label, row.x, row.y + 5, GuiTheme.TEXT, false);
					drawSwitch(graphics, row.x + row.w - 36, row.y + 3, 34, 13, this.switchValue());
				}
				case R_KEY -> {
					graphics.drawString(this.font, row.label, row.x, row.y + 5, GuiTheme.TEXT, false);
					boolean active = this.binding == BINDING_MODULE || this.binding == BINDING_GUI;
					String label = active ? "press a key..." : row.keyLabel;
					this.drawKeyButton(graphics, row.x + row.w - 96, row.y + 1, 94, 15, active, label, flash);
				}
				case R_SLIDER_1, R_SLIDER_2 -> {
					this.drawSliderRow(graphics, row);
				}
				default -> {
				}
			}
		}

		String note = this.notice;
		if (now >= this.noticeUntil) {
			this.notice = "";
			note = pageNote();
		}
		graphics.drawString(this.font, note, x + 6, noteY, GuiTheme.TEXT_FAINT, false);
	}

	private void drawSliderRow(GuiGraphics graphics, Row row) {
		graphics.drawString(this.font, row.label, row.x, row.y, GuiTheme.TEXT, false);
		String valueText = String.format(java.util.Locale.ROOT, "%.1f", sliderValue(row.id));
		graphics.drawString(this.font, valueText, row.x + row.w - this.font.width(valueText), row.y,
			GuiTheme.ACCENT_1, false);

		int trackX = row.x;
		int trackY = row.y + 14;
		int trackW = row.w;
		boolean active = this.dragSlider == row.id
			|| (this.hoverX >= row.x && this.hoverX <= row.x + row.w && this.hoverY >= row.y && this.hoverY <= row.bottom());
		graphics.fill(trackX, trackY, trackX + trackW, trackY + 3, 0xFF2A2135);
		if (trackW > 6) {
			double min = sliderMin();
			double max = sliderMax();
			float frac = (float) ((sliderValue(row.id) - min) / (max - min));
			int knobX = trackX + Math.round(frac * (trackW - 6));
			graphics.fill(knobX, trackY - 3, knobX + 6, trackY + 6, active ? GuiTheme.ACCENT_2 : GuiTheme.ACCENT_1);
		}
	}

	private static void drawSwitch(GuiGraphics graphics, int x, int y, int w, int h, boolean on) {
		int fill = on ? GuiTheme.ACCENT_2 : GuiTheme.ROW_HOVER;
		graphics.fill(x, y, x + w, y + h, fill);
		graphics.fill(x, y, x + w, y + 1, GuiTheme.BORDER);
		graphics.fill(x, y, x + 1, y + h, GuiTheme.BORDER);
		graphics.fill(x + w - 1, y, x + w, y + h, GuiTheme.BORDER);
		graphics.fill(x, y + h - 1, x + w, y + h, GuiTheme.BORDER);
		int knobX = on ? x + w - h : x;
		graphics.fill(knobX, y, knobX + h, y + h, 0xFFFFFFFF);
	}

	private void drawKeyButton(GuiGraphics graphics, int x, int y, int w, int h, boolean binding, String label,
		boolean flash) {
		graphics.fill(x, y, x + w, y + h, GuiTheme.PANEL_HEADER);
		int edge = binding ? GuiTheme.ACCENT_2 : GuiTheme.BORDER;
		graphics.fill(x, y, x + w, y + 1, edge);
		graphics.fill(x, y + h - 1, x + w, y + h, edge);
		graphics.fill(x, y, x + 1, y + h, edge);
		graphics.fill(x + w - 1, y, x + w, y + h, edge);
		int color = binding ? (flash ? GuiTheme.ACCENT_2 : GuiTheme.TEXT) : GuiTheme.TEXT_DIM;
		String text = label;
		while (this.font.width(text) > w - 8 && text.length() > 1) {
			text = text.substring(0, text.length() - 1);
		}
		graphics.drawString(this.font, text, x + (w - this.font.width(text)) / 2, y + 3, color, false);
	}

	// -------------------------------------------------------- page content

	private boolean onClientPage() {
		return this.selectedModule == null;
	}

	/** Value shown by the module/client switch row. */
	private boolean switchValue() {
		if (onClientPage()) {
			return DonutsmpClient.getConfig().themePink;
		}
		return this.selectedModule.isEnabled();
	}

	private double sliderValue(int rowId) {
		FreecamModule freecam;
		if (this.selectedModule instanceof FreecamModule) {
			freecam = (FreecamModule) this.selectedModule;
			return rowId == R_SLIDER_1 ? freecam.getHorizontalSpeed() : freecam.getVerticalSpeed();
		}
		if (this.selectedModule instanceof FlyModule) {
			return ((FlyModule) this.selectedModule).getSpeed();
		}
		return 0.0;
	}

	private void setSliderValue(int rowId, double value) {
		if (this.selectedModule instanceof FreecamModule freecam) {
			if (rowId == R_SLIDER_1) {
				freecam.setHorizontalSpeed(value);
			} else {
				freecam.setVerticalSpeed(value);
			}
		} else if (this.selectedModule instanceof FlyModule fly) {
			fly.setSpeed(value);
		}
	}

	private static double sliderMin() {
		return 1.0;
	}

	private double sliderMax() {
		if (this.selectedModule instanceof FlyModule) {
			return 10.0;
		}
		return 5.0;
	}

	private String pageNote() {
		if (onClientPage()) {
			return "client look & bindings";
		}
		return this.selectedModule instanceof FlyModule
			? "speed clamps 1-10  (0.08-0.8 blocks/tick)"
			: "speeds clamp 1-5";
	}

	/** Builds the rows of the settings panel depending on the current page. */
	private List<Row> buildPageRows(int x, int y) {
		List<Row> rows = new ArrayList<>(4);
		int pad = 6;
		int rowX = x + pad;
		int rowW = RIGHT_W - pad * 2;
		int yy = y + 18;

		if (onClientPage()) {
			rows.add(new Row(R_SWITCH, "Pink theme", rowX, yy, rowW, 19, null));
			yy += 22;
			rows.add(new Row(R_KEY, "Click GUI key", rowX, yy, rowW, 17,
				Keys.displayName(DonutsmpClient.getConfig().clickGuiKey)));
			return rows;
		}

		rows.add(new Row(R_SWITCH, "Enabled", rowX, yy, rowW, 19, null));
		yy += 22;
		rows.add(new Row(R_KEY, "Keybind", rowX, yy, rowW, 17,
			Keys.displayName(this.selectedModule.getKeyCode())));
		yy += 20;
		if (this.selectedModule instanceof FreecamModule) {
			rows.add(new Row(R_SLIDER_1, "Horizontal speed", rowX, yy, rowW, 26, null));
			yy += 30;
			rows.add(new Row(R_SLIDER_2, "Vertical speed", rowX, yy, rowW, 26, null));
		} else if (this.selectedModule instanceof FlyModule) {
			rows.add(new Row(R_SLIDER_1, "Speed", rowX, yy, rowW, 26, null));
		}
		return rows;
	}

	// ------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int x = (int) event.x();
		int y = (int) event.y();
		int button = event.button();

		if (this.binding != BINDING_NONE) {
			return true;
		}

		if (inRect(x, y, this.leftX, this.leftY, LEFT_W, 16)) {
			this.dragPanel = PANEL_DRAG_LEFT;
			this.dragOffsetX = x - this.leftX;
			this.dragOffsetY = y - this.leftY;
			return true;
		}
		if (inRect(x, y, this.rightX, this.rightY, RIGHT_W, 16)) {
			this.dragPanel = PANEL_DRAG_RIGHT;
			this.dragOffsetX = x - this.rightX;
			this.dragOffsetY = y - this.rightY;
			return true;
		}

		for (LeftRow row : buildLeftRows(this.leftX, this.leftY)) {
			if (!inRect(x, y, row.x, row.y, row.w, row.h)) {
				continue;
			}
			if (row.kind == LeftRow.Kind.CATEGORY) {
				if (!row.clickable) {
					this.showNotice(row.category.getLabel() + " has no modules yet.");
					return true;
				}
				if (row.category == Module.Category.DONUTSMP) {
					this.selectedModule = null;
				} else {
					this.selectedModule = modulesOf(row.category).get(0);
				}
				return true;
			}
			// Module row: left click toggles + selects, right click selects only.
			this.selectedModule = row.module;
			if (button == 0) {
				row.module.toggle();
			}
			return true;
		}

		for (Row row : buildPageRows(this.rightX, this.rightY)) {
			if (!inRect(x, y, row.x, row.y, row.w, row.h)) {
				continue;
			}
			switch (row.id) {
				case R_SWITCH -> this.toggleSwitch();
				case R_KEY -> this.handleKeyRowClick(button);
				case R_SLIDER_1, R_SLIDER_2 -> {
					this.dragSlider = row.id;
					this.setSliderFromMouse(row.id, x, row);
				}
				default -> {
				}
			}
			return true;
		}
		return false;
	}

	private void toggleSwitch() {
		if (onClientPage()) {
			ModConfig config = DonutsmpClient.getConfig();
			config.themePink = !config.themePink;
			GuiTheme.apply(config.themePink);
			config.save();
			this.showNotice(config.themePink ? "Pink theme on." : "Glaze theme on.");
			return;
		}
		if (!this.selectedModule.toggle()) {
			this.showNotice(this.selectedModule.getName() + " can't start right now.");
		}
	}

	private void handleKeyRowClick(int button) {
		if (onClientPage()) {
			if (button == 1) {
				this.showNotice("The Click GUI key can't be unbound.");
			} else {
				this.binding = BINDING_GUI;
				this.bindingModule = null;
			}
			return;
		}
		if (button == 1) {
			this.selectedModule.setKeyCode(-1);
			DonutsmpClient.getConfig().save();
		} else {
			this.binding = BINDING_MODULE;
			this.bindingModule = this.selectedModule;
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		int x = (int) event.x();
		int y = (int) event.y();
		if (this.dragPanel == PANEL_DRAG_LEFT) {
			this.leftX = clamp(x - this.dragOffsetX, 4, Math.max(4, this.width - LEFT_W - 4));
			this.leftY = clamp(y - this.dragOffsetY, 4, Math.max(4, this.height - 140 - 4));
			this.rightY = this.leftY;
			return true;
		}
		if (this.dragPanel == PANEL_DRAG_RIGHT) {
			this.rightX = clamp(x - this.dragOffsetX, 4, Math.max(4, this.width - RIGHT_W - 4));
			this.rightY = clamp(y - this.dragOffsetY, 4, Math.max(4, this.height - 220 - 4));
			return true;
		}
		if (this.dragSlider != -1) {
			for (Row row : buildPageRows(this.rightX, this.rightY)) {
				if (row.id == this.dragSlider) {
					this.setSliderFromMouse(this.dragSlider, x, row);
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.dragPanel != 0 || this.dragSlider != -1) {
			this.dragPanel = 0;
			this.dragSlider = -1;
			DonutsmpClient.getConfig().save();
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent keyEvent) {
		if (this.binding != BINDING_NONE) {
			if (keyEvent.isEscape()) {
				this.binding = BINDING_NONE;
				this.bindingModule = null;
				return true;
			}
			int code = keyEvent.key();
			if (this.binding == BINDING_MODULE && this.bindingModule != null) {
				this.bindingModule.setKeyCode(code);
				this.showNotice(this.bindingModule.getName() + " key set to " + Keys.displayName(code));
			} else {
				DonutsmpClient.getConfig().clickGuiKey = code;
				this.showNotice("Click GUI key set to " + Keys.displayName(code));
			}
			this.binding = BINDING_NONE;
			this.bindingModule = null;
			DonutsmpClient.getConfig().save();
			return true;
		}
		if (keyEvent.key() == DonutsmpClient.getConfig().clickGuiKey) {
			this.onClose();
			return true;
		}
		return super.keyPressed(keyEvent);
	}

	// ------------------------------------------------------------- helpers

	private Module firstEnabledOrFirstModule() {
		for (Module module : DonutsmpClient.MODULES.getModules()) {
			if (module.isEnabled()) {
				return module;
			}
		}
		List<Module> all = DonutsmpClient.MODULES.getModules();
		return all.isEmpty() ? null : all.get(0);
	}

	private void setSliderFromMouse(int rowId, int mouseX, Row row) {
		if (row.w <= 0) {
			return;
		}
		double frac = (mouseX - row.x) / (double) row.w;
		frac = Math.max(0.0, Math.min(1.0, frac));
		double value = Math.round((sliderMin() + frac * (sliderMax() - sliderMin())) * 10.0) / 10.0;
		this.setSliderValue(rowId, value);
	}

	private void showNotice(String text) {
		this.notice = text;
		this.noticeUntil = System.currentTimeMillis() + 2200;
	}

	private static boolean inRect(int x, int y, int rx, int ry, int rw, int rh) {
		return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	// ------------------------------------------------------------- records

	private record Row(int id, String label, int x, int y, int w, int h, String keyLabel) {
		int bottom() {
			return this.y + this.h;
		}
	}

	private static final class LeftRow {
		enum Kind {
			CATEGORY, MODULE
		}

		final Kind kind;
		final Module.Category category;
		final Module module;
		final int x;
		final int y;
		final int w;
		final int h;
		final boolean clickable;

		LeftRow(Kind kind, Module.Category category, Module module, int x, int y, int w, int h, boolean clickable) {
			this.kind = kind;
			this.category = category;
			this.module = module;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.clickable = clickable;
		}

		int bottom() {
			return this.y + this.h;
		}
	}

	/** A decorative particle. x/y are fractions of the title band, phase animates it. */
	private record Sprinkle(float x, float y, float phase, int colorIndex) {
	}
}
