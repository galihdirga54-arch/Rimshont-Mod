package dev.rimshont.client.mixin;

import dev.rimshont.client.feature.PaperDollRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the Rimshont Paper Doll overlay after hotbar decorations in MC 26.2.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Inject(method = "extractHotbarAndDecorations", at = @At("TAIL"), require = 0)
	private void rimshont$renderPaperDoll(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		PaperDollRenderer.render(graphics, deltaTracker);
	}
}
