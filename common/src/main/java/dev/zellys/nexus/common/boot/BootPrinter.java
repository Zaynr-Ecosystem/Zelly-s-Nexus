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

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;

public final class BootPrinter {
    private static final char FILL = '█';

    private static final String[] FIRST_WORD = {
        "███████░███████░██░     ██░     ██░   ██░██░███████░",
        "░░░███░░██░░░░░░██░     ██░     ░██░ ██░░░░░██░░░░░░",
        "  ███░░ █████░  ██░     ██░      ░████░░    ███████░",
        " ███░░  ██░░░░  ██░     ██░       ░██░░     ░░░░░██░",
        "███████░███████░███████░███████░   ██░      ███████░",
        "░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░   ░░░      ░░░░░░░░"
    };

    private static final String[] SECOND_WORD = {
        "███░   ██░███████░██░  ██░██░   ██░███████░",
        "████░  ██░██░░░░░░░██░██░░██░   ██░██░░░░░░",
        "██░██░ ██░█████░   ░███░░ ██░   ██░███████░",
        "██░░██░██░██░░░░   ██░██░ ██░   ██░░░░░░██░",
        "██░ ░████░███████░██░░ ██░░██████░░███████░",
        "░░░  ░░░░░░░░░░░░░░░░  ░░░ ░░░░░░░ ░░░░░░░░"
    };

    private static final String[] ZAYNR_LOGO = {
        "███████░ █████░ ██░   ██░███░   ██░██████░ ",
        "░░░███░░██░░░██░░██░ ██░░████░  ██░██░░░██░",
        "  ███░░ ███████░ ░████░░ ██░██░ ██░██████░░",
        " ███░░  ██░░░██░  ░██░░  ██░░██░██░██░░░██░",
        "███████░██░  ██░   ██░   ██░ ░████░██░  ██░",
        "░░░░░░░░░░░  ░░░   ░░░   ░░░  ░░░░░░░░  ░░░"
    };

    static final int WIDTH = FIRST_WORD[0].length();

    /** Name of Guard in the ecosystem list. */
    public static final String GUARD = "Zelly's Guard";

    private BootPrinter() {
    }

    public static List<BootLine> render(BootReport report, Translator translator) {
        List<BootLine> lines = new ArrayList<>();
        lines.add(blank());
        for (String row : FIRST_WORD) {
            lines.add(logoRow(center(row)));
        }
        lines.add(blank());
        for (String row : SECOND_WORD) {
            lines.add(logoRow(center(row)));
        }
        lines.add(blank());
        appendBody(lines, report, translator);
        return lines;
    }

    /**
     * The boot block of Nexus: the ecosystem view only when Guard is installed beside it. BlockProt Reloaded complements
     * Guard, so it is listed in that view and never starts it; without Guard it stays an integration of the Nexus block.
     */
    public static List<BootLine> renderBoot(BootReport report, List<BootReport.EcosystemPlugin> plugins, Translator translator) {
        boolean guard = plugins.stream()
                .anyMatch(p -> p.name().equals(GUARD) && p.state() == BootReport.EcosystemState.LOADED);
        return guard ? renderEcosystem(report, plugins, translator) : render(report, translator);
    }

    public static List<BootLine> renderEcosystem(BootReport report, List<BootReport.EcosystemPlugin> plugins, Translator translator) {
        List<BootLine> lines = new ArrayList<>();
        lines.add(blank());
        for (String row : ZAYNR_LOGO) {
            lines.add(logoRow(center(row)));
        }
        lines.add(blank());
        lines.add(new BootLine(center(translator.get(TranslationKey.BOOT_ECOSYSTEM_TITLE)), DialogPalette.PASTEL_BLUE));
        lines.add(new BootLine("=".repeat(WIDTH), DialogPalette.SOFT_BLUE));
        for (BootReport.EcosystemPlugin plugin : plugins) {
            lines.add(ecosystemLine(plugin, translator));
        }
        lines.add(new BootLine("=".repeat(WIDTH), DialogPalette.SOFT_BLUE));
        lines.add(blank());
        appendBody(lines, report, translator);
        return lines;
    }

