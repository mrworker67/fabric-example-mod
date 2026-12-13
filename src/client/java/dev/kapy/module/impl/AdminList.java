package dev.kapy.module.impl;

import dev.kapy.KapyClient;
import dev.kapy.event.HudRenderEvent;
import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.module.impl.support.StaffScanner;
import dev.kapy.setting.BooleanSetting;
import dev.kapy.setting.ColorPaletteSetting;
import dev.kapy.setting.PositionSetting;
import dev.kapy.setting.StringListSetting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Admin List (Staff List) - Shows online admins with skin heads. Uses the main HUD opacity.
 *
 * <p>Rank scanning: while this module is enabled (and "Rank Scan" is on), it
 * scans tab players' rank/nametag text for staff ranks (admin, sradmin,
 * jrhelper, srhelper, mod, owner, ...; builder/media are NOT staff ranks).
 * Every scanned staff member's name is written into the "Admins" setting
 * below, so you can see/edit the list in the ClickGUI (click Admins to
 * expand it; click a name to remove it). Scanned names are cached in the
 * config, so later sessions recognise the same people even before a rescan.
 * Rows use simple coloured tiles instead of downloaded skin heads (lighter
 * and safer on mobile/Pojav/Zalith).
 */
public class AdminList extends Module {
	private final ColorPaletteSetting accentColor = new ColorPaletteSetting("Accent Color", 0xFFFF5555);
	private final StringListSetting admins = new StringListSetting("Admins", List.of());
	private final BooleanSetting showOffline = new BooleanSetting("Show Offline", false);
	private final PositionSetting position = new PositionSetting("Position", 10, 40);
	private final BooleanSetting rankScan = new BooleanSetting("Rank Scan", true);
	private final BooleanSetting showVanished = new BooleanSetting("Show Vanished", true);
	private final dev.kapy.setting.StringSetting addName = new dev.kapy.setting.StringSetting("Add Name", "");

	public AdminList() {
		super("Admin List", "Shows online admins with skin heads. Uses the main HUD opacity.", ModuleCategory.DONUT, 0L);
	}

	@Override
	public void init() {
		addSettings(accentColor, admins, addName, showOffline, position, rankScan, showVanished);
		// "Add Name" box: type a name + Enter to add it to the Admins list
		// yourself (the same list the scanner writes scanned names into).
		addName.onChanged(() -> {
			String name = addName.getValue().trim();
			if (name.isEmpty()) {
				return;
			}
			addName.setValue(""); // clear the box (re-fires listener, blank guard returns)
			boolean exists = admins.getValue().stream().anyMatch(n -> n.equalsIgnoreCase(name));
			if (exists) {
				return;
			}
			List<String> updated = new ArrayList<>(admins.getValue());
			updated.add(name);
			admins.setValue(updated);
			StaffScanner.unignoreName(name);
			KapyClient kapy = KapyClient.getInstance();
			if (kapy != null) {
				kapy.saveConfigSoon();
			}
		});
	}

	public StringListSetting getAdminsSetting() {
		return admins;
	}

