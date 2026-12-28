package dev.rimshont.client.config;

/**
 * Five original Control Center studio themes for Rimshont.
 */
public enum ThemePalette {
	OBSIDIAN(
		"obsidian", "Obsidian",
		0xE80D1117, 0xF011161F, 0xCC161E29, 0xDD1E2937,
		0xFF2B384B, 0xFF2DD4BF, 0xFF1A9E90,
		0xFFF1F5F9, 0xFF94A3B8, 0xFF64748B, 0xFF34D399, 0xFFF87171
	),
	CINDER(
		"cinder", "Cinder",
		0xE8161210, 0xF01C1613, 0xCC241C18, 0xDD2E231D,
		0xFF443329, 0xFFF59E0B, 0xFFB45309,
		0xFFFEF3C7, 0xFFCDB8A5, 0xFF8E7766, 0xFF4ADE80, 0xFFFB7185
	),
	CANOPY(
		"canopy", "Canopy",
		0xE80C1512, 0xF0101B17, 0xCC15241E, 0xDD1B2E27,
		0xFF2A443A, 0xFF34D399, 0xFF059669,
		0xFFECFDF5, 0xFF9EC0B2, 0xFF648276, 0xFF4ADE80, 0xFFF87171
	),
	GLACIER(
		"glacier", "Glacier",
		0xE80D131B, 0xF0111924, 0xCC162231, 0xDD1E2E42,
		0xFF2C425E, 0xFF38BDF8, 0xFF0284C7,
		0xFFF0F9FF, 0xFF99B8D4, 0xFF647E96, 0xFF34D399, 0xFFFB7185
	),
	VELVET(
		"velvet", "Velvet",
		0xE813101B, 0xF0181423, 0xCC211B30, 0xDD2B233E,
		0xFF3F335A, 0xFFA78BFA, 0xFF7C3AED,
		0xFFF5F3FF, 0xFFB6A8D4, 0xFF7B6F96, 0xFF34D399, 0xFFFB7185
	);

	public final String id;
	public final String label;
	public final int backdrop;
	public final int sidebar;
	public final int card;
	public final int cardHover;
	public final int border;
	public final int accent;
	public final int accentDim;
	public final int text;
	public final int textMuted;
	public final int textDim;
	public final int ok;
	public final int danger;

	ThemePalette(
		String id, String label,
		int backdrop, int sidebar, int card, int cardHover,
		int border, int accent, int accentDim,
		int text, int textMuted, int textDim, int ok, int danger
	) {
		this.id = id;
		this.label = label;
		this.backdrop = backdrop;
		this.sidebar = sidebar;
		this.card = card;
		this.cardHover = cardHover;
		this.border = border;
		this.accent = accent;
		this.accentDim = accentDim;
		this.text = text;
		this.textMuted = textMuted;
		this.textDim = textDim;
		this.ok = ok;
		this.danger = danger;
	}

	public static ThemePalette byId(String id) {
		if (id != null) {
			for (ThemePalette p : values()) {
				if (p.id.equalsIgnoreCase(id)) {
					return p;
				}
			}
		}
		return OBSIDIAN;
	}

	public static int withAlpha(int argb, float alphaMultiplier) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, alphaMultiplier)));
		return (a << 24) | (argb & 0x00FFFFFF);
	}
}
