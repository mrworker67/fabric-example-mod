package com.kapi.client.module;

import com.kapi.client.module.modules.BlockOutlineModule;
import com.kapi.client.module.modules.CustomGlintModule;
import com.kapi.client.module.modules.CustomSkyModule;
import com.kapi.client.module.modules.FreelookModule;
import com.kapi.client.module.modules.FullbrightModule;
import com.kapi.client.module.modules.ItemPhysicsModule;
import com.kapi.client.module.modules.ViewmodelModule;
import com.kapi.client.module.modules.ZoomModule;

import java.util.List;

public final class Modules {
	public static final CustomSkyModule CUSTOM_SKY = new CustomSkyModule();
	public static final CustomGlintModule CUSTOM_GLINT = new CustomGlintModule();
	public static final ItemPhysicsModule ITEM_PHYSICS = new ItemPhysicsModule();
	public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
	public static final BlockOutlineModule BLOCK_OUTLINE = new BlockOutlineModule();
	public static final ZoomModule ZOOM = new ZoomModule();
	public static final ViewmodelModule VIEWMODEL = new ViewmodelModule();
	public static final FreelookModule FREELOOK = new FreelookModule();

	public static final List<KapiModule> ALL = List.of(
			CUSTOM_SKY,
			CUSTOM_GLINT,
			ITEM_PHYSICS,
			FULLBRIGHT,
			BLOCK_OUTLINE,
			ZOOM,
			VIEWMODEL,
			FREELOOK
	);

	private Modules() {
	}

	public static void tick() {
		for (KapiModule module : ALL) {
			module.tick();
		}
	}
}
