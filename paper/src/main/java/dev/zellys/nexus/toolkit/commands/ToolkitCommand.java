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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public abstract class ToolkitCommand implements SubcommandHandler {

    protected final DomainCommands domain;
    protected final ToolkitData data;
    protected final String name;
    protected final boolean allowConsole;

    protected ToolkitCommand(DomainCommands domain, ToolkitData data, String name, boolean allowConsole) {
        this.domain = domain;
        this.data = data;
        this.name = name.toLowerCase();
        this.allowConsole = allowConsole;
    }

    public String name() {
        return name;
    }

    @Override
    public String permission() {
        return "zn." + domain.domain() + "." + name;
    }

    @Override
    public boolean allowConsole() {
        return allowConsole;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return domain.hasPermission(sender, name);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (!canUse(sender)) {
            domain.send(sender, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (!allowConsole && !(sender instanceof Player)) {
            domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }
        run(source, args);
    }

    protected abstract void run(CommandSourceStack source, String[] args);

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
