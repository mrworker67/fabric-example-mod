package dev.kapy.module.impl;

import dev.kapy.KapyClient;
import dev.kapy.event.HudRenderEvent;
import dev.kapy.event.PlayerTickEvent;
import dev.kapy.event.Subscribe;
import dev.kapy.gui.ClickGuiScreen;
import dev.kapy.module.Module;
import dev.kapy.module.ModuleCategory;
import dev.kapy.setting.ButtonSetting;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/**
 * Anti Vanish Alert - Local hint when a previously visible player remains in
 * tab but disappears for 5 seconds; not proof of staff vanish. (VISUAL)
 *
 * <p>Settings:
 * <ul>
 *   <li><b>Vanish Test</b> (button) - pressing it closes the ClickGUI and
 *       plays the Java Guardian test animation in-game: a guardian swims in,
 *       its eye scans the tab list, then reports whether a vanished player
 *       was detected. The animation is drawn with plain GuiGraphics fills
 *       (no textures/shaders/GL), time-based instead of frame-based, and
 *       scaled from the GUI size, so it works the same on PC and on mobile
 *       launchers (Pojav/Zalith/Android).</li>
 * </ul>
 */
public class AntiVanishAlert extends Module {
	private static final long VANISH_THRESHOLD_MS = 5000;
	private static final long TEST_DURATION_MS = 4500;

	private final ButtonSetting vanishTest = new ButtonSetting("Vanish Test", this::startVanishTest);

	// uuid -> first tick time (ms) the player was in tab but not visible
	private final Map<UUID, Long> missingSince = new HashMap<>();
	private final Map<UUID, String> missingNames = new HashMap<>();
	private String lastSuspectedName;

	private long testStartMs = -1;

	public AntiVanishAlert() {
		super("Anti Vanish Alert", "Local hint when a previously visible player remains in tab but disappears for 5 seconds; not proof of staff vanish.", ModuleCategory.VISUAL, 0L);
	}

	@Override
	public void init() {
		addSetting(vanishTest);
	}

