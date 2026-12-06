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

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/** The recovery code and PIN options of modules/auth/config.yml, with their defaults and limits. */
public record RecoverySettings(boolean offerAfterRegister, int codeLength, long adminCodeMinutes,
                               boolean clearSecondFactor, int pinMinLength, int pinMaxLength,
                               boolean warnPersonalData) {
    public static final int MIN_CODE_LENGTH = 13;
    public static final int MAX_CODE_LENGTH = 32;
    public static final int MAX_PIN_LENGTH = 16;

    /** Keys written into an existing config that lacks them. */
    public static final Map<String, Object> DEFAULTS = defaults();

    private static Map<String, Object> defaults() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("recovery.offer-after-register", true);
        map.put("recovery.code-length", 16);
        map.put("recovery.admin-code-minutes", 15);
        map.put("recovery.clear-second-factor", true);
        map.put("pin.min-length", 4);
        map.put("pin.max-length", 8);
        map.put("warnings.personal-data", true);
        return java.util.Collections.unmodifiableMap(map);
    }

    public static RecoverySettings read(FileConfiguration config) {
        int pinMin = Math.max(4, Math.min(MAX_PIN_LENGTH, config.getInt("pin.min-length", 4)));
        int pinMax = Math.max(pinMin, Math.min(MAX_PIN_LENGTH, config.getInt("pin.max-length", 8)));
        return new RecoverySettings(
                config.getBoolean("recovery.offer-after-register", true),
                Math.max(MIN_CODE_LENGTH, Math.min(MAX_CODE_LENGTH, config.getInt("recovery.code-length", 16))),
                Math.max(1L, Math.min(24L * 60L, config.getLong("recovery.admin-code-minutes", 15L))),
                config.getBoolean("recovery.clear-second-factor", true),
                pinMin,
                pinMax,
                config.getBoolean("warnings.personal-data", true));
    }

    public static RecoverySettings load(Path moduleConfig) {
        return read(YamlConfiguration.loadConfiguration(moduleConfig.toFile()));
    }

    private static volatile boolean personalDataWarning = true;

    /** Whether the auth inputs show the "never type personal data" line. */
    public static boolean personalDataWarning() {
        return personalDataWarning;
    }

    public void applyTo(AuthService service) {
        personalDataWarning = warnPersonalData;
        service.configureRecovery(codeLength, adminCodeMinutes, clearSecondFactor, pinMinLength, pinMaxLength,
                offerAfterRegister);
    }
}
