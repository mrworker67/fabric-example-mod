package com.kapy.client.module.modules;

import com.kapy.client.antivanish.GuardianAlert;
import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.ModuleManager;
import com.kapy.client.module.Modules;
import com.kapy.client.gui.KapyScreen;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ButtonSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.NameListSetting;
import com.kapy.client.module.setting.NumberSetting;
import com.kapy.client.staff.StaffDirectory;
import com.mojang.datafixers.util.Either;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Finds players who are hidden by a vanish plugin but still leak through the
 * player list, entity tracking, waypoints, team entries or nearby interactions.
 */
public class AntiVanishModule extends KapyModule {
	private static final long SETTLE_MS = 3_000L;
	private static final long EVIDENCE_GRACE_MS = 1_000L;
	private static final int ALERT_SCORE = 45;

	public final NameListSetting faceNames = this.register(new NameListSetting("face_name", "Guardian faces", 256));
	public final NameListSetting admins = this.register(new NameListSetting("admins", "Admins", 256));
	public final BooleanSetting adminDetector = this.register(new BooleanSetting("admin_detector", "Admins detector", true));
	public final ButtonSetting alertTest = this.register(new ButtonSetting("alert_test", "Alert test", this::testAlert));
	public final NumberSetting range = this.register(new NumberSetting("range", "Detect range", 64.0, 8.0, 128.0, 8.0));
	public final BooleanSetting jumpscare = this.register(new BooleanSetting("jumpscare", "Guardian jumpscare", true));
	public final BooleanSetting alertSound = this.register(new BooleanSetting("alert_sound", "Alert sound", true));
	public final BooleanSetting chatAlert = this.register(new BooleanSetting("chat_alert", "Chat alert", true));
	public final BooleanSetting showBoxes = this.register(new BooleanSetting("show_boxes", "Show boxes", true));
	public final BooleanSetting tracers = this.register(new BooleanSetting("tracers", "Tracers", true));
	public final ColorSetting color = this.register(new ColorSetting("color", "Box colour", 0xFFFF3B3B));
	public final BooleanSetting throughWalls = this.register(new BooleanSetting("through_walls", "Through walls", true));
	public final BooleanSetting glow = this.register(new BooleanSetting("glow", "Glow", true));
	public final NumberSetting fillAlpha = this.register(new NumberSetting("fill_alpha", "Fill alpha", 22.0, 0.0, 100.0, 1.0));
	public final NumberSetting maxDistance = this.register(new NumberSetting("max_distance", "Max distance", 160.0, 16.0, 256.0, 8.0));
	public final NumberSetting fadeSpeed = this.register(new NumberSetting("fade_speed", "Fade speed", 1.0, 0.25, 3.0, 0.25));

	private final Map<UUID, Trace> traces = new ConcurrentHashMap<>();
	private final Set<UUID> listedPlayers = ConcurrentHashMap.newKeySet();
	private final Map<Integer, UUID> entityOwners = new ConcurrentHashMap<>();
	private final Map<Integer, Long> removedEntities = new ConcurrentHashMap<>();
	private final Map<Integer, Long> unknownSince = new ConcurrentHashMap<>();
	private final Map<Integer, Integer> unknownCount = new ConcurrentHashMap<>();
	private final Map<String, Long> orphanTeams = new ConcurrentHashMap<>();

	private volatile List<AABB> boxList = List.of();

	private ClientLevel lastLevel;
	private ClientPacketListener lastConnection;
	private long settleUntil;
	private long lastTickAt;
	private long lastAnonymousChatAt;
	private long lastAnonymousAt;
	private int anonymousScore;
	private boolean tabReady;
	private int adminSyncTimer;

	public AntiVanishModule() {
		super(KapyCategory.DONUTSMP, "anti_vanish", "AntiVanish",
				"Alerts you when a vanished or tab-hidden player is near you.");
	}

	@Override
	public void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		long now = System.currentTimeMillis();

		if (minecraft.level == null || minecraft.player == null) {
			this.clearAll();
			this.lastLevel = null;
			this.lastConnection = null;
			this.lastTickAt = 0L;
			return;
		}

