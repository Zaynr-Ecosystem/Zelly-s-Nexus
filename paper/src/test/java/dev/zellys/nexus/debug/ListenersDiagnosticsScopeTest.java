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
package dev.zellys.nexus.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.Test;

class ListenersDiagnosticsScopeTest {
    public static final class ProbeEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();

        @Override
        public HandlerList getHandlers() {
            return HANDLERS;
        }

        public static HandlerList getHandlerList() {
            return HANDLERS;
        }
    }

    private static Plugin plugin(String name) {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[] {Plugin.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getName" -> name;
                case "isEnabled" -> true;
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                default -> null;
            });
    }

    @Test
    void syntheticEventsReachOnlyThisPluginsListeners() throws Exception {
        Plugin nexus = plugin("ZellysNexus");
        Plugin other = plugin("LuckPerms");
        List<String> called = new ArrayList<>();
        Listener listener = new Listener() { };
        ProbeEvent.getHandlerList().register(new RegisteredListener(listener, (l, e) -> called.add("nexus"), EventPriority.NORMAL, nexus, false));
        ProbeEvent.getHandlerList().register(new RegisteredListener(listener, (l, e) -> called.add("other"), EventPriority.NORMAL, other, false));
        ListenersDiagnostics.fireOwn(nexus, new ProbeEvent());
        assertEquals(List.of("nexus"), called);
    }
}
