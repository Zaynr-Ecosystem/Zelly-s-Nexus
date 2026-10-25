/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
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
