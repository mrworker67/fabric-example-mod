package com.kapy.client.render;

import com.kapy.Kapy;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * ESP geometry is deliberately drawn with no depth test and no fog: it must stay
 * visible through walls and keep its exact colour underwater.
 */
public final class EspRenderType {
	private static RenderPipeline pipeline;
	private static RenderType type;
	private static boolean failed;

	private EspRenderType() {
	}

	/**
	 * Allows ESP to try again after a world change, instead of staying off for
	 * the rest of the session after one bad frame.
	 */
	public static void reset() {
		failed = false;
	}

	public static RenderType get() {
		if (failed) {
			return null;
		}

		try {
			if (pipeline == null) {
				pipeline = RenderPipeline.builder()
						.withLocation("kapy:pipeline/esp")
						.withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
						.withUniform("Projection", UniformType.UNIFORM_BUFFER)
						.withVertexShader("core/position_color")
						.withFragmentShader("core/position_color")
						.withBlend(BlendFunction.TRANSLUCENT)
						.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
						.withDepthWrite(false)
						.withCull(false)
						.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
						.build();
			}

			// Resource reloads clear the device pipeline cache, so make sure the
			// pipeline is compiled again before it is used.
			CompiledRenderPipeline compiled = RenderSystem.getDevice().precompilePipeline(pipeline);
			if (!compiled.isValid()) {
				failed = true;
				Kapy.LOGGER.warn("ESP shaders failed to compile; ESP modules are disabled for this session");
				return null;
			}

			if (type == null) {
				type = RenderType.create("kapy_esp", RenderSetup.builder(pipeline)
						.bufferSize(RenderType.BIG_BUFFER_SIZE)
						.createRenderSetup());
			}
			return type;
		} catch (RuntimeException exception) {
			failed = true;
			Kapy.LOGGER.warn("ESP rendering could not be initialised", exception);
			return null;
		}
	}
}
