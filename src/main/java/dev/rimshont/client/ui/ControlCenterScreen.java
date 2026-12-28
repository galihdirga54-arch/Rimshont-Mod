package dev.rimshont.client.ui;

import dev.rimshont.RimshontMod;
import dev.rimshont.client.RimshontClient;
import dev.rimshont.client.config.RimshontConfig;
import dev.rimshont.client.config.ThemePalette;
import dev.rimshont.client.config.ViewmodelProfile;
import dev.rimshont.client.core.FeatureModule;
import dev.rimshont.client.core.FeatureState;
import dev.rimshont.client.core.ModuleCatalog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * Rimshont Studio — an original, modular Control Center screen designed for
 * fast iteration as new feature modules are added over time.
 */
public class ControlCenterScreen extends Screen {
	private static final String PAGE_OVERVIEW = "overview";
	private static final String PAGE_THEME = "theme";

	private static String activePage = PAGE_OVERVIEW;
	private static int vmTab; // 0 = Tangan Kosong, 1 = Pegang Item, 2 = Item Saat Ini

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private final List<SliderHit> sliders = new ArrayList<>();
	private final Map<String, Float> toggleAnim = new HashMap<>();

	private String searchQuery = "";
	private boolean searchFocused;
	private double scrollY;
	private double maxScrollY;

	private SliderHit activeSlider;
	private String lastClickId;
	private long lastClickMs;
	private boolean confirmResetAll;
	private long confirmResetUntilMs;

	private float panelFade = 1.0f;
	private long lastFrameNs;
	private float dt = 1f / 60f;

