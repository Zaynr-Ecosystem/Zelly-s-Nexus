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
package dev.zellys.nexus.common.boot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.Translator;
import java.util.List;
import org.junit.jupiter.api.Test;

class BootPrinterTest {

    @Test
    void renderContainsLogoSectionsAndStatuses() {
        Translator translator = new Translator("en");
        BootReport report = new BootReport("0.1.0-alpha",
                List.of(new BootReport.Integration("LuckPerms", false)),
                List.of(new BootReport.Module("translation", true, 3),
                        new BootReport.Module("auth", false, 0)));
        List<BootLine> lines = BootPrinter.render(report, translator);
        String all = String.join("\n", lines.stream().map(BootPrinterTest::text).toList());
        assertTrue(all.contains("███"));
        assertTrue(all.contains("Detecting integrations..."));
        assertTrue(all.contains("Enabling manager..."));
        assertTrue(all.contains("LuckPerms"));
        assertTrue(all.contains("not found"));
        assertTrue(all.contains("loaded in 3ms"));
        assertTrue(all.contains("disabled"));
        assertEquals(DialogPalette.PASTEL_BLUE, lines.get(1).segments().get(0).color());
        assertTrue(lines.get(1).segments().stream().anyMatch(s -> s.color() == DialogPalette.SHADOW_BLUE));
        BootLine integration = line(lines, "LuckPerms");
        assertEquals(DialogPalette.BULLET_YELLOW, integration.segments().get(0).color());
        assertEquals(DialogPalette.TEXT_GRAY, integration.segments().get(2).color());
        BootLine loaded = line(lines, "translation");
        assertEquals(DialogPalette.PASTEL_MINT, loaded.segments().get(0).color());
        assertTrue(loaded.segments().stream().anyMatch(s -> s.text().equals("3") && s.color() == DialogPalette.PASTEL_MINT));
        BootLine disabled = line(lines, "auth");
        assertEquals("  o ", disabled.segments().get(0).text());
        assertTrue(disabled.segments().stream().anyMatch(s -> s.text().equals("disabled") && s.color() == DialogPalette.PASTEL_GOLD));
        assertTrue(lines.get(lines.size() - 1).segments().get(0).text().isEmpty());
    }

    @Test
    void renderHandlesFailedModuleAndSummary() {
        Translator translator = new Translator("en");
        BootReport report = new BootReport("0.1.0-alpha",
                List.of(),
                List.of(new BootReport.Module("core", BootReport.State.LOADED, 5),
                        new BootReport.Module("clans", BootReport.State.FAILED, 0),
                        new BootReport.Module("debug", BootReport.State.DISABLED, 0)));
        List<BootLine> lines = BootPrinter.render(report, translator);
        String all = String.join("\n", lines.stream().map(BootPrinterTest::text).toList());
        assertTrue(all.contains("x clans"));
        assertTrue(all.contains("failed"));
        assertTrue(all.contains("1/3 modules loaded"));
        assertTrue(all.contains("1 disabled, 1 failed"));
    }

    @Test
    void ecosystemBannerListsPluginsInOrder() {
        Translator translator = new Translator("en");
        BootReport report = new BootReport("0.1.0-alpha", List.of(), List.of());
        List<BootReport.EcosystemPlugin> plugins = List.of(
                new BootReport.EcosystemPlugin("Zelly's Guard", "1.0.0", BootReport.EcosystemState.LOADED),
                new BootReport.EcosystemPlugin("Zelly's Nexus", "0.1.0-alpha", BootReport.EcosystemState.DISABLED),
                new BootReport.EcosystemPlugin("BlockProt Reloaded", "", BootReport.EcosystemState.MISSING));
        List<BootLine> lines = BootPrinter.renderEcosystem(report, plugins, translator);
        String all = String.join("\n", lines.stream().map(BootPrinterTest::text).toList());
        assertTrue(all.contains("ZAYNR ECOSYSTEM"));
        assertTrue(all.indexOf("Zelly's Guard") < all.indexOf("Zelly's Nexus"));
        assertTrue(all.indexOf("Zelly's Nexus") < all.indexOf("BlockProt Reloaded"));
        assertTrue(all.contains("v1.0.0"));
        assertTrue(all.contains("disabled"));
        assertTrue(all.contains("not found"));
        assertTrue(all.contains("Detecting integrations..."));
        assertEquals(DialogPalette.PASTEL_BLUE, lines.get(1).segments().get(0).color());
    }

