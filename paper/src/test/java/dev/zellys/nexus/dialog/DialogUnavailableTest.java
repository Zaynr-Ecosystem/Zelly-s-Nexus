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

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.zellys.nexus.common.translation.TranslationKey;
import org.junit.jupiter.api.Test;

class DialogUnavailableTest {
    @Test
    void theMessageNamesTheCause() {
        assertEquals(TranslationKey.CMD_DIALOGS_NO_API, DialogUnavailable.reason(false, () -> true));
        assertEquals(TranslationKey.CMD_DIALOGS_OLD_CLIENT, DialogUnavailable.reason(true, () -> true));
        assertEquals(TranslationKey.CMD_DIALOGS_UNAVAILABLE, DialogUnavailable.reason(true, () -> false));
    }
}
