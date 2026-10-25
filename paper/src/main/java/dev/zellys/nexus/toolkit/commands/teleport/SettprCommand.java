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
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;

public final class SettprCommand extends ToolkitCommand {

    public SettprCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "settpr", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
            return;
        }
        int min;
        int max;
        try {
            min = Integer.parseInt(args[0]);
            max = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
            return;
        }
        data.setTprRange(min, max);
        domain.send(source.getSender(), TranslationKey.TOOLKIT_TP_RANDOM_SET, data.tprRange().min(), data.tprRange().max());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
