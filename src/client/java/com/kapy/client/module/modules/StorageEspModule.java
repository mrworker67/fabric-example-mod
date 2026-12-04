package com.kapy.client.module.modules;

import com.kapy.client.gui.KapyCategory;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.BooleanSetting;
import com.kapy.client.module.setting.ColorSetting;
import com.kapy.client.module.setting.NumberSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Outlines storage blocks through walls. Chunks are scanned incrementally with a
 * per-tick time budget, so increasing the range does not create frame spikes.
 */
public class StorageEspModule extends KapyModule {
	private static final int MAX_BOXES = 2048;
	private static final long SCAN_BUDGET_NANOS = 1_500_000L;
	private static final int SCAN_COOLDOWN_TICKS = 10;

	public final ColorSetting color = this.register(new ColorSetting("color", "Outline colour", 0xFF4DD9FF));
	public final NumberSetting thickness = this.register(new NumberSetting("thickness", "Outline thickness", 2.0, 1.0, 6.0, 0.5));
	public final BooleanSetting tracers = this.register(new BooleanSetting("tracers", "Tracers", true));
	public final NumberSetting tracerThickness = this.register(new NumberSetting("tracer_thickness", "Tracer thickness", 2.0, 1.0, 6.0, 0.5));
	public final NumberSetting range = this.register(new NumberSetting("range", "Scan range", 12.0, 2.0, 16.0, 1.0));
	public final BooleanSetting chest = this.register(new BooleanSetting("chest", "Chest", true));
	public final BooleanSetting trappedChest = this.register(new BooleanSetting("trapped_chest", "Trapped chest", true));
	public final BooleanSetting enderChest = this.register(new BooleanSetting("ender_chest", "Ender chest", true));
	public final BooleanSetting shulkerBox = this.register(new BooleanSetting("shulker_box", "Shulker box", true));
	public final BooleanSetting barrel = this.register(new BooleanSetting("barrel", "Barrel", true));
	public final BooleanSetting piston = this.register(new BooleanSetting("piston", "Piston", true));
	public final BooleanSetting stickyPiston = this.register(new BooleanSetting("sticky_piston", "Sticky piston", true));
	public final BooleanSetting spawner = this.register(new BooleanSetting("spawner", "Mob spawner", true));
	public final BooleanSetting hopper = this.register(new BooleanSetting("hopper", "Hopper", true));

	private volatile List<AABB> boxes = List.of();
	private volatile List<AABB> tracerBoxes = List.of();
	private final List<AABB> pending = new ArrayList<>();
	private ClientLevel lastLevel;
	private boolean scanning;
	private int scanRadius;
	private int scanCenterChunkX;
	private int scanCenterChunkZ;
	private int scanCursor;
	private int scanTotal;
	private int cooldown;

	public StorageEspModule() {
		super(KapyCategory.DONUTSMP, "storage_esp", "Storage ESP",
				"Outlines chests, barrels, shulkers and other storage blocks through walls.");
	}

	@Override
	public void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (!this.isEnabled() || level == null || minecraft.player == null) {
			this.boxes = List.of();
			this.tracerBoxes = List.of();
			this.scanning = false;
			this.pending.clear();
			this.cooldown = 0;
			this.lastLevel = null;
			return;
		}

		if (level != this.lastLevel) {
			// Old boxes belong to the previous dimension; do not draw them here.
			this.lastLevel = level;
			this.boxes = List.of();
			this.tracerBoxes = List.of();
			this.scanning = false;
			this.pending.clear();
			this.cooldown = 0;
		}

		int radius = Math.min(Math.max(2, (int) Math.round(this.range.value())),
				Math.max(2, minecraft.options.renderDistance().get()));
		int centerChunkX = minecraft.player.blockPosition().getX() >> 4;
		int centerChunkZ = minecraft.player.blockPosition().getZ() >> 4;

		if (this.scanning && (radius != this.scanRadius
				|| Math.abs(centerChunkX - this.scanCenterChunkX) > this.scanRadius
				|| Math.abs(centerChunkZ - this.scanCenterChunkZ) > this.scanRadius)) {
			// The player left the scanned area; abandon the partial pass.
			this.scanning = false;
			this.pending.clear();
			this.cooldown = 0;
		}

		if (!this.scanning) {
			if (this.cooldown > 0) {
				this.cooldown--;
				return;
			}
			this.beginScan(radius, centerChunkX, centerChunkZ);
		}

