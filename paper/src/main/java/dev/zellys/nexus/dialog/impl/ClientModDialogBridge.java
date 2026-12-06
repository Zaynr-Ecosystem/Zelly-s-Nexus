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
package dev.zellys.nexus.dialog.impl;

import com.google.gson.Gson;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.DialogActionContext;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogFormValues;
import dev.zellys.nexus.dialog.LiveResult;
import dev.zellys.nexus.dialog.LiveSearchOptions;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.integration.ClientModBridge;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ClientModDialogBridge implements DialogBridge {
    private static final Gson GSON = new Gson();
    private static final int COLUMNS = 9;
    private static final int MAX_ITEMS = 54;
    /** The mod reads at most this many characters per message. */
    static final int MAX_PAYLOAD = 260_000;
    private static final String EXIT_ACTION = "__exit";
    private static final String REOPEN_ACTION = "__reopen";
    private static final String SUBMIT_FORM_ACTION = "submit_form";
    private static final String SUBMIT_INPUT_ACTION = "submit_input";
    private static final String DEFAULT_ICON = "minecraft:paper";
    private static final Map<String, String> ICONS = Map.ofEntries(
        Map.entry("auth", "minecraft:iron_door"),
        Map.entry("antibot", "minecraft:iron_chestplate"),
        Map.entry("toolkit", "minecraft:diamond_pickaxe"),
        Map.entry("ban", "minecraft:mace"),
        Map.entry("join", "minecraft:oak_door"),
        Map.entry("chat", "minecraft:writable_book"),
        Map.entry("inventory", "minecraft:chest"),
        Map.entry("clans", "minecraft:white_banner"),
        Map.entry("itemedit", "minecraft:anvil"),
        Map.entry("tab", "minecraft:name_tag"),
        Map.entry("integrations", "minecraft:lead"),
        Map.entry("updater", "minecraft:recovery_compass"),
        Map.entry("debug", "minecraft:spyglass"),
        Map.entry("servercontrol", "minecraft:redstone_block"),
        Map.entry("motd", "minecraft:painting"),
        Map.entry("jail", "minecraft:iron_bars"),
        Map.entry("homes", "minecraft:red_bed"),
        Map.entry("warps", "minecraft:filled_map"),
        Map.entry("economy", "minecraft:emerald"),
        Map.entry("trades", "minecraft:gold_ingot"),
        Map.entry("trade", "minecraft:gold_ingot"),
        Map.entry("teleport", "minecraft:ender_pearl"),
        Map.entry("prank", "minecraft:tnt"),
        Map.entry("guard", "minecraft:shield"),
        Map.entry("config", "minecraft:comparator"),
        Map.entry("about", "minecraft:book"),
        Map.entry("yes", "minecraft:lime_dye"),
        Map.entry("no", "minecraft:red_dye")
    );
    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private static final Map<UUID, String> ACTIVE_MENUS = new ConcurrentHashMap<>();
    private static final Map<UUID, Refresh> REFRESH = new ConcurrentHashMap<>();
    private static final AtomicLong MENU_IDS = new AtomicLong();

    private final ZellysNexus plugin;
    private final @Nullable DialogBridge delegate;
    private final PayloadSender payloadSender;

    @FunctionalInterface
    public interface PayloadSender {
        void send(@NotNull Player player, @NotNull String messageType, @NotNull String data);
    }

    public ClientModDialogBridge(@NotNull ZellysNexus plugin, @Nullable DialogBridge delegate) {
        this(plugin, delegate, ClientModBridge::sendPayload);
    }

    public ClientModDialogBridge(
        @NotNull ZellysNexus plugin,
        @Nullable DialogBridge delegate,
        @NotNull PayloadSender payloadSender
    ) {
        this.plugin = plugin;
        this.delegate = delegate;
        this.payloadSender = payloadSender;
    }

    public static void clearState() {
        PENDING.clear();
        ACTIVE_MENUS.clear();
        REFRESH.clear();
    }

    public static void onAction(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String data) {
        if (data == null) {
            return;
        }
        Map<?, ?> map;
        try {
            map = GSON.fromJson(data, Map.class);
        } catch (RuntimeException e) {
            return;
        }
        if (map == null || !(map.get("menuId") instanceof String menuId) || !(map.get("actionId") instanceof String actionId)) {
            return;
        }
        Pending pending = PENDING.get(player.getUniqueId());
        if (pending == null || !pending.menuId().equals(menuId)) {
            return;
        }
        PENDING.remove(player.getUniqueId(), pending);
        DialogActionContext actionCtx = parseContext(map);

        if (SUBMIT_INPUT_ACTION.equals(actionId) && pending.onInput() != null) {
            String value = actionCtx.value("value");
            dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                if (player.isOnline()) {
                    pending.onInput().accept(value);
                }
            });
            return;
        }

        if (SUBMIT_FORM_ACTION.equals(actionId) && pending.onForm() != null && pending.fields() != null) {
            DialogFormValues submitted = formValues(pending.fields(), map.get("values") instanceof Map<?, ?> m ? m : Map.of());
            dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                if (player.isOnline()) {
                    pending.onForm().accept(submitted);
                }
            });
            return;
        }

        if (REOPEN_ACTION.equals(actionId)) {
            ACTIVE_MENUS.remove(player.getUniqueId(), menuId);
            if (pending.replay() != null) {
                dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                    if (player.isOnline()) {
                        pending.replay().run();
                    }
                });
            }
            return;
        }

        DialogButton button = EXIT_ACTION.equals(actionId) ? pending.exit() : pending.actions().get(actionId);
        if (button == null || (button.onClick() == null && button.onAction() == null)) {
            ACTIVE_MENUS.remove(player.getUniqueId(), menuId);
            pending.sender().send(player, "close", "{}");
            return;
        }
        dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
            if (player.isOnline()) {
                if (button.onAction() != null) {
                    button.onAction().handle(player, actionCtx);
                } else if (button.onClick() != null) {
                    button.onClick().handle(player);
                }
            }
        });
    }

    private static DialogActionContext parseContext(Map<?, ?> map) {
        int slot = map.get("slot") instanceof Number n ? n.intValue() : -1;
        String clickType = map.get("clickType") instanceof String s ? s : "LEFT";
        Map<String, String> values = new LinkedHashMap<>();
        if (map.get("values") instanceof Map<?, ?> rawValues) {
            for (Map.Entry<?, ?> entry : rawValues.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    values.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return new DialogActionContext(slot, clickType, values);
    }

    /** Values the mod sent, checked like the Paper path: sliders are clamped, an unknown dropdown id falls back to the initial one. */
    static DialogFormValues formValues(List<DialogFormField> fields, Map<?, ?> raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (DialogFormField field : fields) {
            Object sent = raw.get(field.key());
            String value = sent == null ? null : String.valueOf(sent);
            Object checked = switch (field) {
                case DialogFormField.Text text -> value == null ? text.initial()
                    : value.length() > text.maxLength() ? value.substring(0, text.maxLength()) : value;
                case DialogFormField.Toggle toggle -> value == null ? toggle.initial() : "true".equalsIgnoreCase(value);
                case DialogFormField.Slider slider -> {
                    float number;
                    try {
                        number = value == null ? slider.initial() : Float.parseFloat(value);
                    } catch (NumberFormatException e) {
                        number = slider.initial();
                    }
                    yield Float.isFinite(number) ? slider.clampValue(number) : slider.initial();
                }
                case DialogFormField.Dropdown dropdown -> value != null && dropdown.hasOption(value) ? value : dropdown.initialId();
            };
            out.put(field.key(), checked);
        }
        return DialogFormValues.of(out);
    }

    /** The {@code fields} property of a mod form: one JSON object per field, in the protocol the mod renders. */
    static List<Map<String, Object>> fieldModel(List<DialogFormField> fields) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DialogFormField field : fields) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", field.key());
            m.put("label", text(field.label()));
            switch (field) {
                case DialogFormField.Text text -> {
                    m.put("type", "text");
                    m.put("initial", text.initial());
                    m.put("maxLength", text.maxLength());
                }
                case DialogFormField.Toggle toggle -> {
                    m.put("type", "toggle");
                    m.put("initial", String.valueOf(toggle.initial()));
                }
                case DialogFormField.Slider slider -> {
                    m.put("type", "slider");
                    m.put("min", slider.min());
                    m.put("max", slider.max());
                    m.put("step", slider.step());
                    m.put("initial", slider.initial());
                }
                case DialogFormField.Dropdown dropdown -> {
                    m.put("type", "dropdown");
                    m.put("initial", dropdown.initialId());
                    List<Map<String, Object>> options = new ArrayList<>();
                    for (DialogFormField.Option option : dropdown.options()) {
                        options.add(Map.of("id", option.id(), "label", text(option.label())));
                    }
                    m.put("options", options);
                }
            }
            out.add(m);
        }
        return out;
    }

    public static void onClose(@NotNull UUID playerId) {
        PENDING.remove(playerId);
        ACTIVE_MENUS.remove(playerId);
    }

    @Override
    public void closeDialog(@NotNull Player player) {
        onClose(player.getUniqueId());
        payloadSender.send(player, "close", "{}");
    }

    @Override
    public void showNotice(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @Nullable DialogButton ok
    ) {
        List<DialogButton> actions = new ArrayList<>();
        if (ok != null) {
            actions.add(ok);
        }
        send(player, title, plain(body), actions, null, Map.of(), null, replayWith(player, b -> b.showNotice(player, title, body, ok)));
    }

    @Override
    public void showConfirmation(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull DialogButton yes,
        @NotNull DialogButton no
    ) {
        send(player, title, plain(body), List.of(yes, no), null, Map.of(), null, replayWith(player, b -> b.showConfirmation(player, title, body, yes, no)));
    }

    @Override
    public void showMultiAction(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<Component> body,
        @NotNull List<DialogButton> actions
    ) {
        send(player, title, plain(body), actions, null, Map.of(), null, replayWith(player, b -> b.showMultiAction(player, title, body, actions)));
    }

    @Override
    public void showMultiAction(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull List<DialogButton> actions,
        @Nullable DialogButton exit,
        int columns
    ) {
        send(player, title, bodyLines(body), actions, exit, Map.of(), null, replayWith(player, b -> b.showMultiAction(player, title, body, actions, exit, columns)));
    }

    @Override
    public void showValueInput(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull DialogTextField field,
        @NotNull Consumer<String> onSubmit,
        @Nullable DialogButton back
    ) {
        if (ClientModBridge.isVanillaMode(player)) {
            if (delegate == null) {
                DialogUnavailable.notify(plugin, player);
                return;
            }
            onClose(player.getUniqueId());
            delegate.showValueInput(player, title, body, field, onSubmit, back);
            return;
        }
        send(player, title, bodyLines(body), List.of(), back, inputProperties(field), onSubmit, replayWith(player, b -> b.showValueInput(player, title, body, field, onSubmit, back)));
    }

    @Override
    public void showForm(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull List<DialogFormField> fields,
        @NotNull Component submitLabel,
        @NotNull Consumer<DialogFormValues> onSubmit,
        @Nullable DialogButton back
    ) {
        if (ClientModBridge.isVanillaMode(player)) {
            if (delegate == null) {
                DialogUnavailable.notify(plugin, player);
                return;
            }
            onClose(player.getUniqueId());
            delegate.showForm(player, title, body, fields, submitLabel, onSubmit, back);
            return;
        }
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("fields", GSON.toJson(fieldModel(fields)));
        properties.put("inputConfirmLabel", text(submitLabel));
        send(player, title, bodyLines(body), List.of(), back, properties, null,
            replayWith(player, b -> b.showForm(player, title, body, fields, submitLabel, onSubmit, back)));
        PENDING.computeIfPresent(player.getUniqueId(), (id, p) -> new Pending(p.menuId(), p.actions(), p.exit(), null, p.sender(),
            p.replay(), List.copyOf(fields), onSubmit));
    }

    @Override
    public void showSearchDialog(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull DialogTextField field,
        @NotNull List<DialogButton> actions,
        @Nullable DialogButton exit,
        int columns,
        @NotNull Consumer<String> onSearch
    ) {
        if (ClientModBridge.isVanillaMode(player)) {
            if (delegate == null) {
                DialogUnavailable.notify(plugin, player);
                return;
            }
            onClose(player.getUniqueId());
            delegate.showSearchDialog(player, title, body, field, actions, exit, columns, onSearch);
            return;
        }
        send(player, title, bodyLines(body), actions, exit, inputProperties(field), onSearch, replayWith(player, b -> b.showSearchDialog(player, title, body, field, actions, exit, columns, onSearch)));
    }

    @Override
    public void showLiveSearch(
        @NotNull Player player,
        @NotNull Component title,
        @NotNull List<DialogBodyEntry> body,
        @NotNull DialogTextField field,
        @NotNull List<DialogButton> actions,
        @NotNull List<LiveResult> results,
        @NotNull LiveSearchOptions options,
        @Nullable DialogButton exit,
        int columns,
        @NotNull Consumer<String> onSearch
    ) {
        if (ClientModBridge.isVanillaMode(player)) {
            showSearchDialog(player, title, body, field, actions, exit, columns, onSearch);
            return;
        }
        Map<String, String> properties = inputProperties(field);
        properties.put("liveSearch", "true");
        properties.put("liveMinChars", String.valueOf(options.minChars()));
        properties.put("livePageSize", String.valueOf(options.pageSize()));
        properties.put("liveEmpty", options.emptyText());
        send(player, title, bodyLines(body), actions, results, exit, properties, onSearch,
            replayWith(player, b -> b.showLiveSearch(player, title, body, field, actions, results, options, exit, columns, onSearch)));
    }

    /** Remembers how to draw the open mod screen again, so it shows new settings as soon as they change. */
    public static void liveRefresh(@NotNull UUID player, @NotNull Runnable redraw) {
        Pending pending = PENDING.get(player);
        if (pending != null) {
            REFRESH.put(player, new Refresh(pending, redraw));
        }
    }

    /** Redraws every mod screen still showing what {@link #liveRefresh} registered. */
    public static void refreshOpen() {
        for (Map.Entry<UUID, Refresh> entry : List.copyOf(REFRESH.entrySet())) {
            if (REFRESH.remove(entry.getKey(), entry.getValue()) && PENDING.get(entry.getKey()) == entry.getValue().shown()) {
                entry.getValue().redraw().run();
            }
        }
    }

    private Runnable replayWith(Player player, Consumer<DialogBridge> show) {
        return () -> {
            DialogBridge bridge = dev.zellys.nexus.dialog.DialogBridgeFactory.getBridge(plugin, player);
            if (bridge != null) {
                show.accept(bridge);
            }
        };
    }

    private static final java.util.Set<String> BULK_IDS = DialogChrome.BULK_IDS;
    private static final Map<String, String> ID_ICONS = Map.ofEntries(
        Map.entry("apply_recommended", "minecraft:nether_star"),
        Map.entry("all_apply", "minecraft:nether_star"),
        Map.entry("enable_all", "minecraft:nether_star"),
        Map.entry("configure", "minecraft:comparator"),
        Map.entry("modules", "minecraft:book"),
        Map.entry("reset_defaults", "minecraft:nether_star"),
        Map.entry("toggle_all", "minecraft:glowstone_dust"),
        Map.entry("toggle_module_bools", "minecraft:redstone"),
        Map.entry("screens", "minecraft:oak_sign"),
        Map.entry("screen_links", "minecraft:chain_command_block"),
        Map.entry("screen_date", "minecraft:clock"),
        Map.entry("screen_preview_all", "minecraft:spyglass"),
        Map.entry("screen_preview", "minecraft:spyglass"),
        Map.entry("screen_edit", "minecraft:writable_book"),
        Map.entry("screen_reset", "minecraft:lava_bucket"),
        Map.entry("screen_enabled", "minecraft:glowstone_dust"),
        Map.entry("screen_maintenance", "minecraft:iron_pickaxe"),
        Map.entry("screen_kind_ban", "minecraft:barrier"),
        Map.entry("screen_kind_tempban", "minecraft:clock"),
        Map.entry("screen_kind_kick", "minecraft:leather_boots"),
        Map.entry("screen_kind_suspend", "minecraft:iron_bars"),
        Map.entry("screen_kind_stop", "minecraft:redstone_block"),
        Map.entry("screen_kind_restart", "minecraft:repeater"),
        Map.entry("screen_kind_whitelist", "minecraft:paper"),
        Map.entry("screen_kind_maintenance", "minecraft:iron_pickaxe"),
        Map.entry("screen_kind_full", "minecraft:chest"),
        Map.entry("toggle_module_enabled", "minecraft:slime_ball"),
        Map.entry("cat_core", "minecraft:comparator"),
        Map.entry("module_settings", "minecraft:comparator"),
        Map.entry("prev", "minecraft:spectral_arrow"),
        Map.entry("next", "minecraft:spectral_arrow"),
        Map.entry("ench_next", "minecraft:spectral_arrow"),
        Map.entry("ench_one", "minecraft:enchanted_book"),
        Map.entry("prev_disabled", "minecraft:spectral_arrow"),
        Map.entry("next_disabled", "minecraft:spectral_arrow"),
        Map.entry("all", "minecraft:command_block"),
        Map.entry("baltop", "minecraft:gold_ingot"),
        Map.entry("ok", "minecraft:lime_dye"),
        Map.entry("del", "minecraft:lava_bucket"),
        Map.entry("immediate", "minecraft:redstone_block"),
        Map.entry("delivery_recommended", "minecraft:nether_star"),
        Map.entry("back", "minecraft:arrow"),
        Map.entry("done", "minecraft:emerald"),
        Map.entry("kick_remove", "minecraft:leather_boots"),
        Map.entry("placeholders", "minecraft:knowledge_book"),
        Map.entry("try", "minecraft:lime_dye"),
        Map.entry("ban_remove", "minecraft:mace"),
        Map.entry("config_recent", "minecraft:clock"),
        Map.entry("form_edit", "minecraft:writable_book"),
        Map.entry("search_submit", "minecraft:spyglass"),
        Map.entry("confirm_yes", "minecraft:lime_dye"),
        Map.entry("confirm_no", "minecraft:red_dye")
    );

    static String iconFor(DialogButton button) {
        String id = button.id();
        if (DialogChrome.isDanger(id) && !ICONS.containsKey(id) && !ID_ICONS.containsKey(id)) {
            return "minecraft:barrier";
        }
        String direct = ICONS.get(id);
        if (direct != null) {
            return direct;
        }
        if (ID_ICONS.containsKey(id)) {
            return ID_ICONS.get(id);
        }
        if (id.startsWith("mod_")) {
            return ICONS.getOrDefault(id.substring(4), "minecraft:comparator");
        }
        String label = text(button.label()).trim();
        if (label.startsWith("●") || label.startsWith("✔")) {
            return "minecraft:lime_dye";
        }
        if (label.startsWith("○") || label.startsWith("✖")) {
            return "minecraft:gray_dye";
        }
        // The setting's own name says most: for "section.some-key" the last part wins over the section.
        String lower = id.toLowerCase(java.util.Locale.ROOT);
        String leaf = lower.substring(lower.lastIndexOf('.') + 1);
        for (String candidate : new String[] {leaf, lower}) {
            for (String[] kw : KEYWORD_ICONS) {
                if (candidate.contains(kw[0])) {
                    return kw[1];
                }
            }
        }
        int colon = label.lastIndexOf(": ");
        if (colon > 0) {
            return label.substring(colon + 2).matches("-?\\d+([.,]\\d+)?") ? "minecraft:repeater" : "minecraft:writable_book";
        }
        return DEFAULT_ICON;
    }

    /** First word found in a button id or setting key picks the picture; the order matters. */
    private static final String[][] KEYWORD_ICONS = {
        {"perm", "minecraft:tripwire_hook"}, {"delivery", "minecraft:bell"}, {"profile", "minecraft:name_tag"}, {"propert", "minecraft:comparator"},
        {"relocate", "minecraft:compass"}, {"decimal", "minecraft:repeater"}, {"translat", "minecraft:writable_book"}, {"section", "minecraft:book"},
        {"version", "minecraft:book"},
        {"clear", "minecraft:lava_bucket"}, {"delete", "minecraft:lava_bucket"}, {"purge", "minecraft:tnt"}, {"wipe", "minecraft:lava_bucket"},
        {"remove", "minecraft:lava_bucket"}, {"reload", "minecraft:ender_eye"}, {"prune", "minecraft:shears"}, {"snapshot", "minecraft:bundle"},
        {"backup", "minecraft:bundle"}, {"rollback", "minecraft:bundle"}, {"permission", "minecraft:tripwire_hook"}, {"password", "minecraft:tripwire_hook"},
        {"code", "minecraft:tripwire_hook"}, {"pin", "minecraft:tripwire_hook"}, {"totp", "minecraft:tripwire_hook"}, {"secret", "minecraft:tripwire_hook"},
        {"timeout", "minecraft:clock"}, {"seconds", "minecraft:clock"}, {"delay", "minecraft:clock"}, {"cooldown", "minecraft:clock"},
        {"duration", "minecraft:clock"}, {"interval", "minecraft:clock"}, {"ticks", "minecraft:clock"}, {"minutes", "minecraft:clock"},
        {"hours", "minecraft:clock"}, {"days", "minecraft:clock"}, {"time", "minecraft:clock"}, {"date", "minecraft:clock"},
        {"ttl", "minecraft:clock"}, {"fade", "minecraft:clock"}, {"stay", "minecraft:clock"}, {"warmup", "minecraft:clock"},
        {"radius", "minecraft:compass"}, {"distance", "minecraft:compass"}, {"range", "minecraft:compass"}, {"color", "minecraft:cyan_dye"},
        {"colour", "minecraft:cyan_dye"}, {"theme", "minecraft:cyan_dye"}, {"sound", "minecraft:note_block"}, {"volume", "minecraft:note_block"},
        {"pitch", "minecraft:note_block"}, {"console", "minecraft:command_block"}, {"command", "minecraft:command_block"}, {"action", "minecraft:command_block"}, {"world", "minecraft:grass_block"},
        {"spawn", "minecraft:grass_block"}, {"border", "minecraft:grass_block"}, {"url", "minecraft:string"}, {"link", "minecraft:string"},
        {"repo", "minecraft:string"}, {"wiki", "minecraft:string"}, {"website", "minecraft:string"}, {"price", "minecraft:gold_nugget"},
        {"cost", "minecraft:gold_nugget"}, {"balance", "minecraft:gold_nugget"}, {"money", "minecraft:gold_nugget"}, {"currency", "minecraft:gold_nugget"},
        {"pay", "minecraft:gold_nugget"}, {"fee", "minecraft:gold_nugget"}, {"tax", "minecraft:gold_nugget"}, {"format", "minecraft:item_frame"},
        {"template", "minecraft:item_frame"}, {"symbol", "minecraft:item_frame"}, {"style", "minecraft:item_frame"}, {"width", "minecraft:item_frame"},
        {"line", "minecraft:oak_sign"}, {"title", "minecraft:oak_sign"}, {"header", "minecraft:oak_sign"}, {"footer", "minecraft:oak_sign"},
        {"sign", "minecraft:oak_sign"}, {"hover", "minecraft:oak_sign"}, {"message", "minecraft:writable_book"}, {"msg", "minecraft:writable_book"},
        {"motd", "minecraft:writable_book"}, {"text", "minecraft:writable_book"}, {"reason", "minecraft:writable_book"}, {"language", "minecraft:writable_book"}, {"choice", "minecraft:name_tag"},
        {"broadcast", "minecraft:writable_book"}, {"announce", "minecraft:writable_book"}, {"chat", "minecraft:writable_book"}, {"max", "minecraft:hopper"},
        {"limit", "minecraft:hopper"}, {"min", "minecraft:hopper"}, {"size", "minecraft:hopper"}, {"amount", "minecraft:hopper"},
        {"count", "minecraft:hopper"}, {"slots", "minecraft:hopper"}, {"keep", "minecraft:hopper"}, {"per-", "minecraft:hopper"},
        {"attempts", "minecraft:barrier"}, {"block", "minecraft:barrier"}, {"deny", "minecraft:barrier"}, {"disallow", "minecraft:barrier"},
        {"kick", "minecraft:leather_boots"}, {"mute", "minecraft:barrier"}, {"ban", "minecraft:mace"}, {"jail", "minecraft:iron_bars"},
        {"cell", "minecraft:iron_bars"}, {"kit", "minecraft:leather_chestplate"}, {"home", "minecraft:red_bed"}, {"warp", "minecraft:filled_map"},
        {"tp", "minecraft:ender_pearl"}, {"teleport", "minecraft:ender_pearl"}, {"back", "minecraft:ender_pearl"}, {"visit", "minecraft:ender_pearl"},
        {"request", "minecraft:ender_pearl"}, {"player", "minecraft:player_head"}, {"member", "minecraft:player_head"}, {"owner", "minecraft:player_head"},
        {"friend", "minecraft:player_head"}, {"name", "minecraft:name_tag"}, {"nick", "minecraft:name_tag"}, {"rename", "minecraft:name_tag"},
        {"prefix", "minecraft:name_tag"}, {"suffix", "minecraft:name_tag"}, {"group", "minecraft:name_tag"}, {"item", "minecraft:item_frame"},
        {"material", "minecraft:item_frame"}, {"enchant", "minecraft:enchanted_book"}, {"lore", "minecraft:book"}, {"model", "minecraft:armor_stand"},
        {"attribute", "minecraft:iron_chestplate"}, {"flag", "minecraft:white_banner"}, {"unbreakable", "minecraft:anvil"}, {"mail", "minecraft:feather"},
        {"send", "minecraft:feather"}, {"invite", "minecraft:feather"}, {"share", "minecraft:feather"}, {"help", "minecraft:knowledge_book"},
        {"guide", "minecraft:knowledge_book"}, {"index", "minecraft:knowledge_book"}, {"list", "minecraft:book"}, {"log", "minecraft:book"},
        {"page", "minecraft:book"}, {"status", "minecraft:spyglass"}, {"check", "minecraft:spyglass"}, {"preview", "minecraft:spyglass"},
        {"test", "minecraft:spyglass"}, {"diag", "minecraft:spyglass"}, {"info", "minecraft:spyglass"}, {"debug", "minecraft:spyglass"},
        {"seen", "minecraft:spyglass"}, {"stats", "minecraft:spyglass"}, {"thread", "minecraft:spyglass"}, {"bedrock", "minecraft:bedrock"},
        {"proxy", "minecraft:chain_command_block"}, {"premium", "minecraft:nether_star"}, {"verif", "minecraft:iron_chestplate"}, {"trust", "minecraft:iron_chestplate"},
        {"protect", "minecraft:iron_chestplate"}, {"secur", "minecraft:iron_chestplate"}, {"auth", "minecraft:iron_door"}, {"login", "minecraft:iron_door"},
        {"logout", "minecraft:oak_door"}, {"session", "minecraft:clock"}, {"register", "minecraft:iron_door"}, {"recover", "minecraft:tripwire_hook"},
        {"privacy", "minecraft:iron_chestplate"}, {"network", "minecraft:compass"}, {"view", "minecraft:spyglass"}, {"ip", "minecraft:iron_chestplate"}, {"discord", "minecraft:lead"}, {"connect", "minecraft:lead"},
        {"integrat", "minecraft:lead"}, {"update", "minecraft:recovery_compass"}, {"restart", "minecraft:redstone_block"}, {"stop", "minecraft:redstone_block"},
        {"shutdown", "minecraft:redstone_block"}, {"maintenance", "minecraft:iron_pickaxe"}, {"sidebar", "minecraft:oak_sign"}, {"tab", "minecraft:name_tag"},
        {"bar", "minecraft:oak_sign"}, {"holograms", "minecraft:armor_stand"}, {"icon", "minecraft:painting"}, {"preset", "minecraft:painting"},
        {"create", "minecraft:crafting_table"}, {"new", "minecraft:crafting_table"}, {"add", "minecraft:crafting_table"}, {"set", "minecraft:crafting_table"},
        {"edit", "minecraft:writable_book"}, {"confirm", "minecraft:lime_dye"}, {"cancel", "minecraft:red_dye"}, {"accept", "minecraft:lime_dye"},
        {"enable", "minecraft:glowstone_dust"}, {"toggle", "minecraft:glowstone_dust"}, {"level", "minecraft:experience_bottle"}, {"setting", "minecraft:comparator"},
        {"mode", "minecraft:repeater"}, {"type", "minecraft:repeater"}, {"default", "minecraft:repeater"}, {"priority", "minecraft:repeater"},
        {"value", "minecraft:repeater"}, {"number", "minecraft:repeater"}, {"percent", "minecraft:repeater"}, {"rate", "minecraft:repeater"},
        {"health", "minecraft:golden_apple"}, {"food", "minecraft:golden_apple"}, {"fly", "minecraft:feather"}, {"god", "minecraft:totem_of_undying"},
        {"vanish", "minecraft:glass_bottle"}, {"heal", "minecraft:golden_apple"}, {"feed", "minecraft:golden_apple"}, {"hat", "minecraft:leather_helmet"},
        {"social", "minecraft:writable_book"}, {"offer", "minecraft:chest"}, {"slot", "minecraft:chest"}, {"inventory", "minecraft:chest"},
        {"enderchest", "minecraft:ender_eye"}, {"server", "minecraft:redstone_block"}, {"economy", "minecraft:emerald"}, {"clan", "minecraft:white_banner"},
        {"ff", "minecraft:iron_sword"}, {"regroup", "minecraft:ender_pearl"}, {"leave", "minecraft:oak_door"}, {"description", "minecraft:book"},
        {"unique", "minecraft:nether_star"}, {"panic", "minecraft:tnt"}, {"shout", "minecraft:goat_horn"}, {"mention", "minecraft:bell"},
        {"channel", "minecraft:bell"}, {"notify", "minecraft:bell"}, {"alert", "minecraft:bell"}, {"welcome", "minecraft:bell"},
        {"join", "minecraft:oak_door"}, {"quit", "minecraft:oak_door"}, {"screen", "minecraft:oak_sign"}, {"data", "minecraft:bundle"},
        {"save", "minecraft:bundle"}, {"restore", "minecraft:bundle"}, {"take", "minecraft:bundle"}, {"public", "minecraft:grass_block"},
        {"private", "minecraft:tripwire_hook"}, {"afk", "minecraft:clock"}, {"chance", "minecraft:experience_bottle"}, {"xp", "minecraft:experience_bottle"},
        {"damage", "minecraft:iron_sword"}, {"burn", "minecraft:lava_bucket"}, {"pvp", "minecraft:iron_sword"}, {"gamemode", "minecraft:grass_block"},
        {"weather", "minecraft:water_bucket"}, {"kits", "minecraft:leather_chestplate"}, {"allow", "minecraft:lime_dye"}, {"fail", "minecraft:barrier"},
        {"unsafe", "minecraft:barrier"}, {"safe", "minecraft:iron_chestplate"}, {"online", "minecraft:spyglass"}, {"offline", "minecraft:glass_bottle"},
        {"local", "minecraft:compass"}, {"global", "minecraft:grass_block"},
    };

    static String roleFor(DialogButton button) {
        if (button.id().startsWith("section_")) {
            return "section";
        }
        return switch (button.id()) {
            case "prev", "prev_disabled" -> "prev";
            case "next", "next_disabled" -> "next";
            default -> BULK_IDS.contains(button.id()) ? "bulk" : DialogChrome.isDanger(button.id()) ? "danger" : "";
        };
    }

    private void send(
        Player player,
        Component title,
        List<String> body,
        List<DialogButton> buttons,
        @Nullable DialogButton exit,
        Map<String, String> properties,
        @Nullable Consumer<String> onInput,
        @Nullable Runnable replay
    ) {
        send(player, title, body, buttons, List.of(), exit, properties, onInput, replay);
    }

    private void send(
        Player player,
        Component title,
        List<String> body,
        List<DialogButton> buttons,
        List<LiveResult> results,
        @Nullable DialogButton exit,
        Map<String, String> properties,
        @Nullable Consumer<String> onInput,
        @Nullable Runnable replay
    ) {
        String existingMenuId = ACTIVE_MENUS.get(player.getUniqueId());
        String menuId;
        String payloadType;
        if (existingMenuId != null) {
            menuId = existingMenuId;
            payloadType = "update";
        } else {
            menuId = "nx-" + MENU_IDS.incrementAndGet();
            ACTIVE_MENUS.put(player.getUniqueId(), menuId);
            payloadType = "open";
        }

        Map<String, DialogButton> actions = new LinkedHashMap<>();
        List<Map<String, Object>> items = new ArrayList<>();
        int slot = 0;
        for (DialogButton button : DialogChrome.arrange(DialogChrome.withoutIdlePaging(buttons))) {
            if (slot >= MAX_ITEMS) {
                break;
            }
            String actionId = "a" + slot;
            actions.put(actionId, button);
            items.add(item(button, slot, actionId));
            slot++;
        }
        List<Map<String, Object>> live = new ArrayList<>();
        int hidden = slot;
        for (LiveResult result : results) {
            String actionId = "a" + hidden;
            actions.put(actionId, result.button());
            Map<String, Object> item = item(result.button(), hidden, actionId);
            item.remove("label");
            item.remove("tooltip");
            item.put("properties", Map.of("live", result.haystack()));
            live.add(item);
            hidden++;
        }
        items.addAll(live);
        int rows = Math.max(1, Math.min(6, (slot + COLUMNS - 1) / COLUMNS));
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("menuId", menuId);
        model.put("title", text(title));
        model.put("body", body);
        model.put("rows", rows);
        model.put("items", items);
        model.put("backActionId", EXIT_ACTION);
        if (plugin.translator() != null) {
            model.put("vanillaLabel", plugin.translator().get(dev.zellys.nexus.common.translation.TranslationKey.DIALOG_VANILLA_MENU));
        }
        if (exit != null) {
            model.put("backLabel", text(exit.label()));
            model.put("backTooltip", exit.tooltip() == null ? "" : text(exit.tooltip()));
        }
        if (properties != null && !properties.isEmpty()) {
            model.put("properties", properties);
        }
        PENDING.put(player.getUniqueId(), new Pending(menuId, actions, exit, onInput, payloadSender, replay));
        String json = GSON.toJson(model);
        if (json.length() > MAX_PAYLOAD && !live.isEmpty()) {
            // Too many settings to explain each one: first without explanations, then search on submit only.
            live.forEach(item -> item.remove("lore"));
            json = GSON.toJson(model);
            if (json.length() > MAX_PAYLOAD) {
                items.removeAll(live);
                model.remove("properties");
                model.put("properties", withoutLive(properties));
                json = GSON.toJson(model);
            }
        }
        payloadSender.send(player, payloadType, json);
    }

    private static Map<String, String> withoutLive(Map<String, String> properties) {
        Map<String, String> plain = new LinkedHashMap<>(properties);
        plain.keySet().removeIf(key -> key.startsWith("live"));
        return plain;
    }

    private static Map<String, Object> item(DialogButton button, int slot, String actionId) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("slot", slot);
        item.put("id", iconFor(button));
        String role = roleFor(button);
        Map<String, String> itemProps = new LinkedHashMap<>();
        if (!role.isEmpty()) {
            itemProps.put("role", role);
        }
        if (button.id().endsWith("_disabled")) {
            itemProps.put("disabled", "true");
        }
        if (!itemProps.isEmpty()) {
            item.put("properties", itemProps);
        }
        // Section-sign colours survive in the mod's literal text, so value previews keep their colour (G21).
        String styled = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection()
                .serialize(button.label());
        item.put("title", styled);
        item.put("label", styled);
        item.put("tooltip", button.tooltip() == null ? "" : text(button.tooltip()));
        item.put("lore", button.tooltip() == null ? List.of() : List.of(text(button.tooltip())));
        item.put("count", 1);
        item.put("actionId", actionId);
        return item;
    }

    private static Map<String, String> inputProperties(DialogTextField field) {
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("inputKey", field.key());
        properties.put("inputLabel", text(field.label()));
        properties.put("inputInitialValue", field.initialValue());
        properties.put("inputConfirmLabel", field.confirmLabel());
        properties.put("inputMaxLength", String.valueOf(field.maxLength()));
        if (field.lines() > 1) {
            properties.put("inputLines", String.valueOf(field.lines()));
        }
        return properties;
    }

    private static List<String> bodyLines(List<DialogBodyEntry> body) {
        List<String> lines = new ArrayList<>();
        for (DialogBodyEntry entry : body) {
            if (entry.text() != null) {
                lines.add(text(entry.text()));
            }
        }
        return lines;
    }

    private static List<String> plain(List<Component> components) {
        List<String> lines = new ArrayList<>();
        for (Component component : components) {
            lines.add(text(component));
        }
        return lines;
    }

    private static String text(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private record Refresh(Pending shown, Runnable redraw) {
    }

    private record Pending(
        String menuId,
        Map<String, DialogButton> actions,
        @Nullable DialogButton exit,
        @Nullable Consumer<String> onInput,
        PayloadSender sender,
        @Nullable Runnable replay,
        @Nullable List<DialogFormField> fields,
        @Nullable Consumer<DialogFormValues> onForm
    ) {
        Pending(String menuId, Map<String, DialogButton> actions, @Nullable DialogButton exit, @Nullable Consumer<String> onInput,
                PayloadSender sender, @Nullable Runnable replay) {
            this(menuId, actions, exit, onInput, sender, replay, null, null);
        }
    }
}
