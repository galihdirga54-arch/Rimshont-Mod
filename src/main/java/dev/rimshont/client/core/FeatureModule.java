package dev.rimshont.client.core;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Contract for every Rimshont feature domain.
 * Adding a new feature in later iterations means registering one module here
 * without rewriting existing modules or UI plumbing.
 */
public final class FeatureModule {
	private final String id;
	private final String title;
	private final String description;
	private final String milestone;
	private final FeatureState state;
	private final BooleanSupplier enabledGetter;
	private final Consumer<Boolean> enabledSetter;
	private final Runnable resetAction;

	public FeatureModule(
		String id,
		String title,
		String description,
		String milestone,
		FeatureState state,
		BooleanSupplier enabledGetter,
		Consumer<Boolean> enabledSetter,
		Runnable resetAction
	) {
		this.id = id;
		this.title = title;
		this.description = description;
		this.milestone = milestone;
		this.state = state;
		this.enabledGetter = enabledGetter;
		this.enabledSetter = enabledSetter;
		this.resetAction = resetAction;
	}

	public String id() {
		return id;
	}

	public String title() {
		return title;
	}

	public String description() {
		return description;
	}

	public String milestone() {
		return milestone;
	}

	public FeatureState state() {
		return state;
	}

	public boolean isToggleable() {
		return state != FeatureState.PLANNED && enabledGetter != null && enabledSetter != null;
	}

	public boolean isEnabled() {
		return enabledGetter != null && enabledGetter.getAsBoolean();
	}

	public void setEnabled(boolean enabled) {
		if (enabledSetter != null) {
			enabledSetter.accept(enabled);
		}
	}

	public void reset() {
		if (resetAction != null) {
			resetAction.run();
		}
	}
}
