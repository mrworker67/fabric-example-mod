package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.BooleanSetting;
import com.kapi.client.module.setting.NumberSetting;

public class ItemPhysicsModule extends KapiModule {
	public final NumberSetting tilt = this.register(new NumberSetting("tilt", "Flat tilt", 90.0, 0.0, 90.0, 1.0));
	public final BooleanSetting spin = this.register(new BooleanSetting("spin", "Spin", true));
	public final NumberSetting spinSpeed = this.register(new NumberSetting("spin_speed", "Spin speed", 1.0, 0.0, 2.0, 0.05));

	private float visibleTilt = 0.0F;
	private float visibleSpin = 1.0F;

	public ItemPhysicsModule() {
		super("item_physics", "Item Physics", "Eases dropped items flat and controls how quickly they spin.");
	}

	@Override
	public void tick() {
		float tiltTarget = this.isEnabled() ? this.tilt.value().floatValue() : 0.0F;
		float spinTarget = this.isEnabled()
				? (this.spin.value() ? this.spinSpeed.value().floatValue() : 0.0F)
				: 1.0F;

		this.visibleTilt = approach(this.visibleTilt, tiltTarget, 0.18F);
		this.visibleSpin = approach(this.visibleSpin, spinTarget, 0.18F);
	}

	public float visibleTilt() {
		return this.visibleTilt;
	}

	public float visibleSpin() {
		return this.visibleSpin;
	}

	private static float approach(float from, float to, float factor) {
		float value = from + (to - from) * factor;
		return Math.abs(to - value) < 0.01F ? to : value;
	}
}