	@Override
	public void onDisable() {
		// Tracking lives in the shared scanner and is harmless while disabled;
		// it simply stops being refreshed/used.
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.level == null || mc.getConnection() == null) {
			return;
		}
		if (!rankScan.isValue()) {
			return;
		}
		// Writes every scanned staff name into the Admins setting (visible in
		// the ClickGUI and persisted), like a notebook the scanner fills in.
		Set<String> known = lowerCaseNames(admins.getValue());
		List<String> additions = new ArrayList<>();
		for (StaffScanner.Tracked tracked : StaffScanner.scan(mc)) {
			if (!tracked.staff || tracked.name == null || tracked.name.isEmpty()) {
				continue;
			}
			if (StaffScanner.isIgnored(tracked.name)) {
				continue;
			}
			if (!known.contains(tracked.name.toLowerCase())) {
				additions.add(tracked.name);
				known.add(tracked.name.toLowerCase());
			}
		}
		if (!additions.isEmpty()) {
			List<String> updated = new ArrayList<>(admins.getValue());
			updated.addAll(additions);
			admins.setValue(updated);
			KapyClient kapy = KapyClient.getInstance();
			if (kapy != null) {
				kapy.saveConfigSoon();
			}
		}
	}

	@Subscribe
	public void onHudRender(HudRenderEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.font == null || mc.level == null || mc.getConnection() == null) {
			return;
		}
		List<Row> rows = buildRows(mc);
		if (rows.isEmpty()) {
			return;
		}
		GuiGraphics graphics = event.graphics;
		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		int x = Math.max(0, Math.min((int) position.getX(), Math.max(0, screenW - 40)));
		int y = Math.max(0, Math.min((int) position.getY(), Math.max(0, screenH - 20)));
		// Never draw past the bottom of small/mobile screens.
		int maxRows = Math.max(0, (screenH - y - 18) / 13);
		if (rows.size() > maxRows) {
			rows = rows.subList(0, maxRows);
		}
		String title = "Staff List (" + rows.size() + ")";
		int panelW = mc.font.width(title) + 20;
		for (Row row : rows) {
			panelW = Math.max(panelW, mc.font.width(row.text) + 30);
		}
		int panelH = 14 + rows.size() * 13 + 4;
		graphics.fill(x, y, x + panelW, y + panelH, 0xB8111118);
		graphics.fill(x, y, x + panelW, y + 1, accentColor.getValue());
		graphics.drawString(mc.font, Component.literal(title), x + 6, y + 3, accentColor.getValue(), false);
		int ry = y + 16;
		for (Row row : rows) {
			// Coloured initial tile (mobile-safe alternative to skin heads).
			graphics.fill(x + 5, ry, x + 15, ry + 10, row.tileColor);
			String initial = row.name.isEmpty() ? "?" : row.name.substring(0, 1).toUpperCase();
			graphics.drawString(mc.font, Component.literal(initial), x + 7, ry + 1, 0xFFFFFFFF, false);
			int dotColor = row.vanished ? 0xFFFF5555 : row.visible ? 0xFF55FF88 : 0xFFAAAAAA;
			graphics.fill(x + 18, ry + 4, x + 21, ry + 7, dotColor);
			graphics.drawString(mc.font, Component.literal(row.text), x + 24, ry + 1, row.textColor, false);
			ry += 13;
		}
	}

	private record Row(String name, String text, boolean visible, boolean vanished, int tileColor, int textColor) {
	}

	private List<Row> buildRows(Minecraft mc) {
		long now = System.currentTimeMillis();
		Set<String> manualLower = lowerCaseNames(admins.getValue());
		Set<String> inTabLower = new HashSet<>();
		for (var info : mc.getConnection().getOnlinePlayers()) {
			inTabLower.add(info.getProfile().name().toLowerCase());
		}
		Set<String> visibleLower = new HashSet<>();
		for (var player : mc.level.players()) {
			visibleLower.add(player.getGameProfile().name().toLowerCase());
		}

		List<Row> rows = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		// Scanned staff first (with rank + vanish state from the scanner).
		if (rankScan.isValue()) {
			for (StaffScanner.Tracked tracked : StaffScanner.scan(mc)) {
				if (!tracked.staff || tracked.name == null || tracked.name.isEmpty()) {
					continue;
				}
				String key = tracked.name.toLowerCase();
				if (!seen.add(key)) {
					continue;
				}
				boolean vanished = tracked.isVanishedCandidate(now, 5000, 96);
				if (vanished && !showVanished.isValue()) {
					continue;
				}
				String rank = tracked.rank != null ? tracked.rank : "Staff";
				String text = tracked.name + " [" + rank + "]" + (vanished ? " VANISHED?" : "");
				rows.add(new Row(tracked.name, text, tracked.visible, vanished,
						rankTileColor(tracked.rank), vanished ? 0xFFFF8888 : 0xFFFFFFFF));
			}
		}
		// Manual entries (typed by the user) that the scanner has not ranked.
		for (String manual : admins.getValue()) {
			String key = manual.toLowerCase();
			if (!seen.add(key)) {
				continue;
			}
			boolean inTab = inTabLower.contains(key);
			boolean visible = visibleLower.contains(key);
			if (!inTab && !showOffline.isValue()) {
				continue;
			}
			String text = manual + (inTab ? "" : " (offline)");
			rows.add(new Row(manual, text, visible, false, 0xFF7A5CFF, 0xFFE8E8F0));
		}
		// Visible first, then tab-only, vanished last? Keep vanished visible but at the end of its group:
		rows.sort((a, b) -> {
			int ga = a.vanished ? 2 : a.visible ? 0 : 1;
			int gb = b.vanished ? 2 : b.visible ? 0 : 1;
			if (ga != gb) {
				return Integer.compare(ga, gb);
			}
			return a.name.compareToIgnoreCase(b.name);
		});
		return rows;
	}

	private static int rankTileColor(String rank) {
		if (rank == null) {
			return 0xFF7A5CFF;
		}
		return switch (rank) {
			case "Owner" -> 0xFFFFAA00;
			case "SrAdmin" -> 0xFFFF5555;
			case "Admin", "HeadAdmin", "SuperAdmin" -> 0xFFFF5555;
			case "JrAdmin" -> 0xFFFF8888;
			case "SrHelper" -> 0xFF55AAFF;
			case "Helper", "JrHelper" -> 0xFF55CCFF;
			case "SrMod", "Mod", "JrMod", "TrialMod", "TMod" -> 0xFFAA55FF;
			default -> 0xFF7A5CFF;
		};
	}

	private static Set<String> lowerCaseNames(List<String> names) {
		Set<String> result = new HashSet<>();
		for (String name : names) {
			if (name != null) {
				result.add(name.trim().toLowerCase());
			}
		}
		return result;
	}
}
