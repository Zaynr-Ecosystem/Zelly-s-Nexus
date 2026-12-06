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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.store.YamlStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SensitiveDataTest {
    @Test
    void secretBoxRoundTripsAndKeyFileIsReused(@TempDir Path dir) throws IOException {
        SecretBox box = SecretBox.open(dir.resolve("secret.key"));
        String sealed = box.seal("steve@example.com");
        assertTrue(sealed.startsWith(SecretBox.PREFIX));
        assertFalse(sealed.contains("steve"));
        assertNotEquals(sealed, box.seal("steve@example.com"));
        assertEquals("steve@example.com", SecretBox.open(dir.resolve("secret.key")).unseal(sealed));
        assertNull(SecretBox.ephemeral().unseal(sealed));
        assertEquals("plain", box.unseal("plain"));
    }

    @Test
    void storedContactDataIsSealedThenDroppedOnlyAfterABackup(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("auth.yml");
        UUID id = UUID.randomUUID();
        new AuthService(new YamlStore(file)).register(id, "1.2.3.4", "Str0ng-pass");
        YamlStore store = new YamlStore(file);
        var root = store.load();
        @SuppressWarnings("unchecked")
        var user = (java.util.Map<String, Object>) ((java.util.Map<String, Object>) root.get("users")).get(id.toString());
        user.put("email", "steve@example.com");
        user.put("phone", "600123123");
        user.put("totp", "JBSWY3DPEHPK3PXP");
        store.save(root);

        AuthService service = new AuthService(new YamlStore(file));
        service.useSecretBox(SecretBox.ephemeral());
        String sealed = Files.readString(file);
        assertFalse(sealed.contains("steve@example.com"));
        assertFalse(sealed.contains("JBSWY3DPEHPK3PXP"));

        assertFalse(service.dropContactData(() -> false));
        assertTrue(Files.readString(file).contains("email"));
        assertTrue(service.dropContactData(() -> true));
        String disk = Files.readString(file);
        assertFalse(disk.contains("email"));
        assertFalse(disk.contains("phone"));
        assertTrue(disk.contains("totp"));
        assertFalse(service.dropContactData(() -> true));
        assertEquals(java.util.Set.of("totp", "pin", "recovery_code"), service.sensitiveFields(id).keySet());
    }

    @Test
    void adminCodeIsHashedLocksAfterFailuresAndIsAudited(@TempDir Path dir) throws IOException {
        AdminAccess access = new AdminAccess(new YamlStore(dir.resolve("admin.yml")), null);
        access.update(6, 2, 300);
        assertEquals(AdminAccess.Result.NOT_SET, access.verify("zar", "x"));
        assertEquals(AdminAccess.Result.TOO_SHORT, access.setCode("123"));
        assertEquals(AdminAccess.Result.GRANTED, access.setCode("482913"));
        assertFalse(Files.readString(dir.resolve("admin.yml")).contains("482913"));
        assertEquals(AdminAccess.Result.ALREADY_SET, access.setCode("000000"));
        assertEquals(AdminAccess.Result.DENIED, access.verify("zar", "bad"));
        assertEquals(AdminAccess.Result.LOCKED, access.verify("zar", "bad"));
        assertEquals(AdminAccess.Result.LOCKED, access.verify("zar", "482913"));
        assertEquals(AdminAccess.Result.GRANTED, access.verify("other", "482913"));

        AccessAudit audit = new AccessAudit(dir.resolve("audit"));
        assertTrue(audit.record("zar", "view", "Steve", "DENIED"));
        try (var files = Files.list(dir.resolve("audit"))) {
            String line = Files.readString(files.findFirst().orElseThrow());
            assertTrue(line.contains("actor=zar") && line.contains("outcome=DENIED"));
            assertFalse(line.contains("482913"));
        }
    }

    @Test
    void authdataCommandsAreMaskedInTheConsoleLog() {
        String masked = CredentialLogFilter.mask("Admin issued server command: /zn authdata view Steve 482913");
        assertFalse(masked.contains("482913"));
        assertFalse(masked.contains("Steve"));
    }
}
