/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record DialogBodyEntry(
    @Nullable Component text,
    @Nullable ItemStack item
) {
    public static @NotNull DialogBodyEntry text(@NotNull Component text) {
        return new DialogBodyEntry(text, null);
    }

    public static @NotNull DialogBodyEntry item(@NotNull ItemStack item) {
        return new DialogBodyEntry(null, item);
    }
}
