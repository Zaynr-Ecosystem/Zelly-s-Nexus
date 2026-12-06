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
package dev.zellys.nexus.guide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import org.junit.jupiter.api.Test;

final class GuideTextTest {
    @Test
    void everyTopicHasShortTextInBothLanguages() {
        for (String lang : new String[] {"en", "es"}) {
            Translator t = new Translator(lang);
            for (String[] topic : GuideService.TOPICS) {
                String title = t.getRaw("guide.topic_" + topic[0] + "_title");
                String text = t.getRaw("guide.topic_" + topic[0] + "_text");
                assertNotEquals("guide.topic_" + topic[0] + "_title", title, lang + " title " + topic[0]);
                assertNotEquals("guide.topic_" + topic[0] + "_text", text, lang + " text " + topic[0]);
                assertFalse(text.isBlank());
                // A written-book page holds about 250 characters once the title is on it.
                assertTrue(title.length() + text.length() < 250, lang + " topic " + topic[0] + " is too long for a book page");
            }
            for (String key : new String[] {"title", "book_finish", "book_limit", "book_cooldown", "offer", "menu_label"}) {
                assertNotEquals("guide." + key, t.getRaw("guide." + key), lang + " " + key);
            }
        }
    }

    @Test
    void everyTopicLinksAWikiPageThatExistsInBothLanguages() {
        java.nio.file.Path docs = java.nio.file.Path.of("..", "..", "web", "docs");
        org.junit.jupiter.api.Assumptions.assumeTrue(java.nio.file.Files.isDirectory(docs), "wiki sources not next to the plugin");
        for (String[] topic : GuideService.TOPICS) {
            String page = topic[2].replaceAll("/$", "");
            if (java.nio.file.Files.isDirectory(docs.resolve(page))) {
                page += "/index";
            }
            assertTrue(java.nio.file.Files.exists(docs.resolve(page + ".md")), "EN page of " + topic[0] + ": " + page);
            assertTrue(java.nio.file.Files.exists(docs.resolve(page + ".es.md")), "ES page of " + topic[0] + ": " + page);
        }
    }

    @Test
    void guideOfferIsRememberedInSetupStateAndSurvivesReload(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        org.bukkit.plugin.Plugin plugin = (org.bukkit.plugin.Plugin) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {org.bukkit.plugin.Plugin.class},
                (proxy, method, args) -> method.getName().equals("getDataFolder") ? dir.toFile() : null);
        java.util.UUID id = java.util.UUID.randomUUID();
        assertFalse(dev.zellys.nexus.setup.SetupState.load(plugin).guideOffered(id));
        dev.zellys.nexus.setup.SetupState.load(plugin).markGuideOffered(id);
        assertTrue(dev.zellys.nexus.setup.SetupState.load(plugin).guideOffered(id));
        assertFalse(dev.zellys.nexus.setup.SetupState.load(plugin).guideOffered(java.util.UUID.randomUUID()));
    }
}
