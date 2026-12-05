package com.kapy.client.render;

import org.joml.Matrix4f;

/**
 * Holds a copy of the projection matrix the level was rendered with.
 *
 * <p>Rebuilding the matrix by hand means guessing the field of view, and
 * {@code GameRenderer.getProjectionMatrix(float)} takes an FOV in degrees, not a
 * partial tick. Capturing the real matrix keeps ESP aligned through zoom, sprint
 * fov changes and any future vanilla tweak.</p>
 */
public final class WorldProjection {
	private static volatile Matrix4f projection;

	private WorldProjection() {
	}

	public static void capture(Matrix4f matrix) {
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
	}
}