		// Player info survives a dimension change but not a new connection.
		this.syncConnection(minecraft);

		if (minecraft.level != this.lastLevel) {
			this.clearWorldState();
			this.lastLevel = minecraft.level;
			this.lastTickAt = 0L;
			this.adminSyncTimer = 0;
		}

		// Share the Staff List detector: detected admins are mirrored into this
		// module's "Admins" panel too, so both lists match.
		if (this.isEnabled() && this.adminDetector.value() && --this.adminSyncTimer <= 0) {
			this.adminSyncTimer = 40;
			this.syncDetectedAdmins();
		}

		// Keep the module quiet while disabled, but keep tracking player info
		// in the packet handlers so enabling it mid-session is safe - and so the
		// staff list can still show vanished players while this module is off.
		if (!this.tracking()) {
			this.clearWorldState();
			return;
		}

		if (!this.tabReady || now < this.settleUntil) {
			return;
		}

		long delta = this.lastTickAt == 0L ? 0L : Math.min(1000L, now - this.lastTickAt);
		this.lastTickAt = now;
		int decay = (int) Math.max(1L, delta / 500L);

		for (Iterator<Trace> iterator = this.traces.values().iterator(); iterator.hasNext(); ) {
			Trace trace = iterator.next();
			trace.score = Math.max(0, trace.score - decay);
			// Listed players keep their position fresh without earning evidence; a
			// vanish can remove the entity before the next tick, so this last-seen
			// point is what gives the alert a distance to work with.
			long lastPositionAt = Math.max(trace.lastEvidenceAt, trace.lastSeenAt);
			if (trace.pos != null && now - lastPositionAt > 4_000L) {
				trace.pos = null;
			}
			if (trace.waypointDistance >= 0.0 && now - trace.waypointAt > 3_000L) {
				trace.waypointDistance = -1.0;
			}
			if (trace.score == 0 && trace.pos == null && trace.waypointDistance < 0.0
					&& now - trace.firstEvidenceAt > 60_000L) {
				iterator.remove();
			}
		}

		this.anonymousScore = Math.max(0, this.anonymousScore - decay * 3);
		this.prune(now);

