package com.kapy.client.staff;

import com.kapy.client.module.modules.AntiVanishModule;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;

import java.text.Normalizer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Works out which online players are staff.
 *
 * <p>Two sources feed it: names typed into the module, and rank text from the
 * tab list / scoreboard team. Rank words are matched as whole tokens, so a
 * player called "Devilish" is not staff just because "dev" appears inside the
 * name. Media and content-creator ranks are deliberately not in the table.</p>
 */
public final class StaffDirectory {
	/** Manual entries with no detected tag sort above every real rank. */
	public static final int MANUAL_RANK = 200;

	private static final int UNKNOWN_KEYWORD_WEIGHT = 55;

	private static final Map<String, Integer> BASE_RANKS = new LinkedHashMap<>();
	private static final String[] PREFIXES = {"jr", "sr", "head", "trial", "chief", "lead", "exec"};
	private static final String[] PREFIX_BASES = {"staff", "mod", "helper", "admin", "dev", "support"};

	static {
		BASE_RANKS.put("owner", 100);
		BASE_RANKS.put("coowner", 100);
		BASE_RANKS.put("director", 95);
		BASE_RANKS.put("superadmin", 93);
		BASE_RANKS.put("coadmin", 92);
		BASE_RANKS.put("admin", 90);
		BASE_RANKS.put("administrator", 90);
		BASE_RANKS.put("operator", 88);
		BASE_RANKS.put("manager", 86);
		BASE_RANKS.put("management", 86);
		BASE_RANKS.put("lead", 84);
		BASE_RANKS.put("supervisor", 82);
		BASE_RANKS.put("coordinator", 81);
		BASE_RANKS.put("developer", 80);
		BASE_RANKS.put("dev", 80);
		BASE_RANKS.put("coder", 78);
		BASE_RANKS.put("headstaff", 74);
		BASE_RANKS.put("srstaff", 72);
		BASE_RANKS.put("staff", 70);
		BASE_RANKS.put("jrstaff", 68);
		BASE_RANKS.put("headmod", 66);
		BASE_RANKS.put("srmod", 64);
		BASE_RANKS.put("moderator", 62);
		BASE_RANKS.put("mod", 60);
		BASE_RANKS.put("jrmod", 58);
		BASE_RANKS.put("srhelper", 52);
		BASE_RANKS.put("helper", 50);
		BASE_RANKS.put("jrhelper", 48);
		BASE_RANKS.put("support", 45);
		BASE_RANKS.put("trialstaff", 34);
		BASE_RANKS.put("trialmod", 32);
		BASE_RANKS.put("trial", 30);
	}

	public record Entry(UUID id, String name, int rank, boolean vanished, double distance) {
	}

	private final Map<UUID, Integer> rememberedRanks = new HashMap<>();

	/**
	 * Drops remembered ranks when the client changes servers. A staff tag from
	 * one server must never make the same account look like staff on another.
	 */
	public void reset() {
		this.rememberedRanks.clear();
	}

	/**
	 * Rebuilds the visible staff list from the tab list plus any vanished
	 * players AntiVanish currently has evidence for.
	 */
	public List<Entry> refresh(boolean detectRanks, List<String> manualNames, List<String> customKeywords,
			boolean skipNpcs, boolean includeVanished, int maxRows,
			List<AntiVanishModule.VanishedPlayer> vanishedPlayers) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientPacketListener connection = minecraft.getConnection();
		if (minecraft.player == null || connection == null) {
			this.rememberedRanks.clear();
			return List.of();
		}

		UUID selfId = minecraft.player.getUUID();
		Map<String, Integer> ranks = rankTable(customKeywords);
		List<Entry> found = new ArrayList<>();
		Set<UUID> listed = new HashSet<>();

		for (PlayerInfo info : connection.getListedOnlinePlayers()) {
			UUID id = info.getProfile().id();
			String name = info.getProfile().name();
			if (id == null || name == null || name.isEmpty() || id.equals(selfId)) {
				continue;
			}
			if (skipNpcs && isNpc(info)) {
				continue;
			}

			boolean manual = containsName(manualNames, name);
			int detected = detectRanks ? detectRank(info, ranks) : 0;
			if (detected > 0) {
				this.rememberedRanks.put(id, detected);
			}
			// Detected rank wins so auto-filled admin names keep their real order
			// (owner above admin above helper) instead of all tying at the top.
			int rank = detected > 0 ? detected : (manual ? MANUAL_RANK : 0);

			if (rank <= 0) {
				continue;
			}
			listed.add(id);
			found.add(new Entry(id, name, rank, false, 0.0));
		}

