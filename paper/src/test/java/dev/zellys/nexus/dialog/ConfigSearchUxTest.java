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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.object.SpriteObjectContents;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigSearchUxTest {

    @Test
    void searchReadsKeysAndBothLanguagesWithoutAccents() {
        String haystack = ConfigSearch.haystack(new ConfigSearch.Option("auth", "login-timeout-seconds"));
        assertTrue(ConfigSearch.matches(haystack, "timeout"));
        assertTrue(ConfigSearch.matches(haystack, "Login-Timeout"));
        assertTrue(ConfigSearch.matches(haystack, new Translator("es").getConfigTitle("login-timeout-seconds")));
        assertFalse(ConfigSearch.matches(haystack, "banana"));
        assertFalse(ConfigSearch.matches(haystack, "  "));
        assertEquals("inicio sesion", ConfigSearch.normalize("Inicio_Sesión"));
    }

    @Test
    void recentKeepsTheLastEditsNewestFirst() {
        UUID admin = UUID.randomUUID();
        for (String key : List.of("a", "b", "c", "a")) {
            ConfigSearch.remember(admin, new ConfigSearch.Option("core", key), 2);
        }
        assertEquals(List.of("a", "c"), ConfigSearch.recent(admin).stream().map(ConfigSearch.Option::key).toList());
        ConfigSearch.remember(admin, new ConfigSearch.Option("core", "d"), 0);
        assertTrue(ConfigSearch.recent(admin).isEmpty());
    }

    @Test
    void picturesAreOnlySentToClientsThatCanDrawThem() {
        assertTrue(DialogSprites.supports(-1, 773));
        assertTrue(DialogSprites.supports(773, 773));
        assertFalse(DialogSprites.supports(772, 773));
        assertEquals("minecraft:blocks", atlas(DialogSprites.sprite("minecraft:lime_dye", 773)));
        assertEquals("minecraft:items", atlas(DialogSprites.sprite("minecraft:lime_dye", 774)));
        assertEquals("minecraft:blocks", atlas(DialogSprites.sprite("minecraft:chest", -1)));
        assertNull(DialogSprites.sprite("minecraft:unknown_thing", -1));
    }

    @Test
    void everyChoiceOfTheFormNamesAShippedSetting() throws Exception {
        for (var choice : ConfigEditorDialog.CHOICES.entrySet()) {
            int dot = choice.getKey().indexOf('.');
            String module = choice.getKey().substring(0, dot);
            String resource = "core".equals(module) ? "config.yml" : "modules/" + module + "/config.yml";
            try (var stream = ConfigSearchUxTest.class.getClassLoader().getResourceAsStream(resource)) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
                String value = yaml.getString(choice.getKey().substring(dot + 1));
                assertTrue(choice.getValue().contains(value), choice.getKey() + " = " + value);
            }
        }
    }

    @Test
    void theBulkHeadingStaysAboveTheBulkActions() {
        List<String> ids = DialogChrome.arrange(List.of(button("section_actions"), button("toggle_module_enabled"),
            button("section_options"), button("some.key"))).stream().map(DialogButton::id).toList();
        assertEquals(List.of("section_actions", "toggle_module_enabled", "section_options", "some.key"), ids);
    }

    private static DialogButton button(String id) {
        return new DialogButton(id, Component.text(id), null, null);
    }

    @Test
    void onlyTheLastPageOfASettingsListEndsShort() {
        for (int keys = 0; keys <= 80; keys++) {
            for (int bulk = 0; bulk <= 3; bulk++) {
                int total = keys;
                List<Boolean> inForm = java.util.stream.IntStream.range(0, keys).mapToObj(i -> i % 7 == 0).toList();
                var pages = ConfigEditorDialog.modulePages(inForm, 12, bulk);
                assertEquals(total, pages.get(pages.size() - 1).to());
                for (var page : pages.subList(0, pages.size() - 1)) {
                    int buttons = bulk + (page.form() ? 1 : 0) + page.to() - page.from();
                    assertEquals(0, buttons % 3, keys + " keys, bulk " + bulk + ": " + page);
                }
            }
        }
        assertEquals(14, DialogChrome.fullRows(12, 4));
        assertEquals(12, DialogChrome.fullRows(10, 0));
    }

    @Test
    void headsAreDrawnOnlyForPlayerButtons() {
        assertEquals("Steve", DialogSprites.headName("player_3", Component.text("Steve")));
        assertNull(DialogSprites.headName("player_actions", Component.text("Players")));
        assertNull(DialogSprites.headName("toolkit", Component.text("Toolkit")));
    }

    @Test
    void everyIconTheMenusUseHasAPicture() throws Exception {
        String source = Files.readString(Path.of("src/main/java/dev/zellys/nexus/dialog/impl/ClientModDialogBridge.java"));
        Matcher matcher = Pattern.compile("\"(minecraft:[a-z0-9_]+)\"").matcher(source);
        Set<String> missing = new TreeSet<>();
        int found = 0;
        while (matcher.find()) {
            found++;
            if (!DialogSprites.TEXTURES.containsKey(matcher.group(1))) {
                missing.add(matcher.group(1));
            }
        }
        assertTrue(found >= 30, "icon map not found");
        assertEquals(Set.of(), missing);
    }

    @Test
    void everySettingAndModuleLabelFitsWholeInBothLanguages() throws Exception {
        List<String> cut = new ArrayList<>();
        for (String language : List.of("en", "es")) {
            Translator t = new Translator(language);
            for (String module : NexusConfig.MODULE_IDS) {
                check(cut, "● " + NexusDialogStyles.stripColor(t.getModuleTitle(module)));
                checkKeys(cut, t, "modules/" + module + "/config.yml");
            }
            checkKeys(cut, t, "config.yml");
            for (TranslationKey key : List.of(TranslationKey.DIALOG_SEARCH_BUTTON, TranslationKey.DIALOG_SEARCH_RECENT,
                    TranslationKey.DIALOG_FORM_EDIT, TranslationKey.DIALOG_GLOBAL_SETTINGS,
                    TranslationKey.DIALOG_APPLY_RECOMMENDED, TranslationKey.DIALOG_TOGGLE_ALL_ENABLE,
                    TranslationKey.DIALOG_TOGGLE_ALL_DISABLE)) {
                check(cut, NexusDialogStyles.stripColor(t.get(key)));
            }
        }
        assertEquals(List.of(), cut);
    }

    @Test
    void noSettingNorMenuButtonFallsBackToTheGenericPicture() throws Exception {
        java.util.Map<String, String> icons = new java.util.TreeMap<>();
        java.lang.reflect.Method iconFor = Class.forName("dev.zellys.nexus.dialog.impl.ClientModDialogBridge")
            .getDeclaredMethod("iconFor", DialogButton.class);
        iconFor.setAccessible(true);
        Pattern literal = Pattern.compile("(?:new DialogButton\\(|\\b(?:button|pageButton|action|tile)\\(\\s*(?:(?:t|translator|plugin|service|actions)\\s*,\\s*)?)\\s*\"([a-z][a-z0-9_]*)\"");
        Set<String> ids = new TreeSet<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Matcher matcher = literal.matcher(Files.readString(file));
                while (matcher.find()) {
                    ids.add(matcher.group(1));
                }
            }
        }
        List<String> resources = new ArrayList<>(List.of("config.yml"));
        NexusConfig.MODULE_IDS.forEach(module -> resources.add("modules/" + module + "/config.yml"));
        for (String resource : resources) {
            try (var stream = ConfigSearchUxTest.class.getClassLoader().getResourceAsStream(resource)) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
                yaml.getKeys(true).stream().filter(key -> !yaml.isConfigurationSection(key) && !yaml.isBoolean(key)).forEach(ids::add);
            }
        }
        for (String id : ids) {
            String icon = (String) iconFor.invoke(null, button(id));
            if ("minecraft:paper".equals(icon) && !id.startsWith("screen_kind_")) {
                icons.put(id, icon);
            }
        }
        for (String module : NexusConfig.MODULE_IDS) {
            icons.put("module " + module, (String) iconFor.invoke(null, button("mod_" + module)));
        }
        assertEquals(NexusConfig.MODULE_IDS.size(), new java.util.HashSet<>(NexusConfig.MODULE_IDS.stream()
            .map(module -> icons.remove("module " + module)).toList()).size(), "each module has its own picture");
        assertEquals(java.util.Map.of(), icons);
    }

    private static void checkKeys(List<String> cut, Translator t, String resource) throws Exception {
        try (var stream = ConfigSearchUxTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(stream, resource);
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String key : yaml.getKeys(true)) {
                if (!yaml.isConfigurationSection(key) && !key.startsWith("screens.templates.") && !key.equals("config-version")) {
                    String title = t.getConfigTitle(key);
                    int cutAt = title.lastIndexOf(" - ");
                    String leaf = cutAt < 0 ? title : title.substring(cutAt + 3);
                    if (!DialogWidth.fits(Component.text("● " + leaf), DialogWidth.DEFAULT_MAX_ROW)) {
                        cut.add(resource + " " + key + " = " + leaf);
                    }
                }
            }
        }
    }

    private static void check(List<String> cut, String label) {
        if (!DialogWidth.fits(Component.text(label), DialogWidth.DEFAULT_MAX_ROW)) {
            cut.add(label);
        }
    }

    private static String atlas(Component component) {
        return ((SpriteObjectContents) ((ObjectComponent) component).contents()).atlas().asString();
    }
}
