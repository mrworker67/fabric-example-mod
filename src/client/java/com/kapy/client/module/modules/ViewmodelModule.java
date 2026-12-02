package com.kapy.client.module.modules;

import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.NumberSetting;
import com.mojang.blaze3d.vertex.PoseStack;

public class ViewmodelModule extends KapyModule {
	public final NumberSetting offsetX = this.register(new NumberSetting("offset_x", "Horizontal offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting offsetY = this.register(new NumberSetting("offset_y", "Vertical offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting offsetZ = this.register(new NumberSetting("offset_z", "Depth offset", 0.0, -0.5, 0.5, 0.01));
	public final NumberSetting scale = this.register(new NumberSetting("scale", "Scale", 1.0, 0.5, 1.8, 0.05));

	private float visibleX = 0.0F;
	private float visibleY = 0.0F;
	private float visibleZ = 0.0F;
	private float visibleScale = 1.0F;
	private long lastFrame = 0L;

	public ViewmodelModule() {
		super("viewmodel", "Viewmodel", "Moves and scales the first-person hands with smooth transitions.");
	}

	public void apply(PoseStack poseStack) {
		this.ease();

		// Scale around the main-hand anchor so the hand does not drift away.
		poseStack.translate(0.56, -0.52, -0.72);
		poseStack.scale(this.visibleScale, this.visibleScale, this.visibleScale);
		poseStack.translate(-0.56, 0.52, 0.72);
		poseStack.translate(this.visibleX, this.visibleY, this.visibleZ);
	}

	private void ease() {
		long now = System.nanoTime();
		float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.lastFrame) / 1_000_000_000.0F);
		this.lastFrame = now;

		float x = this.isEnabled() ? this.offsetX.value().floatValue() : 0.0F;
		float y = this.isEnabled() ? this.offsetY.value().floatValue() : 0.0F;
		float z = this.isEnabled() ? this.offsetZ.value().floatValue() : 0.0F;
		float size = this.isEnabled() ? this.scale.value().floatValue() : 1.0F;

		float factor = 1.0F - (float) Math.exp(-delta * 16.0F);
		this.visibleX += (x - this.visibleX) * factor;
		this.visibleY += (y - this.visibleY) * factor;
		this.visibleZ += (z - this.visibleZ) * factor;
		this.visibleScale += (size - this.visibleScale) * factor;
	}
}
