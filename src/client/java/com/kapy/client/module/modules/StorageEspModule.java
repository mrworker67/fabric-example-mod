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
 * Outlines storage blocks through walls. The block list is refreshed from loaded
 * chunk sections once every half second; palette checks keep the scan cheap.
 * Every block type carries its own colour, so one scan can draw many colours.
 */
public class StorageEspModule extends KapyModule {
	private static final int SCAN_INTERVAL = 10;
	private static final int MAX_BOXES = 1024;
	private static final int MAX_TRACERS = 64;
	/**
	 * "No colour" sentinel. It cannot be a negative number: colour settings are
	 * ARGB literals such as 0xFFFFA43B, which are negative ints, so an old
	 * {@code color < 0} test rejected every storage block and the scan never found
	 * anything.
	 */
	private static final int NONE = Integer.MIN_VALUE;

	public final BooleanSetting chest = this.register(new BooleanSetting("chest", "Chest", true));
	public final ColorSetting chestColor = this.register(new ColorSetting("chest_color", "Chest colour", 0xFFFFA43B));
	public final BooleanSetting trappedChest = this.register(new BooleanSetting("trapped_chest", "Trapped chest", true));
	public final ColorSetting trappedChestColor = this.register(new ColorSetting("trapped_chest_color", "Trapped chest colour", 0xFFFF6B4D));
	public final BooleanSetting enderChest = this.register(new BooleanSetting("ender_chest", "Ender chest", true));
	public final ColorSetting enderChestColor = this.register(new ColorSetting("ender_chest_color", "Ender chest colour", 0xFFB06BFF));
	public final BooleanSetting shulkerBox = this.register(new BooleanSetting("shulker_box", "Shulker box", true));
	public final ColorSetting shulkerBoxColor = this.register(new ColorSetting("shulker_box_color", "Shulker box colour", 0xFFFF8FD1));
	public final BooleanSetting barrel = this.register(new BooleanSetting("barrel", "Barrel", true));
	public final ColorSetting barrelColor = this.register(new ColorSetting("barrel_color", "Barrel colour", 0xFFC9A15A));
	public final BooleanSetting piston = this.register(new BooleanSetting("piston", "Piston", true));
	public final ColorSetting pistonColor = this.register(new ColorSetting("piston_color", "Piston colour", 0xFFBFC3CC));
	public final BooleanSetting stickyPiston = this.register(new BooleanSetting("sticky_piston", "Sticky piston", true));
	public final ColorSetting stickyPistonColor = this.register(new ColorSetting("sticky_piston_color", "Sticky piston colour", 0xFF6BE88A));
	public final BooleanSetting spawner = this.register(new BooleanSetting("spawner", "Mob spawner", true));
	public final ColorSetting spawnerColor = this.register(new ColorSetting("spawner_color", "Mob spawner colour", 0xFF4DD9FF));
	public final BooleanSetting hopper = this.register(new BooleanSetting("hopper", "Hopper", true));
	public final ColorSetting hopperColor = this.register(new ColorSetting("hopper_color", "Hopper colour", 0xFF9AA0A8));

	public final NumberSetting thickness = this.register(new NumberSetting("thickness", "Outline thickness", 2.0, 1.0, 6.0, 0.5));
	public final BooleanSetting tracers = this.register(new BooleanSetting("tracers", "Tracers", true));
	public final NumberSetting tracerThickness = this.register(new NumberSetting("tracer_thickness", "Tracer thickness", 2.0, 1.0, 6.0, 0.5));

	private volatile List<Box> boxes = List.of();
	private volatile List<Box> tracerBoxes = List.of();
	private ClientLevel lastLevel;
	private int refreshTimer;

	/**
	 * A single outlined block, carrying the colour and display name of its block
	 * type so the ESP can label the nearest storage.
	 */
	public record Box(AABB bounds, int color, String label) {
	}

	public StorageEspModule() {
		super(KapyCategory.DONUTSMP, "storage_esp", "Storage ESP",
				"Outlines chests, barrels, shulkers and other storage blocks through walls.");
	}

	@Override
	public void tick() {
		if (!this.isEnabled()) {
			if (!this.boxes.isEmpty()) {
				this.boxes = List.of();
				this.tracerBoxes = List.of();
			}
			this.lastLevel = null;
			this.refreshTimer = 0;
			return;
		}

		// Boxes from the previous dimension would otherwise stay on screen until
		// the next scan, floating in the new world.
		ClientLevel level = Minecraft.getInstance().level;
		if (level != this.lastLevel) {
			this.lastLevel = level;
			this.boxes = List.of();
			this.tracerBoxes = List.of();
			this.refreshTimer = 0;
		}

		if (this.refreshTimer > 0) {
			this.refreshTimer--;
			return;
		}
		this.refreshTimer = SCAN_INTERVAL;
		this.refresh(Minecraft.getInstance());
	}

