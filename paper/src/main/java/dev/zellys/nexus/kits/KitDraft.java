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

import dev.zellys.nexus.toolkit.ToolkitData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.inventory.ItemStack;

/** A kit being built or edited in the dialogs; nothing is stored until the admin saves. */
public final class KitDraft {
    public static final int MAX_NAME = 32;

    private final boolean editing;
    private final String originalName;
    private String name;
    private long cooldownSeconds;
    private KitRules rules;
    private final List<ItemStack> items;

    private KitDraft(boolean editing, String name, long cooldownSeconds, KitRules rules, List<ItemStack> items) {
        this.editing = editing;
        this.originalName = name;
        this.name = name;
        this.cooldownSeconds = cooldownSeconds;
        this.rules = rules;
        this.items = items;
    }

    public static KitDraft blank() {
        return new KitDraft(false, "", 0L, KitRules.NONE, new ArrayList<>());
    }

    public static KitDraft of(ToolkitData.Kit kit) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : kit.items()) {
            copy.add(stack.clone());
        }
        return new KitDraft(true, kit.name(), kit.cooldownSeconds(), kit.rules(), copy);
    }

    /** A valid kit name: letters, digits, dash and underscore, so it works as a command argument. */
    public static boolean validName(String candidate) {
        return candidate != null && candidate.matches("[A-Za-z0-9_-]{1," + MAX_NAME + "}");
    }

    public boolean editing() {
        return editing;
    }

    public String name() {
        return name;
    }

    public void name(String value) {
        name = value;
    }

    public long cooldownSeconds() {
        return cooldownSeconds;
    }

    public void cooldownSeconds(long value) {
        cooldownSeconds = Math.max(0L, value);
    }

    public KitRules rules() {
        return rules;
    }

    public void rules(KitRules value) {
        rules = value;
    }

    public List<ItemStack> items() {
        return items;
    }

    public void replaceItems(List<ItemStack> next) {
        items.clear();
        items.addAll(next);
    }

    /** Replaces the armour pieces with {@code next}; other items stay. */
    public void replaceArmour(List<ItemStack> next) {
        items.removeIf(stack -> KitGear.isArmour(stack.getType().name()));
        items.addAll(0, next);
    }

    public boolean renamed() {
        return editing && !originalName.equalsIgnoreCase(name);
    }

    /** Map key of the kit before any rename. */
    public String originalKey() {
        return originalName.toLowerCase(Locale.ROOT);
    }

    public String key() {
        return name.toLowerCase(Locale.ROOT);
    }

    /** The kit this draft stands for; claim history is kept when editing. */
    public ToolkitData.Kit build(ToolkitData.Kit previous) {
        var lastUsed = previous != null && !renamed() ? previous.lastUsed() : new ConcurrentHashMap<java.util.UUID, Long>();
        return new ToolkitData.Kit(name, cooldownSeconds, items.toArray(new ItemStack[0]), lastUsed, rules);
    }
}
