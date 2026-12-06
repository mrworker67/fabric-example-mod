package com.kapy.client.module.modules;

import com.kapy.client.antivanish.SkinCache;
import com.kapy.client.gui.KapyCategory;
import com.kapy.client.gui.KapyTheme;
import com.kapy.client.hud.HudRenderer;
import com.kapy.client.module.ModuleManager;
import com.kapy.client.module.Modules;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NameListSetting;
import com.kapy.client.module.setting.NumberSetting;
import com.kapy.client.staff.StaffDirectory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * A HUD card listing the staff who are currently on the server.
 *
 * <p>It lives in the DonutSMP category but is registered as a HUD module, so the
 * HUD editor can still drag and resize it. Each row is a head, the IGN and a
 * status cube: green and pulsing while they are on, red for a vanished player
 * AntiVanish has evidence for.</p>
 */
public class StaffListModule extends HudModule {
	public enum CardTheme {
		LIQUID_GLASS,
		BLACK
	}

	private static final List<String> DEFAULT_KEYWORDS = List.of(
			"owner", "coowner", "admin", "administrator", "manager", "management",
			"developer", "dev", "coder", "staff", "jrstaff", "srstaff", "headstaff",
			"mod", "moderator", "jrmod", "srmod", "headmod",
			"helper", "jrhelper", "srhelper", "support",
			"trial", "trialmod", "trialstaff"
	);

	private static final int HEAD = 10;
	private static final int CUBE = 5;
	private static final int ROW_HEIGHT = 12;
	private static final int GAP = 3;
	private static final int MIN_WIDTH = 60;
	private static final int MAX_WIDTH = 150;
	private static final int REFRESH_TICKS = 10;

	private static final int ONLINE = 0xFF35E06A;
	private static final int VANISHED = 0xFFFF3B3B;

	public final NameListSetting admins = this.register(new NameListSetting("admins", "Admins", 256));
	public final BooleanSetting adminDetector = this.register(new BooleanSetting("admin_detector", "Admins detector", true));
	public final NameListSetting keywords = this.register(new NameListSetting("rank_keywords", "Rank keywords", 128));
	public final EnumSetting<CardTheme> theme = this.register(new EnumSetting<>("theme", "Theme", CardTheme.LIQUID_GLASS));
	public final BooleanSetting includeVanished = this.register(new BooleanSetting("include_vanished", "Include vanished", true));
	public final BooleanSetting showHeads = this.register(new BooleanSetting("show_heads", "Show heads", true));
	public final BooleanSetting statusPulse = this.register(new BooleanSetting("status_pulse", "Status pulse", true));
	public final BooleanSetting skipNpcs = this.register(new BooleanSetting("skip_npcs", "Skip NPCs", true));
	public final NumberSetting maxRows = this.register(new NumberSetting("max_rows", "Max rows", 12.0, 1.0, 32.0, 1.0));

	private final StaffDirectory directory = new StaffDirectory();
	private List<StaffDirectory.Entry> rows = List.of();
	private ClientPacketListener lastConnection;
	private int refreshTimer;

	public StaffListModule() {
		super(KapyCategory.DONUTSMP, "staff_list", "Staff List",
				"Lists online staff with their heads and status. Move it in the HUD editor.", 99.0, 14.0);
		this.keywords.set(DEFAULT_KEYWORDS);
	}

	@Override
	public boolean customBackground() {
		return true;
	}

	/**
	 * AntiVanish keeps tracking hidden players while this is on, even when its
	 * own module is disabled, so vanished staff can still be shown in red.
	 */
	public boolean tracksVanished() {
		return this.includeVanished.value();
	}

	@Override
	public void tick() {
		// Remembered ranks are per-server; drop them before the new tab list is
		// read, or a rank from the previous server can mark the same account as
		// vanished staff here.
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection != this.lastConnection) {
			this.lastConnection = connection;
			this.directory.reset();
			this.rows = List.of();
			this.refreshTimer = 0;
		}

