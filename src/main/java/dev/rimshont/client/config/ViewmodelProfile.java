package dev.rimshont.client.config;

/**
 * Axis transform profile shared by empty hands, held-item hands, and per-item overrides.
 * Values are clamped to safe ranges during validation.
 */
public final class ViewmodelProfile {
	public double offsetX = 0.0;
	public double offsetY = 0.0;
	public double offsetZ = 0.0;

	public double rotX = 0.0;
	public double rotY = 0.0;
	public double rotZ = 0.0;

	public double scaleX = 1.0;
	public double scaleY = 1.0;
	public double scaleZ = 1.0;

	public ViewmodelProfile copy() {
		ViewmodelProfile p = new ViewmodelProfile();
		p.offsetX = offsetX;
		p.offsetY = offsetY;
		p.offsetZ = offsetZ;
		p.rotX = rotX;
		p.rotY = rotY;
		p.rotZ = rotZ;
		p.scaleX = scaleX;
		p.scaleY = scaleY;
		p.scaleZ = scaleZ;
		return p;
	}

	public void reset() {
		offsetX = 0.0;
		offsetY = 0.0;
		offsetZ = 0.0;
		rotX = 0.0;
		rotY = 0.0;
		rotZ = 0.0;
		scaleX = 1.0;
		scaleY = 1.0;
		scaleZ = 1.0;
	}

	public boolean isDefault() {
		return Math.abs(offsetX) < 1e-4
			&& Math.abs(offsetY) < 1e-4
			&& Math.abs(offsetZ) < 1e-4
			&& Math.abs(rotX) < 1e-4
			&& Math.abs(rotY) < 1e-4
			&& Math.abs(rotZ) < 1e-4
			&& Math.abs(scaleX - 1.0) < 1e-4
			&& Math.abs(scaleY - 1.0) < 1e-4
			&& Math.abs(scaleZ - 1.0) < 1e-4;
	}

	public void sanitize() {
		offsetX = clamp(offsetX, -1.5, 1.5, 0.0);
		offsetY = clamp(offsetY, -1.5, 1.5, 0.0);
		offsetZ = clamp(offsetZ, -1.5, 1.5, 0.0);
		rotX = clamp(rotX, -180.0, 180.0, 0.0);
		rotY = clamp(rotY, -180.0, 180.0, 0.0);
		rotZ = clamp(rotZ, -180.0, 180.0, 0.0);
		scaleX = clamp(scaleX, 0.25, 2.5, 1.0);
		scaleY = clamp(scaleY, 0.25, 2.5, 1.0);
		scaleZ = clamp(scaleZ, 0.25, 2.5, 1.0);
	}

	private static double clamp(double v, double min, double max, double fallback) {
		if (!Double.isFinite(v)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, v));
	}
}
