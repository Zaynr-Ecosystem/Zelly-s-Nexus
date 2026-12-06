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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DialogNavigation {
    private static final String BUTTON_ID = "back";

    private static final Map<UUID, Map<String, Runnable>> CAME_FROM = new ConcurrentHashMap<>();

    private DialogNavigation() {}

    /** Remembers where a screen was opened from, so its Back returns there instead of to its usual parent. */
    public static void cameFrom(@NotNull Player player, @NotNull String screen, @NotNull Runnable back) {
        CAME_FROM.computeIfAbsent(player.getUniqueId(), id -> new ConcurrentHashMap<>()).put(screen, back);
    }

    /** Back handler of a screen that can be opened from more than one place. */
    public static @NotNull DialogButton.DialogClickHandler returning(@NotNull String screen, @NotNull DialogButton.DialogClickHandler usual) {
        return p -> {
            Runnable back = CAME_FROM.getOrDefault(p.getUniqueId(), Map.of()).get(screen);
            if (back != null) {
                back.run();
            } else {
                usual.handle(p);
            }
        };
    }

    /** A hub screen or a command starts a new path. */
    public static void forget(@NotNull Player player) {
        UUID id = player.getUniqueId();
        if (id != null) {
            CAME_FROM.remove(id);
        }
    }

    public static DialogButton backButton(
        @NotNull ZellysNexus plugin,
        @Nullable DialogOrigin origin,
        @Nullable DialogButton.DialogClickHandler onBack
    ) {
        return backButton(plugin, origin, onBack, null);
    }

    public static DialogButton backButton(
        @NotNull ZellysNexus plugin,
        @Nullable DialogOrigin origin,
        @Nullable DialogButton.DialogClickHandler onBack,
        @Nullable TranslationKey tooltipOverride
    ) {
        DialogOrigin safeOrigin = origin != null ? origin : DialogOrigin.NONE;
        Translator t = plugin.translator();
        String labelStr = safeOrigin == DialogOrigin.NONE ? t.get(TranslationKey.DIALOG_CLOSE) : t.get(TranslationKey.DIALOG_BACK);
        Component label = Component.text(NexusDialogStyles.stripColor(labelStr), NexusDialogStyles.SOFT_GRAY);

        TranslationKey tipKey = tooltipOverride != null ? tooltipOverride : (safeOrigin == DialogOrigin.NONE ? TranslationKey.DIALOG_CLOSE : TranslationKey.DIALOG_RETURN_PREVIOUS);
        Component tip = Component.text(NexusDialogStyles.stripColor(t.get(tipKey)), NexusDialogStyles.DARK_GRAY);

        if (safeOrigin == DialogOrigin.NONE) {
            // Top-level screen: Back/Close returns to the mod K screen or the other plugin when the chain came from there (B9).
            DialogButton.DialogClickHandler fallback = onBack;
            return new DialogButton(BUTTON_ID, label, tip, p -> {
                if (!dev.zellys.nexus.integration.MenuOrigins.returnTo(p) && fallback != null) {
                    fallback.handle(p);
                }
            });
        }
        return new DialogButton(BUTTON_ID, label, tip, onBack);
    }
}