	private int contentX, contentY, contentW, contentH;
	private int searchX, searchY, searchW, searchH;

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private record SliderHit(
		String id,
		int x, int y, int w, int h,
		double min, double max, double defaultVal,
		DoubleConsumer setter
	) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}

		void applyMouse(double mx) {
			double f = Math.max(0.0, Math.min(1.0, (mx - x) / Math.max(1.0, w)));
			setter.accept(min + f * (max - min));
		}
	}

	public ControlCenterScreen(Screen parent) {
		super(Component.literal("Rimshont Studio"));
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		RimshontConfig.save();
		minecraft.gui.setScreen(parent);
	}

	private void uiClickSound() {
		if (RimshontConfig.get().ui.playSounds && minecraft != null) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// Rendered smoothly in extractRenderState so Viewmodel slider drag can fade panels cleanly.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		dt = (lastFrameNs == 0L) ? (1f / 60f) : Math.max(0.001f, Math.min(0.1f, (now - lastFrameNs) / 1_000_000_000f));
		lastFrameNs = now;

		RimshontConfig cfg = RimshontConfig.get();
		ThemePalette t = RimshontConfig.theme();

		boolean fadeNow = activeSlider != null
			&& cfg.ui.fadeOnSliderDrag
			&& ModuleCatalog.ID_VIEWMODEL.equals(activePage)
			&& minecraft.player != null;
		float targetFade = fadeNow ? 0.24f : 1.0f;
		panelFade += (targetFade - panelFade) * Math.min(1f, dt * 12f);

		hits.clear();
		sliders.clear();

		// Subtle studio backdrop (transparent while dragging viewmodel sliders in-world)
		int bgColor = ThemePalette.withAlpha(t.backdrop, panelFade * (minecraft.player != null ? 0.80f : 0.96f));
		g.fill(0, 0, width, height, bgColor);

		int pad = 10;
		int winX = pad;
		int winY = pad;
		int winW = Math.max(320, width - pad * 2);
		int winH = Math.max(220, height - pad * 2);

		int sidebarW = Math.min(160, Math.max(126, winW / 4));
		boolean showPreview = winW >= 540;
		int previewW = showPreview ? Math.min(182, Math.max(140, winW / 4)) : 0;
		int bottomH = 34;

		// Outer studio frame
		UiDraw.outlinedCard(
			g, winX, winY, winW, winH,
			ThemePalette.withAlpha(t.backdrop, panelFade),
			ThemePalette.withAlpha(t.border, panelFade)
		);
		// Top accent hairline
		g.fill(winX + 1, winY + 1, winX + winW - 1, winY + 3, ThemePalette.withAlpha(t.accent, panelFade));

		// Sidebar background
		g.fill(winX + 1, winY + 3, winX + sidebarW, winY + winH - bottomH, ThemePalette.withAlpha(t.sidebar, panelFade));
		g.fill(winX + sidebarW, winY + 3, winX + sidebarW + 1, winY + winH - bottomH, ThemePalette.withAlpha(t.border, panelFade));

		// Right preview separator
		if (showPreview) {
			int px = winX + winW - previewW;
			g.fill(px - 1, winY + 3, px, winY + winH - bottomH, ThemePalette.withAlpha(t.border, panelFade));
			g.fill(px, winY + 3, winX + winW - 1, winY + winH - bottomH, ThemePalette.withAlpha(t.sidebar, panelFade * 0.72f));
			drawPreviewPanel(g, t, px + 8, winY + 12, previewW - 16, winH - bottomH - 22, mouseX, mouseY);
		}

		// Bottom bar
		int barY = winY + winH - bottomH;
		g.fill(winX + 1, barY, winX + winW - 1, barY + 1, ThemePalette.withAlpha(t.border, panelFade));
		g.fill(winX + 1, barY + 1, winX + winW - 1, winY + winH - 1, ThemePalette.withAlpha(t.sidebar, panelFade));

		drawSidebar(g, t, winX + 8, winY + 10, sidebarW - 16, winH - bottomH - 14, mouseX, mouseY);

		contentX = winX + sidebarW + 12;
		contentY = winY + 12;
		contentW = winW - sidebarW - previewW - 24;
		contentH = winH - bottomH - 20;

		drawContent(g, t, mouseX, mouseY);
		drawBottomBar(g, t, winX + 10, barY + 7, winW - 20, mouseX, mouseY);
	}

	private void drawSidebar(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int h, int mx, int my) {
		// Brand header
		UiDraw.roundedBox(g, x, y, 8, 22, ThemePalette.withAlpha(t.accent, panelFade));
		g.text(font, "RIMSHONT", x + 13, y + 2, ThemePalette.withAlpha(t.text, panelFade));
		g.text(font, "v" + RimshontMod.MOD_VERSION + " · MC 26.2", x + 13, y + 13, ThemePalette.withAlpha(t.textDim, panelFade));

		int cy = y + 30;
		// Search bar
		searchX = x;
		searchY = cy;
		searchW = w;
		searchH = 18;
		int sBorder = searchFocused ? t.accent : t.border;
		UiDraw.outlinedCard(g, searchX, searchY, searchW, searchH,
			ThemePalette.withAlpha(0xFF0A0E14, panelFade),
			ThemePalette.withAlpha(sBorder, panelFade));
		String shown = searchQuery.isEmpty() ? (searchFocused ? "|" : "Cari pengaturan...") : (searchQuery + (searchFocused ? "|" : ""));
		int sc = searchQuery.isEmpty() ? t.textDim : t.text;
		g.text(font, UiDraw.trimToWidth(font, shown, searchW - 10), searchX + 5, searchY + 5, ThemePalette.withAlpha(sc, panelFade));
		hits.add(new Hit(searchX, searchY, searchW, searchH, () -> searchFocused = true));

		cy += 24;
		drawNavItem(g, t, x, cy, w, "Ringkasan", PAGE_OVERVIEW, t.accent, null, mx, my);
		cy += 20;
		drawNavItem(g, t, x, cy, w, "Tema & UI", PAGE_THEME, t.accent, null, mx, my);
		cy += 24;

		g.text(font, "MODUL AKTIF", x + 3, cy, ThemePalette.withAlpha(t.textDim, panelFade));
		cy += 11;
		for (FeatureModule mod : RimshontClient.registry().all()) {
			if (mod.state() != FeatureState.IMPLEMENTED) continue;
			if (cy + 18 > y + h) break;
			int dot = mod.isEnabled() ? t.ok : t.textDim;
			drawNavItem(g, t, x, cy, w, mod.title(), mod.id(), dot, mod.milestone(), mx, my);
			cy += 19;
		}

		cy += 6;
		if (cy + 14 < y + h) {
			g.text(font, "ROADMAP", x + 3, cy, ThemePalette.withAlpha(t.textDim, panelFade));
			cy += 11;
			for (FeatureModule mod : RimshontClient.registry().all()) {
				if (mod.state() == FeatureState.IMPLEMENTED) continue;
				if (cy + 17 > y + h) break;
				drawNavItem(g, t, x, cy, w, mod.title(), mod.id(), mod.state().color, mod.milestone(), mx, my);
				cy += 17;
			}
		}
	}

	private void drawNavItem(
		GuiGraphicsExtractor g, ThemePalette t,
		int x, int y, int w,
		String label, String pageId, int dotColor, String tag,
		int mx, int my
	) {
		boolean selected = pageId.equals(activePage) && searchQuery.isEmpty();
		boolean hover = mx >= x && mx < x + w && my >= y && my < y + 17;
		if (selected) {
			UiDraw.outlinedCard(g, x, y, w, 17,
				ThemePalette.withAlpha(t.cardHover, panelFade),
				ThemePalette.withAlpha(t.accentDim, panelFade));
			g.fill(x + 1, y + 3, x + 3, y + 14, ThemePalette.withAlpha(t.accent, panelFade));
		} else if (hover) {
			UiDraw.roundedBox(g, x, y, w, 17, ThemePalette.withAlpha(t.card, panelFade));
		}
		g.fill(x + 7, y + 7, x + 11, y + 11, ThemePalette.withAlpha(dotColor, panelFade));
		int rightReserve = tag != null ? font.width(tag) + 10 : 6;
		g.text(font, UiDraw.trimToWidth(font, label, w - 16 - rightReserve), x + 15, y + 5,
			ThemePalette.withAlpha(selected ? t.text : t.textMuted, panelFade));
		if (tag != null && w >= 115) {
			g.text(font, tag, x + w - font.width(tag) - 5, y + 5, ThemePalette.withAlpha(t.textDim, panelFade));
		}
		hits.add(new Hit(x, y, w, 17, () -> {
			activePage = pageId;
			searchQuery = "";
			searchFocused = false;
			scrollY = 0;
		}));
	}

	private void drawContent(GuiGraphicsExtractor g, ThemePalette t, int mx, int my) {
		g.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
		int y = contentY - (int) Math.round(scrollY);
		int startY = y;

		if (!searchQuery.trim().isEmpty()) {
			y = drawSearchResults(g, t, contentX, y, contentW, searchQuery.trim().toLowerCase(Locale.ROOT), mx, my);
		} else {
			y = switch (activePage) {
				case PAGE_OVERVIEW -> drawOverview(g, t, contentX, y, contentW, mx, my);
				case PAGE_THEME -> drawThemePage(g, t, contentX, y, contentW, mx, my);
				case ModuleCatalog.ID_VIEWMODEL -> drawViewmodelPage(g, t, contentX, y, contentW, mx, my);
				case ModuleCatalog.ID_PAPER_DOLL -> drawPaperDollPage(g, t, contentX, y, contentW, mx, my);
				case ModuleCatalog.ID_ARM_INERTIA -> drawArmInertiaPage(g, t, contentX, y, contentW, mx, my);
				case ModuleCatalog.ID_VIEW_BOBBING -> drawViewBobbingPage(g, t, contentX, y, contentW, mx, my);
				default -> drawPlannedPage(g, t, contentX, y, contentW, activePage);
			};
		}

		g.disableScissor();

		int totalH = (y - startY) + 12;
		maxScrollY = Math.max(0, totalH - contentH);
		if (scrollY > maxScrollY) scrollY = maxScrollY;
		if (scrollY < 0) scrollY = 0;

		// Slim scrollbar
		if (maxScrollY > 0) {
			int sbX = contentX + contentW + 3;
			g.fill(sbX, contentY, sbX + 3, contentY + contentH, ThemePalette.withAlpha(0xFF1F2733, panelFade));
			int thumbH = Math.max(20, (int) Math.round(contentH * (contentH / (double) (contentH + maxScrollY))));
			int thumbY = contentY + (int) Math.round((contentH - thumbH) * (scrollY / maxScrollY));
			UiDraw.roundedBox(g, sbX, thumbY, 3, thumbH, ThemePalette.withAlpha(t.accent, panelFade));
		}
	}

	private int drawSectionHeader(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String title, String subtitle) {
		g.text(font, title, x, y, ThemePalette.withAlpha(t.text, panelFade));
		g.text(font, UiDraw.trimToWidth(font, subtitle, w), x, y + 11, ThemePalette.withAlpha(t.textMuted, panelFade));
		g.fill(x, y + 23, x + w, y + 24, ThemePalette.withAlpha(t.border, panelFade));
		return y + 31;
	}

	private int drawOverview(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		y = drawSectionHeader(g, t, x, y, w, "Rimshont Control Center", "Arsitektur modular siap ditambah fitur baru setiap selesai uji coba.");
		int ready = RimshontClient.registry().countByState(FeatureState.IMPLEMENTED);
		int planned = RimshontClient.registry().countByState(FeatureState.PLANNED);

		// Stats row
		int gap = 8;
		int cw = (w - gap * 2) / 3;
		drawStatCard(g, t, x, y, cw, "MODUL AKTIF", String.valueOf(ready), t.ok);
		drawStatCard(g, t, x + cw + gap, y, cw, "DIRENCANAKAN", String.valueOf(planned), 0xFFFBBF24);
		drawStatCard(g, t, x + (cw + gap) * 2, y, w - (cw + gap) * 2, "MINECRAFT", "26.2 Fabric", t.accent);
		y += 44;

		g.text(font, "Modul Siap Dipakai (v0.1)", x, y, ThemePalette.withAlpha(t.text, panelFade));
		y += 13;
		for (FeatureModule mod : RimshontClient.registry().all()) {
			if (mod.state() != FeatureState.IMPLEMENTED) continue;
			y = drawToggleCard(
				g, t, x, y, w,
				mod.title(), mod.description(),
				"ov_" + mod.id(),
				mod::isEnabled,
				mod::setEnabled,
				mx, my
			);
		}

		y += 6;
		g.text(font, "Slot Fitur Berikutnya (Roadmap)", x, y, ThemePalette.withAlpha(t.textMuted, panelFade));
		y += 13;
		for (FeatureModule mod : RimshontClient.registry().all()) {
			if (mod.state() == FeatureState.IMPLEMENTED) continue;
			UiDraw.outlinedCard(g, x, y, w, 34,
				ThemePalette.withAlpha(t.card, panelFade * 0.72f),
				ThemePalette.withAlpha(t.border, panelFade * 0.72f));
			g.text(font, mod.title(), x + 10, y + 6, ThemePalette.withAlpha(t.textMuted, panelFade));
			g.text(font, UiDraw.trimToWidth(font, mod.description(), w - 82), x + 10, y + 18, ThemePalette.withAlpha(t.textDim, panelFade));
			UiDraw.badge(g, font, x + w - font.width(mod.milestone()) - 18, y + 10, mod.milestone(),
				ThemePalette.withAlpha(0xFF232C3A, panelFade), ThemePalette.withAlpha(0xFFFBBF24, panelFade));
			y += 39;
		}
		return y;
	}

	private void drawStatCard(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String label, String value, int accent) {
		UiDraw.outlinedCard(g, x, y, w, 36,
			ThemePalette.withAlpha(t.card, panelFade),
			ThemePalette.withAlpha(t.border, panelFade));
		g.fill(x + 1, y + 1, x + 3, y + 35, ThemePalette.withAlpha(accent, panelFade));
		g.text(font, UiDraw.trimToWidth(font, label, w - 12), x + 9, y + 7, ThemePalette.withAlpha(t.textDim, panelFade));
		g.text(font, value, x + 9, y + 19, ThemePalette.withAlpha(t.text, panelFade));
	}

	private int drawViewmodelPage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		RimshontConfig.ViewmodelSettings vm = RimshontConfig.get().viewmodel;
		y = drawSectionHeader(g, t, x, y, w, "Viewmodel First-Person", "Geser slider di dalam dunia agar panel otomatis transparan dan tangan terlihat langsung.");
		y = drawToggleCard(g, t, x, y, w, "Aktifkan Viewmodel Kustom", "Terapkan offset, rotasi, dan skala ke tangan & item first-person.",
			"vm_enabled", () -> vm.enabled, v -> { vm.enabled = v; RimshontConfig.save(); }, mx, my);

		// Target hand selector
		y = drawSegmentedRow(g, t, x, y, w, "Tangan yang Diatur",
			new String[]{"Keduanya", "Kanan", "Kiri"},
			vm.targetHand.ordinal(),
			idx -> { vm.targetHand = RimshontConfig.HandScope.values()[idx]; RimshontConfig.save(); },
			mx, my);

		// Sub-profile tabs
		y = drawSegmentedRow(g, t, x, y, w, "Mode Profil",
			new String[]{"Tangan Kosong", "Pegang Item", "Item Ini"},
			vmTab,
			idx -> vmTab = idx,
			mx, my);

		boolean rightSide = vm.targetHand != RimshontConfig.HandScope.LEFT;
		String heldId = currentMainItemId();
		ViewmodelProfile activeProfile;
		String profilePrefix;
		if (vmTab == 0) {
			activeProfile = vm.handProfile(true, rightSide);
			profilePrefix = "vm_empty_" + (rightSide ? "r" : "l");
			y = drawInfoBanner(g, t, x, y, w, "Mengedit tangan kosong (" + vm.targetHand.label + "). Double-click slider untuk reset.");
		} else if (vmTab == 1) {
			activeProfile = vm.handProfile(false, rightSide);
			profilePrefix = "vm_hold_" + (rightSide ? "r" : "l");
			y = drawInfoBanner(g, t, x, y, w, "Mengedit tangan saat memegang item (" + vm.targetHand.label + ").");
		} else {
			if (heldId.isEmpty()) {
				return drawInfoBanner(g, t, x, y, w, "Pegang sebuah item di tangan utama untuk mengatur override khusus per-item.");
			}
			activeProfile = vm.getOrCreateItemOverride(heldId);
			profilePrefix = "vm_item_" + heldId;
			y = drawInfoBanner(g, t, x, y, w, "Override item: " + heldId + " (tersimpan terpisah dari item lain).");
		}

		final ViewmodelProfile p = activeProfile;
		y = drawSliderCard(g, t, x, y, w, "Offset X", "Geser kiri / kanan", profilePrefix + "_ox", -1.5, 1.5, 0.0, () -> p.offsetX, v -> p.offsetX = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Offset Y", "Geser turun / naik", profilePrefix + "_oy", -1.5, 1.5, 0.0, () -> p.offsetY, v -> p.offsetY = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Offset Z", "Geser dekat / jauh", profilePrefix + "_oz", -1.5, 1.5, 0.0, () -> p.offsetZ, v -> p.offsetZ = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Rotasi X", "Kemiringan atas / bawah", profilePrefix + "_rx", -180, 180, 0.0, () -> p.rotX, v -> p.rotX = v, "%.0f°", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Rotasi Y", "Putar kiri / kanan", profilePrefix + "_ry", -180, 180, 0.0, () -> p.rotY, v -> p.rotY = v, "%.0f°", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Rotasi Z", "Miring samping (roll)", profilePrefix + "_rz", -180, 180, 0.0, () -> p.rotZ, v -> p.rotZ = v, "%.0f°", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Skala X", "Lebar", profilePrefix + "_sx", 0.25, 2.5, 1.0, () -> p.scaleX, v -> p.scaleX = v, "%.2fx", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Skala Y", "Tinggi", profilePrefix + "_sy", 0.25, 2.5, 1.0, () -> p.scaleY, v -> p.scaleY = v, "%.2fx", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Skala Z", "Kedalaman", profilePrefix + "_sz", 0.25, 2.5, 1.0, () -> p.scaleZ, v -> p.scaleZ = v, "%.2fx", mx, my);

		y = drawActionButton(g, t, x, y, w, "Reset Profil Ini", () -> {
			p.reset();
			vm.pruneDefaultItemOverrides();
			RimshontConfig.save();
		}, mx, my);
		return y;
	}

	private int drawPaperDollPage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		RimshontConfig.PaperDollSettings pd = RimshontConfig.get().paperDoll;
		y = drawSectionHeader(g, t, x, y, w, "Paper Doll HUD", "Miniatur karakter 3D bergaya Bedrock di sudut layar.");
		y = drawToggleCard(g, t, x, y, w, "Aktifkan Paper Doll", "Tampilkan karakter Anda saat bergerak atau selalu terlihat.",
			"pd_enabled", () -> pd.enabled, v -> { pd.enabled = v; RimshontConfig.save(); }, mx, my);
		y = drawToggleCard(g, t, x, y, w, "Selalu Tampilkan", "Tetap tampil meski karakter sedang diam.",
			"pd_always", () -> pd.alwaysShow, v -> { pd.alwaysShow = v; RimshontConfig.save(); }, mx, my);
		y = drawSliderCard(g, t, x, y, w, "Ukuran", "Skala model Paper Doll", "pd_scale", 0.5, 2.0, 1.0, () -> pd.scale, v -> pd.scale = v, "%.2fx", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Posisi Horizontal (X)", "Jarak dari kiri ke kanan layar", "pd_px", 0.0, 1.0, 0.03, () -> pd.posX, v -> pd.posX = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Posisi Vertikal (Y)", "Jarak dari atas ke bawah layar", "pd_py", 0.0, 1.0, 0.14, () -> pd.posY, v -> pd.posY = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Durasi Tahan", "Waktu sebelum disembunyikan setelah berhenti", "pd_delay", 0.2, 5.0, 1.3, () -> pd.hideDelaySeconds, v -> pd.hideDelaySeconds = v, "%.1fs", mx, my);

		y = drawToggleCard(g, t, x, y, w, "Muncul saat Sprint", "Tampil otomatis saat berlari cepat.",
			"pd_sprint", () -> pd.showOnSprint, v -> { pd.showOnSprint = v; RimshontConfig.save(); }, mx, my);
		y = drawToggleCard(g, t, x, y, w, "Muncul saat Sneak", "Tampil otomatis saat menunduk.",
			"pd_sneak", () -> pd.showOnSneak, v -> { pd.showOnSneak = v; RimshontConfig.save(); }, mx, my);
		y = drawToggleCard(g, t, x, y, w, "Muncul saat Merangkak / Renang / Elytra", "Tampil saat crawl, swim, atau gliding.",
			"pd_motion", () -> pd.showOnCrawl || pd.showOnSwim || pd.showOnGlide,
			v -> { pd.showOnCrawl = v; pd.showOnSwim = v; pd.showOnGlide = v; RimshontConfig.save(); }, mx, my);
		return y;
	}

	private int drawArmInertiaPage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		RimshontConfig.ArmInertiaSettings ai = RimshontConfig.get().armInertia;
		y = drawSectionHeader(g, t, x, y, w, "Arm Inertia", "Efek ayunan halus tangan & item saat kamera menoleh.");
		y = drawToggleCard(g, t, x, y, w, "Aktifkan Arm Inertia", "Tangan sedikit tertinggal mengikuti perputaran kamera.",
			"ai_enabled", () -> ai.enabled, v -> { ai.enabled = v; RimshontConfig.save(); }, mx, my);
		y = drawSliderCard(g, t, x, y, w, "Kekuatan Ayunan", "Seberapa jauh tangan tertinggal saat menoleh", "ai_strength", 0.0, 2.5, 1.0, () -> ai.strength, v -> ai.strength = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Kehalusan (Smoothing)", "Semakin rendah semakin berat/lambat", "ai_smooth", 0.05, 0.50, 0.18, () -> ai.smoothing, v -> ai.smoothing = v, "%.2f", mx, my);
		y = drawSliderCard(g, t, x, y, w, "Batas Jarak Maksimum", "Mencegah tangan bergeser terlalu jauh", "ai_max", 0.01, 0.20, 0.08, () -> ai.maxOffset, v -> ai.maxOffset = v, "%.3f", mx, my);
		return y;
	}

	private int drawViewBobbingPage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		RimshontConfig.ViewBobbingSettings vb = RimshontConfig.get().viewBobbing;
		y = drawSectionHeader(g, t, x, y, w, "Bedrock View Bobbing", "Skala ayunan kamera saat berjalan. Opsi View Bobbing vanilla tetap harus aktif.");
		y = drawToggleCard(g, t, x, y, w, "Aktifkan Skala View Bobbing", "Sesuaikan intensitas guncangan kamera saat berjalan.",
			"vb_enabled", () -> vb.enabled, v -> { vb.enabled = v; RimshontConfig.save(); }, mx, my);
		y = drawSliderCard(g, t, x, y, w, "Skala Bobbing", "0.50x = gaya Bedrock · 1.00x = Vanilla · 0.00x = diam", "vb_scale", 0.0, 2.0, 0.5, () -> vb.scale, v -> vb.scale = v, "%.2fx", mx, my);
		return y;
	}

	private int drawThemePage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		RimshontConfig.UiSettings ui = RimshontConfig.get().ui;
		y = drawSectionHeader(g, t, x, y, w, "Tema & Preferensi UI", "Pilih palet warna studio orisinal Rimshont dan perilaku menu.");
		for (ThemePalette pal : ThemePalette.values()) {
			boolean active = pal.id.equals(ui.theme);
			boolean hover = mx >= x && mx < x + w && my >= y && my < y + 32;
			UiDraw.outlinedCard(g, x, y, w, 30,
				ThemePalette.withAlpha(hover ? t.cardHover : t.card, panelFade),
				ThemePalette.withAlpha(active ? pal.accent : t.border, panelFade));
			UiDraw.roundedBox(g, x + 8, y + 7, 16, 16, ThemePalette.withAlpha(pal.accent, panelFade));
			UiDraw.roundedBox(g, x + 28, y + 7, 16, 16, ThemePalette.withAlpha(pal.sidebar, panelFade));
			g.text(font, pal.label, x + 52, y + 11, ThemePalette.withAlpha(active ? t.text : t.textMuted, panelFade));
			if (active) {
				UiDraw.badge(g, font, x + w - 58, y + 8, "Aktif",
					ThemePalette.withAlpha(pal.accentDim, panelFade), 0xFFFFFFFF);
			}
			hits.add(new Hit(x, y, w, 30, () -> {
				ui.theme = pal.id;
				RimshontConfig.save();
			}));
			y += 35;
		}
		y += 6;
		y = drawToggleCard(g, t, x, y, w, "Suara Klik Menu", "Mainkan efek klik halus di Control Center.",
			"ui_snd", () -> ui.playSounds, v -> { ui.playSounds = v; RimshontConfig.save(); }, mx, my);
		y = drawToggleCard(g, t, x, y, w, "Transparan Saat Geser Viewmodel", "Redupkan menu otomatis ketika menggeser slider tangan.",
			"ui_fade", () -> ui.fadeOnSliderDrag, v -> { ui.fadeOnSliderDrag = v; RimshontConfig.save(); }, mx, my);
		return y;
	}

	private int drawPlannedPage(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String pageId) {
		FeatureModule mod = RimshontClient.registry().get(pageId).orElse(null);
		if (mod == null) return y;
		y = drawSectionHeader(g, t, x, y, w, mod.title(), "Status: Direncanakan untuk rilis " + mod.milestone());
		UiDraw.outlinedCard(g, x, y, w, 62,
			ThemePalette.withAlpha(t.card, panelFade),
			ThemePalette.withAlpha(t.border, panelFade));
		UiDraw.badge(g, font, x + 12, y + 10, "ROADMAP " + mod.milestone().toUpperCase(Locale.ROOT),
			ThemePalette.withAlpha(0xFF283244, panelFade), 0xFFFBBF24);
		g.text(font, UiDraw.trimToWidth(font, mod.description(), w - 24), x + 12, y + 30, ThemePalette.withAlpha(t.text, panelFade));
		g.text(font, UiDraw.trimToWidth(font, "Coba versi v0.1 dulu, lalu beri tahu fitur mana yang mau dibangun berikutnya!", w - 24),
			x + 12, y + 43, ThemePalette.withAlpha(t.textMuted, panelFade));
		return y + 70;
	}

	private int drawSearchResults(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String q, int mx, int my) {
		y = drawSectionHeader(g, t, x, y, w, "Hasil Pencarian: \"" + searchQuery + "\"", "Menampilkan modul & opsi yang cocok.");
		int found = 0;
		for (FeatureModule mod : RimshontClient.registry().all()) {
			if (mod.title().toLowerCase(Locale.ROOT).contains(q) || mod.description().toLowerCase(Locale.ROOT).contains(q)) {
				found++;
				if (mod.isToggleable()) {
					y = drawToggleCard(g, t, x, y, w, mod.title(), mod.description(),
						"sr_" + mod.id(), mod::isEnabled, mod::setEnabled, mx, my);
				} else {
					y = drawPlannedPage(g, t, x, y, w, mod.id());
				}
			}
		}
		if (found == 0) {
			y = drawInfoBanner(g, t, x, y, w, "Tidak ada modul yang cocok. Coba kata kunci seperti: viewmodel, paper, inertia, bobbing, glow, damage.");
		}
		return y;
	}

	private int drawToggleCard(
		GuiGraphicsExtractor g, ThemePalette t,
		int x, int y, int w,
		String title, String desc, String animKey,
		BooleanSupplier getter, Consumer<Boolean> setter,
		int mx, int my
	) {
		boolean on = getter.getAsBoolean();
		float prev = toggleAnim.getOrDefault(animKey, on ? 1f : 0f);
		float next = prev + ((on ? 1f : 0f) - prev) * Math.min(1f, dt * 14f);
		toggleAnim.put(animKey, next);

		int h = 38;
		boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
		UiDraw.outlinedCard(g, x, y, w, h,
			ThemePalette.withAlpha(hover ? t.cardHover : t.card, panelFade),
			ThemePalette.withAlpha(on ? t.accentDim : t.border, panelFade));
		g.text(font, UiDraw.trimToWidth(font, title, w - 58), x + 10, y + 8, ThemePalette.withAlpha(on ? t.text : t.textMuted, panelFade));
		g.text(font, UiDraw.trimToWidth(font, desc, w - 58), x + 10, y + 20, ThemePalette.withAlpha(t.textDim, panelFade));
		UiDraw.togglePill(g, x + w - 40, y + 12, 30, 14, next, t);
		hits.add(new Hit(x, y, w, h, () -> setter.accept(!getter.getAsBoolean())));
		return y + h + 5;
	}

	private int drawSliderCard(
		GuiGraphicsExtractor g, ThemePalette t,
		int x, int y, int w,
		String label, String hint, String id,
		double min, double max, double defaultVal,
		DoubleSupplier getter, DoubleConsumer setter,
		String format, int mx, int my
	) {
		double val = getter.getAsDouble();
		int h = 40;
		boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
		boolean active = activeSlider != null && activeSlider.id().equals(id);
		UiDraw.outlinedCard(g, x, y, w, h,
			ThemePalette.withAlpha(hover || active ? t.cardHover : t.card, panelFade),
			ThemePalette.withAlpha(active ? t.accent : t.border, panelFade));
		g.text(font, label, x + 10, y + 6, ThemePalette.withAlpha(t.text, panelFade));
		String valStr = String.format(Locale.ROOT, format, val);
		g.text(font, valStr, x + w - font.width(valStr) - 10, y + 6, ThemePalette.withAlpha(t.accent, panelFade));

		int sx = x + 10;
		int sw = w - 20;
		int sy = y + 21;
		double frac = (val - min) / Math.max(1e-6, max - min);
		UiDraw.sliderBar(g, sx, sy, sw, 14, frac, hover, active, t);
		sliders.add(new SliderHit(id, sx, sy - 2, sw, 18, min, max, defaultVal, setter));
		return y + h + 5;
	}

	private int drawSegmentedRow(
		GuiGraphicsExtractor g, ThemePalette t,
		int x, int y, int w,
		String label, String[] options, int selectedIdx,
		Consumer<Integer> onSelect, int mx, int my
	) {
		g.text(font, label, x, y + 1, ThemePalette.withAlpha(t.textMuted, panelFade));
		y += 12;
		int gap = 4;
		int bw = (w - gap * (options.length - 1)) / options.length;
		for (int i = 0; i < options.length; i++) {
			int bx = x + i * (bw + gap);
			int thisW = (i == options.length - 1) ? (w - (bx - x)) : bw;
			boolean sel = i == selectedIdx;
			boolean hover = mx >= bx && mx < bx + thisW && my >= y && my < y + 20;
			UiDraw.outlinedCard(g, bx, y, thisW, 20,
				ThemePalette.withAlpha(sel ? t.accentDim : (hover ? t.cardHover : t.card), panelFade),
				ThemePalette.withAlpha(sel ? t.accent : t.border, panelFade));
			g.centeredText(font, UiDraw.trimToWidth(font, options[i], thisW - 6), bx + thisW / 2, y + 6,
				ThemePalette.withAlpha(sel ? 0xFFFFFFFF : t.textMuted, panelFade));
			final int idx = i;
			hits.add(new Hit(bx, y, thisW, 20, () -> onSelect.accept(idx)));
		}
		return y + 26;
	}

	private int drawInfoBanner(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String text) {
		UiDraw.outlinedCard(g, x, y, w, 24,
			ThemePalette.withAlpha(0xFF141D2A, panelFade),
			ThemePalette.withAlpha(t.accentDim, panelFade));
		g.text(font, UiDraw.trimToWidth(font, text, w - 16), x + 8, y + 8, ThemePalette.withAlpha(t.textMuted, panelFade));
		return y + 30;
	}

	private int drawActionButton(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, String label, Runnable action, int mx, int my) {
		int bw = Math.min(180, w);
		boolean hover = mx >= x && mx < x + bw && my >= y && my < y + 22;
		UiDraw.outlinedCard(g, x, y, bw, 22,
			ThemePalette.withAlpha(hover ? t.cardHover : t.card, panelFade),
			ThemePalette.withAlpha(hover ? t.accent : t.border, panelFade));
		g.centeredText(font, label, x + bw / 2, y + 7, ThemePalette.withAlpha(t.text, panelFade));
		hits.add(new Hit(x, y, bw, 22, action));
		return y + 28;
	}

	private void drawPreviewPanel(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int h, int mx, int my) {
		g.text(font, "PRATINJAU", x + 2, y, ThemePalette.withAlpha(t.textDim, panelFade));
		int boxY = y + 12;
		int boxH = Math.max(96, h - 64);
		UiDraw.outlinedCard(g, x, boxY, w, boxH,
			ThemePalette.withAlpha(0xFF0A0F16, panelFade),
			ThemePalette.withAlpha(t.border, panelFade));

		LocalPlayer player = minecraft.player;
		if (player != null) {
			int size = Math.max(24, Math.min(boxH / 3, w / 2 - 4));
			try {
				InventoryScreen.extractEntityInInventoryFollowsMouse(
					g, x + 2, boxY + 2, x + w - 2, boxY + boxH - 18,
					size, 0.0625f, mx, my, player
				);
			} catch (Throwable ignored) {
				g.centeredText(font, "Pratinjau tidak tersedia", x + w / 2, boxY + boxH / 2, t.textDim);
			}
			g.centeredText(font, player.getName().getString(), x + w / 2, boxY + boxH - 13,
				ThemePalette.withAlpha(t.textMuted, panelFade));
		} else {
			g.centeredText(font, "Masuk ke dunia", x + w / 2, boxY + boxH / 2 - 6, ThemePalette.withAlpha(t.textMuted, panelFade));
			g.centeredText(font, "untuk preview live", x + w / 2, boxY + boxH / 2 + 6, ThemePalette.withAlpha(t.textDim, panelFade));
		}

		// Quick info card beneath preview
		int iy = boxY + boxH + 8;
		UiDraw.outlinedCard(g, x, iy, w, 40,
			ThemePalette.withAlpha(t.card, panelFade),
			ThemePalette.withAlpha(t.border, panelFade));
		String held = currentMainItemId();
		g.text(font, "Item Utama:", x + 7, iy + 7, ThemePalette.withAlpha(t.textDim, panelFade));
		g.text(font, UiDraw.trimToWidth(font, held.isEmpty() ? "(Kosong)" : held, w - 14), x + 7, iy + 18,
			ThemePalette.withAlpha(t.text, panelFade));
		g.text(font, "Tombol: Right Shift", x + 7, iy + 29, ThemePalette.withAlpha(t.accent, panelFade));
	}

	private void drawBottomBar(GuiGraphicsExtractor g, ThemePalette t, int x, int y, int w, int mx, int my) {
		long savedAgo = System.currentTimeMillis() - RimshontConfig.lastSavedMillis();
		String status = (RimshontConfig.lastSavedMillis() > 0 && savedAgo < 3000) ? "Tersimpan" : "config/rimshont.json";
		g.text(font, status, x, y + 6, ThemePalette.withAlpha(savedAgo < 3000 ? t.ok : t.textDim, panelFade));

		int doneW = 78;
		int doneX = x + w - doneW;
		boolean doneHover = mx >= doneX && mx < doneX + doneW && my >= y && my < y + 20;
		UiDraw.outlinedCard(g, doneX, y, doneW, 20,
			ThemePalette.withAlpha(doneHover ? t.accent : t.accentDim, panelFade),
			ThemePalette.withAlpha(t.accent, panelFade));
		g.centeredText(font, "Selesai", doneX + doneW / 2, y + 6, 0xFFFFFFFF);
		hits.add(new Hit(doneX, y, doneW, 20, this::onClose));

		int rstW = 92;
		int rstX = doneX - rstW - 6;
		boolean expired = System.currentTimeMillis() > confirmResetUntilMs;
		if (expired) confirmResetAll = false;
		boolean rstHover = mx >= rstX && mx < rstX + rstW && my >= y && my < y + 20;
		UiDraw.outlinedCard(g, rstX, y, rstW, 20,
			ThemePalette.withAlpha(confirmResetAll ? t.danger : (rstHover ? t.cardHover : t.card), panelFade),
			ThemePalette.withAlpha(confirmResetAll ? t.danger : t.border, panelFade));
		g.centeredText(font, confirmResetAll ? "Yakin Reset?" : "Reset Semua", rstX + rstW / 2, y + 6,
			ThemePalette.withAlpha(confirmResetAll ? 0xFFFFFFFF : t.textMuted, panelFade));
		hits.add(new Hit(rstX, y, rstW, 20, () -> {
			if (!confirmResetAll) {
				confirmResetAll = true;
				confirmResetUntilMs = System.currentTimeMillis() + 3500;
			} else {
				confirmResetAll = false;
				RimshontConfig.get().resetAll();
			}
		}));
	}

	private String currentMainItemId() {
		if (minecraft == null || minecraft.player == null) {
			return "";
		}
		ItemStack stack = minecraft.player.getMainHandItem();
		if (stack.isEmpty()) {
			return "";
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = event.x();
			double my = event.y();

			// Search focus reset when clicking outside search bar
			if (!(mx >= searchX && mx < searchX + searchW && my >= searchY && my < searchY + searchH)) {
				searchFocused = false;
			}

			// Sliders (double click to reset)
			if (mx >= contentX && mx < contentX + contentW && my >= contentY && my < contentY + contentH) {
				for (SliderHit s : sliders) {
					if (s.contains(mx, my)) {
						long now = System.currentTimeMillis();
						if (s.id().equals(lastClickId) && (now - lastClickMs) < 350) {
							s.setter().accept(s.defaultVal());
							RimshontConfig.save();
							uiClickSound();
							lastClickId = null;
							return true;
						}
						lastClickId = s.id();
						lastClickMs = now;
						activeSlider = s;
						s.applyMouse(mx);
						return true;
					}
				}
			}

			for (Hit hit : hits) {
				if (hit.contains(mx, my)) {
					uiClickSound();
					hit.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (activeSlider != null && event.button() == 0) {
			activeSlider.applyMouse(event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (activeSlider != null && event.button() == 0) {
			activeSlider = null;
			RimshontConfig.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		if (maxScrollY > 0) {
			scrollY = Math.max(0, Math.min(maxScrollY, scrollY - vertical * 24.0));
			return true;
		}
		return super.mouseScrolled(mx, my, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (searchFocused) {
			if (event.isEscape()) {
				searchFocused = false;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
				searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				scrollY = 0;
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				searchFocused = false;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused && event.isAllowedChatCharacter()) {
			searchQuery += event.codepointAsString();
			scrollY = 0;
			return true;
		}
		return super.charTyped(event);
	}
}