		long deadline = System.nanoTime() + SCAN_BUDGET_NANOS;
		while (this.scanning && System.nanoTime() < deadline) {
			this.scanStep(level);
		}

		if (!this.scanning) {
			this.boxes = List.copyOf(this.pending);
			this.pending.clear();
			this.cooldown = SCAN_COOLDOWN_TICKS;
			this.rebuildTracers(minecraft.player.position());
		}
	}

	public List<AABB> boxes() {
		return this.boxes;
	}

	public List<AABB> tracerBoxes() {
		return this.tracerBoxes;
	}

	public int color() {
		return this.color.value();
	}

	public float thickness() {
		return this.thickness.value().floatValue();
	}

	public boolean tracers() {
		return this.tracers.value();
	}

	public float tracerThickness() {
		return this.tracerThickness.value().floatValue();
	}

	private void rebuildTracers(Vec3 from) {
		if (this.boxes.isEmpty()) {
			this.tracerBoxes = List.of();
			return;
		}

		List<AABB> sorted = new ArrayList<>(this.boxes);
		sorted.sort(Comparator.comparingDouble(box -> {
			Vec3 center = box.getCenter();
			double dx = center.x - from.x;
			double dy = center.y - from.y;
			double dz = center.z - from.z;
			return dx * dx + dy * dy + dz * dz;
		}));

		int limit = Math.min(64, sorted.size());
		this.tracerBoxes = List.copyOf(sorted.subList(0, limit));
	}

	private void beginScan(int radius, int centerChunkX, int centerChunkZ) {
		this.scanning = true;
		this.pending.clear();
		this.scanRadius = radius;
		this.scanCenterChunkX = centerChunkX;
		this.scanCenterChunkZ = centerChunkZ;
		this.scanCursor = 0;
		this.scanTotal = (radius * 2 + 1) * (radius * 2 + 1);
	}

	private void scanStep(ClientLevel level) {
		if (this.scanCursor >= this.scanTotal) {
			this.scanning = false;
			return;
		}

		int side = this.scanRadius * 2 + 1;
		int index = this.scanCursor++;
		int chunkX = this.scanCenterChunkX + (index % side) - this.scanRadius;
		int chunkZ = this.scanCenterChunkZ + (index / side) - this.scanRadius;

		ClientChunkCache cache = level.getChunkSource();
		LevelChunk chunk = cache.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
		if (chunk != null) {
			this.collect(chunk, chunkX, chunkZ);
		}

		if (this.scanCursor >= this.scanTotal || this.pending.size() >= MAX_BOXES) {
			this.scanning = false;
		}
	}

	private void collect(LevelChunk chunk, int chunkX, int chunkZ) {
		LevelChunkSection[] sections = chunk.getSections();
		int minSectionY = chunk.getMinY() >> 4;
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;

		for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
			LevelChunkSection section = sections[sectionIndex];
			if (section == null || section.hasOnlyAir() || !section.maybeHas(this::isTarget)) {
				continue;
			}

			int baseY = (minSectionY + sectionIndex) << 4;
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						if (!this.isTarget(section.getBlockState(x, y, z))) {
							continue;
						}

						int worldX = baseX + x;
						int worldY = baseY + y;
						int worldZ = baseZ + z;
						this.pending.add(new AABB(worldX, worldY, worldZ,
								worldX + 1.0, worldY + 1.0, worldZ + 1.0));

						if (this.pending.size() >= MAX_BOXES) {
							return;
						}
					}
				}
			}
		}
	}

	private boolean isTarget(BlockState state) {
		Block block = state.getBlock();

		if (block instanceof ShulkerBoxBlock) {
			return this.shulkerBox.value();
		}
		if (block == Blocks.CHEST) {
			return this.chest.value();
		}
		if (block == Blocks.TRAPPED_CHEST) {
			return this.trappedChest.value();
		}
		if (block == Blocks.ENDER_CHEST) {
			return this.enderChest.value();
		}
		if (block == Blocks.BARREL) {
			return this.barrel.value();
		}
		if (block == Blocks.PISTON) {
			return this.piston.value();
		}
		if (block == Blocks.STICKY_PISTON) {
			return this.stickyPiston.value();
		}
		if (block == Blocks.SPAWNER) {
			return this.spawner.value();
		}
		if (block == Blocks.HOPPER) {
			return this.hopper.value();
		}
		return false;
	}
}