		if (!this.isEnabled()) {
			this.rows = List.of();
			this.refreshTimer = 0;
			return;
		}

		if (this.refreshTimer > 0) {
			this.refreshTimer--;
			return;
		}
		this.refreshTimer = REFRESH_TICKS;

		this.rows = this.directory.refresh(
				this.adminDetector.value(),
				this.admins.names(),
				this.keywords.names(),
				this.skipNpcs.value(),
				this.includeVanished.value(),
				(int) Math.round(this.maxRows.value()),
				Modules.ANTI_VANISH.vanished());

		if (this.adminDetector.value()) {
			this.syncDetectedAdmins();
		}
	}

	/**
	 * Mirrors detected staff into the "Admins" panel, so the names the detector
	 * found are visible and keep working after they hide from tab.
	 */
	private void syncDetectedAdmins() {
		List<String> detected = StaffDirectory.onlineAdmins(this.admins.names(), this.keywords.names(),
				this.skipNpcs.value());
		boolean changed = false;
		for (String name : detected) {
			changed |= this.admins.add(name);
		}
		if (changed) {
			ModuleManager.save();
		}
	}

	@Override
	public int contentWidth() {
		Font font = Minecraft.getInstance().font;
		int width = MIN_WIDTH;
		for (StaffDirectory.Entry entry : this.rows) {
			int rowWidth = (this.showHeads.value() ? HEAD + GAP : 0) + font.width(entry.name()) + GAP + CUBE;
			width = Math.max(width, rowWidth);
		}
		return Math.min(width, MAX_WIDTH);
	}

	@Override
	public int contentHeight() {
		if (this.rows.isEmpty()) {
			return HudRenderer.LABEL_HEIGHT;
		}
		return HudRenderer.LABEL_HEIGHT + HudRenderer.ROW_GAP + this.rows.size() * ROW_HEIGHT;
	}

	@Override
	public void renderContent(GuiGraphics graphics, int x, int y) {
		boolean glass = this.theme.value() == CardTheme.LIQUID_GLASS;
		if (this.background.value()) {
			int cardX = x - HudRenderer.PAD_X;
			int cardY = y - HudRenderer.PAD_Y;
			int cardWidth = contentWidth() + HudRenderer.PAD_X * 2;
			int cardHeight = contentHeight() + HudRenderer.PAD_Y * 2;
			if (glass) {
				drawGlassCard(graphics, cardX, cardY, cardWidth, cardHeight);
			} else {
				drawBlackCard(graphics, cardX, cardY, cardWidth, cardHeight);
			}
		}

		Font font = Minecraft.getInstance().font;
		int labelColor = glass ? 0xFFFFFFFF : KapyTheme.TEXT;
		int dimColor = glass ? 0xCCD6E2F2 : KapyTheme.TEXT_DIM;

		KapyTheme.trackedText(graphics, font, "STAFF", x, y, labelColor, 1);
		String count = String.valueOf(this.rows.size());
		int countWidth = font.width(count);
		graphics.drawString(font, count, x + contentWidth() - countWidth, y, dimColor, false);

		// No empty-state line: when nobody is staff, the card simply stays a
		// compact header instead of telling the user there is nothing here.
		int rowY = y + HudRenderer.VALUE_ROW;
		if (this.rows.isEmpty()) {
			return;
		}

		long now = System.currentTimeMillis();
		for (StaffDirectory.Entry entry : this.rows) {
			int nameX = x;
			if (this.showHeads.value()) {
				this.drawHead(graphics, entry, x, rowY);
				nameX = x + HEAD + GAP;
			}

			int available = x + contentWidth() - CUBE - GAP - nameX;
			int nameColor = entry.vanished()
					? (glass ? 0xFFFFB0B8 : 0xFFB06A6A)
					: (glass ? 0xFFFFFFFF : KapyTheme.TEXT);
			graphics.drawString(font, fit(font, entry.name(), available), nameX, rowY + 1, nameColor, false);

			this.drawStatus(graphics, x + contentWidth() - CUBE, rowY + 3, entry.vanished(), now);
			rowY += ROW_HEIGHT;
		}
	}

	private void drawHead(GuiGraphics graphics, StaffDirectory.Entry entry, int x, int y) {
		Identifier texture = SkinCache.get(entry.name());
		if (texture == null) {
			texture = SkinCache.fallback();
		}
		if (texture == null) {
			KapyTheme.roundedRect(graphics, x, y, HEAD, HEAD, 2, 0xFF23232A);
			return;
		}

		KapyTheme.roundedRect(graphics, x - 1, y - 1, HEAD + 2, HEAD + 2, 3,
				entry.vanished() ? 0x66FF3B3B : 0x66000000);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 8.0F, 8.0F, HEAD, HEAD, 8, 8, 64, 64);
	}

	/**
	 * A small rounded cube: bright green pulsing while online, solid red for a
	 * vanished player.
	 */
	private void drawStatus(GuiGraphics graphics, int x, int y, boolean vanished, long now) {
		int color = vanished ? VANISHED : ONLINE;
		float pulse;
		if (vanished) {
			pulse = 0.9F;
		} else if (this.statusPulse.value()) {
			pulse = 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(now * 0.006));
		} else {
			pulse = 1.0F;
		}

		int alpha = Math.max(0, Math.min(255, (int) (pulse * 255.0F)));
		int glow = Math.max(20, Math.min(90, alpha / 3));
		KapyTheme.roundedRect(graphics, x - 1, y - 1, CUBE + 2, CUBE + 2, 3, (glow << 24) | (color & 0xFFFFFF));
		KapyTheme.roundedRect(graphics, x, y, CUBE, CUBE, 2, (alpha << 24) | (color & 0xFFFFFF));
	}

	private static String fit(Font font, String text, int available) {
		if (available <= 0) {
			return "";
		}
		if (font.width(text) <= available) {
			return text;
		}

		String ellipsis = "...";
		int limit = Math.max(0, available - font.width(ellipsis));
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (font.width(builder.toString() + character) > limit) {
				break;
			}
			builder.append(character);
		}
		return builder + ellipsis;
	}

	private static void drawBlackCard(GuiGraphics graphics, int x, int y, int width, int height) {
		KapyTheme.roundedRect(graphics, x + 1, y + 2, width, height, 6, 0x33000000);
		KapyTheme.roundedRect(graphics, x, y, width, height, 6, 0xFF23232A);
		KapyTheme.roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, 5, 0xF20A0A0C);
		graphics.fill(x + 5, y + 1, x + width - 5, y + 2, 0x1AFFFFFF);
		if (height > 14) {
			graphics.fill(x + 2, y + 4, x + 3, y + height - 4, 0xFF3A3A44);
		}
	}

	private static void drawGlassCard(GuiGraphics graphics, int x, int y, int width, int height) {
		if (width < 4 || height < 4) {
			return;
		}

		// Soft shadow, light rim, frosted body: layered translucency stands in
		// for a real blur, which the GUI pipeline cannot do.
		KapyTheme.roundedRect(graphics, x + 1, y + 3, width, height, 8, 0x3D000000);
		KapyTheme.roundedRect(graphics, x, y, width, height, 8, 0x59FFFFFF);
		KapyTheme.roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, 7, 0x4A16202E);

		int sheen = Math.max(4, height / 3);
		graphics.fillGradient(x + 3, y + 1, x + width - 3, y + sheen, 0x4DFFFFFF, 0x00FFFFFF);
		graphics.fillGradient(x + 3, y + height - sheen, x + width - 3, y + height - 1, 0x00000000, 0x2690D8FF);
		graphics.fill(x + 7, y + 1, x + width - 7, y + 2, 0x9EFFFFFF);

		if (height > 16) {
			graphics.fill(x + 2, y + 5, x + 3, y + height - 5, 0x5CFFFFFF);
		}
	}

}
