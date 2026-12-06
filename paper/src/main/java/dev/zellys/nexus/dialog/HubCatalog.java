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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Which entries the /zn hub shows, in order: what the player can use first, grouped, then About and the admin entries. */
public final class HubCatalog {
    static final Set<String> NOT_A_FEATURE = Set.of("guide", "about", "modules", "prank", "admin");

    private HubCatalog() {
    }

    /**
     * @param moduleOn     whether a module is running
     * @param permitted    whether the player holds a permission node
     * @param extras       ids of entries other modules and plugins registered, already filtered by their own visibility
     */
    public static List<String> entries(Predicate<String> moduleOn, Predicate<String> permitted, boolean admin,
                                       boolean prank, List<String> extras) {
        List<String> ids = new ArrayList<>();
        boolean toolkit = moduleOn.test("toolkit");
        boolean clans = moduleOn.test("clans");
        if (toolkit) {
            ids.add("teleport");
        }
        if (moduleOn.test("homes") && permitted.test("zn.homes.use")) {
            ids.add("homes");
        }
        if (moduleOn.test("warps") && permitted.test("zn.warps.use")) {
            ids.add("warps");
        }
        if (clans) {
            ids.add("clans");
        }
        if (toolkit || clans) {
            ids.add("players");
        }
        if (moduleOn.test("chat")) {
            ids.add("chat");
        }
        if (toolkit) {
            ids.add("toolkit");
        }
        if (moduleOn.test("auth")) {
            ids.add("auth");
        }
        ids.addAll(extras);
        if (permitted.test("zn.modules")) {
            ids.add("modules");
        }
        ids.add("about");
        if (prank) {
            ids.add("prank");
        }
        if (admin) {
            ids.add("admin");
        }
        return ids;
    }

    public static long featureCount(List<String> ids) {
        return ids.stream().filter(id -> !NOT_A_FEATURE.contains(id)).count();
    }
}
