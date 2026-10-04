/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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
package dev.zellys.nexus.essentials.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.essentials.EssentialsData;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class KitCommands extends DomainCommands {

    public KitCommands(ZellysNexus plugin, EssentialsData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public KitCommands(ZellysNexus plugin, EssentialsData data, Translator translator) {
        super(plugin, data, translator, "kit");
        registerHandlers();
        declarePermissions(Set.of("kit", "kits", "showkit"));
    }

    public SubcommandHandler kitHandler() {
        return handler("kit");
    }

    public SubcommandHandler kitsHandler() {
        return handler("kits");
    }

    private void registerHandlers() {
        register("kit", this::executeKit, this::suggestKits, true);
        register("kits", this::executeKits, (s, a) -> List.of(), true);
        register("showkit", this::executeShowkit, this::suggestKits, true);
        register("createkit", this::executeCreatekit, (s, a) -> List.of(), false);
        register("delkit", this::executeDelkit, this::suggestKits, true);
        register("kitreset", this::executeKitreset, this::suggestKitreset, true);
    }

    private void executeShowkit(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.ESS_USAGE_KIT, "showkit");
            return;
        }
        EssentialsData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            send(source.getSender(), TranslationKey.ESS_KIT_NOT_FOUND, args[0]);
            return;
        }
        send(source.getSender(), TranslationKey.ESS_KIT_SHOW, kit.name(), kit.items().length);
    }

    private void executeCreatekit(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.ESS_USAGE_KIT, "createkit");
            return;
        }
        long cooldown = 0L;
        if (args.length >= 2) {
            try {
                cooldown = Long.parseLong(args[1]);
            } catch (NumberFormatException e) {
                send(player, TranslationKey.ESS_USAGE_KIT, "createkit");
                return;
            }
        }
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && !stack.getType().isAir()) {
                items.add(stack.clone());
            }
        }
        data.kits.put(args[0].toLowerCase(), new EssentialsData.Kit(args[0], cooldown, items.toArray(new ItemStack[0]), new ConcurrentHashMap<>()));
        data.saveKits();
        send(player, TranslationKey.ESS_KIT_CREATED, args[0]);
    }

    private void executeDelkit(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.ESS_USAGE_KIT, "delkit");
            return;
        }
        if (data.kits.remove(args[0].toLowerCase()) == null) {
            send(source.getSender(), TranslationKey.ESS_KIT_NOT_FOUND, args[0]);
            return;
        }
        data.saveKits();
        send(source.getSender(), TranslationKey.ESS_KIT_DELETED, args[0]);
    }

    private void executeKitreset(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            send(sender, TranslationKey.ESS_USAGE_TARGET, "kitreset");
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(sender, TranslationKey.ESS_PLAYER_OFFLINE);
            return;
        }
        if (args.length >= 2) {
            EssentialsData.Kit kit = data.kits.get(args[1].toLowerCase());
            if (kit == null) {
                send(sender, TranslationKey.ESS_KIT_NOT_FOUND, args[1]);
                return;
            }
            kit.lastUsed().remove(target.getUniqueId());
            send(sender, TranslationKey.ESS_KIT_RESET, kit.name(), target.getName());
        } else {
            for (EssentialsData.Kit kit : data.kits.values()) {
                kit.lastUsed().remove(target.getUniqueId());
            }
            send(sender, TranslationKey.ESS_KIT_RESET, "*", target.getName());
        }
        data.saveKits();
    }

    private Collection<String> suggestKitreset(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? playerNames(args, 0) : startingWith(data.kits.values().stream().map(EssentialsData.Kit::name).toList(), args, 1);
    }

    private void executeKits(CommandSourceStack source, String[] args) {
        sendKitList(source.getSender());
    }

    private void sendKitList(CommandSender sender) {
        if (data.kits.isEmpty()) {
            send(sender, TranslationKey.ESS_KIT_NONE);
        } else {
            send(sender, TranslationKey.ESS_KIT_LIST, String.join(", ", data.kits.values().stream().map(EssentialsData.Kit::name).toList()));
        }
    }

    private void executeKit(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            sendKitList(sender);
            return;
        }
        if (!(sender instanceof Player player)) {
            send(sender, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }
        EssentialsData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            send(player, TranslationKey.ESS_KIT_NOT_FOUND, args[0]);
            return;
        }
        if (kit.cooldownSeconds() > 0) {
            Long last = kit.lastUsed().get(player.getUniqueId());
            long now = System.currentTimeMillis() / 1000;
            if (last != null && now - last < kit.cooldownSeconds()) {
                long left = kit.cooldownSeconds() - (now - last);
                send(player, TranslationKey.ESS_KIT_COOLDOWN, kit.name(), left + "s");
                return;
            }
            kit.lastUsed().put(player.getUniqueId(), now);
            data.saveKits();
        }
        for (ItemStack stack : kit.items()) {
            player.getInventory().addItem(stack.clone());
        }
        send(player, TranslationKey.ESS_KIT_RECEIVED, kit.name());
    }

    private Collection<String> suggestKits(CommandSourceStack source, String[] args) {
        return startingWith(data.kits.values().stream().map(EssentialsData.Kit::name).toList(), args, 0);
    }
}
