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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

class ItemInfoTagsTest {
    @Test
    void infoListsForeignTagsSortedWithTheirValues() {
        Map<NamespacedKey, Object> values = Map.of(
                new NamespacedKey("zellysguard", "stone_tier"), "small",
                new NamespacedKey("other", "flag"), (byte) 1);
        PersistentDataContainer data = (PersistentDataContainer) Proxy.newProxyInstance(
                PersistentDataContainer.class.getClassLoader(), new Class<?>[] {PersistentDataContainer.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getKeys" -> values.keySet();
                    case "has" -> ((PersistentDataType<?, ?>) args[1]).getPrimitiveType().isInstance(values.get(args[0]));
                    case "get" -> values.get(args[0]);
                    default -> null;
                });

        assertEquals(List.of("other:flag = 1", "zellysguard:stone_tier = small"), ItemEditSubcommand.tags(data));
    }

    /** Rename must edit the item's own meta, so tags such as {@code zellysguard:stone_tier} survive. */
    @Test
    void renameWritesBackTheSameMetaAndLeavesItsTagsAlone() {
        List<String> metaCalls = new ArrayList<>();
        ItemMeta meta = proxy(ItemMeta.class, (self, method, args) -> {
            metaCalls.add(method.getName());
            return null;
        });
        List<ItemMeta> written = new ArrayList<>();
        ItemStack stone = new ItemStack() {
            @Override
            public boolean setItemMeta(ItemMeta updated) {
                written.add(updated);
                return true;
            }
        };

        ItemEditSubcommand.rename(stone, meta, "Home Stone", null);

        assertEquals(1, written.size());
        assertSame(meta, written.get(0));
        assertEquals(List.of("displayName"), metaCalls);
    }

    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
