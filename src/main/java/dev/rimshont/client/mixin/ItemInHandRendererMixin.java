package dev.rimshont.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.rimshont.client.config.RimshontConfig;
import dev.rimshont.client.config.ViewmodelProfile;
import dev.rimshont.client.feature.ArmInertiaState;
import dev.rimshont.client.feature.ViewmodelMath;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies Rimshont arm inertia, first-person hand viewmodel profiles
 * (empty vs holding, left/right/both), and per-item transform overrides.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Unique
	private static final ThreadLocal<Deque<HandContext>> RIMSHONT_CTX =
		ThreadLocal.withInitial(ArrayDeque::new);

	@Unique
	private record HandContext(boolean isRight, boolean empty, String itemId, boolean pushed) {
	}

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), require = 0)
	private void rimshont$beginFrame(
		float partialTick,
		PoseStack poseStack,
		SubmitNodeCollector submitNodes,
		LocalPlayer player,
		int packedLight,
		CallbackInfo ci
	) {
		ArmInertiaState.update(player, partialTick);
	}

	@Inject(method = "submitHandsWithItems", at = @At("RETURN"), require = 0)
	private void rimshont$endFrame(
		float partialTick,
		PoseStack poseStack,
		SubmitNodeCollector submitNodes,
		LocalPlayer player,
		int packedLight,
		CallbackInfo ci
	) {
		ArmInertiaState.endFrame();
	}

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
	private void rimshont$beforeArmWithItem(
		AbstractClientPlayer player,
		float partialTick,
		float pitch,
		InteractionHand hand,
		float swingProgress,
		ItemStack stack,
		float equipProgress,
		PoseStack poseStack,
		SubmitNodeCollector submitNodes,
		int packedLight,
		CallbackInfo ci
	) {
		HumanoidArm arm = (hand == InteractionHand.MAIN_HAND)
			? player.getMainArm()
			: player.getMainArm().getOpposite();
		boolean isRight = (arm == HumanoidArm.RIGHT);
		boolean empty = stack.isEmpty();
		String itemId = empty ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

		RimshontConfig cfg = RimshontConfig.get();
		boolean applyInertia = cfg.armInertia.enabled;
		boolean applyHandVm = cfg.viewmodel.enabled && ViewmodelMath.shouldApplyToHand(isRight);
		boolean push = applyInertia || applyHandVm;

		if (push) {
			poseStack.pushPose();
			if (applyInertia) {
				ViewmodelMath.applyHandInertia(poseStack);
			}
			if (applyHandVm) {
				ViewmodelProfile handProfile = cfg.viewmodel.handProfile(empty, isRight);
				ViewmodelMath.applyProfile(poseStack, handProfile, isRight);
			}
		}
		RIMSHONT_CTX.get().push(new HandContext(isRight, empty, itemId, push));
	}

	@Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
	private void rimshont$afterArmWithItem(
		AbstractClientPlayer player,
		float partialTick,
		float pitch,
		InteractionHand hand,
		float swingProgress,
		ItemStack stack,
		float equipProgress,
		PoseStack poseStack,
		SubmitNodeCollector submitNodes,
		int packedLight,
		CallbackInfo ci
	) {
		Deque<HandContext> deque = RIMSHONT_CTX.get();
		if (!deque.isEmpty()) {
			HandContext ctx = deque.pop();
			if (ctx.pushed()) {
				poseStack.popPose();
			}
		}
	}

	@WrapOperation(
		method = "*",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
		),
		require = 0
	)
	private void rimshont$wrapItemSubmit(
		ItemStackRenderState state,
		PoseStack poseStack,
		SubmitNodeCollector collector,
		int packedLight,
		int packedOverlay,
		int outlineColor,
		Operation<Void> original
	) {
		Deque<HandContext> deque = RIMSHONT_CTX.get();
		HandContext ctx = deque.peek();
		RimshontConfig cfg = RimshontConfig.get();
		if (ctx != null && !ctx.empty() && cfg.viewmodel.enabled && ViewmodelMath.shouldApplyToHand(ctx.isRight())) {
			ViewmodelProfile itemProfile = cfg.viewmodel.itemOverrideOrNull(ctx.itemId());
			if (itemProfile != null && !itemProfile.isDefault()) {
				poseStack.pushPose();
				try {
					ViewmodelMath.applyProfile(poseStack, itemProfile, ctx.isRight());
					original.call(state, poseStack, collector, packedLight, packedOverlay, outlineColor);
				} finally {
					poseStack.popPose();
				}
				return;
			}
		}
		original.call(state, poseStack, collector, packedLight, packedOverlay, outlineColor);
	}
}
