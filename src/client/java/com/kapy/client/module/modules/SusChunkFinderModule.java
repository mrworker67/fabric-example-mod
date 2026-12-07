package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.gui.KapyTheme;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NumberSetting;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds chunks that look like player bases using only data the client already
 * received. Nothing is sent to the server: chunk packets, light packets and
 * block updates only mark a chunk dirty, and the scan reads the local chunk
 * sections.
 *
 * <p>The scan is budgeted per tick, results are cached per chunk, and clusters
 * are rebuilt a few times per second. Rendering is split between the gizmo world
 * pass (tinted boxes and tracers) and the HUD pass (floating labels and the
 * scanner widget) by {@code EspRenderer}.</p>
 */
public class SusChunkFinderModule extends KapyModule {
	private static final int STRONG_COUNT = 7;
	private static final int GROWTH_COUNT = 7;

	private static final int SPAWNER = 0;
	private static final int SHULKER = 1;
	private static final int BEACON = 2;
	private static final int VALUABLE = 3;
	private static final int UTILITY = 4;
	private static final int REDSTONE = 5;
	private static final int CONCRETE = 6;

	private static final int AMETHYST = 0;
	private static final int KELP = 1;
	private static final int CAVE_VINE = 2;
	private static final int LONG_VINE = 3;
	private static final int BAMBOO = 4;
	private static final int COCOA = 5;
	private static final int BEE_NEST = 6;

	private static final int LONG_VINE_MIN = 9;
	private static final int MINED_SHELL_MIN = 24;

	/** One place for every scoring and scan-budget constant. */
	private static final class Scoring {
		private static final long SCAN_BUDGET_NANOS = 1_000_000L;
		private static final int MAX_CHUNKS_PER_TICK = 8;
		private static final long BLOCK_DEBOUNCE_NANOS = 200_000_000L;
		private static final long LIGHT_DEBOUNCE_NANOS = 1_000_000_000L;
		private static final int REBUILD_INTERVAL_TICKS = 10;
		private static final float ACTIVITY_DECAY = 0.9993F;
		private static final float ACTIVITY_PER_BLOCK = 0.35F;
		private static final float ACTIVITY_PER_LIGHT = 0.15F;
		private static final float ACTIVITY_PER_CHUNK = 0.10F;
		private static final float ACTIVITY_MAX = 2.0F;

		private static final double SPAWNER_WEIGHT = 1.20;
		private static final double SHULKER_WEIGHT = 1.90;
		private static final double BEACON_WEIGHT = 1.80;
		private static final double VALUABLE_WEIGHT = 0.50;
		private static final double UTILITY_WEIGHT = 0.32;
		private static final double REDSTONE_WEIGHT = 0.20;
		private static final double CONCRETE_WEIGHT = 0.15;

		private static final double AMETHYST_WEIGHT = 0.14;
		private static final double KELP_WEIGHT = 0.06;
		private static final double CAVE_VINE_WEIGHT = 0.10;
		private static final double LONG_VINE_WEIGHT = 0.18;
		private static final double BAMBOO_WEIGHT = 0.12;
		private static final double COCOA_WEIGHT = 0.10;
		private static final double BEE_NEST_WEIGHT = 0.35;

		private static final double STRONG_CAP = 7.5;
		private static final double GROWTH_CAP = 3.0;
		private static final double ANBS_UNNATURAL_WEIGHT = 0.55;
		private static final double ANBS_LIGHT_WEIGHT = 0.35;
		private static final double ANBS_CAP = 1.5;

		private static final double ACTIVITY_WEIGHT = 0.65;
		private static final double ACTIVITY_EXPONENT = 5.0;
		private static final double GEODE_BONUS = 0.35;
		private static final int GEODE_CAP = 3;
		private static final double CLUSTER_BONUS = 0.02;
		private static final double CLUSTER_BONUS_CAP = 0.20;

		private static final double SUSPICIOUS_STRONG = 1.0;
		private static final double SUSPICIOUS_GROWTH = 0.10;
		private static final double MAX_RENDER_DISTANCE = 256.0;
		private static final double FADE_START = 160.0;
	}

	public enum Method {
		CLASSIC("Classic"),
		ANBS_PLUS("ANBS+ Scan");

		private final String label;

		Method(String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}

	public enum Style {
		KAPY("Kapy"),
		LOGO("Logo");

		private final String label;

		Style(String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}

	public final EnumSetting<Method> method = this.register(
			new EnumSetting<>("method", "Method", Method.CLASSIC, Method::label));
	public final NumberSetting spreadRadius = this.register(
			new NumberSetting("spread-radius", "Simulation Distance", 5.0, 2.0, 16.0, 1.0));
	public final NumberSetting sensitivity = this.register(
			new NumberSetting("packet-sensitivity", "Sensitivity", 6.0, 1.0, 20.0, 1.0));

	public final BooleanSetting growthKelp = this.register(
			new BooleanSetting("growth-kelp", "Kelp", true));
	public final BooleanSetting growthCaveVines = this.register(
			new BooleanSetting("growth-cave-vines", "Cave Vines", true));
	public final BooleanSetting growthVines = this.register(
			new BooleanSetting("growth-vines", "Vines", true));
	public final BooleanSetting growthBamboo = this.register(
			new BooleanSetting("growth-bamboo", "Bamboo", true));
	public final BooleanSetting growthCocoa = this.register(
			new BooleanSetting("growth-cocoa", "Cocoa", true));
	public final BooleanSetting growthBeeNests = this.register(
			new BooleanSetting("growth-bee-nests", "Bee Nests", true));

