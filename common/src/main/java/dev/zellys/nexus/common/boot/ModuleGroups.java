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
package dev.zellys.nexus.common.boot;

import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.List;

/**
 * The groups Nexus modules are shown under, in one fixed order: console boot list, chat, menus, config editor and
 * the folders under {@code modules/} and {@code data/}. The group keys are the folder names.
 */
public final class ModuleGroups {
    public record Group(String key, TranslationKey title, List<String> ids) {
    }

    public static final List<Group> ALL = List.of(
            new Group("accounts", TranslationKey.BOOT_GROUP_ACCOUNTS, List.of("auth", "antibot", "ban", "jail")),
            new Group("community", TranslationKey.BOOT_GROUP_COMMUNITY, List.of("chat", "join", "clans", "tab", "motd")),
            new Group("travel", TranslationKey.BOOT_GROUP_TRAVEL, List.of("homes", "warps", "toolkit", "economy", "trades")),
            new Group("items", TranslationKey.BOOT_GROUP_ITEMS, List.of("kits", "itemedit")),
            new Group("admin", TranslationKey.BOOT_GROUP_ADMIN,
                    List.of("inventory", "servercontrol", "integrations", "updater", "debug")));

    public static final Group OTHER = new Group("other", TranslationKey.BOOT_GROUP_OTHER, List.of());

    private ModuleGroups() {
    }

    /** The group of a module id; ids that are not listed fall into "Other". */
    public static Group of(String id) {
        for (Group group : ALL) {
            if (group.ids().contains(id)) {
                return group;
            }
        }
        return OTHER;
    }

    /** Position of a module in the fixed order: group first, then its place in the group. */
    public static int order(String id) {
        int base = 0;
        for (Group group : ALL) {
            int at = group.ids().indexOf(id);
            if (at >= 0) {
                return base + at;
            }
            base += 100;
        }
        return base;
    }

    /** Every module id in the fixed order. */
    public static List<String> orderedIds() {
        return ALL.stream().flatMap(group -> group.ids().stream()).toList();
    }
}
