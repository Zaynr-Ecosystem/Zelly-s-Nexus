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
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.KitBuilderDialog;
import dev.zellys.nexus.kits.KitInput;
import dev.zellys.nexus.kits.KitRules;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

/** {@code /zn editkit <name> [cooldown|price|onetime|firstjoin <value>]}: a rule by command, or the builder dialog. */
public final class EditKitCommand extends KitSubcommand {
    static final List<String> RULES = List.of("cooldown", "price", "onetime", "firstjoin");

    public EditKitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "editkit", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        var sender = source.getSender();
        ToolkitData.Kit kit = args.length < 1 ? null : data.kits.get(args[0].toLowerCase());
        if (args.length < 1) {
            domain.send(sender, TranslationKey.TOOLKIT_USAGE_KIT, "editkit");
            return;
        }
        if (kit == null) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_NOT_FOUND, args[0]);
            return;
        }
        if (args.length == 1) {
            if (sender instanceof Player admin && domain.plugin() != null) {
                KitBuilderDialog.edit(domain.plugin(), admin, kit, () -> { });
            } else {
                domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
            }
            return;
        }
        if (args.length < 3 || !RULES.contains(args[1].toLowerCase())) {
            domain.send(sender, TranslationKey.TOOLKIT_USAGE_KIT, "editkit");
            return;
        }
        data.kits.put(kit.name().toLowerCase(), withRule(kit, args[1].toLowerCase(), args[2]));
        data.saveKits();
        domain.send(sender, TranslationKey.KIT_UI_UPDATED, kit.name());
    }

    /** The kit with one rule changed; a bad number leaves it as it was. */
    public static ToolkitData.Kit withRule(ToolkitData.Kit kit, String rule, String value) {
        KitRules rules = kit.rules();
        long cooldown = kit.cooldownSeconds();
        switch (rule) {
            case "cooldown" -> cooldown = KitInput.seconds(value) < 0 ? cooldown : KitInput.seconds(value);
            case "price" -> rules = KitInput.price(value) < 0 ? rules : new KitRules(KitInput.price(value), rules.oneTime(), rules.firstJoin());
            case "onetime" -> rules = new KitRules(rules.price(), KitInput.bool(value), rules.firstJoin());
            default -> rules = new KitRules(rules.price(), rules.oneTime(), KitInput.bool(value));
        }
        return new ToolkitData.Kit(kit.name(), cooldown, kit.items(), kit.lastUsed(), rules);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(List.copyOf(data.kits.keySet()), args, 0);
        }
        if (args.length == 2) {
            return domain.startingWith(RULES, args, 1);
        }
        return args.length == 3 && args[1].toLowerCase().endsWith("time") || args[1].equalsIgnoreCase("firstjoin")
                ? domain.startingWith(List.of("true", "false"), args, 2) : List.of();
    }
}
