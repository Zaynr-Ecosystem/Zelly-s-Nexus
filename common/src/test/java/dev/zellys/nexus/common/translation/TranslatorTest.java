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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.junit.jupiter.api.Test;

class TranslatorTest {

    @Test
    void englishContainsEveryKey() {
        Translator translator = new Translator("en");
        for (TranslationKey key : TranslationKey.values()) {
            assertNotEquals(key.key(), translator.get(key), "missing english text for " + key.key());
        }
    }

    @Test
    void spanishIsComplete() {
        assertEquals(100, new Translator("es").completion("es"));
    }

    @Test
    void unknownLanguageFallsBackToEnglish() {
        Translator translator = new Translator("xx");
        assertEquals("en", translator.activeLanguage());
        assertEquals(new Translator("en").get(TranslationKey.BOOT_VERSION, "0.1.0"), translator.get(TranslationKey.BOOT_VERSION, "0.1.0"));
    }

    @Test
    void unknownLanguageCompletionIsZero() {
        assertEquals(0, new Translator("en").completion("xx"));
    }

    @Test
    void partsRebuildTheFormattedTextForEveryKey() {
        for (String language : List.of("en", "es")) {
            Translator translator = new Translator(language);
            for (TranslationKey key : TranslationKey.values()) {
                Object[] args = {"a", "b", "c", "d", "e", "f"};
                StringBuilder joined = new StringBuilder();
                for (Translator.Part part : translator.parts(key, args)) {
                    joined.append(part.text());
                }
                assertEquals(translator.get(key, args), joined.toString(), language + " " + key.key());
            }
        }
    }

    @Test
    void partsMarkOnlyArgumentsAsValues() {
        List<Translator.Part> parts = new Translator("en").parts(TranslationKey.BOOT_VERSION, "9.9.9");
        assertEquals(List.of("9.9.9"), parts.stream().filter(Translator.Part::value).map(Translator.Part::text).toList());
        assertEquals(1, new Translator("en").parts(TranslationKey.BOOT_VERSION).size());
    }

    @Test
    void formatArgsWork() {
        Translator translator = new Translator("en");
        String formatted = translator.get(TranslationKey.BOOT_VERSION, "1.2.3");
        assertTrue(formatted.contains("1.2.3"));
    }
}
