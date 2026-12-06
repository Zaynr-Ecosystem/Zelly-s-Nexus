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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.meta.SkullMeta;

public final class ItemProperties {
    public static final List<String> NAMES = List.of(
            "amount", "damage", "maxdurability", "maxstacksize", "glow", "rarity",
            "itemmodel", "hidetooltip", "color", "skullowner", "repaircost");
    static final String RESET = "reset";
    private static final int MAX_STACK = 99;
    private static final int MAX_REPAIR_COST = 1_000_000;
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public enum Outcome { SET, RESET, INVALID, UNSUPPORTED }

    private ItemProperties() {
    }

    public static Outcome apply(Server server, ItemStack item, String property, String value) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return Outcome.UNSUPPORTED;
        }
        boolean reset = RESET.equalsIgnoreCase(value);
        try {
            switch (property) {
                case "amount" -> {
                    Integer amount = bounded(value, 1, MAX_STACK);
                    if (amount == null) {
                        return Outcome.INVALID;
                    }
                    item.setAmount(amount);
                    return Outcome.SET;
                }
                case "damage" -> {
                    if (!(meta instanceof Damageable damageable)) {
                        return Outcome.UNSUPPORTED;
                    }
                    int max = damageable.hasMaxDamage() ? damageable.getMaxDamage() : item.getType().getMaxDurability();
                    if (max <= 0) {
                        return Outcome.UNSUPPORTED;
                    }
                    if (reset) {
                        damageable.resetDamage();
                    } else {
                        Integer damage = bounded(value, 0, max - 1);
                        if (damage == null) {
                            return Outcome.INVALID;
                        }
                        damageable.setDamage(damage);
                    }
                }
                case "maxdurability" -> {
                    if (!(meta instanceof Damageable damageable)) {
                        return Outcome.UNSUPPORTED;
                    }
                    Integer max = reset ? null : bounded(value, 1, Integer.MAX_VALUE);
                    if (!reset && max == null) {
                        return Outcome.INVALID;
                    }
                    damageable.setMaxDamage(max);
                }
                case "maxstacksize" -> {
                    Integer size = reset ? null : bounded(value, 1, MAX_STACK);
                    if (!reset && size == null) {
                        return Outcome.INVALID;
                    }
                    meta.setMaxStackSize(size);
                }
                case "glow" -> {
                    Boolean glow = reset ? null : bool(value);
                    if (!reset && glow == null) {
                        return Outcome.INVALID;
                    }
                    meta.setEnchantmentGlintOverride(glow);
                }
                case "rarity" -> {
                    ItemRarity rarity = reset ? null : rarity(value);
                    if (!reset && rarity == null) {
                        return Outcome.INVALID;
                    }
                    meta.setRarity(rarity);
                }
                case "itemmodel" -> {
                    NamespacedKey model = reset ? null : NamespacedKey.fromString(value.toLowerCase(Locale.ROOT));
                    if (!reset && model == null) {
                        return Outcome.INVALID;
                    }
                    meta.setItemModel(model);
                }
                case "hidetooltip" -> {
                    Boolean hide = reset ? Boolean.FALSE : bool(value);
                    if (hide == null) {
                        return Outcome.INVALID;
                    }
                    meta.setHideTooltip(hide);
                }
                case "color" -> {
                    Color color = reset ? null : color(value);
                    if (!reset && color == null) {
                        return Outcome.INVALID;
                    }
                    if (meta instanceof LeatherArmorMeta leather) {
                        leather.setColor(color);
                    } else if (meta instanceof PotionMeta potion) {
                        potion.setColor(color);
                    } else {
                        return Outcome.UNSUPPORTED;
                    }
                }
                case "skullowner" -> {
                    if (!(meta instanceof SkullMeta skull)) {
                        return Outcome.UNSUPPORTED;
                    }
                    if (reset) {
                        skull.setPlayerProfile(null);
                    } else if (PLAYER_NAME.matcher(value).matches()) {
                        skull.setPlayerProfile(server.createProfile(null, value));
                    } else {
                        return Outcome.INVALID;
                    }
                }
                case "repaircost" -> {
                    if (!(meta instanceof Repairable repairable)) {
                        return Outcome.UNSUPPORTED;
                    }
                    Integer cost = reset ? Integer.valueOf(0) : bounded(value, 0, MAX_REPAIR_COST);
                    if (cost == null) {
                        return Outcome.INVALID;
                    }
                    repairable.setRepairCost(cost);
                }
                default -> {
                    return Outcome.INVALID;
                }
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Outcome.INVALID;
        }
        item.setItemMeta(meta);
        return reset ? Outcome.RESET : Outcome.SET;
    }

    public static List<String> suggestions(String property) {
        return switch (property) {
            case "amount" -> List.of("1", "16", "32", "64");
            case "damage", "repaircost" -> List.of("0", RESET);
            case "maxdurability" -> List.of("100", "500", "1000", RESET);
            case "maxstacksize" -> List.of("1", "16", "64", "99", RESET);
            case "glow" -> List.of("true", "false", RESET);
            case "hidetooltip" -> List.of("true", "false");
            case "rarity" -> {
                List<String> values = new ArrayList<>(Arrays.stream(ItemRarity.values()).map(r -> r.name().toLowerCase(Locale.ROOT)).toList());
                values.add(RESET);
                yield values;
            }
            case "itemmodel" -> {
                List<String> values = new ArrayList<>(List.of(RESET));
                Registry.ITEM.forEach(type -> values.add(type.getKey().toString()));
                yield values;
            }
            case "color" -> List.of("#FF5555", "255,85,85", RESET);
            default -> List.of();
        };
    }

    static Integer bounded(String value, int min, int max) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed >= min && parsed <= max ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Boolean bool(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true", "on" -> Boolean.TRUE;
            case "false", "off" -> Boolean.FALSE;
            default -> null;
        };
    }

    static ItemRarity rarity(String value) {
        for (ItemRarity rarity : ItemRarity.values()) {
            if (rarity.name().equalsIgnoreCase(value)) {
                return rarity;
            }
        }
        return null;
    }

    static Color color(String value) {
        String raw = value.trim();
        try {
            if (raw.startsWith("#") && raw.length() == 7) {
                return Color.fromRGB(Integer.parseInt(raw.substring(1), 16));
            }
            String[] parts = raw.split(",");
            if (parts.length == 3) {
                Integer r = bounded(parts[0], 0, 255);
                Integer g = bounded(parts[1], 0, 255);
                Integer b = bounded(parts[2], 0, 255);
                return r == null || g == null || b == null ? null : Color.fromRGB(r, g, b);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return null;
    }
}
