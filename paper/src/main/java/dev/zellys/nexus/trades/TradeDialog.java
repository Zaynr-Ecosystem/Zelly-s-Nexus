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
package dev.zellys.nexus.trades;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import dev.zellys.nexus.dialog.UserMenuDialog;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/** Hub, partner picker, trade screen, item picker, money input and the admin log. */
final class TradeDialog {
    /** "Offer nothing" shares the grid with the items. */
    private static final int ITEMS_PER_PAGE = DialogChrome.fullRows(12, 1);

    private TradeDialog() {
    }

    /** The running trade, or the hub when there is none. Without dialogs the offers go to chat. */
    static void show(@NotNull TradeService service, @NotNull Player player) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        TradeSession<ItemStack> session = service.session(player);
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            if (session != null) {
                offers(service, player, session).forEach(entry -> player.sendMessage(entry.text()));
            }
            return;
        }
        if (session == null) {
            hub(service, player, bridge);
            return;
        }
        service.screen(player, null);
        trade(service, player, bridge, session, partnerName(service, player, session), t);
    }

    private static void hub(TradeService service, Player player, DialogBridge bridge) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        Player from = service.pendingFrom(player);
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogChrome.breadcrumb(t, TranslationKey.MENU_TRADE_TITLE));
        body.add(DialogChrome.icon(Material.CHEST, t.get(TranslationKey.MENU_TRADE_BODY)));
        List<DialogButton> actions = new ArrayList<>();
        if (player.hasPermission(TradeService.PERM_USE)) {
            if (from != null) {
                body.add(text(t.get(TranslationKey.TRADE_REQUEST, from.getName()), NexusDialogStyles.PASTEL_GOLD));
                UUID sender = from.getUniqueId();
                actions.add(button(t, "accept", TranslationKey.MENU_TRADE_ACCEPT, TranslationKey.MENU_TRADE_ACCEPT_TIP,
                        NexusDialogStyles.PASTEL_MINT, p -> service.accept(p, sender)));
                actions.add(button(t, "deny", TranslationKey.MENU_TRADE_DENY, TranslationKey.MENU_TRADE_DENY_TIP,
                        NexusDialogStyles.PASTEL_CORAL, p -> {
                            service.deny(p, sender);
                            show(service, p);
                        }));
            }
            actions.add(button(t, "new", TranslationKey.MENU_TRADE_NEW, TranslationKey.MENU_TRADE_NEW_TIP,
                    NexusDialogStyles.PASTEL_MINT, p -> players(service, p)));
            boolean refuses = service.refuses(player);
            actions.add(button(t, "toggle", refuses ? TranslationKey.MENU_TRADE_REQUESTS_OFF : TranslationKey.MENU_TRADE_REQUESTS_ON,
                    TranslationKey.MENU_TRADE_TOGGLE_TIP, refuses ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT,
                    p -> {
                        service.toggle(p);
                        show(service, p);
                    }));
        }
        if (player.hasPermission(TradeService.PERM_ADMIN)) {
            actions.add(button(t, "log", TranslationKey.MENU_TRADE_LOG, TranslationKey.MENU_TRADE_LOG_TIP,
                    NexusDialogStyles.PASTEL_GOLD, p -> log(service, p)));
        }
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_TRADE_TITLE)), body,
                DialogChrome.withSettings(plugin, player, TradesModule.ID, actions, () -> show(service, player)),
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> UserMenuDialog.show(plugin, p, DialogOrigin.NONE)), 2);
    }

    static void request(@NotNull TradeService service, @NotNull Player target, @NotNull String from, @NotNull UUID sender) {
        ZellysNexus plugin = service.plugin();
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, target);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        bridge.showConfirmation(target, title(t.get(TranslationKey.MENU_TRADE_TITLE)),
                List.of(Component.text(t.get(TranslationKey.TRADE_REQUEST, from), NexusDialogStyles.SOFT_GRAY)),
                button(t, "accept", TranslationKey.MENU_TRADE_ACCEPT, TranslationKey.MENU_TRADE_ACCEPT_TIP,
                        NexusDialogStyles.PASTEL_MINT, p -> service.accept(p, sender)),
                button(t, "deny", TranslationKey.MENU_TRADE_DENY, TranslationKey.MENU_TRADE_DENY_TIP,
                        NexusDialogStyles.PASTEL_CORAL, p -> service.deny(p, sender)));
    }

    private static void players(TradeService service, Player player) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        List<Player> nearby = service.nearby(player);
        List<DialogButton> actions = new ArrayList<>();
        for (Player other : nearby) {
            String name = other.getName();
            actions.add(new DialogButton("player_" + actions.size(), Component.text(name, NexusDialogStyles.SOFT_BLUE),
                    Component.text(t.get(TranslationKey.MENU_TRADE_PLAYER_TIP, name), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        service.request(p, name);
                        show(service, p);
                    }));
        }
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_TRADE_NEW)),
                List.of(DialogBodyEntry.text(Component.text(
                        t.get(nearby.isEmpty() ? TranslationKey.MENU_TRADE_NOBODY : TranslationKey.MENU_TRADE_PICK_PLAYER),
                        NexusDialogStyles.SOFT_GRAY))),
                actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(service, p)), 2);
    }

    private static List<DialogBodyEntry> offers(TradeService service, Player player, TradeSession<ItemStack> session) {
        Translator t = service.plugin().translator();
        TradeSession.Side<ItemStack> own = session.side(player.getUniqueId());
        TradeSession.Side<ItemStack> other = session.side(session.partner(player.getUniqueId()));
        String partner = partnerName(service, player, session);
        List<DialogBodyEntry> body = new ArrayList<>();
        side(service, body, t.get(TranslationKey.MENU_TRADE_YOUR_OFFER), own);
        side(service, body, t.get(TranslationKey.MENU_TRADE_THEIR_OFFER, partner), other);
        body.add(status(t, t.get(TranslationKey.MENU_TRADE_YOU), own));
        body.add(status(t, partner, other));
        return body;
    }

    private static void side(TradeService service, List<DialogBodyEntry> body, String header, TradeSession.Side<ItemStack> side) {
        Translator t = service.plugin().translator();
        body.add(text(header, NexusDialogStyles.PASTEL_GOLD));
        for (ItemStack item : side.items().values()) {
            body.add(DialogBodyEntry.text(TradeText.line(item).colorIfAbsent(NexusDialogStyles.SOFT_GRAY)));
        }
        if (side.money().signum() > 0) {
            body.add(text(t.get(TranslationKey.MENU_TRADE_MONEY_LINE, service.format(side.money())), NexusDialogStyles.PASTEL_MINT));
        } else if (side.items().isEmpty()) {
            body.add(text(t.get(TranslationKey.MENU_TRADE_NOTHING), NexusDialogStyles.DARK_GRAY));
        }
    }

    private static DialogBodyEntry status(Translator t, String who, TradeSession.Side<?> side) {
        TranslationKey state = side.confirmed() ? TranslationKey.MENU_TRADE_STATE_CONFIRMED
                : side.ready() ? TranslationKey.MENU_TRADE_STATE_READY : TranslationKey.MENU_TRADE_STATE_EDITING;
        return text(who + ": " + t.get(state), side.ready() ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_GRAY);
    }

    private static void trade(TradeService service, Player player, DialogBridge bridge, TradeSession<ItemStack> session,
            String partner, Translator t) {
        ZellysNexus plugin = service.plugin();
        TradeSession.Side<ItemStack> own = session.side(player.getUniqueId());
        int revision = session.revision();
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button(t, "items", TranslationKey.MENU_TRADE_ITEMS, TranslationKey.MENU_TRADE_ITEMS_TIP,
                NexusDialogStyles.SOFT_BLUE, p -> items(service, p, 0)));
        if (service.economy() != null) {
            actions.add(button(t, "money", TranslationKey.MENU_TRADE_MONEY, TranslationKey.MENU_TRADE_MONEY_TIP,
                    NexusDialogStyles.PASTEL_GOLD, p -> money(service, p)));
        }
        boolean ready = own.ready();
        actions.add(button(t, ready ? "unready" : "ready", ready ? TranslationKey.MENU_TRADE_NOT_READY : TranslationKey.MENU_TRADE_READY,
                TranslationKey.MENU_TRADE_READY_TIP, ready ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.PASTEL_MINT,
                p -> service.ready(p, revision, !ready)));
        long wait = session.bothReady()
                ? session.waitMillis(System.nanoTime() / 1_000_000L, service.settings().confirmDelaySeconds() * 1000L) : 0L;
        boolean open = session.bothReady() && wait == 0 && !own.confirmed();
        String label = !session.bothReady() || open ? t.get(TranslationKey.MENU_TRADE_CONFIRM)
                : own.confirmed() ? t.get(TranslationKey.MENU_TRADE_WAITING, partner)
                : t.get(TranslationKey.MENU_TRADE_CONFIRM_IN, (wait + 999L) / 1000L);
        actions.add(new DialogButton("confirm",
                Component.text(label, open ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.DARK_GRAY),
                Component.text(t.get(TranslationKey.MENU_TRADE_CONFIRM_TIP), NexusDialogStyles.DARK_GRAY),
                p -> service.confirm(p, revision)));
        // Destructive action last, coral and confirmed.
        actions.add(button(t, "cancel", TranslationKey.MENU_TRADE_CANCEL, TranslationKey.MENU_TRADE_CANCEL_TIP,
                NexusDialogStyles.PASTEL_CORAL, p -> confirmCancel(service, p)));
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogChrome.breadcrumb(t, TranslationKey.MENU_TRADE_TITLE));
        body.addAll(offers(service, player, session));
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_TRADE_WITH, partner)), body,
                actions,
                DialogNavigation.backButton(plugin, DialogOrigin.NONE, bridge::closeDialog), 2);
    }

    private static void confirmCancel(TradeService service, Player player) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(service.plugin(), player);
        if (bridge == null) {
            service.cancel(player);
            return;
        }
        Translator t = service.plugin().translator();
        bridge.showConfirmation(player, title(t.get(TranslationKey.MENU_TRADE_CANCEL)),
                List.of(Component.text(t.get(TranslationKey.MENU_TRADE_CANCEL_BODY), NexusDialogStyles.SOFT_GRAY)),
                new DialogButton("confirm_yes", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_YES), NexusDialogStyles.PASTEL_CORAL),
                        null, service::cancel),
                new DialogButton("confirm_no", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_NO), NexusDialogStyles.SOFT_GRAY),
                        null, p -> show(service, p)));
    }

    /** The player's own stacks; a click adds the stack to the offer or takes it out. */
    static void items(@NotNull TradeService service, @NotNull Player player, int page) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        TradeSession<ItemStack> session = service.session(player);
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (session == null || bridge == null) {
            show(service, player);
            return;
        }
        var offer = session.side(player.getUniqueId()).items();
        ItemStack[] contents = player.getInventory().getStorageContents();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] != null && contents[i].getType() != Material.AIR) {
                slots.add(i);
            }
        }
        int pages = Math.max(1, (slots.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int safe = Math.max(0, Math.min(page, pages - 1));
        service.screen(player, safe);
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button(t, "offer_none", TranslationKey.MENU_TRADE_OFFER_NONE, TranslationKey.MENU_TRADE_OFFER_NONE_TIP,
                NexusDialogStyles.SOFT_GRAY, service::withdrawAll));
        for (int slot : slots.subList(safe * ITEMS_PER_PAGE, Math.min(slots.size(), (safe + 1) * ITEMS_PER_PAGE))) {
            ItemStack item = contents[slot];
            boolean offered = offer.containsKey(slot);
            boolean blocked = service.settings().blocked(item.getType().name());
            TextColor colour = blocked ? NexusDialogStyles.DARK_GRAY : offered ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_GRAY;
            Component name = Component.text(offered ? "✔ " : "").append(TradeText.name(item))
                    .append(Component.text(" ×" + item.getAmount())).color(colour);
            TranslationKey tip = blocked ? TranslationKey.MENU_TRADE_ITEM_BLOCKED
                    : offered ? TranslationKey.MENU_TRADE_ITEM_REMOVE : TranslationKey.MENU_TRADE_ITEM_ADD;
            Component tooltip = Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY);
            if (!item.getEnchantments().isEmpty() || item.getType() == Material.ENCHANTED_BOOK) {
                tooltip = TradeText.enchants(item).color(NexusDialogStyles.PASTEL_GOLD).append(Component.newline()).append(tooltip);
            }
            actions.add(new DialogButton("slot_" + slot, name, tooltip, p -> {
                if (offered) {
                    service.withdraw(p, slot);
                } else {
                    service.offer(p, slot, 0);
                }
            }));
        }
        if (pages > 1) {
            actions.add(pageButton(service, "prev", TranslationKey.DIALOG_PREVIOUS, safe - 1, safe > 0));
            actions.add(pageButton(service, "next", TranslationKey.DIALOG_NEXT, safe + 1, safe < pages - 1));
        }
        List<DialogBodyEntry> body = List.of(DialogBodyEntry.text(Component.text(
                t.get(slots.isEmpty() ? TranslationKey.MENU_TRADE_EMPTY_INVENTORY : TranslationKey.MENU_TRADE_ITEMS_BODY),
                NexusDialogStyles.SOFT_GRAY)));
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_TRADE_ITEMS)), body, actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> {
                    if (safe > 0) {
                        items(service, p, safe - 1);
                    } else {
                        show(service, p);
                    }
                }), 2);
    }

    private static DialogButton pageButton(TradeService service, String id, TranslationKey label, int target, boolean active) {
        Translator t = service.plugin().translator();
        Component text = Component.text(NexusDialogStyles.stripColor(t.get(label)),
                active ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.DARK_GRAY);
        return new DialogButton(active ? id : id + "_disabled", text, Component.empty(),
                active ? p -> items(service, p, target) : p -> {
                });
    }

    private static void money(TradeService service, Player player) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        TradeSession<ItemStack> session = service.session(player);
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (session == null || bridge == null || service.economy() == null) {
            show(service, player);
            return;
        }
        service.screen(player, TradeService.TYPING);
        BigDecimal current = session.side(player.getUniqueId()).money();
        bridge.showValueInput(player, title(t.get(TranslationKey.MENU_TRADE_MONEY)),
                List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.ECONOMY_DIALOG_BODY,
                        service.format(service.economy().balance(player.getUniqueId()))), NexusDialogStyles.SOFT_GRAY))),
                DialogTextField.of("amount", Component.text(t.get(TranslationKey.ECONOMY_FIELD_AMOUNT)),
                        current.signum() > 0 ? current.toPlainString() : "0"),
                raw -> service.money(player, raw),
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(service, p)));
    }

    static void log(@NotNull TradeService service, @NotNull Player player) {
        ZellysNexus plugin = service.plugin();
        Translator t = plugin.translator();
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        List<DialogBodyEntry> body = new ArrayList<>();
        try {
            List<String> lines = TradeLog.tail(service.logFile(), service.settings().logViewLines());
            // Newest first.
            for (int i = lines.size() - 1; i >= 0; i--) {
                body.add(text(lines.get(i), NexusDialogStyles.SOFT_GRAY));
            }
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_TRADES_LOG_READ_FAILED, e.getMessage());
        }
        if (body.isEmpty()) {
            body.add(text(t.get(TranslationKey.TRADE_LOG_EMPTY), NexusDialogStyles.DARK_GRAY));
        }
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_TRADE_LOG)), body,
                new ArrayList<>(),
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(service, p)), 1);
    }

    private static String partnerName(TradeService service, Player player, TradeSession<ItemStack> session) {
        Player partner = service.plugin().getServer().getPlayer(session.partner(player.getUniqueId()));
        return partner == null ? "?" : partner.getName();
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor colour,
            DialogButton.DialogClickHandler click) {
        return new DialogButton(id, Component.text(t.get(label), colour), Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY), click);
    }

    private static DialogBodyEntry text(String text, TextColor colour) {
        return DialogBodyEntry.text(Component.text(text, colour));
    }

    private static Component title(String text) {
        return Component.text(text, NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
    }
}