    private static void appendBody(List<BootLine> lines, BootReport report, Translator translator) {
        lines.add(new BootLine(translator.get(TranslationKey.BOOT_DETECTING), DialogPalette.TEXT_WHITE));
        lines.add(blank());
        for (BootReport.Integration integration : report.integrations()) {
            lines.add(integration.found()
                    ? statusLine("  • ", DialogPalette.PASTEL_MINT, integration.name(), translator, TranslationKey.STATUS_FOUND, DialogPalette.PASTEL_MINT)
                    : statusLine("  • ", DialogPalette.BULLET_YELLOW, integration.name(), translator, TranslationKey.STATUS_NOT_FOUND, DialogPalette.TEXT_GRAY));
        }
        lines.add(blank());
        lines.add(new BootLine(translator.get(TranslationKey.BOOT_MANAGER), DialogPalette.TEXT_WHITE));
        lines.add(blank());
        String shownGroup = null;
        List<BootReport.Module> ordered = report.modules().stream()
                .sorted(java.util.Comparator.comparingInt(m -> ModuleGroups.order(m.name()))).toList();
        for (BootReport.Module module : ordered) {
            ModuleGroups.Group group = ModuleGroups.of(module.name());
            if (!group.key().equals(shownGroup)) {
                shownGroup = group.key();
                lines.add(new BootLine(" " + translator.get(group.title()), DialogPalette.PASTEL_GOLD));
            }
            lines.add(switch (module.state()) {
                case LOADED -> statusLine("  • ", DialogPalette.PASTEL_MINT, module.name(), translator, TranslationKey.STATUS_LOADED_IN, DialogPalette.PASTEL_MINT, module.millis());
                case DISABLED -> statusLine("  o ", DialogPalette.TEXT_GRAY, module.name(), translator, TranslationKey.STATUS_DISABLED, DialogPalette.PASTEL_GOLD);
                case FAILED -> statusLine("  x ", DialogPalette.PASTEL_CORAL, module.name(), translator, TranslationKey.STATUS_FAILED, DialogPalette.PASTEL_CORAL);
            });
        }
        lines.add(blank());
        long loaded = report.modules().stream().filter(m -> m.state() == BootReport.State.LOADED).count();
        long disabled = report.modules().stream().filter(m -> m.state() == BootReport.State.DISABLED).count();
        long failed = report.modules().stream().filter(m -> m.state() == BootReport.State.FAILED).count();
        long totalMs = report.modules().stream().mapToLong(BootReport.Module::millis).sum();
        lines.add(new BootLine(translator.get(TranslationKey.BOOT_SUMMARY, loaded, report.modules().size(), totalMs, disabled, failed), DialogPalette.SOFT_BLUE));
        lines.add(blank());
    }

    private static BootLine ecosystemLine(BootReport.EcosystemPlugin plugin, Translator translator) {
        List<BootLine.Segment> segments = new ArrayList<>();
        segments.add(new BootLine.Segment("  • ", DialogPalette.PASTEL_BLUE));
        segments.add(new BootLine.Segment(plugin.name(), DialogPalette.TEXT_WHITE));
        segments.add(new BootLine.Segment(dots(plugin.name()) + " ", DialogPalette.TEXT_GRAY));
        switch (plugin.state()) {
            case LOADED -> segments.add(new BootLine.Segment("v" + plugin.version(), DialogPalette.PASTEL_MINT));
            case DISABLED -> segments.add(new BootLine.Segment(translator.get(TranslationKey.STATUS_DISABLED), DialogPalette.PASTEL_GOLD));
            case MISSING -> segments.add(new BootLine.Segment(translator.get(TranslationKey.STATUS_NOT_FOUND), DialogPalette.TEXT_GRAY));
        }
        return new BootLine(segments);
    }

    private static BootLine blank() {
        return new BootLine("", DialogPalette.TEXT_WHITE);
    }

    static BootLine logoRow(String row) {
        List<BootLine.Segment> segments = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        int color = DialogPalette.PASTEL_BLUE;
        for (char c : row.toCharArray()) {
            int next = c == ' ' ? color : c == FILL ? DialogPalette.PASTEL_BLUE : DialogPalette.SHADOW_BLUE;
            if (next != color && !run.isEmpty()) {
                segments.add(new BootLine.Segment(run.toString(), color));
                run.setLength(0);
            }
            color = next;
            run.append(c);
        }
        segments.add(new BootLine.Segment(run.toString(), color));
        return new BootLine(segments);
    }

    private static BootLine statusLine(String bullet, int bulletColor, String name, Translator translator,
            TranslationKey status, int statusColor, Object... args) {
        List<BootLine.Segment> segments = new ArrayList<>();
        segments.add(new BootLine.Segment(bullet, bulletColor));
        segments.add(new BootLine.Segment(name, DialogPalette.TEXT_WHITE));
        segments.add(new BootLine.Segment(dots(name) + " ", DialogPalette.TEXT_GRAY));
        for (Translator.Part part : translator.parts(status, args)) {
            segments.add(new BootLine.Segment(part.text(), statusColor));
        }
        return new BootLine(segments);
    }

    static String center(String text) {
        int pad = Math.max(0, (WIDTH - text.length()) / 2);
        return " ".repeat(pad) + text;
    }

    static String dots(String name) {
        int pad = Math.max(0, 20 - name.length());
        return ".".repeat(pad);
    }
}
