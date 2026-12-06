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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.auth.RecoverySettings;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import java.nio.file.Path;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public final class PrivacyWarningTest {
    @TempDir
    private Path dir;

    @AfterEach
    void reset() {
        apply("true");
    }

    private void apply(String value) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("warnings.personal-data", Boolean.parseBoolean(value));
        RecoverySettings.read(config).applyTo(new AuthService(new YamlStore(dir.resolve("auth.yml"))));
    }

    @Test
    void theWarningFollowsTheConfigInBothLanguages() {
        apply("true");
        assertTrue(PlainTextComponentSerializer.plainText().serialize(PrivacyWarning.line(new Translator("en"))).contains("real-life password"));
        assertTrue(PlainTextComponentSerializer.plainText().serialize(PrivacyWarning.line(new Translator("es"))).contains("contraseña"));
        assertEquals(1, PrivacyWarning.add(new Translator("en"), List.of()).size());
        apply("false");
        assertNull(PrivacyWarning.line(new Translator("en")));
        assertEquals(0, PrivacyWarning.add(new Translator("en"), List.of()).size());
    }
}
