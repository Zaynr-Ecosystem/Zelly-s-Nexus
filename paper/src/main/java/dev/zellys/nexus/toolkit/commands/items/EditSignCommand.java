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
package dev.zellys.nexus.toolkit.commands.items;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Player;

public final class EditSignCommand extends ToolkitCommand {

    public EditSignCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "editsign", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 2) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TEXT, "editsign <1-4> <text>");
            return;
        }
        int line;
        try {
            line = Integer.parseInt(args[0]) - 1;
            if (line < 0 || line > 3) {
                domain.send(player, TranslationKey.TOOLKIT_USAGE_TEXT, "editsign <1-4> <text>");
                return;
            }
        } catch (NumberFormatException e) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TEXT, "editsign <1-4> <text>");
            return;
        }
        String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        domain.runOnOwner(player, () -> {
            Block target = player.getTargetBlockExact(6);
            if (target != null && target.getState() instanceof Sign sign) {
                sign.getSide(Side.FRONT).line(line, Component.text(text));
                sign.update();
                domain.send(player, TranslationKey.TOOLKIT_EDITSIGN_DONE);
            } else {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            }
        });
    }
}