		this.reconcileVisiblePlayers(minecraft, now);
		this.evaluateAlerts(minecraft, now);
		this.rebuildBoxes(minecraft);
	}

	public void onPlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet) {
		Set<ClientboundPlayerInfoUpdatePacket.Action> actions = packet.actions();
		boolean adds = actions.contains(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER);
		boolean listedAction = actions.contains(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED);
		if (!adds && !listedAction) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		// The join packets can arrive before the first tick. Mark the connection
		// here so tick() does not wipe the list we are about to build.
		this.syncConnection(minecraft);
		if (minecraft.getConnection() == null) {
			return;
		}

		boolean sawOther = false;
		long now = System.currentTimeMillis();

		for (ClientboundPlayerInfoUpdatePacket.Entry entry : packet.entries()) {
			UUID id = entry.profileId();
			if (this.isSelf(id)) {
				continue;
			}
			sawOther = true;

			String name = "";
			if (adds && entry.profile() != null) {
				name = entry.profile().name();
			}
			if (name.isEmpty()) {
				name = this.resolveName(id);
			}

			if (adds && !listedAction) {
				// ADD_PLAYER does not contain the listed flag on the wire, so a
				// player announced that way is a normal listed player.
				this.markListed(id);
				continue;
			}

			if (entry.listed()) {
				this.markListed(id);
			} else if (this.isLikelyNpc(id)) {
				// Shop and quest NPCs can be hidden from tab as well, but they are
				// not players and must not produce vanish alerts.
				this.markListed(id);
			} else {
				this.markHidden(id, name, now);
			}
		}

		this.tabReady = this.tabReady || sawOther;
	}

	public void onPlayerInfoRemove(ClientboundPlayerInfoRemovePacket packet) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.getConnection() == null) {
			return;
		}

		this.syncConnection(minecraft);
		for (UUID id : packet.profileIds()) {
			if (this.isSelf(id)) {
				continue;
			}
			this.listedPlayers.remove(id);
		}
	}

	public void onAddEntity(ClientboundAddEntityPacket packet) {
		if (!this.tracking() || packet.getType() != EntityType.PLAYER) {
			return;
		}

		UUID id = packet.getUUID();
		if (this.isSelf(id) || this.isLikelyNpc(id)) {
			return;
		}

		long now = System.currentTimeMillis();
		this.entityOwners.put(packet.getId(), id);
		Trace trace = this.trace(id);
		trace.firstEvidenceAt = trace.firstEvidenceAt == 0L ? now : trace.firstEvidenceAt;
		trace.lastEvidenceAt = now;
		trace.lastSeenAt = now;
		trace.pos = new Vec3(packet.getX(), packet.getY(), packet.getZ());
	}

	public void onRemoveEntities(ClientboundRemoveEntitiesPacket packet) {
		if (!this.tracking()) {
			return;
		}

		long now = System.currentTimeMillis();
		for (int entityId : packet.getEntityIds()) {
			this.removedEntities.put(entityId, now);
			this.unknownSince.remove(entityId);
			this.unknownCount.remove(entityId);

			// Keep the last position: vanish plugins often remove the entity in the
			// same breath as the tab entry, and the decay timer retires stale points.
			this.entityOwners.remove(entityId);
		}
	}

	public void onSetEntityData(ClientboundSetEntityDataPacket packet) {
		// Metadata also updates for NPCs, so it is evidence of traffic, not activity.
		this.noteEntity(packet.id(), 1, false);
	}

	public void onSetEquipment(ClientboundSetEquipmentPacket packet) {
		this.noteEntity(packet.getEntity(), 2, false);
	}

	public void onAnimate(ClientboundAnimatePacket packet) {
		this.noteEntity(packet.getId(), 3, true);
	}

	public void onSoundEntity(ClientboundSoundEntityPacket packet) {
		this.noteEntity(packet.getId(), 4, true);
	}

	public void onPassengers(ClientboundSetPassengersPacket packet) {
		this.noteEntity(packet.getVehicle(), 3, true);
		for (int passenger : packet.getPassengers()) {
			this.noteEntity(passenger, 3, true);
		}
	}

	public void onBlockEvent(ClientboundBlockEventPacket packet) {
		if (!this.tracking() || packet.getB0() != 1 || packet.getB1() <= 0) {
			// Chest, barrel and shulker lids use event 1 with the new open count.
			// A count of 0 is a close event, which says nothing about who was there.
			return;
		}

		Block block = packet.getBlock();
		if (block != Blocks.CHEST && block != Blocks.TRAPPED_CHEST && block != Blocks.BARREL
				&& !(block instanceof ShulkerBoxBlock)) {
			return;
		}

		this.handleContainerOpen(packet.getPos());
	}

	public void onBlockUpdate(ClientboundBlockUpdatePacket packet) {
		if (!this.tracking()) {
			return;
		}

		// Barrels animate from their OPEN block state instead of a block event.
		BlockState state = packet.getBlockState();
		if (!state.is(Blocks.BARREL) || !state.getValue(BarrelBlock.OPEN)) {
			return;
		}

		this.handleContainerOpen(packet.getPos());
	}

	private void handleContainerOpen(BlockPos pos) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}

		double blockX = pos.getX() + 0.5;
		double blockY = pos.getY() + 0.5;
		double blockZ = pos.getZ() + 0.5;
		long now = System.currentTimeMillis();

		double range = this.range.value();
		if (squaredDistance(minecraft.player.position(), blockX, blockY, blockZ) > range * range) {
			return;
		}

		// A visible player standing at the container explains the animation.
		for (AbstractClientPlayer player : minecraft.level.players()) {
			if (player.distanceToSqr(blockX, blockY, blockZ) < 36.0) {
				return;
			}
		}

		// One open event with nobody visible at the container is already strong:
		// the lid only moves when a real player interacts with it.
		this.anonymousScore = Math.min(80, this.anonymousScore + 30);
		this.lastAnonymousAt = now;
	}

	public void onPlayerTeam(ClientboundSetPlayerTeamPacket packet) {
		if (!this.tracking() || !this.tabReady || packet.getPlayers().isEmpty()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		String selfName = minecraft.player.getGameProfile().name();
		long now = System.currentTimeMillis();
		for (String name : packet.getPlayers()) {
			if (name.isEmpty() || name.startsWith("\u00a7") || name.equalsIgnoreCase(selfName)) {
				continue;
			}
			if (!this.isNameListed(name)) {
				this.orphanTeams.put(name, now);
				Trace match = this.traceByName(name);
				if (match != null && !this.listedPlayers.contains(match.id)) {
					match.score = Math.min(100, match.score + 20);
				}
			}
		}
	}

	public void onWaypoint(ClientboundTrackedWaypointPacket packet) {
		if (!this.tracking()) {
			return;
		}

		TrackedWaypoint waypoint = packet.waypoint();
		Either<UUID, String> id = waypoint.id();
		UUID uuid = id.left().orElse(null);
		if (uuid == null || this.isSelf(uuid)) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || this.listedPlayers.contains(uuid)) {
			return;
		}

		double distanceSquared;
		try {
			distanceSquared = waypoint.distanceSquared(minecraft.player);
		} catch (RuntimeException exception) {
			return;
		}

		if (!(distanceSquared > 0.01) || distanceSquared > 1.0E9 || Double.isNaN(distanceSquared)) {
			return;
		}

		long now = System.currentTimeMillis();
		Trace trace = this.trace(uuid);
		String name = this.resolveName(uuid);
		if (!name.isEmpty()) {
			trace.name = name;
		}
		trace.firstEvidenceAt = trace.firstEvidenceAt == 0L ? now : trace.firstEvidenceAt;
		trace.lastEvidenceAt = now;
		trace.waypointAt = now;
		trace.waypointDistance = Math.sqrt(distanceSquared);
		trace.activity = true;
		trace.score = Math.min(100, trace.score + 60);
	}

	/**
	 * Preview button: closes the interface and runs the full alert the same way a
	 * real detection would, regardless of the module's enabled state or settings.
	 */
	private void testAlert() {
		Minecraft minecraft = Minecraft.getInstance();
		String face = this.faceNames.random();
		if (face.isEmpty() && minecraft.player != null) {
			face = minecraft.player.getName().getString();
		}

		if (minecraft.screen instanceof KapyScreen) {
			minecraft.setScreen(null);
		}

		GuardianAlert.show(face, face, true);
	}

	public record VanishedPlayer(UUID id, String name, double distance) {
	}

	/**
	 * Hidden players with enough evidence to be called vanished. The staff list
	 * renders these as red rows.
	 */
	public List<VanishedPlayer> vanished() {
		Minecraft minecraft = Minecraft.getInstance();
		List<VanishedPlayer> found = new ArrayList<>();
		if (minecraft.player == null) {
			return found;
		}

		double range = this.range.value();
		for (Trace trace : this.traces.values()) {
			if (this.listedPlayers.contains(trace.id) || trace.score < ALERT_SCORE
					|| !hasVanishEvidence(trace)) {
				continue;
			}

			double distance = -1.0;
			if (trace.pos != null) {
				distance = Math.sqrt(squaredDistance(minecraft.player.position(), trace.pos));
			} else if (trace.waypointDistance >= 0.0) {
				distance = trace.waypointDistance;
			}

			if (distance < 0.0 || distance > range) {
				continue;
			}
			found.add(new VanishedPlayer(trace.id, trace.name.isEmpty() ? "unknown" : trace.name, distance));
		}
		return found;
	}

	/**
	 * True when another module needs the tracker alive while this one is off.
	 */
	public boolean tracksVanished() {
		return Modules.STAFF_LIST.isEnabled() && Modules.STAFF_LIST.tracksVanished();
	}

	private boolean tracking() {
		return this.isEnabled() || this.tracksVanished();
	}

	public List<AABB> boxes() {
		return this.boxList;
	}

	/**
	 * Copies the shared detector's results into the "Admins" panel. Names stay
	 * there after a player vanishes from tab, so detection remains reliable.
	 */
	private void syncDetectedAdmins() {
		List<String> detected = StaffDirectory.onlineAdmins(this.admins.names(),
				Modules.STAFF_LIST.keywords.names(), true);
		boolean changed = false;
		for (String name : detected) {
			changed |= this.admins.add(name);
		}
		if (changed) {
			ModuleManager.save();
		}
	}

	public int color() {
		return this.color.value();
	}

	public boolean showBoxes() {
		return this.showBoxes.value();
	}

	public boolean tracers() {
		return this.tracers.value();
	}

	public boolean throughWalls() {
		return this.throughWalls.value();
	}

	public boolean glow() {
		return this.glow.value();
	}

	public float fillAlpha() {
		return this.fillAlpha.value().floatValue() / 100.0F;
	}

	public double maxDistance() {
		return this.maxDistance.value();
	}

	public float fadeSpeed() {
		return this.fadeSpeed.value().floatValue();
	}

	private void reconcileVisiblePlayers(Minecraft minecraft, long now) {
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			return;
		}

		for (AbstractClientPlayer player : level.players()) {
			if (player == minecraft.player) {
				continue;
			}

			UUID id = player.getUUID();
			if (this.isLikelyNpc(id)) {
				continue;
			}

			Vec3 position = player.position();
			if (this.listedPlayers.contains(id)) {
				// Track normal players quietly so a vanish that removes their entity
				// still has a recent position. No score or activity is added here.
				Trace known = this.trace(id);
				known.pos = position;
				known.lastSeenAt = now;
				continue;
			}

			Trace trace = this.trace(id);
			String name = player.getName().getString();
			if (!name.isEmpty()) {
				trace.name = name;
			}

			if (minecraft.getConnection() != null && minecraft.getConnection().getPlayerInfo(id) == null) {
				// An entity that has no player-info entry at all is either a vanish
				// plugin that removed the tab entry outright, or a plugin NPC. NPCs
				// were filtered above, so treat this as hidden evidence. Normal
				// logouts remove the entity too, so they never reach this branch.
				trace.hidden = true;
				trace.score = Math.min(100, trace.score + 20);
			}

			trace.firstEvidenceAt = trace.firstEvidenceAt == 0L ? now : trace.firstEvidenceAt;
			if (trace.pos != null) {
				double moved = Math.sqrt(squaredDistance(trace.pos, position));
				trace.moved += moved;
				if (trace.moved > 0.5) {
					trace.activity = true;
				}
			}
			trace.pos = position;
			trace.lastSeenAt = now;
			trace.lastEvidenceAt = now;

			if (now - trace.firstEvidenceAt >= 750L) {
				trace.score = Math.min(100, trace.score + 5);
			}
		}
	}

	private void evaluateAlerts(Minecraft minecraft, long now) {
		// Tracking may be running only for the staff list; no alerts then.
		if (!this.isEnabled()) {
			return;
		}

		LocalPlayer self = minecraft.player;
		if (self == null) {
			return;
		}

		double range = this.range.value();
		for (Trace trace : this.traces.values()) {
			if (this.listedPlayers.contains(trace.id) || trace.score < ALERT_SCORE
					|| !hasVanishEvidence(trace)) {
				continue;
			}
			if (now - trace.firstEvidenceAt < EVIDENCE_GRACE_MS) {
				continue;
			}

			double distance = -1.0;
			if (trace.pos != null) {
				distance = Math.sqrt(squaredDistance(self.position(), trace.pos));
			} else if (trace.waypointDistance >= 0.0) {
				distance = trace.waypointDistance;
			}

			if (distance < 0.0 || distance > range) {
				continue;
			}

			String name = trace.name.isEmpty() ? "unknown" : trace.name;
			if (this.chatAlert.value() && now - trace.lastChatAt > 15_000L) {
				trace.lastChatAt = now;
				this.message("Vanish detected: " + name + " (" + Math.round(distance) + "m)");
			}

			if (this.jumpscare.value() && now - trace.lastAlertAt > 15_000L) {
				String face = this.faceNames.random();
				if (face.isEmpty()) {
					face = name;
				}
				if (GuardianAlert.show(name, face, this.alertSound.value())) {
					trace.lastAlertAt = now;
				}
			}
		}

		if (this.anonymousScore >= 25 && now - this.lastAnonymousAt < 4_000L
				&& this.chatAlert.value() && now - this.lastAnonymousChatAt > 25_000L) {
			this.lastAnonymousChatAt = now;
			this.message("Invisible activity nearby");
		}
	}

	private void rebuildBoxes(Minecraft minecraft) {
		// The list feeds both the outlines and the tracers, so it must be built
		// whenever either of them is on; the renderer decides what to draw.
		if (minecraft.player == null || (!this.showBoxes.value() && !this.tracers.value())) {
			this.boxList = List.of();
			return;
		}

		double range = this.range.value();
		List<AABB> boxes = new ArrayList<>();
		for (Trace trace : this.traces.values()) {
			if (this.listedPlayers.contains(trace.id) || trace.pos == null
					|| !hasVanishEvidence(trace) || trace.score < ALERT_SCORE) {
				continue;
			}
			if (Math.sqrt(squaredDistance(minecraft.player.position(), trace.pos)) > range) {
				continue;
			}
			boxes.add(new AABB(
					trace.pos.x - 0.35, trace.pos.y, trace.pos.z - 0.35,
					trace.pos.x + 0.35, trace.pos.y + 1.8, trace.pos.z + 0.35));
		}
		this.boxList = List.copyOf(boxes);
	}

	private void noteEntity(int entityId, int weight, boolean activityEvidence) {
		if (!this.tracking()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || entityId == minecraft.player.getId()) {
			return;
		}

		long now = System.currentTimeMillis();
		UUID owner = this.entityOwners.get(entityId);
		if (owner != null) {
			Trace trace = this.traces.get(owner);
			if (trace != null) {
				if (activityEvidence) {
					trace.activity = true;
				}
				trace.lastEvidenceAt = now;
				trace.score = Math.min(100, trace.score + weight);
			}
			return;
		}

		if (minecraft.level != null && minecraft.level.getEntity(entityId) != null) {
			return;
		}

		Long removedAt = this.removedEntities.get(entityId);
		if (removedAt != null && now - removedAt < 2_000L) {
			return;
		}

		long first = this.unknownSince.computeIfAbsent(entityId, key -> now);
		int count = this.unknownCount.merge(entityId, 1, Integer::sum);
		if (now - first >= 350L && count >= 3) {
			this.anonymousScore = Math.min(60, this.anonymousScore + weight);
			this.lastAnonymousAt = now;
		}
	}

	private void prune(long now) {
		if (this.removedEntities.size() > 256) {
			this.removedEntities.entrySet().removeIf(entry -> now - entry.getValue() > 5_000L);
		}
		if (this.orphanTeams.size() > 128) {
			this.orphanTeams.entrySet().removeIf(entry -> now - entry.getValue() > 30_000L);
		}
		for (Trace trace : this.traces.values()) {
			if (!trace.activity && trace.pos == null && trace.waypointDistance < 0.0
					&& now - trace.firstEvidenceAt > 120_000L) {
				this.traces.remove(trace.id);
			}
		}
	}

	private Trace trace(UUID id) {
		return this.traces.computeIfAbsent(id, Trace::new);
	}

	private Trace traceByName(String name) {
		for (Trace trace : this.traces.values()) {
			if (!trace.name.isEmpty() && trace.name.equalsIgnoreCase(name)) {
				return trace;
			}
		}
		return null;
	}

	private String resolveName(UUID id) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() != null) {
			PlayerInfo info = minecraft.getConnection().getPlayerInfo(id);
			if (info != null) {
				return info.getProfile().name();
			}
		}
		Trace trace = this.traces.get(id);
		return trace == null ? "" : trace.name;
	}

	private boolean isNameListed(String name) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() == null) {
			return false;
		}
		for (UUID id : this.listedPlayers) {
			PlayerInfo info = minecraft.getConnection().getPlayerInfo(id);
			if (info != null && info.getProfile().name().equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	private boolean isSelf(UUID id) {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && id.equals(minecraft.player.getUUID());
	}

	/**
	 * NPC plugins expose fake players with no ping and no chat session. Real
	 * remote players on an online-mode server always have a non-zero latency.
	 */
	private boolean isLikelyNpc(UUID id) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getConnection() == null) {
			return false;
		}

		PlayerInfo info = minecraft.getConnection().getPlayerInfo(id);
		return info != null && info.getLatency() <= 0 && !info.hasVerifiableChat();
	}

	private void syncConnection(Minecraft minecraft) {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != this.lastConnection) {
			this.clearAll();
			this.lastConnection = connection;
			this.settleUntil = System.currentTimeMillis() + SETTLE_MS;
		}
	}

	private void message(String text) {
		Minecraft.getInstance().gui.getChat().addMessage(Component.literal("[Kapy] " + text));
	}

	private void markListed(UUID id) {
		this.listedPlayers.add(id);
		Trace trace = this.traces.get(id);
		if (trace != null) {
			trace.everListed = true;
			trace.score = 0;
			trace.pos = null;
			trace.waypointDistance = -1.0;
			trace.activity = false;
			trace.hidden = false;
			trace.moved = 0.0;
			trace.firstEvidenceAt = 0L;
		}
	}

	private void markHidden(UUID id, String name, long now) {
		this.listedPlayers.remove(id);
		Trace trace = this.trace(id);
		if (!name.isEmpty()) {
			trace.name = name;
		}
		trace.firstEvidenceAt = trace.firstEvidenceAt == 0L ? now : trace.firstEvidenceAt;
		trace.lastEvidenceAt = now;
		trace.hidden = true;
		trace.score = Math.min(100, trace.score + 55);
	}

	private void clearAll() {
		this.clearWorldState();
		this.listedPlayers.clear();
		this.tabReady = false;
		this.settleUntil = 0L;
		this.lastTickAt = 0L;
		this.adminSyncTimer = 0;
	}

	/**
	 * Clears everything tied to the current world while keeping the player-info
	 * set, which stays valid across respawns and dimension changes.
	 */
	private void clearWorldState() {
		this.traces.clear();
		this.entityOwners.clear();
		this.removedEntities.clear();
		this.unknownSince.clear();
		this.unknownCount.clear();
		this.orphanTeams.clear();
		this.boxList = List.of();
		this.anonymousScore = 0;
		this.lastAnonymousAt = 0L;
		this.lastAnonymousChatAt = 0L;
	}

	/**
	 * Movement/interaction evidence is strong enough for anyone; being hidden from
	 * tab only counts for players we actually saw listed, so servers that hide
	 * everyone from tab cannot turn every entity into an alert.
	 */
	private static boolean hasVanishEvidence(Trace trace) {
		return trace.activity || (trace.hidden && trace.everListed);
	}

	private static double squaredDistance(Vec3 from, Vec3 to) {
		return squaredDistance(from, to.x, to.y, to.z);
	}

	private static double squaredDistance(Vec3 from, double x, double y, double z) {
		double dx = from.x - x;
		double dy = from.y - y;
		double dz = from.z - z;
		return dx * dx + dy * dy + dz * dz;
	}

	private static final class Trace {
		private final UUID id;
		private String name = "";
		private Vec3 pos;
		private double waypointDistance = -1.0;
		private long waypointAt;
		private long firstEvidenceAt;
		private long lastEvidenceAt;
		private long lastSeenAt;
		private long lastAlertAt;
		private long lastChatAt;
		private double moved;
		private int score;
		private boolean activity;
		private boolean hidden;
		private boolean everListed;

		private Trace(UUID id) {
			this.id = id;
		}
	}
}
