package dev.rimshont.client.ui;

import dev.rimshont.client.config.ThemePalette;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Clean geometric drawing primitives for Rimshont Studio UI.
 */
public final class UiDraw {
	private UiDraw() {
	}

	public static void roundedBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		if (w <= 2 || h <= 2) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		g.fill(x + 1, y, x + w - 1, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	public static void outlinedCard(
		GuiGraphicsExtractor g,
		int x, int y, int w, int h,
		int fill, int border
	) {
		roundedBox(g, x, y, w, h, border);
		if (w > 2 && h > 2) {
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
		}
	}

	public static void togglePill(
		GuiGraphicsExtractor g,
		int x, int y, int w, int h,
		float anim,
		ThemePalette t
	) {
		float clamped = Math.max(0f, Math.min(1f, anim));
		int trackColor = lerpColor(0xFF2B3442, t.accent, clamped);
		roundedBox(g, x, y, w, h, trackColor);
		int knobSize = Math.max(6, h - 4);
		int knobX = Math.round(x + 2 + (w - knobSize - 4) * clamped);
		int knobY = y + 2;
		roundedBox(g, knobX, knobY, knobSize, knobSize, 0xFFFFFFFF);
	}

	public static void badge(
		GuiGraphicsExtractor g,
		Font font,
		int x, int y,
		String label,
		int bgColor,
		int textColor
	) {
		int bw = font.width(label) + 10;
		roundedBox(g, x, y, bw, 13, bgColor);
		g.text(font, label, x + 5, y + 3, textColor);
	}

	public static void sliderBar(
		GuiGraphicsExtractor g,
		int x, int y, int w, int h,
		double fraction,
		boolean hover,
		boolean active,
		ThemePalette t
	) {
		double f = Math.max(0.0, Math.min(1.0, fraction));
		int trackY = y + h / 2 - 2;
		roundedBox(g, x, trackY, w, 4, 0xFF2A3342);
		int fillW = Math.max(0, (int) Math.round(w * f));
		if (fillW > 0) {
			roundedBox(g, x, trackY, fillW, 4, t.accent);
		}
		int knobR = active ? 6 : (hover ? 5 : 4);
		int kx = Math.max(x, Math.min(x + w, x + fillW));
		int ky = y + h / 2;
		roundedBox(g, kx - knobR, ky - knobR, knobR * 2, knobR * 2, active ? 0xFFFFFFFF : t.text);
		if (active || hover) {
			roundedBox(g, kx - 2, ky - 2, 4, 4, t.accent);
		}
	}

	public static int lerpColor(int a, int b, float t) {
		float f = Math.max(0f, Math.min(1f, t));
		int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
		int oa = Math.round(aa + (ba - aa) * f);
		int or = Math.round(ar + (br - ar) * f);
		int og = Math.round(ag + (bg - ag) * f);
		int ob = Math.round(ab + (bb - ab) * f);
		return (oa << 24) | (or << 16) | (og << 8) | ob;
	}

	public static String trimToWidth(Font font, String text, int maxW) {
		if (text == null || maxW <= 8 || font.width(text) <= maxW) {
			return text == null ? "" : text;
		}
		String ellipsis = "...";
		int limit = Math.max(0, maxW - font.width(ellipsis));
		String s = text;
		while (s.length() > 1 && font.width(s) > limit) {
			s = s.substring(0, s.length() - 1);
		}
		return s + ellipsis;
	}
}
