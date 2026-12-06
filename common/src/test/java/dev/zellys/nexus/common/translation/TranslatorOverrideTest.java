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
package dev.zellys.nexus.common.translation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TranslatorOverrideTest {

    @AfterEach
    void reset() {
        Translator.setOverrideDirectory(null);
    }

    @Test
    void staleOverrideWithOtherArgumentCountIsIgnoredMatchingOneIsKept(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("translations_en.yml"),
                "clan:\n  stats: \"%s - KDR: %s | Kills: %s | Deaths: %s | Wars won: %s\"\n"
                        + "boot:\n  version: \"Custom v%s\"\n");
        Translator.setOverrideDirectory(dir);
        Translator translator = new Translator("en");
        assertEquals("a - KDR: b | Kills: c | Deaths: d", translator.get(TranslationKey.CLAN_STATS, "a", "b", "c", "d"));
        assertEquals("Custom v1", translator.get(TranslationKey.BOOT_VERSION, "1"));
    }

    @Test
    void countsOnlyArgumentSpecifiers() {
        assertEquals(2, Translator.specifiers("%s at 100%% of %1$s%n"));
    }
}
