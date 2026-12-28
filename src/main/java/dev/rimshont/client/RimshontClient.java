package dev.rimshont.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rimshont.RimshontMod;
import dev.rimshont.client.config.RimshontConfig;
import dev.rimshont.client.core.FeatureRegistry;
import dev.rimshont.client.core.ModuleCatalog;
import dev.rimshont.client.feature.ArmInertiaState;
import dev.rimshont.client.feature.PaperDollState;
import dev.rimshont.client.ui.ControlCenterScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class RimshontClient implements ClientModInitializer {
	private static final FeatureRegistry REGISTRY = new FeatureRegistry();
	private static KeyMapping openKey;

	public static FeatureRegistry registry() {
		return REGISTRY;
	}

	@Override
	public void onInitializeClient() {
		RimshontConfig.load();
		ModuleCatalog.populate(REGISTRY);

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.rimshont.control_center",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			KeyMapping.Category.MISC
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				ArmInertiaState.reset();
				PaperDollState.reset();
			}
			while (openKey.consumeClick()) {
				client.gui.setScreen(new ControlCenterScreen(null));
			}
		});

		RimshontMod.LOGGER.info("Rimshont client ready ({} modules registered)", REGISTRY.all().size());
	}
}
