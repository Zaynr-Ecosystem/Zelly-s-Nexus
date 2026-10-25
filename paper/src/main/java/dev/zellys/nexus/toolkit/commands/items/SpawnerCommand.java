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
package dev.zellys.nexus.toolkit.commands.items;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class SpawnerCommand extends ToolkitCommand {

    public SpawnerCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "spawner", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "spawner <mob>");
            return;
        }
        EntityType type;
        try {
            type = EntityType.valueOf(args[0].toUpperCase());
        } catch (IllegalArgumentException e) {
            domain.send(player, TranslationKey.TOOLKIT_INVALID_MOB, args[0]);
            return;
        }
        domain.runOnOwner(player, () -> {
            Block target = player.getTargetBlockExact(6);
            if (target != null && target.getState() instanceof CreatureSpawner spawner) {
                spawner.setSpawnedType(type);
                spawner.update();
                domain.send(player, TranslationKey.TOOLKIT_SPAWNER_SET, type.name());
            } else {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(Arrays.stream(EntityType.values()).map(Enum::name).toList(), args, 0);
    }
}
