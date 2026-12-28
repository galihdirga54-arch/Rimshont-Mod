package dev.rimshont.client.feature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.rimshont.client.config.RimshontConfig;
import dev.rimshont.client.config.ViewmodelProfile;

/**
 * Applies Rimshont first-person hand, inertia, and per-item PoseStack transforms.
 */
public final class ViewmodelMath {
	private ViewmodelMath() {
	}

	public static boolean shouldApplyToHand(boolean isRight) {
		RimshontConfig.HandScope scope = RimshontConfig.get().viewmodel.targetHand;
		return switch (scope) {
			case BOTH -> true;
			case RIGHT -> isRight;
			case LEFT -> !isRight;
		};
	}

	public static void applyHandInertia(PoseStack poseStack) {
		if (!RimshontConfig.get().armInertia.enabled) {
			return;
		}
		float sx = ArmInertiaState.swayX();
		float sy = ArmInertiaState.swayY();
		if (Math.abs(sx) < 1e-5f && Math.abs(sy) < 1e-5f) {
			return;
		}
		poseStack.translate(sx, sy, 0.0f);
		poseStack.mulPose(Axis.YP.rotationDegrees(sx * 90.0f));
		poseStack.mulPose(Axis.XP.rotationDegrees(-sy * 75.0f));
	}

	public static void applyProfile(PoseStack poseStack, ViewmodelProfile profile, boolean isRight) {
		if (profile == null || profile.isDefault()) {
			return;
		}
		float mirror = isRight ? 1.0f : -1.0f;
		poseStack.translate(
			(float) profile.offsetX * mirror,
			(float) profile.offsetY,
			(float) profile.offsetZ
		);
		if (Math.abs(profile.rotY) > 1e-4) {
			poseStack.mulPose(Axis.YP.rotationDegrees((float) profile.rotY * mirror));
		}
		if (Math.abs(profile.rotX) > 1e-4) {
			poseStack.mulPose(Axis.XP.rotationDegrees((float) profile.rotX));
		}
		if (Math.abs(profile.rotZ) > 1e-4) {
			poseStack.mulPose(Axis.ZP.rotationDegrees((float) profile.rotZ * mirror));
		}
		if (Math.abs(profile.scaleX - 1.0) > 1e-4
			|| Math.abs(profile.scaleY - 1.0) > 1e-4
			|| Math.abs(profile.scaleZ - 1.0) > 1e-4) {
			poseStack.scale(
				(float) profile.scaleX,
				(float) profile.scaleY,
				(float) profile.scaleZ
			);
		}
	}
}
