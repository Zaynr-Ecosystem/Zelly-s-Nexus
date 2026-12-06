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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import dev.zellys.nexus.itemedit.GameRegistries;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

/** Turns a preset into real stacks, applying the enchantment rules. */
public final class KitItems {
    private KitItems() {
    }

    public static List<ItemStack> build(KitPreset preset, EnchantRules rules) {
        List<ItemStack> stacks = new ArrayList<>();
        for (KitPreset.Piece piece : preset.pieces()) {
            Material material = Material.matchMaterial(piece.material());
            if (material == null || material.isAir()) {
                continue;
            }
            ItemStack stack = new ItemStack(material, piece.amount());
            for (Map.Entry<String, Integer> wanted : piece.enchantments().entrySet()) {
                enchant(stack, wanted.getKey(), wanted.getValue(), rules);
            }
            stacks.add(stack);
        }
        return stacks;
    }

    /** Adds one enchantment when the rules allow it on this stack; returns whether it was added. */
    public static boolean enchant(ItemStack stack, String key, int requested, EnchantRules rules) {
        Enchantment enchantment = GameRegistries.enchantments().get(NamespacedKey.minecraft(key));
        if (enchantment == null) {
            return false;
        }
        int level = rules.resolve(requested, enchantment.getMaxLevel(), enchantment.canEnchantItem(stack));
        if (level < 1) {
            return false;
        }
        stack.addUnsafeEnchantment(enchantment, level);
        return true;
    }

    /** An armour piece with an optional trim (pattern and material keys, "none" for no trim) and leather dye (RGB, -1 for none). */
    public static ItemStack armour(String material, String patternKey, String trimMaterialKey, int rgb) {
        Material type = Material.matchMaterial(material);
        if (type == null || type.isAir()) {
            return null;
        }
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof LeatherArmorMeta leather && rgb >= 0) {
            leather.setColor(Color.fromRGB(rgb));
        }
        TrimPattern pattern = GameRegistries.trimPatterns().get(NamespacedKey.minecraft(patternKey));
        TrimMaterial trimMaterial = GameRegistries.trimMaterials().get(NamespacedKey.minecraft(trimMaterialKey));
        if (meta instanceof ArmorMeta armor && pattern != null && trimMaterial != null) {
            armor.setTrim(new ArmorTrim(trimMaterial, pattern));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    /** Applies the quick set for the item type: levels become the vanilla maximum, kept inside the rules. */
    public static void applySet(ItemStack stack, boolean coreOnly, EnchantRules rules) {
        for (Map.Entry<String, Integer> wanted : KitEnchantSets.forMaterial(stack.getType().name(), coreOnly).entrySet()) {
            enchant(stack, wanted.getKey(), wanted.getValue(), rules);
        }
    }

    public static void clearEnchantments(ItemStack stack) {
        for (Enchantment enchantment : List.copyOf(stack.getEnchantments().keySet())) {
            stack.removeEnchantment(enchantment);
        }
    }

    public static List<String> enchantmentKeys() {
        return GameRegistries.enchantments().stream().map(e -> GameRegistries.enchantments().getKeyOrThrow(e).getKey()).sorted().toList();
    }

    public static List<String> trimPatternKeys() {
        return GameRegistries.trimPatterns().stream().map(e -> GameRegistries.trimPatterns().getKeyOrThrow(e).getKey()).sorted().toList();
    }

    public static List<String> trimMaterialKeys() {
        return GameRegistries.trimMaterials().stream().map(e -> GameRegistries.trimMaterials().getKeyOrThrow(e).getKey()).sorted().toList();
    }

    /** "diamond_sword" -> "Diamond sword". */
    public static String humanize(String id) {
        String text = id.replace('_', ' ').toLowerCase(Locale.ROOT);
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** One line for a stack: "Diamond sword x1 (Sharpness 3, Unbreaking 3)". */
    public static String describe(ItemStack stack) {
        StringBuilder out = new StringBuilder(humanize(stack.getType().name())).append(" x").append(stack.getAmount());
        if (!stack.getEnchantments().isEmpty()) {
            List<String> parts = new ArrayList<>();
            stack.getEnchantments().forEach((e, level) -> parts.add(humanize(GameRegistries.enchantments().getKeyOrThrow(e).getKey()) + " " + level));
            out.append(" (").append(String.join(", ", parts)).append(")");
        }
        return out.toString();
    }
}
