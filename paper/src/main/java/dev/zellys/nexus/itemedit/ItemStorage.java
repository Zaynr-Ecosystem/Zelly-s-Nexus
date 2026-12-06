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
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.common.store.YamlStore;
import org.bukkit.inventory.ItemStack;

import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import dev.zellys.nexus.config.ModulePaths;

public final class ItemStorage {
    private final YamlStore store;

    public ItemStorage(Path pluginDir) {
        this.store = new YamlStore(ModulePaths.resolveDataFile(pluginDir, "itemedit", "items.yml"));
    }

    public synchronized void save(String key, ItemStack item) {
        Map<String, Object> data = store.load();
        byte[] bytes = item.serializeAsBytes();
        data.put(key, Base64.getEncoder().encodeToString(bytes));
        store.save(data);
    }

    public synchronized ItemStack get(String key) {
        Map<String, Object> data = store.load();
        Object val = data.get(key);
        if (val instanceof String str) {
            try {
                return ItemStack.deserializeBytes(Base64.getDecoder().decode(str));
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public synchronized boolean delete(String key) {
        Map<String, Object> data = store.load();
        if (data.containsKey(key)) {
            data.remove(key);
            store.save(data);
            return true;
        }
        return false;
    }

    public synchronized Set<String> list() {
        return store.load().keySet();
    }
}