		if (includeVanished) {
			for (AntiVanishModule.VanishedPlayer ghost : vanishedPlayers) {
				if (ghost.id().equals(selfId) || listed.contains(ghost.id())) {
					continue;
				}

				int remembered = this.rememberedRanks.getOrDefault(ghost.id(), 0);
				int rank = remembered > 0 ? remembered
						: (containsName(manualNames, ghost.name()) ? MANUAL_RANK : 0);
				if (rank <= 0) {
					continue;
				}
				found.add(new Entry(ghost.id(), ghost.name(), rank, true, ghost.distance()));
			}
		}

		// Remembered ranks exist only so a vanished player keeps their staff
		// status; a long session must not grow the map forever.
		if (this.rememberedRanks.size() > 512) {
			this.rememberedRanks.clear();
		}

		found.sort(Comparator.comparingInt(Entry::rank).reversed()
				.thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER));
		if (found.size() > maxRows) {
			found = new ArrayList<>(found.subList(0, Math.max(0, maxRows)));
		}
		return List.copyOf(found);
	}

	/**
	 * The names of staff currently visible in the tab list. Used by both Staff
	 * List and AntiVanish to fill their "Admins" panels automatically, so the two
	 * modules always agree on who counts as staff.
	 */
	public static List<String> onlineAdmins(List<String> manualNames, List<String> customKeywords,
			boolean skipNpcs) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientPacketListener connection = minecraft.getConnection();
		if (minecraft.player == null || connection == null) {
			return List.of();
		}

		UUID selfId = minecraft.player.getUUID();
		Map<String, Integer> ranks = rankTable(customKeywords);
		List<String> names = new ArrayList<>();
		for (PlayerInfo info : connection.getListedOnlinePlayers()) {
			UUID id = info.getProfile().id();
			String name = info.getProfile().name();
			if (id == null || name == null || name.isEmpty() || id.equals(selfId)) {
				continue;
			}
			if (skipNpcs && isNpc(info)) {
				continue;
			}

			int rank = containsName(manualNames, name) ? MANUAL_RANK : detectRank(info, ranks);
			if (rank > 0) {
				names.add(name);
			}
		}

		// Stable order: the chip panel should not reshuffle every sync.
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return List.copyOf(names);
	}

	/**
	 * The rank weight of a tab entry, or 0 when it carries no staff rank.
	 */
	private static int detectRank(PlayerInfo info, Map<String, Integer> ranks) {
		StringBuilder text = new StringBuilder();

		Component display = info.getTabListDisplayName();
		if (display != null) {
			String displayText = display.getString().trim();
			// A display name that is just the IGN carries no rank, and matching it
			// would list players who happen to be called things like "Admin".
			if (!displayText.isEmpty() && !displayText.equalsIgnoreCase(info.getProfile().name())) {
				text.append(displayText).append(' ');
			}
		}

		PlayerTeam team = info.getTeam();
		if (team != null) {
			Component prefix = team.getPlayerPrefix();
			if (prefix != null) {
				text.append(prefix.getString()).append(' ');
			}
			Component suffix = team.getPlayerSuffix();
			if (suffix != null) {
				text.append(suffix.getString()).append(' ');
			}
		}

		// Rank text only: the plain IGN is never treated as a rank tag.
		return match(text.toString(), ranks);
	}

	private static int match(String text, Map<String, Integer> ranks) {
		// Ranks are styled differently on every server: colours, brackets, pipes,
		// symbols, fullwidth letters, small caps and Cyrillic lookalikes. Fold all
		// of that down to plain lowercase ASCII before matching.
		String[] tokens = fold(text)
				.replaceAll("[^a-z0-9]+", " ")
				.trim()
				.split(" ");

		int best = 0;
		for (int i = 0; i < tokens.length; i++) {
			if (tokens[i].isEmpty()) {
				continue;
			}
			best = Math.max(best, ranks.getOrDefault(tokens[i], 0));
			if (i + 1 < tokens.length) {
				// "JR MOD" and "JR-MOD" collapse to the same lookup key as "jrmod".
				best = Math.max(best, ranks.getOrDefault(tokens[i] + tokens[i + 1], 0));
			}
		}
		return best;
	}

	/**
	 * Base ranks, the generated prefix combinations and any keywords the user
	 * added on top.
	 */
	private static Map<String, Integer> rankTable(List<String> customKeywords) {
		Map<String, Integer> table = new HashMap<>(BASE_RANKS);

		for (String prefix : PREFIXES) {
			int bias = switch (prefix) {
				case "sr" -> 2;
				case "head", "chief" -> 5;
				case "lead", "exec" -> 4;
				case "jr" -> -2;
				case "trial" -> -8;
				default -> 0;
			};
			for (String base : PREFIX_BASES) {
				int weight = BASE_RANKS.getOrDefault(base, UNKNOWN_KEYWORD_WEIGHT);
				table.put(prefix + base, Math.max(1, weight + bias));
			}
		}

		for (String keyword : customKeywords) {
			String clean = keyword.toLowerCase(Locale.ROOT);
			if (clean.isEmpty() || table.containsKey(clean)) {
				continue;
			}
			table.put(clean, BASE_RANKS.getOrDefault(clean, UNKNOWN_KEYWORD_WEIGHT));
		}
		return table;
	}

	/**
	 * Compatibility-decomposes the text (fullwidth and circled letters) and maps
	 * common stylised lookalikes onto the ASCII letter they imitate.
	 */
	private static String fold(String text) {
		String decomposed = Normalizer.normalize(text, Normalizer.Form.NFKD);
		StringBuilder out = new StringBuilder(decomposed.length());
		for (int i = 0; i < decomposed.length(); i++) {
			char character = Character.toLowerCase(decomposed.charAt(i));
			char mapped = foldCharacter(character);
			out.append(mapped == 0 ? character : mapped);
		}
		return out.toString();
	}

	private static char foldCharacter(char character) {
		return switch (character) {
			// Small capitals, popular for "fancy" rank tags.
			case '\u1D00' -> 'a';
			case '\u0299' -> 'b';
			case '\u1D04' -> 'c';
			case '\u1D05' -> 'd';
			case '\u1D07' -> 'e';
			case '\uA730' -> 'f';
			case '\u0262' -> 'g';
			case '\u029C' -> 'h';
			case '\u026A' -> 'i';
			case '\u1D0A' -> 'j';
			case '\u1D0B' -> 'k';
			case '\u029F' -> 'l';
			case '\u1D0D' -> 'm';
			case '\u0274' -> 'n';
			case '\u1D0F' -> 'o';
			case '\u1D18' -> 'p';
			case '\u01EB' -> 'q';
			case '\u0280' -> 'r';
			case '\uA731' -> 's';
			case '\u1D1B' -> 't';
			case '\u1D1C' -> 'u';
			case '\u1D20' -> 'v';
			case '\u1D21' -> 'w';
			case '\u028F' -> 'y';
			case '\u1D22' -> 'z';
			// Cyrillic and Greek letters that look like Latin ones, often used to
			// dodge filters or to decorate a tag.
			case '\u0430' -> 'a';
			case '\u0432' -> 'b';
			case '\u0441' -> 'c';
			case '\u0435' -> 'e';
			case '\u043D' -> 'h';
			case '\u0456' -> 'i';
			case '\u0458' -> 'j';
			case '\u043A' -> 'k';
			case '\u043C' -> 'm';
			case '\u043E' -> 'o';
			case '\u0440' -> 'p';
			case '\u0455' -> 's';
			case '\u0442' -> 't';
			case '\u0443' -> 'y';
			case '\u0445' -> 'x';
			case '\u03B1' -> 'a';
			case '\u03BF' -> 'o';
			default -> 0;
		};
	}

	private static boolean containsName(List<String> names, String name) {
		for (String entry : names) {
			if (entry.equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Server NPCs have no latency and no chat session. Real players on an
	 * online-mode server always have both.
	 */
	private static boolean isNpc(PlayerInfo info) {
		return info.getLatency() <= 0 && !info.hasVerifiableChat();
	}
}
