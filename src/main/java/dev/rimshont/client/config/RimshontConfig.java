package dev.rimshont.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.rimshont.RimshontMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Versioned JSON config persisted under config/rimshont.json with validation,
 * safe recovery from corrupt files, and atomic writes.
 */
public final class RimshontConfig {
	public static final int CURRENT_VERSION = 1;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static RimshontConfig instance = new RimshontConfig();
	private static long lastSavedMillis;

	public int schemaVersion = CURRENT_VERSION;
	public UiSettings ui = new UiSettings();
	public ViewmodelSettings viewmodel = new ViewmodelSettings();
	public PaperDollSettings paperDoll = new PaperDollSettings();
	public ArmInertiaSettings armInertia = new ArmInertiaSettings();
	public ViewBobbingSettings viewBobbing = new ViewBobbingSettings();

	public static final class UiSettings {
		public String theme = ThemePalette.OBSIDIAN.id;
		public boolean playSounds = true;
		public boolean fadeOnSliderDrag = true;
		public boolean compactCards = false;

		public void reset() {
			theme = ThemePalette.OBSIDIAN.id;
			playSounds = true;
			fadeOnSliderDrag = true;
			compactCards = false;
		}

		public void sanitize() {
			theme = ThemePalette.byId(theme).id;
		}
	}

	public static final class ViewmodelSettings {
		public boolean enabled = false;
		public HandScope targetHand = HandScope.BOTH;
		public ViewmodelProfile emptyRight = new ViewmodelProfile();
		public ViewmodelProfile emptyLeft = new ViewmodelProfile();
		public ViewmodelProfile holdingRight = new ViewmodelProfile();
		public ViewmodelProfile holdingLeft = new ViewmodelProfile();
		public Map<String, ViewmodelProfile> itemOverrides = new LinkedHashMap<>();

		public void reset() {
			enabled = false;
			targetHand = HandScope.BOTH;
			emptyRight.reset();
			emptyLeft.reset();
			holdingRight.reset();
			holdingLeft.reset();
			itemOverrides.clear();
		}

		public ViewmodelProfile handProfile(boolean empty, boolean right) {
			if (empty) {
				return right ? emptyRight : emptyLeft;
			}
			return right ? holdingRight : holdingLeft;
		}

		public ViewmodelProfile getOrCreateItemOverride(String itemId) {
			return itemOverrides.computeIfAbsent(itemId, ignored -> new ViewmodelProfile());
		}

		public ViewmodelProfile itemOverrideOrNull(String itemId) {
			if (itemId == null || itemId.isEmpty()) {
				return null;
			}
			return itemOverrides.get(itemId);
		}

		public void pruneDefaultItemOverrides() {
			itemOverrides.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue().isDefault());
		}

