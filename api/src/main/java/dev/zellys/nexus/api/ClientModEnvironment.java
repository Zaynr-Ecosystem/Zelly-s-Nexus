/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.api;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public record ClientModEnvironment(String profileId, Set<String> enabledFeatures) {

    public static final String PROFILE_CONSUMER = "consumer";
    public static final String PROFILE_CLIENTMOD = "clientmod";
    public static final List<String> DEFAULT_FEATURE_IDS = List.of(
            "ui_menus",
            "hub",
            "auth_gate",
            "animations",
            "custom_title"
    );
    public static final Set<String> DEFAULT_FEATURES = Collections.unmodifiableSet(new LinkedHashSet<>(DEFAULT_FEATURE_IDS));

    public ClientModEnvironment {
        profileId = normalizeProfile(profileId);
        if (enabledFeatures == null || enabledFeatures.isEmpty()) {
            enabledFeatures = Set.of();
        } else {
            LinkedHashSet<String> normalized = new LinkedHashSet<>();
            for (String feature : enabledFeatures) {
                if (feature != null && !feature.isBlank()) {
                    normalized.add(feature.trim().toLowerCase(Locale.ROOT));
                }
            }
            enabledFeatures = Collections.unmodifiableSet(normalized);
        }
    }

    public static ClientModEnvironment consumerDefault() {
        return new ClientModEnvironment(PROFILE_CONSUMER, DEFAULT_FEATURES);
    }

    public static ClientModEnvironment clientmodDefault() {
        return new ClientModEnvironment(PROFILE_CLIENTMOD, DEFAULT_FEATURES);
    }

    public boolean isClientModActive() {
        return PROFILE_CLIENTMOD.equals(profileId);
    }

    public boolean isFeatureEnabled(String featureId) {
        if (featureId == null || featureId.isBlank()) {
            return false;
        }
        return enabledFeatures.contains(featureId.trim().toLowerCase(Locale.ROOT));
    }

    private static String normalizeProfile(String raw) {
        if (raw == null || raw.isBlank()) {
            return PROFILE_CONSUMER;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return PROFILE_CLIENTMOD.equals(normalized) ? PROFILE_CLIENTMOD : PROFILE_CONSUMER;
    }
}
