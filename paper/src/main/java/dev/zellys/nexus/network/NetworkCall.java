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

package dev.zellys.nexus.network;

import dev.zellys.nexus.ZellysNexus;
import org.jetbrains.annotations.NotNull;

/**
 * Every outgoing network call Nexus makes, with the config key that turns it off. A source scan
 * ({@code NetworkCallScanTest}) fails when code opens a connection that is not listed here, so this list
 * is what {@code legal/PRIVACY.md} and the wiki page promise.
 */
public enum NetworkCall {
    /** Release check against the public GitHub tag list, at start and on {@code /zn updater check}. */
    UPDATER("updater", "api.github.com", "network.update-checks", true, true),
    /** Premium name lookup used by the auth module's name protection. */
    MOJANG("mojang", "api.mojang.com", "network.mojang-lookup", true, true),
    /** Anonymous usage statistics (bStats). */
    METRICS("metrics", "bstats.org", "network.metrics-enabled", true, false);

    private final String id;
    private final String host;
    private final String configKey;
    private final boolean defaultOn;
    private final boolean liveSwitch;

    NetworkCall(String id, String host, String configKey, boolean defaultOn, boolean liveSwitch) {
        this.id = id;
        this.host = host;
        this.configKey = configKey;
        this.defaultOn = defaultOn;
        this.liveSwitch = liveSwitch;
    }

    public @NotNull String id() {
        return id;
    }

    public @NotNull String host() {
        return host;
    }

    public @NotNull String configKey() {
        return configKey;
    }

    /** False when the switch only takes effect after a restart (the statistics client starts once). */
    public boolean liveSwitch() {
        return liveSwitch;
    }

    public boolean enabled(@NotNull ZellysNexus plugin) {
        return plugin.getConfig().getBoolean(configKey, defaultOn);
    }
}
