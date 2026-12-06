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
        dev.zellys.nexus.toolkit.AfkService afk = dev.zellys.nexus.toolkit.ToolkitModule.afk();
        int max = afk != null ? afk.settings().nickMaxLength() : 16;
        if (!validNick(nick, max)) {
            domain.send(player, TranslationKey.NICK_INVALID, max);
            return;
        }
        data.nicknames.put(player.getUniqueId(), nick);
        data.saveNicknames();
        player.displayName(Component.text(nick));
        domain.send(player, TranslationKey.TOOLKIT_NICK_SET, player.getName(), nick);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }

    public static boolean validNick(String nick, int max) {
        return nick != null && nick.length() >= 3 && nick.length() <= max && nick.matches("[A-Za-z0-9_]+");
    }
}