		public void sanitize() {
			if (targetHand == null) {
				targetHand = HandScope.BOTH;
			}
			if (emptyRight == null) emptyRight = new ViewmodelProfile();
			if (emptyLeft == null) emptyLeft = new ViewmodelProfile();
			if (holdingRight == null) holdingRight = new ViewmodelProfile();
			if (holdingLeft == null) holdingLeft = new ViewmodelProfile();
			if (itemOverrides == null) itemOverrides = new LinkedHashMap<>();
			emptyRight.sanitize();
			emptyLeft.sanitize();
			holdingRight.sanitize();
			holdingLeft.sanitize();
			for (ViewmodelProfile p : itemOverrides.values()) {
				if (p != null) {
					p.sanitize();
				}
			}
			pruneDefaultItemOverrides();
		}
	}

	public enum HandScope {
		BOTH("Keduanya"),
		RIGHT("Kanan"),
		LEFT("Kiri");

		public final String label;

		HandScope(String label) {
			this.label = label;
		}
	}

	public static final class PaperDollSettings {
		public boolean enabled = true;
		public boolean alwaysShow = false;
		public double scale = 1.0;
		public double posX = 0.03;
		public double posY = 0.14;
		public double hideDelaySeconds = 1.3;
		public boolean showOnSprint = true;
		public boolean showOnSneak = true;
		public boolean showOnCrawl = true;
		public boolean showOnSwim = true;
		public boolean showOnGlide = true;

		public void reset() {
			enabled = true;
			alwaysShow = false;
			scale = 1.0;
			posX = 0.03;
			posY = 0.14;
			hideDelaySeconds = 1.3;
			showOnSprint = true;
			showOnSneak = true;
			showOnCrawl = true;
			showOnSwim = true;
			showOnGlide = true;
		}

		public void sanitize() {
			scale = clamp(scale, 0.5, 2.0, 1.0);
			posX = clamp(posX, 0.0, 1.0, 0.03);
			posY = clamp(posY, 0.0, 1.0, 0.14);
			hideDelaySeconds = clamp(hideDelaySeconds, 0.2, 5.0, 1.3);
		}
	}

	public static final class ArmInertiaSettings {
		public boolean enabled = true;
		public double strength = 1.0;
		public double smoothing = 0.18;
		public double maxOffset = 0.08;

		public void reset() {
			enabled = true;
			strength = 1.0;
			smoothing = 0.18;
			maxOffset = 0.08;
		}

		public void sanitize() {
			strength = clamp(strength, 0.0, 2.5, 1.0);
			smoothing = clamp(smoothing, 0.05, 0.5, 0.18);
			maxOffset = clamp(maxOffset, 0.01, 0.2, 0.08);
		}
	}

	public static final class ViewBobbingSettings {
		public boolean enabled = true;
		public double scale = 0.5;

		public void reset() {
			enabled = true;
			scale = 0.5;
		}

		public void sanitize() {
			scale = clamp(scale, 0.0, 2.0, 0.5);
		}
	}

	public static RimshontConfig get() {
		return instance;
	}

	public static long lastSavedMillis() {
		return lastSavedMillis;
	}

	public static ThemePalette theme() {
		return ThemePalette.byId(instance.ui.theme);
	}

	public static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(RimshontMod.MOD_ID + ".json");
	}

	public static void load() {
		Path path = configPath();
		if (!Files.exists(path)) {
			instance = new RimshontConfig();
			save();
			return;
		}
		try {
			String raw = Files.readString(path, StandardCharsets.UTF_8);
			RimshontConfig parsed = GSON.fromJson(raw, RimshontConfig.class);
			if (parsed == null) {
				throw new IOException("Config file parsed as null");
			}
			parsed.sanitize();
			instance = parsed;
		} catch (Exception ex) {
			RimshontMod.LOGGER.warn("Failed to read {}; backing up and restoring defaults: {}", path, ex.getMessage());
			backupCorrupt(path);
			instance = new RimshontConfig();
			save();
		}
	}

	public static void save() {
		instance.schemaVersion = CURRENT_VERSION;
		instance.sanitize();
		Path path = configPath();
		try {
			Files.createDirectories(path.getParent());
			Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(instance), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException ignored) {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
			}
			lastSavedMillis = System.currentTimeMillis();
		} catch (IOException ex) {
			RimshontMod.LOGGER.error("Failed to save {}: {}", path, ex.getMessage());
		}
	}

	public void resetAll() {
		schemaVersion = CURRENT_VERSION;
		ui.reset();
		viewmodel.reset();
		paperDoll.reset();
		armInertia.reset();
		viewBobbing.reset();
		save();
	}

	public void sanitize() {
		if (ui == null) ui = new UiSettings();
		if (viewmodel == null) viewmodel = new ViewmodelSettings();
		if (paperDoll == null) paperDoll = new PaperDollSettings();
		if (armInertia == null) armInertia = new ArmInertiaSettings();
		if (viewBobbing == null) viewBobbing = new ViewBobbingSettings();
		ui.sanitize();
		viewmodel.sanitize();
		paperDoll.sanitize();
		armInertia.sanitize();
		viewBobbing.sanitize();
	}

	private static void backupCorrupt(Path path) {
		try {
			Path bak = path.resolveSibling(path.getFileName() + ".corrupt.bak");
			Files.copy(path, bak, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException ignored) {
			// Best effort backup only.
		}
	}

	private static double clamp(double v, double min, double max, double fallback) {
		if (!Double.isFinite(v)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, v));
	}
}
