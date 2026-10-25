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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class NicknameCommand extends ToolkitCommand {

    public NicknameCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "nick", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            data.nicknames.remove(player.getUniqueId());
            data.saveNicknames();
            player.displayName(null);
            domain.send(player, TranslationKey.TOOLKIT_NICK_RESET, player.getName());
            return;
        }
        String nick = String.join(" ", args);
        data.nicknames.put(player.getUniqueId(), nick);
        data.saveNicknames();
        player.displayName(Component.text(nick));
        domain.send(player, TranslationKey.TOOLKIT_NICK_SET, player.getName(), nick);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
