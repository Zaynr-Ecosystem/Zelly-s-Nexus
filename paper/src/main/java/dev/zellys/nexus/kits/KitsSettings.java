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
package dev.zellys.nexus.kits;

import java.io.File;
import org.bukkit.configuration.file.YamlConfiguration;

/** The options of {@code modules/items/kits/config.yml}. */
public record KitsSettings(boolean allowOverMaxLevel, boolean allowAnyItem, boolean firstJoinGive) {
    public static final KitsSettings DEFAULTS = new KitsSettings(false, false, true);

    public static KitsSettings load(File file) {
        if (file == null || !file.isFile()) {
            return DEFAULTS;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        return new KitsSettings(yaml.getBoolean("enchantments.allow-over-max-level", false),
                yaml.getBoolean("enchantments.allow-any-item", false),
                yaml.getBoolean("first-join-give", true));
    }

    public EnchantRules rules() {
        return new EnchantRules(allowOverMaxLevel, allowAnyItem);
    }
}