    @Test
    void ecosystemViewNeedsGuardBesideNexus() {
        Translator translator = new Translator("en");
        BootReport report = new BootReport("0.1.0-alpha", List.of(), List.of());
        String nexusLogo = text(BootPrinter.render(report, translator).get(1));
        BootReport.EcosystemState loaded = BootReport.EcosystemState.LOADED;
        BootReport.EcosystemState missing = BootReport.EcosystemState.MISSING;
        // Nexus alone, Nexus with BlockProt Reloaded, Nexus with Guard, and all three.
        for (BootReport.EcosystemState guard : List.of(missing, loaded)) {
            for (BootReport.EcosystemState addon : List.of(missing, loaded)) {
                List<BootLine> lines = BootPrinter.renderBoot(report, List.of(
                        new BootReport.EcosystemPlugin(BootPrinter.GUARD, "1", guard),
                        new BootReport.EcosystemPlugin("Zelly's Nexus", "1", loaded),
                        new BootReport.EcosystemPlugin("BlockProt Reloaded", "1", addon)), translator);
                String all = String.join(" / ", lines.stream().map(BootPrinterTest::text).toList());
                String context = "guard " + guard + ", add-on " + addon;
                assertEquals(guard == loaded, all.contains("ZAYNR ECOSYSTEM"), context);
                assertEquals(guard != loaded, text(lines.get(1)).equals(nexusLogo), context);
            }
        }
    }

    @Test
    void logoRowsShareOneWidthAndAreCentered() {
        List<BootLine> lines = BootPrinter.render(new BootReport("0", List.of(), List.of()), new Translator("en"));
        for (int row = 1; row <= 6; row++) {
            assertEquals(BootPrinter.WIDTH, text(lines.get(row)).length());
        }
        for (int row = 8; row <= 13; row++) {
            String text = text(lines.get(row));
            int pad = text.length() - text.stripLeading().length();
            assertEquals((BootPrinter.WIDTH - text.stripLeading().length()) / 2, pad);
        }
    }

    private static BootLine line(List<BootLine> lines, String name) {
        return lines.stream().filter(l -> text(l).contains(name + ".")).findFirst().orElseThrow();
    }

    private static String text(BootLine line) {
        return line.segments().stream().map(BootLine.Segment::text).reduce("", String::concat);
    }

    @Test
    void modulesAreListedByGroupInOneFixedOrderWithEveryStateShown() {
        for (String language : List.of("en", "es")) {
            Translator translator = new Translator(language);
            BootReport report = new BootReport("0.1.0-alpha", List.of(), List.of(
                    new BootReport.Module("inventory", BootReport.State.DISABLED, 0),
                    new BootReport.Module("homes", BootReport.State.LOADED, 4),
                    new BootReport.Module("auth", BootReport.State.LOADED, 2),
                    new BootReport.Module("clans", BootReport.State.FAILED, 0)));
            String all = String.join("\n", BootPrinter.render(report, translator).stream().map(BootPrinterTest::text).toList());
            int accounts = all.indexOf(translator.get(dev.zellys.nexus.common.translation.TranslationKey.BOOT_GROUP_ACCOUNTS));
            int community = all.indexOf(translator.get(dev.zellys.nexus.common.translation.TranslationKey.BOOT_GROUP_COMMUNITY));
            int travel = all.indexOf(translator.get(dev.zellys.nexus.common.translation.TranslationKey.BOOT_GROUP_TRAVEL));
            int admin = all.indexOf(translator.get(dev.zellys.nexus.common.translation.TranslationKey.BOOT_GROUP_ADMIN));
            assertTrue(accounts >= 0 && accounts < community && community < travel && travel < admin, language + "\n" + all);
            assertTrue(all.indexOf("auth") < all.indexOf("clans") && all.indexOf("clans") < all.indexOf("homes")
                    && all.indexOf("homes") < all.indexOf("inventory"), language);
            assertTrue(all.contains("o inventory") && all.contains("x clans"), language);
        }
    }
}
