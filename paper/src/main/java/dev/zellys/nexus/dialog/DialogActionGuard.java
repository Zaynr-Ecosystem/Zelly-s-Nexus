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
package dev.zellys.nexus.dialog;

import io.papermc.paper.dialog.DialogResponseView;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class DialogActionGuard {
    private static final Set<ActionKey> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    private record ActionKey(UUID playerId, String actionId) {
    }

    private DialogActionGuard() {
    }

    public static boolean runExclusive(@NotNull UUID playerId, @NotNull String actionId, @NotNull Runnable action) {
        ActionKey key = new ActionKey(playerId, actionId);
        if (!IN_FLIGHT.add(key)) {
            return false;
        }
        try {
            action.run();
            return true;
        } finally {
            IN_FLIGHT.remove(key);
        }
    }

    public static @NotNull DialogButton.DialogClickHandler onceClick(
            @NotNull String actionId,
            @NotNull DialogButton.DialogClickHandler delegate
    ) {
        AtomicBoolean fired = new AtomicBoolean(false);
        return player -> {
            if (!fired.compareAndSet(false, true)) {
                return;
            }
            runExclusive(player.getUniqueId(), actionId, () -> delegate.handle(player));
        };
    }

    public static @NotNull Consumer<String> onceInput(
            @NotNull UUID playerId,
            @NotNull String actionId,
            @NotNull Consumer<String> delegate
    ) {
        AtomicBoolean fired = new AtomicBoolean(false);
        return value -> {
            if (!fired.compareAndSet(false, true)) {
                return;
            }
            runExclusive(playerId, actionId, () -> delegate.accept(value));
        };
    }

    public static @NotNull Consumer<DialogResponseView> onceDialog(
            @NotNull Player player,
            @NotNull String actionId,
            @NotNull Consumer<DialogResponseView> delegate
    ) {
        AtomicBoolean fired = new AtomicBoolean(false);
        return view -> {
            if (!fired.compareAndSet(false, true)) {
                return;
            }
            runExclusive(player.getUniqueId(), actionId, () -> delegate.accept(view));
        };
    }

    public static void clearPlayer(@NotNull UUID playerId) {
        IN_FLIGHT.removeIf(key -> key.playerId().equals(playerId));
    }

    public static void clearAll() {
        IN_FLIGHT.clear();
    }
}
