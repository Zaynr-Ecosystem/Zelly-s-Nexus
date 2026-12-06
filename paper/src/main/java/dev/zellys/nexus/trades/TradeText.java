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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Item names and enchantments that Java clients translate and that plain renderers (Bedrock forms,
 * the mod, the log) still read in English through the fallback.
 */
final class TradeText {
    private TradeText() {
    }

    static Component name(String translationKey, String material, @Nullable Component custom) {
        return custom != null ? custom : Component.translatable(translationKey).fallback(pretty(material));
    }

    static String pretty(String id) {
        StringBuilder out = new StringBuilder();
        for (String word : id.toLowerCase(Locale.ROOT).split("_")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.toString();
    }

    static @NotNull Component name(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return name(item.getType().translationKey(), item.getType().name(),
                meta != null && meta.hasDisplayName() ? meta.displayName() : null);
    }

    private static Map<Enchantment, Integer> enchantments(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta instanceof EnchantmentStorageMeta book ? book.getStoredEnchants() : item.getEnchantments();
    }

    /** "Sharpness 5, Mending 1", or empty. */
    static @NotNull Component enchants(@NotNull ItemStack item) {
        List<Component> out = new ArrayList<>();
        enchantments(item).forEach((enchantment, level) -> {
            String key = enchantment.getKey().getKey();
            out.add(Component.translatable("enchantment." + enchantment.getKey().getNamespace() + "." + key)
                    .fallback(pretty(key))
                    .append(Component.text(" " + level)));
        });
        return Component.join(JoinConfiguration.separator(Component.text(", ")), out);
    }

    /** "Name ×amount (enchantments)" with the full item tooltip on hover where the renderer has one. */
    static @NotNull Component line(@NotNull ItemStack item) {
        Component line = name(item).append(Component.text(" ×" + item.getAmount()));
        Component enchants = enchants(item);
        if (!enchantments(item).isEmpty()) {
            line = line.append(Component.text(" (")).append(enchants).append(Component.text(")"));
        }
        return line.hoverEvent(item.asHoverEvent());
    }

    static @NotNull String logEntry(@NotNull ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        StringBuilder out = new StringBuilder(item.getType().name()).append(" x").append(item.getAmount());
        if (meta != null && meta.hasDisplayName()) {
            out.append(" \"").append(PlainTextComponentSerializer.plainText().serialize(meta.displayName())).append('"');
        }
        enchantments(item).forEach((enchantment, level) -> out.append(' ').append(enchantment.getKey().getKey()).append(':').append(level));
        return out.toString();
    }
}
