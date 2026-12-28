package dev.rimshont.client.feature;

import dev.rimshont.client.config.RimshontConfig;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Tracks smoothed camera angular velocity to produce subtle first-person arm inertia.
 * Updated once per render frame using wall-clock dt so motion stays smooth at any FPS.
 */
public final class ArmInertiaState {
	private static boolean initialized;
	private static float lastYaw;
	private static float lastPitch;
	private static float swayX;
	private static float swayY;
	private static long lastNs;
	private static long lastFrameId = -1;

	private ArmInertiaState() {
	}

	public static void reset() {
		initialized = false;
		swayX = 0f;
		swayY = 0f;
		lastNs = 0L;
	}

	public static void update(LocalPlayer player, float partialTick) {
		RimshontConfig.ArmInertiaSettings cfg = RimshontConfig.get().armInertia;
		if (!cfg.enabled || player == null) {
			swayX = 0f;
			swayY = 0f;
			initialized = false;
			return;
		}
		long now = System.nanoTime();
		// Avoid advancing twice in the same frame (e.g. main hand + offhand pass).
		if (lastNs != 0L && (now - lastNs) < 2_000_000L && lastFrameId == 0L) {
			return;
		}
		float dt = (lastNs == 0L) ? (1f / 60f) : Math.max(0.001f, Math.min(0.1f, (now - lastNs) / 1_000_000_000f));
		lastNs = now;
		lastFrameId = 0L;

		float yaw = player.getViewYRot(partialTick);
		float pitch = player.getViewXRot(partialTick);
		if (!initialized) {
			initialized = true;
			lastYaw = yaw;
			lastPitch = pitch;
			swayX = 0f;
			swayY = 0f;
			return;
		}

		float dyaw = Mth.wrapDegrees(yaw - lastYaw);
		float dpitch = pitch - lastPitch;
		lastYaw = yaw;
		lastPitch = pitch;

		float max = (float) cfg.maxOffset;
		float strength = (float) cfg.strength;
		float targetX = Mth.clamp(-dyaw * 0.0032f * strength, -max, max);
		float targetY = Mth.clamp(dpitch * 0.0028f * strength, -max, max);

		// Frame-rate independent exponential smoothing toward the new velocity offset.
		float rate = (float) (cfg.smoothing * 60.0);
		float blend = 1f - (float) Math.exp(-rate * dt);
		swayX += (targetX - swayX) * blend;
		swayY += (targetY - swayY) * blend;

		// Gentle decay back to neutral when camera is still.
		if (Math.abs(dyaw) < 0.01f && Math.abs(dpitch) < 0.01f) {
			float decay = (float) Math.exp(-10.0 * dt);
			swayX *= decay;
			swayY *= decay;
		}
	}

	public static void endFrame() {
		lastFrameId = 1L;
	}

	public static float swayX() {
		return swayX;
	}

	public static float swayY() {
		return swayY;
	}
}
