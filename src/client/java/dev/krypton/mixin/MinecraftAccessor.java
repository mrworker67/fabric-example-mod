package dev.krypton.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to Minecraft's private timing fields (used by FastPlace / NoHitDelay). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("rightClickDelay")
	int krypton$getRightClickDelay();

	@Accessor("rightClickDelay")
	void krypton$setRightClickDelay(int delay);

	@Accessor("missTime")
	int krypton$getMissTime();

	@Accessor("missTime")
	void krypton$setMissTime(int missTime);
}
