package dev.kapy.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to Minecraft's private timing fields (used by FastPlace / NoHitDelay). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("rightClickDelay")
	int kapy$getRightClickDelay();

	@Accessor("rightClickDelay")
	void kapy$setRightClickDelay(int delay);

	@Accessor("missTime")
	int kapy$getMissTime();

	@Accessor("missTime")
	void kapy$setMissTime(int missTime);
}
