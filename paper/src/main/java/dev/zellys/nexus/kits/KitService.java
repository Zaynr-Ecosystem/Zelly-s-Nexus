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
package dev.zellys.nexus.kits;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.economy.EconomyModule;
import dev.zellys.nexus.economy.EconomyService;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.toolkit.ToolkitData;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Claims and gives kits: applies cooldown, one-time and price, then hands the items over. */
public final class KitService {
    private KitService() {
    }

    /** Claims {@code kit} for {@code target}; {@code sender} gets the answer (it can be the target). */
    public static void claim(ZellysNexus plugin, Translator translator, ToolkitData data, CommandSender sender, Player target, ToolkitData.Kit kit, boolean bypass) {
        KitRules rules = kit.rules();
        long now = System.currentTimeMillis() / 1000L;
        Long last = kit.lastUsed().get(target.getUniqueId());
        EconomyService economy = EconomyModule.service();
        BigDecimal price = BigDecimal.valueOf(rules.price());
        if (rules.paid() && !bypass && economy == null) {
            Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_NO_ECONOMY, kit.name());
            return;
        }
        boolean canPay = !rules.paid() || (economy != null && economy.has(target.getUniqueId(), price));
        switch (KitClaim.check(kit.cooldownSeconds(), rules, last, now, bypass, canPay)) {
            case COOLDOWN -> {
                Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_COOLDOWN, kit.name(),
                        KitClaim.cooldownLeft(kit.cooldownSeconds(), last, now) + "s");
                return;
            }
            case ONE_TIME_USED -> {
                Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_ONE_TIME_USED, kit.name());
                return;
            }
            case NO_FUNDS -> {
                Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_NO_FUNDS, kit.name(),
                        economy.format(price, translator.activeLanguage()));
                return;
            }
            case OK -> { }
        }
        if (rules.paid() && !bypass && economy.withdraw(target.getUniqueId(), price) != EconomyService.Result.OK) {
            Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_NO_FUNDS, kit.name(),
                    economy.format(price, translator.activeLanguage()));
            return;
        }
        if (rules.paid() && !bypass) {
            EconomyModule.markDirty();
        }
        kit.lastUsed().put(target.getUniqueId(), now);
        data.markKitsDirty();
        Runnable handOver = () -> give(translator, target, kit.name(), List.of(kit.items()));
        if (plugin == null) {
            handOver.run();
        } else {
            ThreadRouter.owner(plugin, target, handOver);
        }
        if (!sender.equals(target)) {
            Messages.send(sender, translator, TranslationKey.TOOLKIT_KIT_GIVEN, kit.name(), target.getName());
        }
    }

    /** Puts the stacks in the inventory; what does not fit drops at the player's feet. Run on the player's thread. */
    public static void give(Translator translator, Player target, String kitName, Collection<ItemStack> stacks) {
        boolean overflow = false;
        for (ItemStack stack : stacks) {
            for (ItemStack left : target.getInventory().addItem(stack.clone()).values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), left);
                overflow = true;
            }
        }
        Messages.send(target, translator, TranslationKey.TOOLKIT_KIT_RECEIVED, kitName);
        if (overflow) {
            Messages.send(target, translator, TranslationKey.TOOLKIT_KIT_OVERFLOW);
        }
    }

    /** Gives every first-join kit to a player who has never played, once; the claim time marks it as given. */
    public static void giveFirstJoin(Translator translator, ToolkitData data, Player player) {
        if (player.hasPlayedBefore() || !KitsModule.settings().firstJoinGive()) {
            return;
        }
        long now = System.currentTimeMillis() / 1000L;
        boolean any = false;
        for (ToolkitData.Kit kit : data.kits.values()) {
            if (kit.rules().firstJoin() && kit.lastUsed().putIfAbsent(player.getUniqueId(), now) == null) {
                give(translator, player, kit.name(), List.of(kit.items()));
                any = true;
            }
        }
        if (any) {
            data.markKitsDirty();
        }
    }
}
