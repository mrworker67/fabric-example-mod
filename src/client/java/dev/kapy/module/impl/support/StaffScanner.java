package dev.kapy.module.impl.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared staff/rank scanner used by Admin List (Staff List) and Anti Vanish.
 *
 * <p>How it works (no code runs while the owning modules are disabled):
 * <ol>
 *   <li>About once a second, read every tab player's rank text: scoreboard
 *       team prefix/suffix (what renders above the head and in tab) plus the
 *       tab display name. Strip colour codes, lowercase, tokenise.</li>
 *   <li>If a token (or joined token pair like "sr"+"admin") matches a known
 *       staff rank keyword, the player is staff. Builder/Media ranks are
 *       deliberately NOT in the keyword list (they are not staff).</li>
 *   <li>Staff are remembered by UUID for the session, so a staff member who
 *       later uses /nick (new name, no rank text) stays recognised.</li>
 *   <li>Visibility tracking: last-seen time and distance for everyone, plus
 *       how long they have been tab-only. Modules decide what counts as
 *       "vanished" using their own threshold/distance settings.</li>
 * </ol>
 */
public final class StaffScanner {
	private static final Logger LOGGER = LoggerFactory.getLogger("kapy");

	/** Rank keywords in priority order (first match wins). No builder/media. */
	private static final List<String> RANK_PRIORITY = List.of(
			"owner", "coowner",
			"headadmin", "superadmin", "senioradmin", "sradmin", "administrator", "admin", "junioradmin", "jradmin",
			"headstaff", "manager",
			"seniormod", "srmod", "moderator", "mod", "juniormod", "jrmod", "trialmod", "tmod",
			"seniorhelper", "srhelper", "helper", "juniorhelper", "jrhelper",
			"supporter", "developer", "dev",
			"trial", "tc", "staff");

	private static final Map<String, String> RANK_LABELS = Map.ofEntries(
			Map.entry("owner", "Owner"), Map.entry("coowner", "Co-Owner"),
			Map.entry("headadmin", "HeadAdmin"), Map.entry("superadmin", "SuperAdmin"),
			Map.entry("senioradmin", "SrAdmin"), Map.entry("sradmin", "SrAdmin"),
			Map.entry("administrator", "Admin"), Map.entry("admin", "Admin"),
			Map.entry("junioradmin", "JrAdmin"), Map.entry("jradmin", "JrAdmin"),
			Map.entry("headstaff", "HeadStaff"), Map.entry("manager", "Manager"),
			Map.entry("seniormod", "SrMod"), Map.entry("srmod", "SrMod"),
			Map.entry("moderator", "Mod"), Map.entry("mod", "Mod"),
			Map.entry("juniormod", "JrMod"), Map.entry("jrmod", "JrMod"),
			Map.entry("trialmod", "TrialMod"), Map.entry("tmod", "TMod"),
			Map.entry("seniorhelper", "SrHelper"), Map.entry("srhelper", "SrHelper"),
			Map.entry("helper", "Helper"),
			Map.entry("juniorhelper", "JrHelper"), Map.entry("jrhelper", "JrHelper"),
			Map.entry("supporter", "Supporter"), Map.entry("developer", "Dev"), Map.entry("dev", "Dev"),
			Map.entry("trial", "Trial"), Map.entry("tc", "TC"), Map.entry("staff", "Staff"));

	public static final class Tracked {
		public UUID id;
		public String name = "";
		public String rank;          // detected rank label, or null
		public boolean staff;        // rank-detected (or remembered by UUID)
		public boolean inTab;
		public boolean visible;
		public long lastVisibleMs = -1;
		public double lastDistance = Double.MAX_VALUE;
		public long absentSinceMs = -1; // first scan where tab-only

		public boolean isVanishedCandidate(long nowMs, long thresholdMs, double maxLastDistance) {
			return inTab && !visible && absentSinceMs > 0
					&& nowMs - absentSinceMs >= thresholdMs
					&& lastVisibleMs > 0
					&& lastDistance <= maxLastDistance;
		}
	}

	private static final Map<UUID, Tracked> TRACKED = new LinkedHashMap<>();
	private static final Map<UUID, String> REMEMBERED_STAFF_RANK = new HashMap<>();
	private static final Set<String> IGNORED_NAMES = new HashSet<>();
	private static long lastScanMs;
	private static boolean scanBroken;

	private StaffScanner() {
	}

	/** Prevents a (name) from being auto-added as scanned staff this session. */
	public static void ignoreName(String name) {
		if (name == null) {
			return;
		}
		IGNORED_NAMES.add(name.toLowerCase());
		// Purge immediately: without this, the stale staff flag / remembered
		// rank would re-add the removed name on the very next scan.
		List<UUID> purge = new ArrayList<>();
		for (Tracked tracked : TRACKED.values()) {
			if (tracked.name != null && tracked.name.equalsIgnoreCase(name)) {
				purge.add(tracked.id);
			}
		}
		for (UUID id : purge) {
			TRACKED.remove(id);
			REMEMBERED_STAFF_RANK.remove(id);
		}
	}

	public static boolean isIgnored(String name) {
		return name != null && IGNORED_NAMES.contains(name.toLowerCase());
	}

