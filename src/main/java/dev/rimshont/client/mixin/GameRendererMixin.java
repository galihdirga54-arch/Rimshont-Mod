package dev.rimshont.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.rimshont.client.config.RimshontConfig;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scales camera view bobbing in MC 26.2 (default 50% for a Bedrock-like feel)
 * and restores the original state immediately after bobView returns.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Unique
	private float rimshont$savedBob;

	@Unique
	private boolean rimshont$modifiedBob;

	@Inject(method = "bobView", at = @At("HEAD"), require = 0)
	private void rimshont$scaleBob(CameraRenderState camera, PoseStack poseStack, CallbackInfo ci) {
		rimshont$modifiedBob = false;
		RimshontConfig.ViewBobbingSettings cfg = RimshontConfig.get().viewBobbing;
		if (!cfg.enabled || camera == null || camera.entityRenderState == null) {
			return;
		}
		rimshont$savedBob = camera.entityRenderState.bob;
		camera.entityRenderState.bob = rimshont$savedBob * (float) cfg.scale;
		rimshont$modifiedBob = true;
	}

	@Inject(method = "bobView", at = @At("RETURN"), require = 0)
	private void rimshont$restoreBob(CameraRenderState camera, PoseStack poseStack, CallbackInfo ci) {
		if (rimshont$modifiedBob && camera != null && camera.entityRenderState != null) {
			camera.entityRenderState.bob = rimshont$savedBob;
			rimshont$modifiedBob = false;
		}
	}
}
