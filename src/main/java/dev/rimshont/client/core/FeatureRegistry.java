package dev.rimshont.client.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class FeatureRegistry {
	private final Map<String, FeatureModule> modules = new LinkedHashMap<>();

	public void register(FeatureModule module) {
		modules.put(module.id(), module);
	}

	public void clear() {
		modules.clear();
	}

	public List<FeatureModule> all() {
		return Collections.unmodifiableList(new ArrayList<>(modules.values()));
	}

	public Optional<FeatureModule> get(String id) {
		return Optional.ofNullable(modules.get(id));
	}

	public int countByState(FeatureState state) {
		int count = 0;
		for (FeatureModule module : modules.values()) {
			if (module.state() == state) {
				count++;
			}
		}
		return count;
	}
}
