package com.kapy.client.mixin;

import com.kapy.client.render.EspRenderer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs ESP inside the level's own render pass.
 *
 * <p>The intermediary names from the request resolve to
 * {@code LevelRenderer.renderLevel} and {@code DebugRenderer.emitGizmos}.
 * The frustum passed to that call is the exact one the level built from its own
 * view and culling-projection arguments, and the matrices captured at the head
 * of {@code renderLevel} are the world matrices, not a reconstructed camera
 * basis.</p>
 */
@Mixin(LevelRenderer.class)
public class EspWorldMixin {
	private static final String RENDER_LEVEL = "renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;"
			+ "Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;"
			+ "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;"
			+ "Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V";
	private static final String EMIT_GIZMOS = "Lnet/minecraft/client/renderer/debug/DebugRenderer;"
			+ "emitGizmos(Lnet/minecraft/client/renderer/culling/Frustum;DDDF)V";

	@Inject(method = RENDER_LEVEL, at = @At("HEAD"))
	private void kapy$captureEspMatrices(GraphicsResourceAllocator allocator, DeltaTracker deltaTracker,
			boolean renderBlockOutline, Camera camera, Matrix4f viewMatrix, Matrix4f projectionMatrix,
			Matrix4f cullingProjectionMatrix, GpuBufferSlice fogBuffer, Vector4f fogColor,
			boolean shouldCreateWorldFog, CallbackInfo callback) {
		EspRenderer.beginWorldFrame(viewMatrix, projectionMatrix, camera);
	}

	@Redirect(method = RENDER_LEVEL, at = @At(value = "INVOKE", target = EMIT_GIZMOS))
	private void kapy$submitEsp(DebugRenderer debugRenderer, Frustum frustum, double cameraX, double cameraY,
			double cameraZ, float partialTick) {
		debugRenderer.emitGizmos(frustum, cameraX, cameraY, cameraZ, partialTick);
		EspRenderer.renderWorld(frustum, cameraX, cameraY, cameraZ, partialTick);
	}
}