	public final EnumSetting<Style> style = this.register(
			new EnumSetting<>("style", "Style", Style.KAPY, Style::label));
	public final ColorSetting chunkTint = this.register(
			new ColorSetting("chunk-tint", "Chunk Color", 0xFF4D7CFF));
	public final BooleanSetting tracers = this.register(
			new BooleanSetting("tracers", "Tracers", true));
	public final BooleanSetting baseChance = this.register(
			new BooleanSetting("base-chance", "Base Chance", true));
	public final NumberSetting scannerSize = this.register(
			new NumberSetting("scanner-size", "Scanner Size", 65.0, 40.0, 150.0, 5.0));
	public final BooleanSetting detectMined = this.register(
			new BooleanSetting("detect-mined-clusters", "Detect Mined Clusters", false));
	public final ColorSetting minedTint = this.register(
			new ColorSetting("mined-tint", "Mined Color", 0xFFFFB84D));

	private final Long2ObjectOpenHashMap<Chunk> results = new Long2ObjectOpenHashMap<>();
	private final LongLinkedOpenHashSet queue = new LongLinkedOpenHashSet();
	private final LongOpenHashSet visited = new LongOpenHashSet();
	private final LongArrayList stack = new LongArrayList();
	private final int[] vineRun = new int[256];
	private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

	private final List<Chunk> visualChunks = new ArrayList<>();
	private final List<Cluster> clusters = new ArrayList<>();

	private ClientLevel lastLevel;
	private boolean active;
	private int tickCounter;
	private int cachedSensitivity = Integer.MIN_VALUE;
	private int pendingSensitivity = Integer.MIN_VALUE;
	private int rescanDelay;
	private Method cachedMethod;
	private float scanProgress = 1.0F;

	private Cluster nearestCluster;
	private String nearestText = "No clusters";
	private String nearestPercentText = "";
	private String scanPercentText = "100%";
	private int cachedScanPercent = -1;

	private int[] neighborDx = new int[0];
	private int[] neighborDz = new int[0];
	private int neighborRadius;

	public SusChunkFinderModule() {
		super(KapyCategory.BASEFINDING, "sus_chunk_finder", "Sus Chunk Finder",
				"Scores loaded chunks for player-base signals using only client-side data.");
		this.scannerSize.visibleWhen(this.baseChance::value);
		this.minedTint.visibleWhen(this.detectMined::value);
	}

	@Override
	public void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		if (!this.isEnabled()) {
			if (this.active) {
				this.active = false;
				this.clearState();
			}
			return;
		}

		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			if (this.active) {
				this.active = false;
				this.clearState();
			}
			return;
		}

		if (!this.active) {
			this.active = true;
			this.lastLevel = null;
		}

		if (level != this.lastLevel) {
			this.clearState();
			this.lastLevel = level;
			this.rescan(minecraft, level);
			return;
		}

		int sensitivityValue = (int) Math.round(this.sensitivity.value());
		if (this.method.value() != this.cachedMethod) {
			this.rescan(minecraft, level);
			return;
		}
		if (sensitivityValue != this.cachedSensitivity) {
			// Dragging the slider can change the value every tick. Wait for it to
			// settle so a drag does not clear and re-enumerate the whole view.
			if (sensitivityValue != this.pendingSensitivity) {
				this.pendingSensitivity = sensitivityValue;
				this.rescanDelay = 6;
			} else if (this.rescanDelay > 0) {
				this.rescanDelay--;
			}
			if (this.rescanDelay <= 0) {
				this.rescan(minecraft, level);
				return;
			}
		}

		this.tickCounter++;
		for (Chunk chunk : this.results.values()) {
			chunk.activity *= Scoring.ACTIVITY_DECAY;
		}

		this.processQueue(level);
		this.updateProgress();

		if (this.tickCounter % Scoring.REBUILD_INTERVAL_TICKS == 0) {
			this.rebuild(level, minecraft);
		}
	}

	/**
	 * Packet intake. These are called from the client packet listener, which is
	 * already on the client thread. Disabled modules ignore all of it.
	 */
	public void onChunkData(int chunkX, int chunkZ) {
		if (!this.isEnabled()) {
			return;
		}
		long key = ChunkPos.asLong(chunkX, chunkZ);
		Chunk chunk = this.results.get(key);
		if (chunk != null) {
			chunk.activity = Math.min(Scoring.ACTIVITY_MAX, chunk.activity + Scoring.ACTIVITY_PER_CHUNK);
		}
		this.enqueue(key, 0L);
	}

	public void onLightUpdate(int chunkX, int chunkZ) {
		if (!this.isEnabled()) {
			return;
		}
		long key = ChunkPos.asLong(chunkX, chunkZ);
		Chunk chunk = this.results.get(key);
		if (chunk != null) {
			chunk.activity = Math.min(Scoring.ACTIVITY_MAX, chunk.activity + Scoring.ACTIVITY_PER_LIGHT);
		}
		this.enqueue(key, Scoring.LIGHT_DEBOUNCE_NANOS);
	}

	public void onBlockUpdate(int blockX, int blockZ) {
		if (!this.isEnabled()) {
			return;
		}
		long key = ChunkPos.asLong(blockX >> 4, blockZ >> 4);
		Chunk chunk = this.results.get(key);
		if (chunk != null) {
			chunk.activity = Math.min(Scoring.ACTIVITY_MAX, chunk.activity + Scoring.ACTIVITY_PER_BLOCK);
		}
		this.enqueue(key, Scoring.BLOCK_DEBOUNCE_NANOS);
	}

	public void onChunkUnload(int chunkX, int chunkZ) {
		long key = ChunkPos.asLong(chunkX, chunkZ);
		this.results.remove(key);
		this.queue.remove(key);
	}

	/** Marked dirty by a light packet, a block packet or a chunk-data packet. */
	private void enqueue(long key, long debounceNanos) {
		if (this.queue.contains(key)) {
			return;
		}
		Chunk chunk = this.results.get(key);
		long now = System.nanoTime();
		if (chunk != null && debounceNanos > 0L && now - chunk.lastQueuedNanos < debounceNanos) {
			return;
		}
		this.queue.add(key);
		if (chunk != null) {
			chunk.lastQueuedNanos = now;
		}
	}

	private void processQueue(ClientLevel level) {
		long deadline = System.nanoTime() + Scoring.SCAN_BUDGET_NANOS;
		int scanned = 0;
		while (!this.queue.isEmpty() && scanned < Scoring.MAX_CHUNKS_PER_TICK) {
			long key = this.queue.removeFirstLong();
			this.scanChunk(level, key);
			scanned++;
			if (System.nanoTime() >= deadline) {
				break;
			}
		}
	}

