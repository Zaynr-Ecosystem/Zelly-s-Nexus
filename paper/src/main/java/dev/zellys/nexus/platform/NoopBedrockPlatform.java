/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.platform;

import java.util.Optional;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

final class NoopBedrockPlatform implements BedrockPlatform {
    @Override
    public boolean available() {
        return false;
    }

    @Override
    public boolean isBedrock(@NotNull Player player) {
        return false;
    }

    @Override
    public @NotNull Optional<BedrockIdentity> identity(@NotNull Player player) {
        return Optional.empty();
    }

    @Override
    public @NotNull String prefix() {
        return "";
    }
}
