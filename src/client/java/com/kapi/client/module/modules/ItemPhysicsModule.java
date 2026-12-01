package com.kapi.client.module.modules;

import com.kapi.client.module.KapiModule;
import com.kapi.client.module.setting.BooleanSetting;
import com.kapi.client.module.setting.NumberSetting;

public class ItemPhysicsModule extends KapiModule {
	public final NumberSetting tilt = this.register(new NumberSetting("tilt", "Flat tilt", 90.0, 0.0, 90.0, 1.0));
	public final BooleanSetting spin = this.register(new BooleanSetting("spin", "Spin", true));

	public ItemPhysicsModule() {
		super("item_physics", "Item Physics", "Lays dropped items flat and controls their spin.");
	}
}