	/** Re-allows a name the user previously removed (used when adding manually). */
	public static void unignoreName(String name) {
		if (name != null) {
			IGNORED_NAMES.remove(name.toLowerCase());
		}
	}

	/** Rank keywords that count as staff (for settings/docs). Builder/Media excluded. */
	public static List<String> rankKeywords() {
		return RANK_PRIORITY;
	}

	/** Detects a rank label from raw rank text, or null. Whole-token matching. */
	public static String detectRank(String rawText) {
		return detectRank(rawText, null);
	}

	static String detectRank(String rawText, Set<String> ignore) {
		if (rawText == null || rawText.isEmpty()) {
			return null;
		}
		String lower = stripColors(rawText).toLowerCase();
		String[] tokens = lower.split("[^a-z]+");
		Set<String> tokenSet = new HashSet<>();
		Set<String> joined = new HashSet<>();
		String prev = null;
		for (String token : tokens) {
			if (token.isEmpty()) {
				continue;
			}
			tokenSet.add(token);
			if (prev != null) {
				joined.add(prev + token);
			}
			prev = token;
		}
		for (String keyword : RANK_PRIORITY) {
			if (tokenSet.contains(keyword) || joined.contains(keyword)) {
				return RANK_LABELS.getOrDefault(keyword, keyword);
			}
		}
		return null;
	}

	public static String stripColors(String raw) {
		return raw == null ? "" : raw.replaceAll("§.", "");
	}

	/** Raw rank text for a tab entry: team prefix+suffix, then tab display name. */
	public static String rankTextOf(PlayerInfo info) {
		StringBuilder sb = new StringBuilder();
		try {
			PlayerTeam team = info.getTeam();
			if (team != null) {
				Component prefix = team.getPlayerPrefix();
				Component suffix = team.getPlayerSuffix();
				if (prefix != null) {
					sb.append(prefix.getString()).append(' ');
				}
				if (suffix != null) {
					sb.append(suffix.getString()).append(' ');
				}
			}
			Component tabName = info.getTabListDisplayName();
			if (tabName != null) {
				sb.append(tabName.getString());
			}
		} catch (Exception e) {
			// Team data shape differs on some servers/launchers; fall through.
			LOGGER.debug("Failed to read rank text for {}", info.getProfile().name(), e);
		}
		return sb.toString();
	}

	/**
	 * Runs the scan (throttled to 1/sec, cached between calls) and returns all
	 * tracked players. Callers must themselves be enabled modules; this is
	 * never invoked from an always-on handler.
	 */
	public static Collection<Tracked> scan(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (!scanBroken && now - lastScanMs < 1000 && !TRACKED.isEmpty()) {
			return TRACKED.values();
		}
		lastScanMs = now;
		try {
			doScan(mc, now);
		} catch (Throwable t) {
			scanBroken = true;
			LOGGER.warn("Staff scan disabled after failure: {}", t.toString());
		}
		return TRACKED.values();
	}

	private static void doScan(Minecraft mc, long now) {
		if (mc == null || mc.level == null || mc.getConnection() == null || mc.player == null) {
			return;
		}
		Map<UUID, Double> visibleDistances = new HashMap<>();
		for (Player player : mc.level.players()) {
			visibleDistances.put(player.getUUID(), (double) mc.player.distanceTo(player));
		}

		Set<UUID> inTabNow = new HashSet<>();
		for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
			UUID id = info.getProfile().id();
			if (id.equals(mc.player.getUUID())) {
				continue; // never track ourselves
			}
			inTabNow.add(id);
			Tracked tracked = TRACKED.computeIfAbsent(id, uuid -> {
				Tracked t = new Tracked();
				t.id = uuid;
				return t;
			});
			tracked.name = info.getProfile().name();
			tracked.inTab = true;

			String rank = detectRank(rankTextOf(info));
			boolean ignored = isIgnored(tracked.name);
			String remembered = REMEMBERED_STAFF_RANK.get(id);
			// Staff flag is recomputed fresh every scan (never sticky), so a
			// name the user removed/ignored stops counting immediately.
			if (rank != null && !ignored) {
				tracked.rank = rank;
				tracked.staff = true;
				REMEMBERED_STAFF_RANK.put(id, rank);
			} else if (remembered != null && !ignored) {
				// Nicked/changed name: UUID memory keeps them staff.
				tracked.rank = remembered;
				tracked.staff = true;
			} else {
				tracked.staff = false;
				if (ignored) {
					tracked.rank = null;
				}
			}

			Double dist = visibleDistances.get(id);
			if (dist != null) {
				tracked.visible = true;
				tracked.lastVisibleMs = now;
				tracked.lastDistance = dist;
				tracked.absentSinceMs = -1;
			} else {
				tracked.visible = false;
				if (tracked.absentSinceMs < 0) {
					tracked.absentSinceMs = now;
				}
			}
		}
		// Drop players who left tab entirely (keep remembered staff ranks).
		TRACKED.keySet().retainAll(inTabNow);
		visibleDistances.keySet().retainAll(inTabNow);
	}

	/** Snapshot copy for rendering/sorting. */
	public static List<Tracked> snapshot() {
		return new ArrayList<>(TRACKED.values());
	}

	public static void reset() {
		TRACKED.clear();
		REMEMBERED_STAFF_RANK.clear();
		lastScanMs = 0;
	}
}
