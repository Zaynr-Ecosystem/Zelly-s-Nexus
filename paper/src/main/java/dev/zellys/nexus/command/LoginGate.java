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

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class LoginGate {
    private volatile Predicate<Player> pending = player -> false;
    private volatile Consumer<Player> prompt = player -> {
    };

    public void install(Predicate<Player> pending, Consumer<Player> prompt) {
        this.pending = Objects.requireNonNull(pending, "pending must not be null");
        this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
    }

    public void clear() {
        this.pending = player -> false;
        this.prompt = player -> {
        };
    }

    public boolean blocks(CommandSender sender) {
        return sender instanceof Player player && pending.test(player);
    }

    public void prompt(Player player) {
        prompt.accept(player);
    }
}
