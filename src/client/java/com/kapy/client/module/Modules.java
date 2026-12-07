package com.kapy.client.module;

import com.kapy.client.module.modules.AntiVanishModule;
import com.kapy.client.module.modules.BlockOutlineModule;
import com.kapy.client.module.modules.CoordinatesModule;
import com.kapy.client.module.modules.CosmeticsModule;
import com.kapy.client.module.modules.CpsModule;
import com.kapy.client.module.modules.CustomGlintModule;
import com.kapy.client.module.modules.CustomSkyModule;
import com.kapy.client.module.modules.FpsModule;
import com.kapy.client.module.modules.FreelookModule;
import com.kapy.client.module.modules.FullbrightModule;
import com.kapy.client.module.modules.HudModule;
import com.kapy.client.module.modules.ItemPhysicsModule;
import com.kapy.client.module.modules.KeystrokesModule;
import com.kapy.client.module.modules.PingModule;
import com.kapy.client.module.modules.PlayerEspModule;
import com.kapy.client.module.modules.StaffListModule;
import com.kapy.client.module.modules.StorageEspModule;
import com.kapy.client.module.modules.SusChunkFinderModule;
import com.kapy.client.module.modules.ViewmodelModule;
import com.kapy.client.module.modules.ZoomModule;

import java.util.List;

public final class Modules {
	public static final CustomSkyModule CUSTOM_SKY = new CustomSkyModule();
	public static final CustomGlintModule CUSTOM_GLINT = new CustomGlintModule();
	public static final CosmeticsModule COSMETICS = new CosmeticsModule();
	public static final ItemPhysicsModule ITEM_PHYSICS = new ItemPhysicsModule();
	public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
	public static final BlockOutlineModule BLOCK_OUTLINE = new BlockOutlineModule();
	public static final ZoomModule ZOOM = new ZoomModule();
	public static final ViewmodelModule VIEWMODEL = new ViewmodelModule();
	public static final FreelookModule FREELOOK = new FreelookModule();
	public static final StorageEspModule STORAGE_ESP = new StorageEspModule();
	public static final PlayerEspModule PLAYER_ESP = new PlayerEspModule();
	public static final AntiVanishModule ANTI_VANISH = new AntiVanishModule();
	public static final StaffListModule STAFF_LIST = new StaffListModule();
	public static final SusChunkFinderModule SUS_CHUNK_FINDER = new SusChunkFinderModule();

	public static final CpsModule CPS = new CpsModule();
	public static final FpsModule FPS = new FpsModule();
	public static final PingModule PING = new PingModule();
	public static final CoordinatesModule COORDINATES = new CoordinatesModule();
	public static final KeystrokesModule KEYSTROKES = new KeystrokesModule();

	public static final List<KapyModule> ALL = List.of(
			CUSTOM_SKY,
			CUSTOM_GLINT,
			COSMETICS,
			ITEM_PHYSICS,
			FULLBRIGHT,
			BLOCK_OUTLINE,
			ZOOM,
			VIEWMODEL,
			FREELOOK,
			STORAGE_ESP,
			PLAYER_ESP,
			ANTI_VANISH,
			STAFF_LIST,
			SUS_CHUNK_FINDER,
			CPS,
			FPS,
			PING,
			COORDINATES,
			KEYSTROKES
	);

	public static final List<HudModule> HUD_MODULES = List.of(
			CPS,
			FPS,
			PING,
			COORDINATES,
			KEYSTROKES,
			STAFF_LIST
	);

	private Modules() {
	}

	public static void tick() {
		for (KapyModule module : ALL) {
			module.tick();
		}
	}
}
