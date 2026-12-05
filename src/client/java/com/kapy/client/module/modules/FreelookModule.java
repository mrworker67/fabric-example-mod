package com.kapy.client.module.modules;

import com.kapy.client.KapyClient;
import com.kapy.client.module.KapyModule;
import com.kapy.client.module.setting.EnumSetting;
import com.kapy.client.module.setting.NumberSetting;

import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class FreelookModule extends KapyModule {
	public final EnumSetting<FreelookMode> mode = this.register(new EnumSetting<>("mode", "Activation", FreelookMode.HOLD));
	public final NumberSetting distance = this.register(new NumberSetting("distance", "Camera distance", 1.5, 0.0, 4.0, 0.1));
	public final NumberSetting smoothness = this.register(new NumberSetting("smoothness", "Look smoothing", 0.6, 0.1, 1.0, 0.05));
	public final NumberSetting sensitivity = this.register(new NumberSetting("look_sensitivity", "Look sensitivity", 0.65, 0.1, 1.5, 0.05));

	private float targetWeight;
	private float weight;
	private float targetYaw;
	private float targetPitch;
	private float lookYaw;
	private float lookPitch;
	private float cameraDistance;
	private boolean initialized;
	private boolean toggled;
	private long lastFrame;

	public FreelookModule() {
		super("freelook", "Freelook", "Looks around with a smooth camera that ignores block collision.");
	}

	@Override
	public void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		KeyMapping key = KapyClient.getFreelookKey();

		if (!this.isEnabled()) {
			this.toggled = false;
		} else if (this.mode.value() != FreelookMode.TOGGLE) {
			this.toggled = false;
		} else if (key != null && minecraft.player != null) {
			// Every completed press flips the toggle, so mashing the key within
			// a single tick still ends on the expected state.
			while (key.consumeClick()) {
				this.toggled = !this.toggled;
			}
		}

		boolean active = this.isActive();
		this.targetWeight = active ? 1.0F : 0.0F;
		if (active) {
			this.ensureInitialized();
		}
	}

	public boolean isActive() {
		Minecraft minecraft = Minecraft.getInstance();
		KeyMapping key = KapyClient.getFreelookKey();
		if (!this.isEnabled()
				|| minecraft.screen != null
				|| !minecraft.mouseHandler.isMouseGrabbed()
				|| minecraft.player == null
				|| key == null) {
			return false;
		}

		return this.mode.value() == FreelookMode.TOGGLE ? this.toggled : key.isDown();
	}

	public void addLook(double yawDelta, double pitchDelta) {
		this.ensureInitialized();
		float scale = this.sensitivity.value().floatValue();
		this.targetYaw = wrap(this.targetYaw + (float) yawDelta * scale);
		this.targetPitch = Math.max(-89.0F, Math.min(89.0F, this.targetPitch + (float) pitchDelta * scale));
	}

	/**
	 * Advances the camera easing once per rendered frame.
	 */
	public void prepareFrame() {
		long now = System.nanoTime();
		float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - this.lastFrame) / 1_000_000_000.0F);
		this.lastFrame = now;

		float speed = 9.0F + this.smoothness.value().floatValue() * 26.0F;
		float factor = 1.0F - (float) Math.exp(-delta * speed);

		this.weight += (this.targetWeight - this.weight) * factor;
		this.lookYaw = wrap(this.lookYaw + wrap(this.targetYaw - this.lookYaw) * factor);
		this.lookPitch += (this.targetPitch - this.lookPitch) * factor;

		float distanceTarget = this.targetWeight > 0.5F ? this.distance.value().floatValue() : 0.0F;
		this.cameraDistance += (distanceTarget - this.cameraDistance) * factor;

		if (this.targetWeight <= 0.0F && this.weight <= 0.002F) {
			this.weight = 0.0F;
			this.initialized = false;
		}
	}

	public float weight() {
		return this.weight;
	}

	public float yaw() {
		return this.lookYaw;
	}

	public float pitch() {
		return this.lookPitch;
	}

	public float cameraDistance() {
		return this.cameraDistance;
	}

	private void ensureInitialized() {
		if (this.initialized) {
			return;
		}
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		this.targetYaw = wrap(camera.yRot());
		this.targetPitch = camera.xRot();
		this.lookYaw = this.targetYaw;
		this.lookPitch = this.targetPitch;
		this.initialized = true;
	}

	private static float wrap(float degrees) {
		float wrapped = degrees % 360.0F;
		if (wrapped >= 180.0F) {
			wrapped -= 360.0F;
		}
		if (wrapped < -180.0F) {
			wrapped += 360.0F;
		}
		return wrapped;
	}
}
