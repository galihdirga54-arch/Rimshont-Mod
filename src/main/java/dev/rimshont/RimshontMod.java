package dev.rimshont;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RimshontMod implements ModInitializer {
	public static final String MOD_ID = "rimshont";
	public static final String MOD_NAME = "Rimshont";
	public static final String MOD_VERSION = "0.1.0";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

	@Override
	public void onInitialize() {
		LOGGER.info("{} {} initialized (MC 26.2 modular suite)", MOD_NAME, MOD_VERSION);
	}
}
