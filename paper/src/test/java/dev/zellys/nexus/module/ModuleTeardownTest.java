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
package dev.zellys.nexus.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.tab.TabService;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.Test;

class ModuleTeardownTest {
    private static final Logger LOG = Logger.getLogger("NexusTest");

    private static NexusModuleManager.ModuleLifecycle lifecycle(List<String> calls, boolean fails) {
        return new NexusModuleManager.ModuleLifecycle() {
            @Override
            public long enable() {
                calls.add("enable");
                return 0;
            }

            @Override
            public void disable() {
                calls.add("disable");
                if (fails) {
                    throw new IllegalStateException("boom");
                }
            }
        };
    }

    @Test
    void everyModuleTeardownRemovesListenersAndReloadHooksEvenWhenItsOwnDisableForgetsThem() {
        for (String id : NexusConfig.MODULE_IDS) {
            List<String> calls = new ArrayList<>();
            List<String> unregistered = new ArrayList<>();
            List<String> cleared = new ArrayList<>();
            boolean clean = NexusModuleManager.teardown(id, lifecycle(calls, false), unregistered::add, cleared::add, LOG);
            assertTrue(clean);
            assertEquals(List.of("disable"), calls);
            assertEquals(List.of(id), unregistered, id);
            assertEquals(List.of(id), cleared, id);
        }
    }

    @Test
    void aFailingDisableStillRemovesListenersAndReportsFailure() {
        List<String> calls = new ArrayList<>();
        List<String> unregistered = new ArrayList<>();
        List<String> cleared = new ArrayList<>();
        assertFalse(NexusModuleManager.teardown("tab", lifecycle(calls, true), unregistered::add, cleared::add, LOG));
        assertEquals(List.of("tab"), unregistered);
        assertEquals(List.of("tab"), cleared);
    }

    @Test
    void enableDisableEnableLeavesNothingBehind() {
        List<String> calls = new ArrayList<>();
        Set<String> live = new java.util.HashSet<>();
        NexusModuleManager.ModuleLifecycle lc = lifecycle(calls, false);
        for (int round = 0; round < 3; round++) {
            lc.enable();
            live.add("tab");
            NexusModuleManager.teardown("tab", lc, live::remove, id -> { }, LOG);
            assertTrue(live.isEmpty(), "round " + round);
        }
        assertEquals(List.of("enable", "disable", "enable", "disable", "enable", "disable"), calls);
    }

    private static Scoreboard board(Map<String, Team> teams) {
        return (Scoreboard) Proxy.newProxyInstance(Scoreboard.class.getClassLoader(), new Class<?>[] {Scoreboard.class},
                (proxy, method, args) -> method.getName().equals("getTeams") ? Set.copyOf(teams.values()) : null);
    }

    private static Team team(String name, Map<String, Team> teams) {
        Team[] self = new Team[1];
        self[0] = (Team) Proxy.newProxyInstance(Team.class.getClassLoader(), new Class<?>[] {Team.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> name;
                    case "unregister" -> teams.remove(name);
                    case "hashCode" -> name.hashCode();
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
        teams.put(name, self[0]);
        return self[0];
    }

    @Test
    void sweepRemovesOnlyTeamsThisPluginCreatedWithTabOffAfterATabOnShutdown() {
        Map<String, Team> teams = new LinkedHashMap<>();
        team("zn999Victorgugug", teams);
        team("zn997Alex", teams);
        team("znbot", teams);
        team("staff", teams);
        team("zn12", teams);
        assertEquals(2, TabService.sweepTeams(board(teams)));
        assertEquals(Set.of("znbot", "staff", "zn12"), teams.keySet());
        assertEquals(0, TabService.sweepTeams(board(teams)));
    }
}
