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
package dev.zellys.nexus.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class LogFiles extends Handler {
    static final String PREFIX = "nexus-";
    static final String SUFFIX = ".log";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Path directory;
    private final int retentionDays;

    LogFiles(Path directory, int retentionDays) {
        this.directory = directory;
        this.retentionDays = retentionDays;
    }

    public static LogFiles install(Logger logger, Path dataFolder, boolean enabled, int retentionDays) {
        if (!enabled) {
            return null;
        }
        LogFiles handler = new LogFiles(ModulePaths.logsDir(dataFolder), retentionDays);
        handler.prune(LocalDate.now());
        logger.addHandler(handler);
        return handler;
    }

    public static void uninstall(Logger logger, LogFiles handler) {
        if (handler != null) {
            logger.removeHandler(handler);
            handler.close();
        }
    }

    static Path fileFor(Path directory, LocalDate date) {
        return directory.resolve(PREFIX + date + SUFFIX);
    }

    @Override
    public synchronized void publish(LogRecord record) {
        if (record == null || !isLoggable(record)) {
            return;
        }
        String line = "[" + TIME.format(LocalTime.now()) + "] " + record.getLevel().getName() + " " + record.getMessage() + System.lineSeparator();
        try {
            Files.createDirectories(directory);
            Files.writeString(fileFor(directory, LocalDate.now()), line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            reportError(null, e, 0);
        }
    }

    void prune(LocalDate today) {
        if (retentionDays <= 0 || !Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String name = file.getFileName().toString();
                if (!name.startsWith(PREFIX) || !name.endsWith(SUFFIX)) {
                    continue;
                }
                try {
                    LocalDate date = LocalDate.parse(name.substring(PREFIX.length(), name.length() - SUFFIX.length()));
                    if (date.isBefore(today.minusDays(retentionDays))) {
                        Files.deleteIfExists(file);
                    }
                } catch (DateTimeParseException ignored) {
                    continue;
                }
            }
        } catch (IOException e) {
            Logger.getLogger("ZellysNexus").log(Level.FINE, "Log pruning skipped: " + e.getMessage());
        }
    }

    @Override
    public void flush() {
    }

    @Override
    public void close() {
    }
}
