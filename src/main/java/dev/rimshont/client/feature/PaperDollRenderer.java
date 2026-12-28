package dev.rimshont.client.feature;

import dev.rimshont.RimshontMod;
import dev.rimshont.client.config.RimshontConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/**
 * Renders a compact live player Paper Doll on the HUD.
 * Guarded against exceptions so a rendering edge case never crashes gameplay.
 */
public final class PaperDollRenderer {
	private static boolean errorLogged;

	private PaperDollRenderer() {
	}

	public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.options.hideGui) {
			return;
		}
		LocalPlayer player = mc.player;
		if (!PaperDollState.isVisible(player)) {
			return;
		}
		RimshontConfig.PaperDollSettings cfg = RimshontConfig.get().paperDoll;
		int sw = graphics.guiWidth();
		int sh = graphics.guiHeight();
		int entitySize = Math.max(12, Math.round(22.0f * (float) cfg.scale));
		int boxW = Math.round(entitySize * 2.2f);
		int boxH = Math.round(entitySize * 3.0f);

		int x1 = Math.max(0, Math.min(sw - boxW, (int) Math.round((sw - boxW) * cfg.posX)));
		int y1 = Math.max(0, Math.min(sh - boxH, (int) Math.round((sh - boxH) * cfg.posY)));
		int x2 = x1 + boxW;
		int y2 = y1 + boxH;

		// Subtle soft look target slightly to the right so the doll reads naturally.
		float lookX = x1 + boxW * 0.78f;
		float lookY = y1 + boxH * 0.32f;
		try {
			InventoryScreen.extractEntityInInventoryFollowsMouse(
				graphics, x1, y1, x2, y2, entitySize, 0.0625f, lookX, lookY, player
			);
		} catch (Throwable t) {
			if (!errorLogged) {
				errorLogged = true;
				RimshontMod.LOGGER.warn("Paper Doll render skipped due to error: {}", t.toString());
			}
		}
	}
}
