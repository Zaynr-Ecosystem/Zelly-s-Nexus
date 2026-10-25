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
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

public final class HealFeedCommand {

    private final PlayerCommands domain;

    public HealFeedCommand(PlayerCommands domain) {
        this.domain = domain;
    }

    public void register() {
        domain.register("heal", this::executeHeal, (s, a) -> domain.playerNames(a, 0), true);
        domain.register("feed", this::executeFeed, (s, a) -> domain.playerNames(a, 0), true);
    }

    public void executeHeal(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        domain.runOnOwner(target, () -> {
            var attr = target.getAttribute(Attribute.MAX_HEALTH);
            target.setHealth(attr != null ? attr.getValue() : 20.0);
        });
        domain.send(source.getSender(), TranslationKey.TOOLKIT_HEALED, target.getName());
    }

    public void executeFeed(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        domain.runOnOwner(target, () -> target.setFoodLevel(20));
        domain.send(source.getSender(), TranslationKey.TOOLKIT_FED, target.getName());
    }
}
