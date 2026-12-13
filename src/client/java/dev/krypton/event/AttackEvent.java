package dev.krypton.event;

import net.minecraft.world.entity.Entity;

public class AttackEvent implements Event {
	public final Entity target;

	public AttackEvent(Entity target) {
		this.target = target;
	}
}
