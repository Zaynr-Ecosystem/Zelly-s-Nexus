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
package dev.zellys.nexus.trades;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;

/** {@code logs/trades.log}: one line per completed trade (who, items, money, time). */
public final class TradeLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** What one player handed over; {@code money} is already formatted, empty when none. */
    public record Party(String name, UUID id, List<String> items, String money) {
        private String text() {
            return name + " (" + id + ") gave [" + String.join(", ", items) + "]" + (money.isEmpty() ? "" : " + " + money);
        }
    }

    private TradeLog() {
    }

    public static String line(LocalDateTime time, Party first, Party second) {
        return "[" + TIME.format(time) + "] " + first.text() + " | " + second.text();
    }

    public static synchronized void append(Path file, String line) throws IOException {
        Files.createDirectories(file.getParent());
        // Item names are player text: a newline in one must not forge a second entry.
        Files.writeString(file, line.replaceAll("[\\r\\n]+", " ") + "\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** The newest {@code count} lines, oldest first. */
    public static synchronized List<String> tail(Path file, int count) throws IOException {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        // streams the whole file; rotate or seek from the end if trade logs grow huge.
        ArrayDeque<String> last = new ArrayDeque<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                last.add(line);
                if (last.size() > count) {
                    last.remove();
                }
            }
        }
        return List.copyOf(last);
    }
}
