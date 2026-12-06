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

import dev.zellys.nexus.auth.RecoverySettings;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;

/** The "never type personal data" line shown on the auth and recovery inputs (config: warnings.personal-data). */
public final class PrivacyWarning {
    private PrivacyWarning() {}

    /** The warning as a coloured line, or null when the option is off. */
    public static Component line(Translator t) {
        return RecoverySettings.personalDataWarning()
                ? Component.text(t.get(TranslationKey.DIALOG_AUTH_PII_WARNING), NexusDialogStyles.PASTEL_CORAL)
                : null;
    }

    /** The body with the warning appended when the option is on. */
    public static List<DialogBodyEntry> add(Translator t, List<DialogBodyEntry> body) {
        Component line = line(t);
        if (line == null) {
            return body;
        }
        List<DialogBodyEntry> all = new ArrayList<>(body);
        all.add(DialogBodyEntry.text(line));
        return all;
    }
}
