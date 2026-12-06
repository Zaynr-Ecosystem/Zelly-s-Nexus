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

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record DialogButton(
    @NotNull String id,
    @NotNull Component label,
    @Nullable Component tooltip,
    @Nullable DialogClickHandler onClick,
    @Nullable DialogActionHandler onAction,
    @Nullable String url,
    @Nullable String copyText
) {
    public DialogButton(
        @NotNull String id,
        @NotNull Component label,
        @Nullable Component tooltip,
        @Nullable DialogClickHandler onClick,
        @Nullable DialogActionHandler onAction,
        @Nullable String url
    ) {
        this(id, label, tooltip, onClick, onAction, url, null);
    }

    /** Copy button: vanilla dialogs put {@code text} on the clipboard ({@code copy_to_clipboard}); other renderers fall back to {@code onClick}. */
    public static DialogButton copy(@NotNull String id, @NotNull Component label, @Nullable Component tooltip,
                                    @NotNull String text, @Nullable DialogClickHandler fallback) {
        return new DialogButton(id, label, tooltip, fallback, null, null, text);
    }

    public DialogButton(
        @NotNull String id,
        @NotNull Component label,
        @Nullable Component tooltip,
        @Nullable DialogClickHandler onClick,
        @Nullable DialogActionHandler onAction
    ) {
        this(id, label, tooltip, onClick, onAction, null);
    }

    /** Link button: vanilla dialogs open the browser ({@code open_url}); other renderers fall back to {@code onClick}. */
    public static DialogButton link(@NotNull String id, @NotNull Component label, @Nullable Component tooltip,
                                    @NotNull String url, @Nullable DialogClickHandler fallback) {
        return new DialogButton(id, label, tooltip, fallback, null, url);
    }

    public DialogButton(
        @NotNull String id,
        @NotNull Component label,
        @Nullable Component tooltip,
        @Nullable DialogClickHandler onClick
    ) {
        this(id, label, tooltip, onClick, null, null);
    }

    @FunctionalInterface
    public interface DialogClickHandler {
        void handle(@NotNull Player player);
    }

    @FunctionalInterface
    public interface DialogActionHandler {
        void handle(@NotNull Player player, @NotNull DialogActionContext context);
    }
}
