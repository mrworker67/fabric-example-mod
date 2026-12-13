package dev.krypton.event;

import net.minecraft.world.entity.Entity;

public class TotemPopEvent implements Event {
	public final Entity entity;

	public TotemPopEvent(Entity entity) {
		this.entity = entity;
	}
}