	private void scanChunk(ClientLevel level, long key) {
		int chunkX = ChunkPos.getX(key);
		int chunkZ = ChunkPos.getZ(key);
		LevelChunk chunk = level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
		if (chunk == null) {
			this.results.remove(key);
			return;
		}

		Chunk result = this.results.get(key);
		if (result == null) {
			result = new Chunk(key, chunkX, chunkZ);
			// A chunk that just arrived is recent activity by definition. This is
			// also what makes Sensitivity affect a fresh scan without a packet.
			result.activity = Scoring.ACTIVITY_PER_CHUNK;
			this.results.put(key, result);
		}
		result.resetCounts();

		Arrays.fill(this.vineRun, 0);
		LevelChunkSection[] sections = chunk.getSections();
		int minSectionY = chunk.getMinY() >> 4;
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;
		boolean anbs = this.method.value() == Method.ANBS_PLUS;

		for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
			LevelChunkSection section = sections[sectionIndex];
			// 1.21.11's Mojang mappings expose maybeHas(Predicate<BlockState>) for
			// the palette-level check; there is no LevelChunkSection.hasAny here.
			if (section == null || section.hasOnlyAir() || !section.maybeHas(SIGNAL_PREDICATE)) {
				Arrays.fill(this.vineRun, 0);
				continue;
			}

			int baseY = (minSectionY + sectionIndex) << 4;
			for (int y = 0; y < 16; y++) {
				int worldY = baseY + y;
				for (int z = 0; z < 16; z++) {
					int worldZ = baseZ + z;
					int column = z << 4;
					for (int x = 0; x < 16; x++) {
						BlockState state = section.getBlockState(x, y, z);
						Block block = state.getBlock();
						int worldX = baseX + x;
						boolean signal = false;

						if (block == Blocks.SPAWNER) {
							result.strong[SPAWNER]++;
							signal = true;
						} else if (block instanceof ShulkerBoxBlock) {
							result.strong[SHULKER]++;
							signal = true;
						} else if (block == Blocks.BEACON) {
							result.strong[BEACON]++;
							signal = true;
						} else if (VALUABLE_BLOCKS.contains(block)) {
							result.strong[VALUABLE]++;
							signal = true;
						} else if (UTILITY_BLOCKS.contains(block)) {
							result.strong[UTILITY]++;
							signal = true;
						} else if (REDSTONE_BLOCKS.contains(block)) {
							result.strong[REDSTONE]++;
							signal = true;
						} else if (CONCRETE_BLOCKS.contains(block) || block instanceof ConcretePowderBlock) {
							result.strong[CONCRETE]++;
							signal = true;
						}

						if (block == Blocks.AMETHYST_CLUSTER) {
							result.growth[AMETHYST]++;
							signal = true;
						} else if (block == Blocks.KELP && state.hasProperty(KelpBlock.AGE)
								&& state.getValue(KelpBlock.AGE) >= 25) {
							result.growth[KELP]++;
							signal = true;
						} else if (block == Blocks.CAVE_VINES
								&& state.hasProperty(BlockStateProperties.AGE_25)
								&& state.getValue(BlockStateProperties.AGE_25) >= 25) {
							// Only the head has the age property; the body block is a
							// separate block without AGE. Reading it from the body would
							// throw at runtime.
							result.growth[CAVE_VINE]++;
							signal = true;
						} else if (block == Blocks.BAMBOO && state.hasProperty(BambooStalkBlock.AGE)
								&& state.getValue(BambooStalkBlock.AGE) >= 1) {
							result.growth[BAMBOO]++;
							signal = true;
						} else if (block == Blocks.COCOA && state.hasProperty(CocoaBlock.AGE)
								&& state.getValue(CocoaBlock.AGE) >= 2) {
							result.growth[COCOA]++;
							signal = true;
						} else if (block == Blocks.BEE_NEST && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
								&& state.getValue(BeehiveBlock.HONEY_LEVEL) >= 5) {
							result.growth[BEE_NEST]++;
							signal = true;
						}

						if (block == Blocks.VINE) {
							int run = ++this.vineRun[column + x];
							if (run == LONG_VINE_MIN) {
								result.growth[LONG_VINE]++;
								signal = true;
							}
						} else {
							this.vineRun[column + x] = 0;
						}

						if (block == Blocks.AMETHYST_BLOCK || block == Blocks.CALCITE
								|| block == Blocks.SMOOTH_BASALT) {
							result.shellBlocks++;
							signal = true;
						} else if (block == Blocks.BUDDING_AMETHYST) {
							result.budding++;
							signal = true;
						} else if (block == Blocks.AMETHYST_CLUSTER || block == Blocks.SMALL_AMETHYST_BUD
								|| block == Blocks.MEDIUM_AMETHYST_BUD || block == Blocks.LARGE_AMETHYST_BUD) {
							result.buds++;
						}

						if (anbs) {
							if (ANBS_LIGHT_BLOCKS.contains(block)) {
								this.probe.set(worldX, worldY, worldZ);
								if (!level.canSeeSky(this.probe)) {
									result.craftedLight++;
									signal = true;
								}
							} else if (ANBS_UNNATURAL_BLOCKS.contains(block)) {
								result.unnatural++;
								signal = true;
							}
						}

						if (signal && worldY > result.topY) {
							result.topY = worldY;
						}
					}
				}
			}
		}

		result.mined = result.shellBlocks >= MINED_SHELL_MIN
				&& result.budding == 0 && result.buds == 0;

