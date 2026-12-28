package dev.rimshont.client.core;

import dev.rimshont.client.config.RimshontConfig;

/**
 * Registers every v0.1 active module and future roadmap modules honestly.
 */
public final class ModuleCatalog {
	public static final String ID_VIEWMODEL = "viewmodel";
	public static final String ID_PAPER_DOLL = "paper_doll";
	public static final String ID_ARM_INERTIA = "arm_inertia";
	public static final String ID_VIEW_BOBBING = "view_bobbing";

	public static final String ID_ANIMATION = "animation_core";
	public static final String ID_PLAYER = "player_skin3d";
	public static final String ID_EQUIPMENT = "equipment_attachable";
	public static final String ID_VISUAL = "visual_glow";
	public static final String ID_COMBAT = "combat_dmgi";
	public static final String ID_DEATH_FX = "death_fx";
	public static final String ID_AUDIO = "audio_compat";

	private ModuleCatalog() {
	}

	public static void populate(FeatureRegistry registry) {
		registry.clear();
		RimshontConfig cfg = RimshontConfig.get();

		// v0.1 Implemented modules
		registry.register(new FeatureModule(
			ID_VIEWMODEL,
			"Viewmodel",
			"Posisi, rotasi, dan skala tangan first-person (kosong, memegang item, dan override per-item).",
			"v0.1",
			FeatureState.IMPLEMENTED,
			() -> cfg.viewmodel.enabled,
			v -> {
				cfg.viewmodel.enabled = v;
				RimshontConfig.save();
			},
			() -> {
				cfg.viewmodel.reset();
				RimshontConfig.save();
			}
		));
		registry.register(new FeatureModule(
			ID_PAPER_DOLL,
			"Paper Doll",
			"Miniatur karakter 3D di sudut layar saat berlari, menunduk, merangkak, berenang, atau meluncur.",
			"v0.1",
			FeatureState.IMPLEMENTED,
			() -> cfg.paperDoll.enabled,
			v -> {
				cfg.paperDoll.enabled = v;
				RimshontConfig.save();
			},
			() -> {
				cfg.paperDoll.reset();
				RimshontConfig.save();
			}
		));
		registry.register(new FeatureModule(
			ID_ARM_INERTIA,
			"Arm Inertia",
			"Efek tangan dan item tertinggal halus saat kamera berputar agar gerak terasa hidup.",
			"v0.1",
			FeatureState.IMPLEMENTED,
			() -> cfg.armInertia.enabled,
			v -> {
				cfg.armInertia.enabled = v;
				RimshontConfig.save();
			},
			() -> {
				cfg.armInertia.reset();
				RimshontConfig.save();
			}
		));
		registry.register(new FeatureModule(
			ID_VIEW_BOBBING,
			"Bedrock Bobbing",
			"Skala ayunan kamera saat berjalan (bawaan 50% ala Bedrock).",
			"v0.1",
			FeatureState.IMPLEMENTED,
			() -> cfg.viewBobbing.enabled,
			v -> {
				cfg.viewBobbing.enabled = v;
				RimshontConfig.save();
			},
			() -> {
				cfg.viewBobbing.reset();
				RimshontConfig.save();
			}
		));

		// Upcoming modular slots (honestly marked PLANNED until added in future iterations)
		registry.register(new FeatureModule(
			ID_VISUAL,
			"Hand Glow & Glint",
			"Outline cahaya tangan/item RGB, glint kustom, dan shimmer armor.",
			"v0.2",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_COMBAT,
			"Damage & Health Bar",
			"Angka damage melayang, warna per tipe serangan, hit efek, dan health bar.",
			"v0.3",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_DEATH_FX,
			"Death Effects",
			"Efek partikel dan model saat mob atau pemain gugur.",
			"v0.4",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_EQUIPMENT,
			"Equipment & Props",
			"Armor visibility, senjata holster, topi/sayap kosmetik, dan companion doll.",
			"v0.5",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_ANIMATION,
			"Animation Core",
			"Controller animasi player/mob, gerak spesial, dan timeline efek.",
			"v0.6",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_PLAYER,
			"Player & Skin 3D",
			"Skin layer 3D, ekspresi, dan opsi HUD Bedrock tambahan.",
			"v0.7",
			FeatureState.PLANNED,
			null, null, null
		));
		registry.register(new FeatureModule(
			ID_AUDIO,
			"Audio & Compat",
			"Suara swap/UI kustom serta deteksi kompatibilitas shader/Iris.",
			"v0.8",
			FeatureState.PLANNED,
			null, null, null
		));
	}
}
