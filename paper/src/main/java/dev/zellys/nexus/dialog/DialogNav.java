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

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.Nullable;

public final class DialogNav {
    private DialogNav() {
    }

    public static PaperDialogs.Button exit(Translator translator, @Nullable Runnable back) {
        return exit(translator, back, null);
    }

    public static PaperDialogs.Button exit(Translator translator, @Nullable Runnable back, @Nullable TranslationKey returnTo) {
        if (back == null) {
            return new PaperDialogs.Button(
                    Component.text(translator.get(TranslationKey.DIALOG_CLOSE), TextColor.color(DialogPalette.SOFT_GRAY)),
                    view -> {}
            );
        }
        Component label = Component.text(translator.get(TranslationKey.DIALOG_BACK), TextColor.color(DialogPalette.SOFT_GRAY));
        Component tooltip = returnTo != null
                ? Component.text(translator.get(TranslationKey.DIALOG_RETURN_TO, translator.get(returnTo)), TextColor.color(DialogPalette.HINT_GRAY))
                : Component.text(translator.get(TranslationKey.DIALOG_RETURN_PREVIOUS), TextColor.color(DialogPalette.HINT_GRAY));
        return new PaperDialogs.Button(label, tooltip, view -> back.run());
    }
}
