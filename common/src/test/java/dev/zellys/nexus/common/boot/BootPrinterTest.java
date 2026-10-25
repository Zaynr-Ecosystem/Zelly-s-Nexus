/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
}