		int top = Math.max(level.getMinY() + 2,
				Math.min(level.getMaxY() - 1, result.topY + 2));
		result.box = new AABB(
				chunkX * 16.0 + 0.05, top - 3.0, chunkZ * 16.0 + 0.05,
				chunkX * 16.0 + 15.95, top + 1.0, chunkZ * 16.0 + 15.95);
	}

	private void updateProgress() {
		int pending = this.queue.size();
		int done = this.results.size();
		this.scanProgress = done + pending == 0 ? 1.0F : done / (float) (done + pending);
		int percent = Math.round(this.scanProgress * 100.0F);
		if (percent != this.cachedScanPercent) {
			this.cachedScanPercent = percent;
			this.scanPercentText = percent + "%";
		}
	}

	private void rescan(Minecraft minecraft, ClientLevel level) {
		this.results.clear();
		this.queue.clear();
		this.visualChunks.clear();
		this.clusters.clear();
		this.visited.clear();
		this.stack.clear();
		this.tickCounter = 0;
		this.scanProgress = 0.0F;
		this.cachedScanPercent = -1;
		this.cachedSensitivity = (int) Math.round(this.sensitivity.value());
		this.pendingSensitivity = this.cachedSensitivity;
		this.rescanDelay = 0;
		this.cachedMethod = this.method.value();
		this.nearestCluster = null;
		this.nearestText = "No clusters";
		this.nearestPercentText = "";

		int radius = Math.min(32, Math.max(2, minecraft.options.renderDistance().get() + 1));
		int centerX = minecraft.player.blockPosition().getX() >> 4;
		int centerZ = minecraft.player.blockPosition().getZ() >> 4;
		for (int chunkX = centerX - radius; chunkX <= centerX + radius; chunkX++) {
			for (int chunkZ = centerZ - radius; chunkZ <= centerZ + radius; chunkZ++) {
				if (level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) != null) {
					this.queue.add(ChunkPos.asLong(chunkX, chunkZ));
				}
			}
		}
		this.updateProgress();
	}

	private void clearState() {
		this.lastLevel = null;
		this.results.clear();
		this.queue.clear();
		this.visualChunks.clear();
		this.clusters.clear();
		this.visited.clear();
		this.stack.clear();
		this.tickCounter = 0;
		this.scanProgress = 1.0F;
		this.cachedSensitivity = Integer.MIN_VALUE;
		this.pendingSensitivity = Integer.MIN_VALUE;
		this.rescanDelay = 0;
		this.cachedMethod = null;
		this.cachedScanPercent = -1;
		this.nearestCluster = null;
		this.nearestText = "No clusters";
		this.nearestPercentText = "";
		this.scanPercentText = "100%";
	}

	private void rebuild(ClientLevel level, Minecraft minecraft) {
		this.visualChunks.clear();
		this.clusters.clear();
		this.visited.clear();

		for (Chunk chunk : this.results.values()) {
			chunk.suspicious = this.isSuspicious(chunk);
			boolean showMined = this.detectMined.value() && chunk.mined;
			if (!chunk.suspicious && !showMined) {
				continue;
			}
			chunk.color = showMined ? this.minedTint.value() : this.chunkTint.value();
			this.visualChunks.add(chunk);
		}

		int radius = (int) Math.round(this.spreadRadius.value());
		this.updateNeighbors(radius);
		int neighborCount = this.neighborDx.length;

		for (Chunk start : this.results.values()) {
			if (!start.suspicious || this.visited.contains(start.key)) {
				continue;
			}

			this.stack.clear();
			this.stack.add(start.key);
			this.visited.add(start.key);

			Cluster cluster = new Cluster(start.key);
			while (!this.stack.isEmpty()) {
				long key = this.stack.popLong();
				Chunk chunk = this.results.get(key);
				if (chunk == null) {
					continue;
				}
				cluster.add(chunk);
				int chunkX = chunk.chunkX;
				int chunkZ = chunk.chunkZ;
				for (int index = 0; index < neighborCount; index++) {
					long neighbor = ChunkPos.asLong(chunkX + this.neighborDx[index],
							chunkZ + this.neighborDz[index]);
					if (this.visited.contains(neighbor)) {
						continue;
					}
					Chunk other = this.results.get(neighbor);
					if (other != null && this.isClusterCandidate(other)) {
						this.visited.add(neighbor);
						this.stack.add(neighbor);
					}
				}
			}

			cluster.finish(level);
			if (cluster.chunks > 0) {
				cluster.percent = this.percent(
						this.strongScore(cluster.strong, cluster.unnatural, cluster.craftedLight),
						this.growthScore(cluster.growth), cluster.activity,
						cluster.mined, cluster.chunks);
				cluster.tier = tierName(cluster.percent);
				cluster.labelLines = this.buildLabel(cluster);
				this.clusters.add(cluster);
			}
		}

		this.updateNearest(minecraft);
	}

	private void updateNeighbors(int radius) {
		if (radius == this.neighborRadius && this.neighborDx.length > 0) {
			return;
		}
		this.neighborRadius = radius;
		int count = 0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz <= radius * radius && (dx != 0 || dz != 0)) {
					count++;
				}
			}
		}
		this.neighborDx = new int[count];
		this.neighborDz = new int[count];
		int index = 0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz <= radius * radius && (dx != 0 || dz != 0)) {
					this.neighborDx[index] = dx;
					this.neighborDz[index] = dz;
					index++;
				}
			}
		}
	}

	private void updateNearest(Minecraft minecraft) {
		Cluster nearest = null;
		double best = Double.MAX_VALUE;
		double playerX = minecraft.player.getX();
		double playerZ = minecraft.player.getZ();
		for (Cluster cluster : this.clusters) {
			double dx = cluster.centerX - playerX;
			double dz = cluster.centerZ - playerZ;
			double distance = dx * dx + dz * dz;
			if (distance < best) {
				best = distance;
				nearest = cluster;
			}
		}
		this.nearestCluster = nearest;

		if (nearest == null) {
			if (!"No clusters".equals(this.nearestText)) {
				this.nearestText = "No clusters";
				this.nearestPercentText = "";
			}
			return;
		}

		int distance = (int) Math.round(Math.sqrt(best));
		String text = nearest.percent + "% " + distance + "m";
		if (!text.equals(this.nearestText)) {
			this.nearestText = text;
			this.nearestPercentText = nearest.percent + "%";
		}
	}

	private boolean isSuspicious(Chunk chunk) {
		double strong = this.strongScore(chunk.strong, chunk.unnatural, chunk.craftedLight);
		double growth = this.growthScore(chunk.growth);
		return strong >= Scoring.SUSPICIOUS_STRONG || growth >= Scoring.SUSPICIOUS_GROWTH;
	}

	/**
	 * Mined geodes may join a nearby suspicious cluster so their bonus is real,
	 * but they never seed a cluster on their own.
	 */
	private boolean isClusterCandidate(Chunk chunk) {
		return chunk.suspicious || (this.detectMined.value() && chunk.mined);
	}

	private double strongScore(int[] strong, int unnatural, int craftedLight) {
		double score = Scoring.SPAWNER_WEIGHT * Math.pow(Math.min(strong[SPAWNER], 6), 0.80);
		score += Scoring.SHULKER_WEIGHT * Math.pow(Math.min(strong[SHULKER], 8), 0.70);
		score += Scoring.BEACON_WEIGHT * Math.pow(Math.min(strong[BEACON], 4), 0.80);
		score += Scoring.VALUABLE_WEIGHT * Math.pow(Math.min(strong[VALUABLE], 64), 0.55);
		score += Scoring.UTILITY_WEIGHT * Math.pow(Math.min(strong[UTILITY], 40), 0.55);
		score += Scoring.REDSTONE_WEIGHT * Math.pow(Math.min(strong[REDSTONE], 40), 0.55);
		score += Scoring.CONCRETE_WEIGHT * Math.pow(Math.min(strong[CONCRETE], 160), 0.55);

		if (this.method.value() == Method.ANBS_PLUS) {
			double extra = Scoring.ANBS_UNNATURAL_WEIGHT * Math.log1p(unnatural)
					+ Scoring.ANBS_LIGHT_WEIGHT * Math.log1p(craftedLight);
			score += Math.min(Scoring.ANBS_CAP, extra);
		}
		return Math.min(Scoring.STRONG_CAP, score);
	}

	private double growthScore(int[] growth) {
		double score = 0.0;
		score += Scoring.AMETHYST_WEIGHT * Math.pow(Math.min(growth[AMETHYST], 20), 0.60);
		if (this.growthKelp.value()) {
			score += Scoring.KELP_WEIGHT * Math.pow(Math.min(growth[KELP], 60), 0.55);
		}
		if (this.growthCaveVines.value()) {
			score += Scoring.CAVE_VINE_WEIGHT * Math.pow(Math.min(growth[CAVE_VINE], 40), 0.55);
		}
		if (this.growthVines.value()) {
			score += Scoring.LONG_VINE_WEIGHT * Math.pow(Math.min(growth[LONG_VINE], 20), 0.60);
		}
		if (this.growthBamboo.value()) {
			score += Scoring.BAMBOO_WEIGHT * Math.pow(Math.min(growth[BAMBOO], 120), 0.55);
		}
		if (this.growthCocoa.value()) {
			score += Scoring.COCOA_WEIGHT * Math.pow(Math.min(growth[COCOA], 30), 0.55);
		}
		if (this.growthBeeNests.value()) {
			score += Scoring.BEE_NEST_WEIGHT * Math.pow(Math.min(growth[BEE_NEST], 8), 0.60);
		}
		return Math.min(Scoring.GROWTH_CAP, score);
	}

	private int percent(double strong, double growth, float activity, int mined, int chunks) {
		double exponent = (this.sensitivity.value() - 6.0) / Scoring.ACTIVITY_EXPONENT;
		double activityMultiplier = Math.pow(1.0 + Scoring.ACTIVITY_WEIGHT * activity, exponent);
		double geodeMultiplier = this.detectMined.value()
				? 1.0 + Scoring.GEODE_BONUS * Math.min(Scoring.GEODE_CAP, mined)
				: 1.0;
		double clusterMultiplier = 1.0 + Math.min(Scoring.CLUSTER_BONUS_CAP,
				Scoring.CLUSTER_BONUS * Math.max(0, chunks - 1));
		double x = (strong + growth) * activityMultiplier * geodeMultiplier * clusterMultiplier;
		if (x <= 0.0) {
			return 1;
		}
		int value = (int) Math.round(100.0 * x / (1.0 + x));
		return Math.max(1, Math.min(99, value));
	}

	public static String tierName(int percent) {
		if (percent < 15) {
			return "Probably natural";
		}
		if (percent < 35) {
			return "Worth a look";
		}
		if (percent < 60) {
			return "Likely a base";
		}
		if (percent < 85) {
			return "Very likely a base";
		}
		return "Almost certain";
	}

	public static int tierColor(int percent) {
		if (percent < 15) {
			return KapyTheme.TEXT_MUTED;
		}
		if (percent < 35) {
			return KapyTheme.ACCENT_HOVER;
		}
		if (percent < 60) {
			return KapyTheme.ACCENT;
		}
		if (percent < 85) {
			return 0xFFFFB84D;
		}
		return KapyTheme.DANGER;
	}

	public List<Chunk> chunks() {
		return this.visualChunks;
	}

	public List<Cluster> clusters() {
		return this.clusters;
	}

	public boolean tracers() {
		return this.tracers.value();
	}

	public Style labelStyle() {
		return this.style.value();
	}

	public double maxRenderDistance() {
		return Scoring.MAX_RENDER_DISTANCE;
	}

	public double fadeStartDistance() {
		return Scoring.FADE_START;
	}

	/** Draws the scanner in ordinary GUI coordinates, outside the ESP pixel pass. */
	public void renderScanner(GuiGraphics graphics, Font font, int screenWidth, int screenHeight) {
		if (!this.isEnabled() || !this.baseChance.value()
				|| Minecraft.getInstance().options.hideGui) {
			return;
		}

		int size = Math.max(40, Math.min(150, (int) Math.round(this.scannerSize.value())));
		int x = Math.max(4, screenWidth - size - 6);
		// Keep the scanner off the default top-right HUD cards (Keystrokes and
		// Staff List both live there).
		int y = Math.max(4, screenHeight - size - 6);
		KapyTheme.panel(graphics, x, y, size, size, 6, KapyTheme.PANEL, KapyTheme.PANEL_BORDER);

		int inner = size - 12;
		String title = size < 60 ? "SUS" : "SUS SCAN";
		graphics.drawString(font, title, x + 6, y + 6, KapyTheme.ACCENT_HOVER, false);
		boolean showPercent = size >= 96;
		if (showPercent) {
			int percentWidth = font.width(this.scanPercentText);
			graphics.drawString(font, this.scanPercentText, x + size - percentWidth - 6, y + 6,
					KapyTheme.TEXT_DIM, false);
		}

		int radarTop = y + 18;
		int radarBottom = y + size - 25;
		if (size >= 60 && radarBottom > radarTop + 8) {
			int centerX = x + size / 2;
			int centerY = (radarTop + radarBottom) / 2;
			int radius = Math.max(8, Math.min((size - 18) / 2, (radarBottom - radarTop) / 2));
			this.drawRadar(graphics, centerX, centerY, radius);
		}

		int barX = x + 6;
		int barY = y + size - 10;
		int barWidth = size - 12;
		graphics.fill(barX, barY, barX + barWidth, barY + 3, 0xFF20222B);
		int filled = Math.round(barWidth * Math.max(0.0F, Math.min(1.0F, this.scanProgress)));
		if (filled > 0) {
			graphics.fill(barX, barY, barX + filled, barY + 3, KapyTheme.ACCENT);
		}

		if (size >= 64) {
			String nearest = this.nearestText;
			if (font.width(nearest) > inner && !this.nearestPercentText.isEmpty()) {
				nearest = this.nearestPercentText;
			}
			graphics.drawString(font, KapyTheme.fit(font, nearest, inner),
					x + 6, y + size - 21, KapyTheme.TEXT_MUTED, false);
		}
	}

	private void drawRadar(GuiGraphics graphics, int centerX, int centerY, int radius) {
		drawRing(graphics, centerX, centerY, radius, KapyTheme.withAlpha(KapyTheme.ACCENT, 55));
		drawRing(graphics, centerX, centerY, Math.max(4, radius / 2), KapyTheme.withAlpha(KapyTheme.ACCENT, 35));
		graphics.fill(centerX - radius, centerY, centerX + radius + 1, centerY + 1,
				KapyTheme.withAlpha(KapyTheme.ACCENT, 30));
		graphics.fill(centerX, centerY - radius, centerX + 1, centerY + radius + 1,
				KapyTheme.withAlpha(KapyTheme.ACCENT, 30));
		graphics.fill(centerX - 1, centerY - 1, centerX + 2, centerY + 2, KapyTheme.ACCENT);

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		double playerX = minecraft.player.getX();
		double playerZ = minecraft.player.getZ();
		double scale = (radius - 2) / 128.0;
		int blips = 0;
		for (int index = 0; index < this.clusters.size(); index++) {
			Cluster cluster = this.clusters.get(index);
			double dx = cluster.centerX - playerX;
			double dz = cluster.centerZ - playerZ;
			if (dx * dx + dz * dz > 128.0 * 128.0) {
				continue;
			}
			int blipX = centerX + (int) Math.round(dx * scale);
			int blipY = centerY + (int) Math.round(dz * scale);
			if (blipX < centerX - radius || blipX > centerX + radius
					|| blipY < centerY - radius || blipY > centerY + radius) {
				continue;
			}
			int color = tierColor(cluster.percent);
			graphics.fill(blipX - 1, blipY - 1, blipX + 2, blipY + 2, color);
			if (++blips >= 24) {
				break;
			}
		}
	}

	private static void drawRing(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
		for (int row = -radius; row <= radius; row++) {
			int half = (int) Math.round(Math.sqrt(Math.max(0, radius * radius - row * row)));
			graphics.fill(centerX - half, centerY + row, centerX - half + 1, centerY + row + 1, color);
			graphics.fill(centerX + half, centerY + row, centerX + half + 1, centerY + row + 1, color);
		}
	}

	private static String plural(String name, int count) {
		if (count == 1) {
			return name;
		}
		return switch (name) {
			case "shulker box" -> "shulker boxes";
			case "valuable block" -> "valuable blocks";
			case "utility block" -> "utility blocks";
			case "redstone part" -> "redstone parts";
			case "amethyst cluster" -> "amethyst clusters";
			case "grown cave vine" -> "grown cave vines";
			case "long vine" -> "long vines";
			case "full bee nest" -> "full bee nests";
			case "crafted light" -> "crafted lights";
			case "unnatural block" -> "unnatural blocks";
			case "max-age kelp", "grown bamboo", "ripe cocoa", "concrete" -> name;
			default -> name + "s";
		};
	}

	private int signalCount(Cluster cluster, int signal) {
		if (signal < STRONG_COUNT) {
			return cluster.strong[signal];
		}
		if (signal < STRONG_COUNT + GROWTH_COUNT) {
			return cluster.growth[signal - STRONG_COUNT];
		}
		return signal == STRONG_COUNT + GROWTH_COUNT ? cluster.unnatural : cluster.craftedLight;
	}

	private boolean growthSignalEnabled(int growth) {
		return switch (growth) {
			case AMETHYST -> true;
			case KELP -> this.growthKelp.value();
			case CAVE_VINE -> this.growthCaveVines.value();
			case LONG_VINE -> this.growthVines.value();
			case BAMBOO -> this.growthBamboo.value();
			case COCOA -> this.growthCocoa.value();
			case BEE_NEST -> this.growthBeeNests.value();
			default -> false;
		};
	}

	private String signalName(int signal, int count) {
		String name;
		if (signal < STRONG_COUNT) {
			name = STRONG_NAMES[signal];
		} else if (signal < STRONG_COUNT + GROWTH_COUNT) {
			name = GROWTH_NAMES[signal - STRONG_COUNT];
		} else {
			name = signal == STRONG_COUNT + GROWTH_COUNT ? "unnatural block" : "crafted light";
		}
		return count + " " + plural(name, count);
	}

	private String[] buildLabel(Cluster cluster) {
		boolean chance = this.baseChance.value();
		String header = chance ? cluster.percent + "% " + cluster.tier : "SUS";
		int signals = this.method.value() == Method.ANBS_PLUS ? STRONG_COUNT + GROWTH_COUNT + 2
				: STRONG_COUNT + GROWTH_COUNT;

		int first = -1;
		int second = -1;
		int third = -1;
		for (int signal = 0; signal < signals; signal++) {
			if (signal >= STRONG_COUNT && signal < STRONG_COUNT + GROWTH_COUNT
					&& !this.growthSignalEnabled(signal - STRONG_COUNT)) {
				continue;
			}
			int count = this.signalCount(cluster, signal);
			if (count <= 0) {
				continue;
			}
			if (first < 0 || count > this.signalCount(cluster, first)) {
				third = second;
				second = first;
				first = signal;
			} else if (second < 0 || count > this.signalCount(cluster, second)) {
				third = second;
				second = signal;
			} else if (third < 0 || count > this.signalCount(cluster, third)) {
				third = signal;
			}
		}

		List<String> lines = new ArrayList<>(6);
		lines.add(header);
		if (first >= 0) {
			lines.add(this.signalName(first, this.signalCount(cluster, first)));
		}
		if (second >= 0) {
			lines.add(this.signalName(second, this.signalCount(cluster, second)));
		}
		if (third >= 0) {
			lines.add(this.signalName(third, this.signalCount(cluster, third)));
		}
		if (first < 0) {
			lines.add("no signals");
		}
		lines.add(cluster.chunks + (cluster.chunks == 1 ? " chunk" : " chunks"));
		if (this.detectMined.value()) {
			lines.add(cluster.mined + (cluster.mined == 1 ? " mined geode" : " mined geodes"));
		}
		return lines.toArray(new String[0]);
	}

	private static final String[] STRONG_NAMES = {
			"spawner", "shulker box", "beacon", "valuable block", "utility block", "redstone part", "concrete"
	};
	private static final String[] GROWTH_NAMES = {
			"amethyst cluster", "max-age kelp", "grown cave vine", "long vine",
			"grown bamboo", "ripe cocoa", "full bee nest"
	};

	private static final Set<Block> VALUABLE_BLOCKS = Set.of(
			Blocks.DIAMOND_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.EMERALD_BLOCK,
			Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK, Blocks.LAPIS_BLOCK,
			Blocks.REDSTONE_BLOCK, Blocks.COAL_BLOCK, Blocks.QUARTZ_BLOCK,
			Blocks.RAW_IRON_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.RAW_COPPER_BLOCK,
			Blocks.ANCIENT_DEBRIS
	);

	private static final Set<Block> UTILITY_BLOCKS = Set.of(
			Blocks.ENCHANTING_TABLE, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL,
			Blocks.ENDER_CHEST, Blocks.BREWING_STAND, Blocks.CONDUIT, Blocks.RESPAWN_ANCHOR,
			Blocks.LODESTONE, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
			Blocks.CRAFTING_TABLE, Blocks.CARTOGRAPHY_TABLE, Blocks.FLETCHING_TABLE,
			Blocks.SMITHING_TABLE, Blocks.LOOM, Blocks.STONECUTTER, Blocks.GRINDSTONE
	);

	private static final Set<Block> REDSTONE_BLOCKS = Set.of(
			Blocks.PISTON, Blocks.STICKY_PISTON, Blocks.OBSERVER, Blocks.HOPPER,
			Blocks.DROPPER, Blocks.DISPENSER, Blocks.COMPARATOR, Blocks.REPEATER,
			Blocks.REDSTONE_LAMP, Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH,
			Blocks.LEVER, Blocks.NOTE_BLOCK, Blocks.TARGET, Blocks.DAYLIGHT_DETECTOR,
			Blocks.TRIPWIRE_HOOK, Blocks.STONE_PRESSURE_PLATE, Blocks.OAK_PRESSURE_PLATE
	);

	private static final Set<Block> CONCRETE_BLOCKS = Set.of(
			Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE,
			Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
			Blocks.PINK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE,
			Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE,
			Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE,
			Blocks.BLACK_CONCRETE
	);

	private static final Set<Block> CONCRETE_POWDER_BLOCKS = Set.of(
			Blocks.WHITE_CONCRETE_POWDER, Blocks.ORANGE_CONCRETE_POWDER, Blocks.MAGENTA_CONCRETE_POWDER,
			Blocks.LIGHT_BLUE_CONCRETE_POWDER, Blocks.YELLOW_CONCRETE_POWDER, Blocks.LIME_CONCRETE_POWDER,
			Blocks.PINK_CONCRETE_POWDER, Blocks.GRAY_CONCRETE_POWDER, Blocks.LIGHT_GRAY_CONCRETE_POWDER,
			Blocks.CYAN_CONCRETE_POWDER, Blocks.PURPLE_CONCRETE_POWDER, Blocks.BLUE_CONCRETE_POWDER,
			Blocks.BROWN_CONCRETE_POWDER, Blocks.GREEN_CONCRETE_POWDER, Blocks.RED_CONCRETE_POWDER,
			Blocks.BLACK_CONCRETE_POWDER
	);

	private static final Set<Block> SHULKER_BLOCKS = Set.of(
			Blocks.SHULKER_BOX, Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX,
			Blocks.MAGENTA_SHULKER_BOX, Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX,
			Blocks.LIME_SHULKER_BOX, Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX,
			Blocks.LIGHT_GRAY_SHULKER_BOX, Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX,
			Blocks.BLUE_SHULKER_BOX, Blocks.BROWN_SHULKER_BOX, Blocks.GREEN_SHULKER_BOX,
			Blocks.RED_SHULKER_BOX, Blocks.BLACK_SHULKER_BOX
	);

	private static final Set<Block> ANBS_LIGHT_BLOCKS = Set.of(
			Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH,
			Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE,
			Blocks.SEA_LANTERN, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT, Blocks.REDSTONE_LAMP,
			Blocks.JACK_O_LANTERN, Blocks.OCHRE_FROGLIGHT, Blocks.VERDANT_FROGLIGHT,
			Blocks.PEARLESCENT_FROGLIGHT
	);

	private static final Set<Block> ANBS_UNNATURAL_BLOCKS = Set.of(
			Blocks.NOTE_BLOCK, Blocks.JUKEBOX, Blocks.TARGET, Blocks.LECTERN,
			Blocks.COMPOSTER, Blocks.CAULDRON, Blocks.WATER_CAULDRON,
			Blocks.LAVA_CAULDRON, Blocks.POWDER_SNOW_CAULDRON, Blocks.BELL,
			Blocks.SEA_LANTERN, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT,
			Blocks.REDSTONE_LAMP, Blocks.DAYLIGHT_DETECTOR, Blocks.TRIPWIRE_HOOK,
			Blocks.TRIPWIRE, Blocks.BEEHIVE
	);

	private static final Set<Block> CANDIDATES = buildCandidates();

	private static Set<Block> buildCandidates() {
		Set<Block> candidates = new HashSet<>();
		candidates.addAll(VALUABLE_BLOCKS);
		candidates.addAll(UTILITY_BLOCKS);
		candidates.addAll(REDSTONE_BLOCKS);
		candidates.addAll(CONCRETE_BLOCKS);
		candidates.addAll(CONCRETE_POWDER_BLOCKS);
		candidates.addAll(SHULKER_BLOCKS);
		candidates.addAll(ANBS_LIGHT_BLOCKS);
		candidates.addAll(ANBS_UNNATURAL_BLOCKS);
		candidates.addAll(Set.of(
				Blocks.SPAWNER, Blocks.BEACON, Blocks.AMETHYST_BLOCK, Blocks.CALCITE,
				Blocks.SMOOTH_BASALT, Blocks.BUDDING_AMETHYST, Blocks.SMALL_AMETHYST_BUD,
				Blocks.MEDIUM_AMETHYST_BUD, Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER,
				Blocks.KELP, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT, Blocks.VINE,
				Blocks.BAMBOO, Blocks.COCOA, Blocks.BEE_NEST
		));
		return candidates;
	}

	private static final Predicate<BlockState> SIGNAL_PREDICATE =
			state -> CANDIDATES.contains(state.getBlock());

	public static final class Chunk {
		private final long key;
		private final int chunkX;
		private final int chunkZ;
		private final int[] strong = new int[STRONG_COUNT];
		private final int[] growth = new int[GROWTH_COUNT];
		private int shellBlocks;
		private int budding;
		private int buds;
		private int unnatural;
		private int craftedLight;
		private int topY;
		private boolean suspicious;
		private boolean mined;
		private float activity;
		private long lastQueuedNanos;
		private AABB box;
		private int color = 0xFFFFFFFF;

		private Chunk(long key, int chunkX, int chunkZ) {
			this.key = key;
			this.chunkX = chunkX;
			this.chunkZ = chunkZ;
			this.topY = Integer.MIN_VALUE;
		}

		private void resetCounts() {
			Arrays.fill(this.strong, 0);
			Arrays.fill(this.growth, 0);
			this.shellBlocks = 0;
			this.budding = 0;
			this.buds = 0;
			this.unnatural = 0;
			this.craftedLight = 0;
			this.topY = Integer.MIN_VALUE;
			this.mined = false;
		}

		public long key() {
			return this.key;
		}

		public AABB box() {
			return this.box;
		}

		public int color() {
			return this.color;
		}
	}

	public static final class Cluster {
		private long id;
		private final int[] strong = new int[STRONG_COUNT];
		private final int[] growth = new int[GROWTH_COUNT];
		private int unnatural;
		private int craftedLight;
		private int chunks;
		private int mined;
		private int percent;
		private String tier = "Probably natural";
		private double sumX;
		private double sumZ;
		private double sumY;
		private double centerX;
		private double centerY;
		private double centerZ;
		private float activity;
		private AABB marker;
		private Vec3 tracerEnd;
		private String[] labelLines = new String[] { "SUS" };

		private Cluster(long id) {
			this.id = id;
		}

		private void add(Chunk chunk) {
			if (chunk.key < this.id) {
				this.id = chunk.key;
			}
			for (int i = 0; i < STRONG_COUNT; i++) {
				this.strong[i] += chunk.strong[i];
			}
			for (int i = 0; i < GROWTH_COUNT; i++) {
				this.growth[i] += chunk.growth[i];
			}
			this.unnatural += chunk.unnatural;
			this.craftedLight += chunk.craftedLight;
			this.chunks++;
			this.mined += chunk.mined ? 1 : 0;
			this.sumX += chunk.chunkX * 16.0 + 8.0;
			this.sumZ += chunk.chunkZ * 16.0 + 8.0;
			this.sumY += chunk.topY;
			this.activity = Math.max(this.activity, chunk.activity);
		}

		private void finish(ClientLevel level) {
			this.centerX = this.sumX / this.chunks;
			this.centerZ = this.sumZ / this.chunks;
			this.centerY = Math.max(level.getMinY() + 4,
					Math.min(level.getMaxY() - 4, this.sumY / this.chunks));
			this.marker = new AABB(this.centerX - 0.4, this.centerY,
					this.centerZ - 0.4, this.centerX + 0.4, this.centerY + 2.4,
					this.centerZ + 0.4);
			this.tracerEnd = new Vec3(this.centerX, this.centerY + 1.2, this.centerZ);
		}

		public long id() {
			return this.id;
		}

		public AABB marker() {
			return this.marker;
		}

		public Vec3 tracerEnd() {
			return this.tracerEnd;
		}

		public String[] labelLines() {
			return this.labelLines;
		}

		public int percent() {
			return this.percent;
		}

		public String tier() {
			return this.tier;
		}
	}
}
