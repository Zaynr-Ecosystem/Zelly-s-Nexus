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
package dev.zellys.nexus.command;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class MenuRegistry {
    public record MenuEntry(String id, Function<Player, Component> label, Consumer<Player> opener, Predicate<Player> visible) {
        public MenuEntry(String id, Function<Player, Component> label, Consumer<Player> opener) {
            this(id, label, opener, p -> true);
        }
    }

    private final List<MenuEntry> entries = new ArrayList<>();

    public synchronized void register(MenuEntry entry) {
        entries.removeIf(e -> e.id().equalsIgnoreCase(entry.id()));
        entries.add(entry);
    }

    public synchronized void unregister(String id) {
        entries.removeIf(e -> e.id().equalsIgnoreCase(id));
    }

    public synchronized List<MenuEntry> entries() {
        return List.copyOf(entries);
    }
}
