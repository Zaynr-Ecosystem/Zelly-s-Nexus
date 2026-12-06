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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.kits.KitClaim;
import dev.zellys.nexus.kits.KitItems;
import dev.zellys.nexus.kits.KitService;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.ToolkitModule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** Kits for players (claim) and admins (create, give, edit, preview, delete), as one paged dialog. */
public final class KitsDialog {
    static final String ADMIN_PERMISSION = "zn.kit.admin";
    private static final int PAGE_SIZE = 8;

    private KitsDialog() {
    }

    public static boolean isAdmin(@NotNull Player player) {
        return player.hasPermission(ADMIN_PERMISSION) || player.hasPermission("zn.admin");
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull Runnable back) {
        show(plugin, player, back, 0);
    }

    private static void show(ZellysNexus plugin, Player player, Runnable back, int page) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        ToolkitData data = ToolkitModule.activeData();
        if (bridge == null || data == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        boolean admin = isAdmin(player);
        List<ToolkitData.Kit> kits = data.kits.values().stream().sorted(Comparator.comparing(k -> k.name().toLowerCase())).toList();
        int pages = Math.max(1, (kits.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.max(0, Math.min(page, pages - 1));
        List<DialogButton> actions = new ArrayList<>();
        if (admin) {
            actions.add(button("kit_create", t.get(TranslationKey.KIT_UI_CREATE), t.get(TranslationKey.KIT_UI_CREATE_TIP), NexusDialogStyles.PASTEL_MINT,
                p -> KitBuilderDialog.create(plugin, p, () -> show(plugin, p, back, current))));
        }
        for (ToolkitData.Kit kit : kits.subList(current * PAGE_SIZE, Math.min(kits.size(), (current + 1) * PAGE_SIZE))) {
            actions.add(button("kit_pick_" + kit.name().hashCode(), kit.name(), status(plugin, player, kit), NexusDialogStyles.PASTEL_GOLD, p -> {
                if (admin) {
                    manage(plugin, p, kit.name(), () -> show(plugin, p, back, current));
                } else {
                    KitService.claim(plugin, t, data, p, p, kit, false);
                    show(plugin, p, back, current);
                }
            }));
        }
        if (pages > 1) {
            actions.add(nav(t, "prev", TranslationKey.DIALOG_PREVIOUS, current > 0, p -> show(plugin, p, back, current - 1)));
            actions.add(nav(t, "next", TranslationKey.DIALOG_NEXT, current < pages - 1, p -> show(plugin, p, back, current + 1)));
        }
        String bodyText = kits.isEmpty() ? t.get(TranslationKey.DIALOG_TOOLKIT_NO_KITS)
            : t.get(admin ? TranslationKey.KIT_UI_HUB_ADMIN : TranslationKey.KIT_UI_HUB_PLAYER);
        bridge.showMultiAction(player, title(t.get(TranslationKey.DIALOG_TOOLKIT_KITS_TITLE)),
            DialogChrome.framed(t, TranslationKey.DIALOG_TOOLKIT_KITS_TITLE, Material.CHEST,
                List.of(DialogBodyEntry.text(Component.text(bodyText, NexusDialogStyles.SOFT_GRAY)))),
            actions, DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()), 2);
    }

    private static String status(ZellysNexus plugin, Player player, ToolkitData.Kit kit) {
        Translator t = plugin.translator();
        long left = KitClaim.cooldownLeft(kit.cooldownSeconds(), kit.lastUsed().get(player.getUniqueId()), System.currentTimeMillis() / 1000L);
        List<String> parts = new ArrayList<>();
        parts.add(t.get(TranslationKey.KIT_UI_STATUS_ITEMS, kit.items().length));
        if (kit.rules().paid()) {
            parts.add(t.get(TranslationKey.KIT_UI_STATUS_PRICE, kit.rules().price()));
        }
        if (kit.rules().oneTime()) {
            parts.add(t.get(TranslationKey.KIT_UI_STATUS_ONE_TIME));
        }
        parts.add(left > 0 ? t.get(TranslationKey.KIT_UI_STATUS_WAIT, left) : t.get(TranslationKey.KIT_UI_STATUS_READY));
        return String.join(" · ", parts);
    }

    // ---- one kit, admin -----------------------------------------------------------------------------------------

    private static void manage(ZellysNexus plugin, Player admin, String name, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        ToolkitData data = ToolkitModule.activeData();
        ToolkitData.Kit kit = data == null ? null : data.kits.get(name.toLowerCase());
        if (bridge == null || kit == null) {
            back.run();
            return;
        }
        Translator t = plugin.translator();
        Runnable self = () -> manage(plugin, admin, name, back);
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button("kit_take", t.get(TranslationKey.KIT_UI_TAKE), t.get(TranslationKey.KIT_UI_TAKE_TIP), NexusDialogStyles.PASTEL_MINT, p -> {
            KitService.claim(plugin, t, data, p, p, kit, true);
            self.run();
        }));
        actions.add(button("kit_give", t.get(TranslationKey.KIT_UI_GIVE), t.get(TranslationKey.KIT_UI_GIVE_TIP), NexusDialogStyles.PASTEL_GOLD,
            p -> give(plugin, p, kit, self)));
        actions.add(button("kit_preview", t.get(TranslationKey.KIT_UI_PREVIEW), t.get(TranslationKey.KIT_UI_PREVIEW_TIP), NexusDialogStyles.SOFT_BLUE,
            p -> preview(plugin, p, kit, self)));
        actions.add(button("kit_edit", t.get(TranslationKey.KIT_UI_EDIT), t.get(TranslationKey.KIT_UI_EDIT_TIP), NexusDialogStyles.SOFT_BLUE,
            p -> KitBuilderDialog.edit(plugin, p, kit, self)));
        actions.add(button("kit_delete", t.get(TranslationKey.KIT_UI_DELETE), t.get(TranslationKey.KIT_UI_DELETE_TIP), NexusDialogStyles.PASTEL_CORAL,
            p -> confirmDelete(plugin, p, data, kit, back, self)));
        bridge.showMultiAction(admin, title(kit.name()), DialogChrome.framed(t, TranslationKey.DIALOG_TOOLKIT_KITS_TITLE, Material.CHEST,
                List.of(DialogBodyEntry.text(Component.text(status(plugin, admin, kit), NexusDialogStyles.SOFT_GRAY)))),
            actions, DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()), 2);
    }

    private static void give(ZellysNexus plugin, Player admin, ToolkitData.Kit kit, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        Translator t = plugin.translator();
        List<DialogFormField.Option> online = Bukkit.getOnlinePlayers().stream().map(Player::getName).sorted(String.CASE_INSENSITIVE_ORDER)
            .map(n -> new DialogFormField.Option(n, Component.text(n))).toList();
        if (bridge == null || online.isEmpty()) {
            back.run();
            return;
        }
        bridge.showForm(admin, title(t.get(TranslationKey.KIT_UI_GIVE)),
            List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.KIT_UI_GIVE_BODY, kit.name()), NexusDialogStyles.SOFT_GRAY))),
            List.of(new DialogFormField.Dropdown("player", Component.text(t.get(TranslationKey.KIT_UI_GIVE_PLAYER)), online, online.get(0).id())),
            Component.text(t.get(TranslationKey.KIT_UI_GIVE), NexusDialogStyles.PASTEL_MINT), values -> {
                Player target = Bukkit.getPlayerExact(values.choice("player"));
                if (target == null) {
                    Messages.send(admin, t, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                } else {
                    KitService.claim(plugin, t, ToolkitModule.activeData(), admin, target, kit, true);
                }
                back.run();
            }, DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()));
    }

    private static void preview(ZellysNexus plugin, Player admin, ToolkitData.Kit kit, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        if (bridge == null) {
            return;
        }
        List<Component> body = new ArrayList<>();
        for (var stack : kit.items()) {
            body.add(Component.text(KitItems.describe(stack), NexusDialogStyles.SOFT_GRAY));
        }
        bridge.showNotice(admin, title(kit.name()), body,
            button("kit_preview_ok", plugin.translator().get(TranslationKey.DIALOG_BACK), "", NexusDialogStyles.SOFT_GRAY, p -> back.run()));
    }

    private static void confirmDelete(ZellysNexus plugin, Player admin, ToolkitData data, ToolkitData.Kit kit, Runnable listBack, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        bridge.showConfirmation(admin, title(kit.name()),
            List.of(Component.text(t.get(TranslationKey.KIT_UI_DELETE_CONFIRM, kit.name()), NexusDialogStyles.SOFT_GRAY)),
            button("kit_delete_confirm", t.get(TranslationKey.KIT_UI_DELETE), t.get(TranslationKey.KIT_UI_DELETE_TIP), NexusDialogStyles.PASTEL_CORAL, p -> {
                data.kits.remove(kit.name().toLowerCase());
                data.saveKits();
                Messages.send(p, t, TranslationKey.TOOLKIT_KIT_DELETED, kit.name());
                listBack.run();
            }),
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run()));
    }

    private static DialogButton nav(Translator t, String id, TranslationKey label, boolean available, DialogButton.DialogClickHandler open) {
        Component text = Component.text(NexusDialogStyles.stripColor(t.get(label)), available ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.DARK_GRAY);
        return available ? new DialogButton(id, text, Component.empty(), open) : new DialogButton(id + "_disabled", text, Component.empty(), p -> { });
    }

    private static DialogButton button(String id, String label, String tip, TextColor color, DialogButton.DialogClickHandler handler) {
        return new DialogButton(id, Component.text(label, color), Component.text(tip, NexusDialogStyles.DARK_GRAY), handler);
    }

    private static Component title(String text) {
        return Component.text(text, NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
    }
}
