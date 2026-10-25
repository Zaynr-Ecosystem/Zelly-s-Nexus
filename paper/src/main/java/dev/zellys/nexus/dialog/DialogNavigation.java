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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DialogNavigation {
    private static final String BUTTON_ID = "back";

    private DialogNavigation() {}

    public static DialogButton backButton(
        @NotNull ZellysNexus plugin,
        @NotNull DialogOrigin origin,
        @Nullable DialogButton.DialogClickHandler onBack
    ) {
        return backButton(plugin, origin, onBack, null);
    }

    public static DialogButton backButton(
        @NotNull ZellysNexus plugin,
        @NotNull DialogOrigin origin,
        @Nullable DialogButton.DialogClickHandler onBack,
        @Nullable TranslationKey tooltipOverride
    ) {
        Translator t = plugin.translator();
        String labelStr = origin == DialogOrigin.NONE ? t.get(TranslationKey.DIALOG_CLOSE) : t.get(TranslationKey.DIALOG_BACK);
        Component label = Component.text(NexusDialogStyles.stripColor(labelStr), NexusDialogStyles.SOFT_GRAY);

        TranslationKey tipKey = tooltipOverride != null ? tooltipOverride : (origin == DialogOrigin.NONE ? TranslationKey.DIALOG_CLOSE : TranslationKey.DIALOG_RETURN_PREVIOUS);
        Component tip = Component.text(NexusDialogStyles.stripColor(t.get(tipKey)), NexusDialogStyles.DARK_GRAY);

        return new DialogButton(BUTTON_ID, label, tip, onBack);
    }
}
