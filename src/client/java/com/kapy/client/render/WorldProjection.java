package com.kapy.client.render;

import org.joml.Matrix4f;

/**
 * Holds a copy of the projection matrix the level was rendered with.
 *
 * <p>{@link net.minecraft.client.renderer.GameRenderer#getProjectionMatrix(float)}
 * is called several times per frame: once for the world, then again for chunk
 * culling and for the 3D HUD. The culling call deliberately uses
 * {@code max(fov, options.fov)}, so while zooming it keeps the unzoomed field of
 * view. Capturing whichever call happened last therefore made ESP drift away
 * from its targets and change size as the zoom eased in and out.</p>
 *
 * <p>Capturing only the first matrix built after {@code renderLevel} starts
 * gives the exact world projection, zoom included and view bobbing excluded
 * (bobbing is multiplied into the matrix after it is built).</p>
 */
public final class WorldProjection {
	private static volatile Matrix4f projection;
	private static volatile boolean awaitingWorldMatrix;

	private WorldProjection() {
	}

	/** Called at the start of {@code GameRenderer.renderLevel}, before any projection exists. */
	public static void beginFrame() {
		awaitingWorldMatrix = true;
	}

	/** Stores the first projection matrix of the frame; later calls are ignored. */
	public static void capture(Matrix4f matrix) {
		if (!awaitingWorldMatrix) {
			return;
		}
		awaitingWorldMatrix = false;
		if (matrix != null) {
			// Copy: the caller multiplies the view-bob pose into the same object
			// after this method returns.
			projection = new Matrix4f(matrix);
		}
	}

	public static Matrix4f matrix() {
		return projection;
	}

	public static void clear() {
		projection = null;
		awaitingWorldMatrix = false;
	}
}
