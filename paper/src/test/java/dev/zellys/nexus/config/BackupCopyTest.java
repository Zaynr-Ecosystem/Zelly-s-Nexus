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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.auth.SecretBox;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupCopyTest {
    @Test
    void theEncryptionKeyNeverEntersABackup(@TempDir Path root) throws IOException {
        Path data = Files.createDirectories(root.resolve("auth").resolve("data"));
        Files.writeString(data.resolve("auth.yml"), "sealed: enc1:abc");
        SecretBox.open(data.resolve("secret.key"));
        assertTrue(Files.isRegularFile(data.resolve("secret.key")));

        BackupCopy.copyTree(root.resolve("auth"), root.resolve("backups").resolve("auth"));

        Path copied = root.resolve("backups").resolve("auth").resolve("data");
        assertTrue(Files.isRegularFile(copied.resolve("auth.yml")));
        assertFalse(Files.exists(copied.resolve("secret.key")), "secret.key must stay out of backups");
    }

    @Test
    void moduleMigrationBackupLeavesTheKeyOut(@TempDir Path root) throws IOException {
        Path data = Files.createDirectories(root.resolve("auth").resolve("data"));
        Files.writeString(data.resolve("secret.key"), "key");
        Files.writeString(data.resolve("auth.yml"), "x: 1");

        Path backup = ModuleLayout.migrate(root, line -> { }, line -> { });

        if (backup != null) {
            try (var walk = Files.walk(backup)) {
                assertEquals(0, walk.filter(p -> p.getFileName().toString().equals("secret.key")).count());
            }
        }
    }

    @Test
    void theKeyFileIsCreatedForItsOwnerOnlyAndReopens(@TempDir Path root) throws IOException {
        Path key = root.resolve("data").resolve("secret.key");
        SecretBox first = SecretBox.open(key);
        if (key.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), Files.getPosixFilePermissions(key));
        }
        SecretBox again = SecretBox.open(key);
        assertEquals("hello", again.unseal(first.seal("hello")));
    }
}
