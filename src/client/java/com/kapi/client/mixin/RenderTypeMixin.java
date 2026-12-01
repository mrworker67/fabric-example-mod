package com.kapi.client.mixin;

import com.kapi.client.module.Modules;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;

import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(RenderType.class)
public abstract class RenderTypeMixin {
	@Shadow
	@Final
	protected String name;

	@ModifyArgs(method = "draw", at = @At(value = "INVOKE", target = "Lorg/joml/Vector4f;<init>(FFFF)V"))
	private void kapi$glintTint(Args args) {
		if (!Modules.CUSTOM_GLINT.isEnabled()) {
			return;
		}

		String type = this.name;
		if ("glint".equals(type) || "glint_translucent".equals(type)
				|| "entity_glint".equals(type) || "armor_entity_glint".equals(type)) {
			int color = Modules.CUSTOM_GLINT.glintColor.value();
			args.set(0, ARGB.red(color) / 255.0F);
			args.set(1, ARGB.green(color) / 255.0F);
			args.set(2, ARGB.blue(color) / 255.0F);
			args.set(3, 1.0F);
		}
	}
}