	/** Button action: close the GUI, make sure this module is on, play the animation. */
	public void startVanishTest() {
		if (!isEnabled()) {
			setEnabled(true);
		}
		testStartMs = System.currentTimeMillis();
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.screen instanceof ClickGuiScreen) {
			ClickGUI clickGui = KapyClient.getInstance() == null
					? null
					: KapyClient.getInstance().getModuleManager().getModule(ClickGUI.class);
			if (clickGui != null && clickGui.isEnabled()) {
				clickGui.setEnabled(false); // its onDisable closes the screen
			} else {
				mc.setScreen(null);
			}
		}
	}

	@Subscribe
	public void onPlayerTick(PlayerTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.level == null || mc.getConnection() == null || mc.player == null) {
			return;
		}
		Set<UUID> visible = new HashSet<>();
		for (var player : mc.level.players()) {
			visible.add(player.getUUID());
		}
		long now = System.currentTimeMillis();
		Set<UUID> inTab = new HashSet<>();
		for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
			UUID id = info.getProfile().id();
			inTab.add(id);
			if (id.equals(mc.player.getUUID()) || visible.contains(id)) {
				missingSince.remove(id);
				missingNames.remove(id);
			} else {
				missingSince.putIfAbsent(id, now);
				missingNames.put(id, info.getProfile().name());
			}
		}
		// Players who left the tab entirely are no longer suspicious.
		missingSince.keySet().retainAll(inTab);
		missingNames.keySet().retainAll(inTab);

		lastSuspectedName = null;
		for (Map.Entry<UUID, Long> entry : missingSince.entrySet()) {
			if (now - entry.getValue() >= VANISH_THRESHOLD_MS) {
				lastSuspectedName = missingNames.get(entry.getKey());
				break;
			}
		}
	}

	@Subscribe
	public void onHudRender(HudRenderEvent event) {
		if (testStartMs < 0) {
			return;
		}
		long elapsed = System.currentTimeMillis() - testStartMs;
		if (elapsed > TEST_DURATION_MS) {
			testStartMs = -1;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.font == null) {
			return;
		}
		drawGuardianAnimation(event.graphics, mc, elapsed);
	}

	// ------------------------------------------------------------------
	// Java Guardian animation (procedural pixel guardian, fill-only)
	// ------------------------------------------------------------------

	private void drawGuardianAnimation(GuiGraphics graphics, Minecraft mc, long elapsedMs) {
		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		int unit = Math.max(2, Math.min(6, Math.min(screenW, screenH) / 34));
		float t = elapsedMs / 1000f;

		// Fade in/out (alpha 0..1), ease the guardian in from the left.
		float fade = Math.min(1f, Math.min(elapsedMs / 400f, (TEST_DURATION_MS - elapsedMs) / 500f));
		if (fade <= 0f) {
			return;
		}
		float enter = Math.min(1f, elapsedMs / 900f);
		float easeEnter = 1f - (1f - enter) * (1f - enter);

		int cx = screenW / 2;
		int cy = screenH / 2 + (int) (Math.sin(t * 2.2f) * unit * 1.5f); // gentle bob
		int gx = (int) (cx - 6 * unit - (1f - easeEnter) * screenW * 0.4f); // body left edge
		int bodyW = 13 * unit;
		int bodyH = 8 * unit;

		drawSonarRings(graphics, gx + bodyW / 2, cy, elapsedMs, unit, fade);
		drawGuardianBody(graphics, gx, cy, bodyW, bodyH, unit, t, elapsedMs, fade);

		String title = "VANISH TEST";
		int titleW = mc.font.width(title);
		graphics.drawString(mc.font, Component.literal(title), cx - titleW / 2, cy - bodyH - 18,
				alpha(0xFF7A5CFF, fade), false);

		String status;
		int statusColor;
		if (elapsedMs < 3000) {
			status = "Scanning tab list...";
			statusColor = 0xFFE8E8F0;
		} else if (lastSuspectedName != null) {
			status = "Suspect vanished: " + lastSuspectedName;
			statusColor = 0xFFFF5555;
		} else {
			status = "No vanished players detected";
			statusColor = 0xFF55FF88;
		}
		int statusW = mc.font.width(status);
		graphics.drawString(mc.font, Component.literal(status), cx - statusW / 2, cy + bodyH + 8,
				alpha(statusColor, fade), false);
	}

	private void drawGuardianBody(GuiGraphics graphics, int x, int y, int bodyW, int bodyH, int unit, float t, long elapsedMs, float fade) {
		int rx = bodyW / 2;
		int ry = bodyH / 2;

		// Tail fin (right): orange fan wagging with sin(time).
		int wag = (int) (Math.sin(t * 5f) * unit * 1.5f);
		int tailX = x + bodyW - unit;
		int tailColor = alpha(0xFFC8762A, fade);
		for (int i = -3; i <= 3; i++) {
			int spread = 3 - Math.abs(i);
			graphics.fill(tailX, y + i * unit + wag - unit / 2, tailX + (spread + 1) * unit, y + i * unit + wag + unit, tailColor);
		}

		// Body: horizontal slices of an ellipse, shaded darker towards the bottom.
		for (int row = -ry; row < ry; row += unit) {
			double frac = (double) row / ry;
			int halfW = (int) (rx * Math.sqrt(Math.max(0, 1 - frac * frac)));
			int color;
			if (row < -ry / 2) {
				color = 0xFF9DB8C4;      // light top
			} else if (row < 0) {
				color = 0xFF7FA0AE;      // mid
			} else {
				color = 0xFF5E7D8C;      // dark bottom
			}
			graphics.fill(x + rx - halfW, y + row, x + rx + halfW, y + row + unit, alpha(color, fade));
		}

		// Tail stem connecting body to fin.
		graphics.fill(x + bodyW - 2 * unit, y - unit, x + bodyW + unit, y + unit, alpha(0xFF7FA0AE, fade));

		// Spikes along the top arc (orange tips, like the Java guardian).
		for (int i = -2; i <= 2; i++) {
			int sx = x + rx + i * unit * 2;
			int sy = y - ry + Math.abs(i) * unit / 2;
			graphics.fill(sx, sy - unit, sx + unit, sy, alpha(0xFFC8762A, fade));
			graphics.fill(sx, sy - 2 * unit, sx + unit, sy - unit, alpha(0xFF7FA0AE, fade));
		}

		// Side fin (bottom-left), flapping.
		int flap = (int) (Math.sin(t * 5f + 1f) * unit);
		graphics.fill(x + unit, y + ry - unit + flap, x + 3 * unit, y + ry + flap, alpha(0xFFC8762A, fade));

		// Eye: white block with a pupil that scans; pupil turns red in the verdict phase.
		int eyeX = x + 2 * unit;
		int eyeY = y - 2 * unit;
		graphics.fill(eyeX, eyeY, eyeX + 3 * unit, eyeY + 3 * unit, alpha(0xFFFFFFFF, fade));
		int pupilOffset = elapsedMs < 3000
				? (int) (Math.sin(t * 1.8f) * unit) // scanning left-right
				: unit;                              // locked on
		int pupilColor = elapsedMs < 3000 ? 0xFF3E7A3E : 0xFFFF2222;
		graphics.fill(eyeX + unit + pupilOffset, eyeY + unit, eyeX + 2 * unit + pupilOffset, eyeY + 2 * unit, alpha(pupilColor, fade));
		if (elapsedMs >= 3000) {
			// Red glare outline in verdict phase.
			int glare = alpha(0xFFFF2222, fade * 0.6f);
			graphics.fill(eyeX - unit, eyeY - unit, eyeX + 4 * unit, eyeY, glare);
			graphics.fill(eyeX - unit, eyeY + 3 * unit, eyeX + 4 * unit, eyeY + 4 * unit, glare);
			graphics.fill(eyeX - unit, eyeY, eyeX, eyeY + 3 * unit, glare);
			graphics.fill(eyeX + 3 * unit, eyeY, eyeX + 4 * unit, eyeY + 3 * unit, glare);
		}

		// Mouth line.
		graphics.fill(x + 2 * unit, y + 3 * unit, x + 5 * unit, y + 3 * unit + Math.max(1, unit / 2), alpha(0xFF39505C, fade));
	}

	private void drawSonarRings(GuiGraphics graphics, int cx, int cy, long elapsedMs, int unit, float fade) {
		// Expanding square sonar rings every 1.5s (fill-only, mobile/GL-safe).
		long cycle = elapsedMs % 1500;
		float progress = cycle / 1500f;
		int radius = (int) (progress * 16 * unit);
		int ringFade = (int) (255 * fade * (1f - progress));
		int color = (ringFade << 24) | 0x66CCFF;
		int th = Math.max(1, unit / 2);
		graphics.fill(cx - radius, cy - radius, cx + radius, cy - radius + th, color);
		graphics.fill(cx - radius, cy + radius - th, cx + radius, cy + radius, color);
		graphics.fill(cx - radius, cy - radius, cx - radius + th, cy + radius, color);
		graphics.fill(cx + radius - th, cy - radius, cx + radius, cy + radius, color);
	}

	private static int alpha(int argb, float fade) {
		int a = (int) (((argb >> 24) & 0xFF) * Math.max(0f, Math.min(1f, fade)));
		return (a << 24) | (argb & 0x00FFFFFF);
	}
}