	public List<Box> boxes() {
		return this.boxes;
	}

	public List<Box> tracerBoxes() {
		return this.tracerBoxes;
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

	private void refresh(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			this.boxes = List.of();
			this.tracerBoxes = List.of();
			return;
		}

		int radius = Math.min(8, Math.max(2, minecraft.options.renderDistance().get()));
		int centerChunkX = minecraft.player.blockPosition().getX() >> 4;
		int centerChunkZ = minecraft.player.blockPosition().getZ() >> 4;
		ClientChunkCache cache = level.getChunkSource();
		List<Box> found = new ArrayList<>();

		for (int chunkX = centerChunkX - radius; chunkX <= centerChunkX + radius; chunkX++) {
			for (int chunkZ = centerChunkZ - radius; chunkZ <= centerChunkZ + radius; chunkZ++) {
				LevelChunk chunk = cache.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}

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
								BlockState state = section.getBlockState(x, y, z);
								int color = this.colorFor(state);
								if (color == NONE) {
									continue;
								}

								int worldX = baseX + x;
								int worldY = baseY + y;
								int worldZ = baseZ + z;
								found.add(new Box(new AABB(worldX, worldY, worldZ,
										worldX + 1.0, worldY + 1.0, worldZ + 1.0), color, this.labelFor(state)));

								if (found.size() >= MAX_BOXES) {
									this.publish(found, minecraft.player.position());
									return;
								}
							}
						}
					}
				}
			}
		}

		this.publish(found, minecraft.player.position());
	}

	/**
	 * Nearest first, so the renderer's per-frame draw cap always favours the
	 * storage a player is actually standing next to.
	 */
	private void publish(List<Box> found, Vec3 from) {
		List<Box> sorted = new ArrayList<>(found);
		sorted.sort(Comparator.comparingDouble(box -> {
			Vec3 center = box.bounds().getCenter();
			double dx = center.x - from.x;
			double dy = center.y - from.y;
			double dz = center.z - from.z;
			return dx * dx + dy * dy + dz * dz;
		}));

		this.boxes = List.copyOf(sorted);
		this.tracerBoxes = sorted.size() <= MAX_TRACERS
				? List.copyOf(sorted)
				: List.copyOf(sorted.subList(0, MAX_TRACERS));
	}

	private boolean isTarget(BlockState state) {
		return this.colorFor(state) != NONE;
	}

	private String labelFor(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof ShulkerBoxBlock) {
			return "Shulker Box";
		}
		if (block == Blocks.CHEST) {
			return "Chest";
		}
		if (block == Blocks.TRAPPED_CHEST) {
			return "Trapped Chest";
		}
		if (block == Blocks.ENDER_CHEST) {
			return "Ender Chest";
		}
		if (block == Blocks.BARREL) {
			return "Barrel";
		}
		if (block == Blocks.PISTON) {
			return "Piston";
		}
		if (block == Blocks.STICKY_PISTON) {
			return "Sticky Piston";
		}
		if (block == Blocks.SPAWNER) {
			return "Spawner";
		}
		if (block == Blocks.HOPPER) {
			return "Hopper";
		}
		return "";
	}

	/**
	 * The outline colour for a block, or {@link #NONE} when that block type is
	 * turned off.
	 */
	private int colorFor(BlockState state) {
		Block block = state.getBlock();

		if (block instanceof ShulkerBoxBlock) {
			return this.shulkerBox.value() ? this.shulkerBoxColor.value() : NONE;
		}
		if (block == Blocks.CHEST) {
			return this.chest.value() ? this.chestColor.value() : NONE;
		}
		if (block == Blocks.TRAPPED_CHEST) {
			return this.trappedChest.value() ? this.trappedChestColor.value() : NONE;
		}
		if (block == Blocks.ENDER_CHEST) {
			return this.enderChest.value() ? this.enderChestColor.value() : NONE;
		}
		if (block == Blocks.BARREL) {
			return this.barrel.value() ? this.barrelColor.value() : NONE;
		}
		if (block == Blocks.PISTON) {
			return this.piston.value() ? this.pistonColor.value() : NONE;
		}
		if (block == Blocks.STICKY_PISTON) {
			return this.stickyPiston.value() ? this.stickyPistonColor.value() : NONE;
		}
		if (block == Blocks.SPAWNER) {
			return this.spawner.value() ? this.spawnerColor.value() : NONE;
		}
		if (block == Blocks.HOPPER) {
			return this.hopper.value() ? this.hopperColor.value() : NONE;
		}
		return NONE;
	}
}
