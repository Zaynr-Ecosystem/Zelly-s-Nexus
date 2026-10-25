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
import java.util.Arrays;
import java.util.Collection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class PotionCommand extends ToolkitCommand {

    public PotionCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "potion", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "potion <effect> [duration] [amplifier] [player]");
            return;
        }
        PotionEffectType type = PotionEffectType.getByName(args[0].toUpperCase());
        if (type == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "potion <effect>");
            return;
        }
        int duration = 600;
        int amplifier = 0;
        if (args.length >= 2) {
            try { duration = Integer.parseInt(args[1]) * 20; } catch (NumberFormatException ignored) {}
        }
        if (args.length >= 3) {
            try { amplifier = Integer.parseInt(args[2]); } catch (NumberFormatException ignored) {}
        }
        Player target = domain.targetOrSelf(source, args, 3);
        if (target == null) return;
        final PotionEffect effect = new PotionEffect(type, duration, amplifier);
        domain.runOnOwner(target, () -> target.addPotionEffect(effect));
        domain.send(source.getSender(), TranslationKey.TOOLKIT_POTION_APPLIED, type.getName(), target.getName());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(Arrays.stream(PotionEffectType.values()).map(PotionEffectType::getName).toList(), args, 0);
        }
        if (args.length == 2) {
            return domain.startingWith(java.util.List.of("10", "30", "60", "120", "300"), args, 1);
        }
        if (args.length == 3) {
            return domain.startingWith(java.util.List.of("0", "1", "2", "3"), args, 2);
        }
        if (args.length == 4) {
            return domain.playerNames(args, 3);
        }
        return java.util.List.of();
    }
}
