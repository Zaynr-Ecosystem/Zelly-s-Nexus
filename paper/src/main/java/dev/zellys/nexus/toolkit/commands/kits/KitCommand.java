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
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class KitCommand extends ToolkitCommand {

    public KitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "kit", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_LIST, String.join(", ", data.kits.keySet()));
            return;
        }
        ToolkitData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_NOT_FOUND, args[0]);
            return;
        }
        Player target = domain.targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        long now = System.currentTimeMillis() / 1000L;
        Long last = kit.lastUsed().get(target.getUniqueId());
        long left = ToolkitData.kitCooldownLeft(kit.cooldownSeconds(), last, now);
        if (left > 0 && !sender.hasPermission("zn.kit.admin") && !sender.hasPermission("zn.admin")) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_COOLDOWN, kit.name(), left + "s");
            return;
        }
        kit.lastUsed().put(target.getUniqueId(), now);
        domain.runOnOwner(target, () -> {
            for (ItemStack stack : kit.items()) {
                target.getInventory().addItem(stack.clone());
            }
        });
        domain.send(target, TranslationKey.TOOLKIT_KIT_RECEIVED, kit.name());
        if (!sender.equals(target)) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_RECEIVED, kit.name());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.startingWith(List.copyOf(data.kits.keySet()), args, 0)
                : domain.playerNames(args, 1);
    }
}
