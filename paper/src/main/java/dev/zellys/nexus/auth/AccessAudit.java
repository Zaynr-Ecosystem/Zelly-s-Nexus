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
package dev.zellys.nexus.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AccessAudit {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path directory;

    public AccessAudit(Path directory) {
        this.directory = directory;
    }

    public synchronized boolean record(String actor, String action, String target, String outcome) {
        String line = STAMP.format(LocalDateTime.now()) + " actor=" + clean(actor) + " action=" + clean(action)
                + " target=" + clean(target) + " outcome=" + clean(outcome) + System.lineSeparator();
        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("auth-access-" + LocalDate.now() + ".log"), line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static String clean(String value) {
        return value == null ? "-" : value.replaceAll("[\\s=]+", "_");
    }
}
