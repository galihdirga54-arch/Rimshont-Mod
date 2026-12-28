package dev.rimshont.client.core;

public enum FeatureState {
	IMPLEMENTED("Aktif", "Ready", 0xFF34D399),
	PARTIAL("Parsial", "Partial", 0xFFFBBF24),
	PLANNED("Direncanakan", "Planned", 0xFF94A3B8);

	public final String labelId;
	public final String labelEn;
	public final int color;

	FeatureState(String labelId, String labelEn, int color) {
		this.labelId = labelId;
		this.labelEn = labelEn;
		this.color = color;
	}
}
