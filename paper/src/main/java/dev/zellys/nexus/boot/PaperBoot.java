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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.common.boot.BootLine;
import java.util.List;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class PaperBoot {
    private PaperBoot() {
    }

    public static void send(Audience audience, List<BootLine> lines) {
        for (BootLine line : lines) {
            Component row = Component.empty();
            for (BootLine.Segment segment : line.segments()) {
                row = row.append(Component.text(segment.text(), TextColor.color(segment.color())));
            }
            audience.sendMessage(row);
        }
    }

    /** Sends lines another plugin wrote as legacy section-sign text, so colours are never printed raw. */
    public static void sendLegacy(Audience audience, List<String> lines) {
        for (String line : lines) {
            audience.sendMessage(LegacyComponentSerializer.legacySection().deserialize(line));
        }
    }

    /** One line as legacy section-sign text, the format plugins use to hand lines to the printer. */
    public static String toLegacy(BootLine line) {
        StringBuilder out = new StringBuilder();
        for (BootLine.Segment segment : line.segments()) {
            out.append("§x");
            for (char digit : String.format("%06x", segment.color() & 0xFFFFFF).toCharArray()) {
                out.append('§').append(digit);
            }
            out.append(segment.text());
        }
        return out.toString();
    }
}
