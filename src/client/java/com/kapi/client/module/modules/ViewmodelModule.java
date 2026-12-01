package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;

public class ViewmodelModule extends KapiModule {
	public final NumberSetting offsetX = this.register(new NumberSetting("offset_x", "Horizontal offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting offsetY = this.register(new NumberSetting("offset_y", "Vertical offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting offsetZ = this.register(new NumberSetting("offset_z", "Depth offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting scale = this.register(new NumberSetting("scale", "Scale", 1.0, 0.5, 1.8, 0.05));

	public ViewmodelModule() {
		super("viewmodel", "Viewmodel", "Moves and scales the first-person hands.");
	}

	public void apply(PoseStack poseStack) {
		double x = this.offsetX.value();
		double y = this.offsetY.value();
		double z = this.offsetZ.value();
		float size = this.scale.value().floatValue();

		// Scale around the main-hand anchor so the hand does not drift away.
		poseStack.translate(0.56, -0.52, -0.72);
		poseStack.scale(size, size, size);
		poseStack.translate(-0.56, 0.52, 0.72);
		poseStack.translate(x, y, z);
	}
}
