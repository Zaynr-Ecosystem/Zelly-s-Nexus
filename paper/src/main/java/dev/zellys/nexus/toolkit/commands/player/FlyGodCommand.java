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
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.entity.Player;

public final class FlyGodCommand {

    private final PlayerCommands domain;
    private final ToolkitData data;

    public FlyGodCommand(PlayerCommands domain, ToolkitData data) {
        this.domain = domain;
        this.data = data;
    }

    public void register() {
        domain.register("fly", this::executeFly, (s, a) -> domain.playerNames(a, 0), true);
        domain.register("god", this::executeGod, (s, a) -> domain.playerNames(a, 0), true);
    }

    public void executeFly(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.flyMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        domain.runOnOwner(target, () -> target.setAllowFlight(enable));
        domain.notifyToggle(source.getSender(), target, enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
    }

    public void executeGod(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.godMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        domain.notifyToggle(source.getSender(), target, enable ? TranslationKey.TOOLKIT_GOD_ON : TranslationKey.TOOLKIT_GOD_OFF);
    }
}
