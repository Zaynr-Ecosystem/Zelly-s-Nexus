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
import org.jetbrains.annotations.NotNull;

public record DialogTextField(
    @NotNull String key,
    @NotNull Component label,
    @NotNull String initialValue,
    int maxLength,
    int width,
    @NotNull String confirmLabel
) {
    public static final int DEFAULT_WIDTH = 200;
    public static final String DEFAULT_CONFIRM = "Save";

    public DialogTextField {
        if (maxLength <= 0) {
            maxLength = 32;
        }
        if (width <= 0) {
            width = DEFAULT_WIDTH;
        }
    }

    public DialogTextField(@NotNull String key, @NotNull String label, @NotNull String initialValue, int maxLength) {
        this(key, Component.text(label), initialValue, maxLength, DEFAULT_WIDTH, DEFAULT_CONFIRM);
    }

    public DialogTextField(@NotNull String key, @NotNull Component label, @NotNull String initialValue, int maxLength) {
        this(key, label, initialValue, maxLength, DEFAULT_WIDTH, DEFAULT_CONFIRM);
    }

    public static @NotNull DialogTextField of(@NotNull String key, @NotNull Component label, @NotNull String initialValue) {
        return new DialogTextField(key, label, initialValue, 32, DEFAULT_WIDTH, DEFAULT_CONFIRM);
    }

    public static @NotNull DialogTextField of(
        @NotNull String key,
        @NotNull Component label,
        @NotNull String initialValue,
        @NotNull String confirmLabel
    ) {
        return new DialogTextField(key, label, initialValue, 32, DEFAULT_WIDTH, confirmLabel);
    }
}
