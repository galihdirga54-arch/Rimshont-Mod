package dev.rimshont.client.feature;

import dev.rimshont.client.config.RimshontConfig;
import net.minecraft.client.player.LocalPlayer;

/**
 * Tracks when the Bedrock-style corner Paper Doll should be visible.
 */
public final class PaperDollState {
	private static long activeUntilNs;

	private PaperDollState() {
	}

	public static void reset() {
		activeUntilNs = 0L;
	}

	public static boolean isVisible(LocalPlayer player) {
		RimshontConfig.PaperDollSettings cfg = RimshontConfig.get().paperDoll;
		if (!cfg.enabled || player == null || player.isInvisible()) {
			return false;
		}
		if (cfg.alwaysShow) {
			return true;
		}
		long now = System.nanoTime();
		boolean triggered = (cfg.showOnSprint && player.isSprinting())
			|| (cfg.showOnSneak && player.isCrouching())
			|| (cfg.showOnCrawl && player.isVisuallyCrawling())
			|| (cfg.showOnSwim && player.isSwimming())
			|| (cfg.showOnGlide && player.isFallFlying());
		if (triggered) {
			long delayNs = (long) (cfg.hideDelaySeconds * 1_000_000_000.0);
			activeUntilNs = now + delayNs;
			return true;
		}
		return now < activeUntilNs;
	}
}
