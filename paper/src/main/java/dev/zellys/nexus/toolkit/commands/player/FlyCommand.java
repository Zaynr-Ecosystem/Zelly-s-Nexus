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
import org.bukkit.entity.Player;

public final class FlyCommand extends ToolkitCommand {

    public FlyCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "fly", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.flyMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        domain.runOnOwner(target, () -> target.setAllowFlight(enable));
        domain.send(target, enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
        if (!source.getSender().equals(target)) {
            domain.send(source.getSender(), enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
