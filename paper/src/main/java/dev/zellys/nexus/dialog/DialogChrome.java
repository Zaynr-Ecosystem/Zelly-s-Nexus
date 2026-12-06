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
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DialogChrome {
    public static final String SETTINGS_ID = "module_settings";
    public static final String SETTINGS_PERMISSION = "zn.admin";
    private static final String SEPARATOR = " > ";

    private DialogChrome() {}

    public static @NotNull DialogBodyEntry breadcrumb(@NotNull Translator t, @NotNull TranslationKey... path) {
        StringBuilder line = new StringBuilder(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_HOME)));
        for (TranslationKey key : path) {
            line.append(SEPARATOR).append(NexusDialogStyles.stripColor(t.get(key)));
        }
        return DialogBodyEntry.text(Component.text(line.toString(), NexusDialogStyles.DARK_GRAY));
    }

    public static @NotNull DialogBodyEntry icon(@NotNull Material icon, @NotNull String description) {
        return DialogBodyEntry.icon(icon, Component.text(NexusDialogStyles.stripColor(description), NexusDialogStyles.SOFT_GRAY));
    }

    public static @NotNull List<DialogBodyEntry> framed(@NotNull Translator t, @NotNull TranslationKey crumb, @NotNull Material icon, @NotNull List<DialogBodyEntry> body) {
        List<DialogBodyEntry> all = new ArrayList<>();
        all.add(breadcrumb(t, crumb));
        for (int i = 0; i < body.size(); i++) {
            DialogBodyEntry entry = body.get(i);
            all.add(i == 0 && entry.icon() == null && entry.item() == null && entry.text() != null
                ? DialogBodyEntry.icon(icon, entry.text())
                : entry);
        }
        return all;
    }

    private static final java.util.Set<String> DANGER_WORDS = java.util.Set.of(
        "delete", "abandon", "purge", "remove", "clear", "disband", "reset", "unclaim", "wipe");

    /** True for buttons that destroy or discard data; they go last and render as danger. */
    public static boolean isDanger(@NotNull String id) {
        String lower = id.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("section_") || lower.equals("reset_defaults")) {
            return false;
        }
        for (String word : DANGER_WORDS) {
            if (lower.contains(word)) {
                return !lower.endsWith("_disabled");
            }
        }
        return false;
    }

    public static boolean isNav(@NotNull String id) {
        return id.equals("prev") || id.equals("next") || id.equals("prev_disabled") || id.equals("next_disabled");
    }

    /** Bulk actions: always rendered first, in their own row(s), visually apart from the options. */
    public static final java.util.Set<String> BULK_IDS = java.util.Set.of(
        "config_recent", "form_edit", "apply_recommended", "toggle_all", "toggle_module_enabled", "reset_defaults", "toggle_module_bools", "cat_core",
        "screen_links", "screen_date", "screen_preview_all", "kit_create");
    /** Inactive grid filler: keeps groups and the footer on their own rows in vanilla dialogs. */
    public static final String SPACER_ID = "spacer";
    /** The section title of the bulk actions: it stays above them. */
    static final String BULK_HEADING_ID = "section_actions";

    public static boolean isSection(@NotNull String id) {
        return id.startsWith("section_");
    }

    /** Prev/Next placeholders and spacers: rendered grey, with no action. */
    public static boolean isInactive(@NotNull String id) {
        return SPACER_ID.equals(id) || id.equals("prev_disabled") || id.equals("next_disabled");
    }

    /**
     * The one screen layout: header is the body; then bulk actions, the items
     * (section markers keep their place), module settings, destructive actions, and the
     * footer Prev, Next last (there is no Home: the exit is Back or Close). Every bridge (vanilla, Bedrock, mod) starts from this order.
     */
    public static @NotNull List<DialogButton> arrange(@NotNull List<DialogButton> actions) {
        List<DialogButton> bulk = new ArrayList<>();
        List<DialogButton> normal = new ArrayList<>();
        List<DialogButton> settings = new ArrayList<>();
        List<DialogButton> danger = new ArrayList<>();
        DialogButton prev = null;
        DialogButton next = null;
        DialogButton bulkHeading = null;
        for (DialogButton b : actions) {
            String id = b.id();
            if (id.startsWith("prev")) {
                prev = b;
            } else if (id.startsWith("next")) {
                next = b;
            } else if (BULK_HEADING_ID.equals(id)) {
                bulkHeading = b;
            } else if (BULK_IDS.contains(id)) {
                bulk.add(b);
            } else if (isDanger(id)) {
                danger.add(b);
            } else if (SETTINGS_ID.equals(id)) {
                settings.add(b);
            } else {
                normal.add(b);
            }
        }
        List<DialogButton> out = new ArrayList<>();
        if (bulkHeading != null) out.add(bulkHeading);
        out.addAll(bulk);
        out.addAll(normal);
        out.addAll(settings);
        out.addAll(danger);
        if (prev != null) out.add(prev);
        if (next != null) out.add(next);
        return out;
    }

    public static boolean isPageNav(@NotNull String id) {
        return id.startsWith("prev") || id.startsWith("next");
    }

    /** Columns of a paged vanilla screen: Prev | Back or Close | Next in one fixed row. */
    public static final int PAGED_COLUMNS = 3;

    /** Vanilla multi-action grid plus its out-of-grid bottom button and the column count to use. */
    public record VanillaLayout(@NotNull List<DialogButton> grid, @Nullable DialogButton bottom, int columns) {
    }

    private static DialogButton filler() {
        return new DialogButton(SPACER_ID, net.kyori.adventure.text.Component.empty(), null, null);
    }

    /**
     * Items per page for a paged screen that also shows {@code fixed} other buttons: at least {@code wanted}, and
     * enough to complete the last row, so only the last page may end short.
     */
    public static int fullRows(int wanted, int fixed) {
        return wanted + Math.floorMod(-(fixed + wanted), PAGED_COLUMNS);
    }

    /** A screen without pages and with this many buttons or fewer is a single column. */
    private static final int SINGLE_COLUMN_BUTTONS = 3;

    /** The actions without greyed Prev/Next placeholders when the screen has no other page. */
    public static @NotNull List<DialogButton> withoutIdlePaging(@NotNull List<DialogButton> actions) {
        boolean paged = actions.stream().anyMatch(b -> b.id().equals("prev") || b.id().equals("next"));
        return paged ? actions : actions.stream().filter(b -> !isPageNav(b.id())).toList();
    }

    public static @NotNull VanillaLayout vanillaLayout(@NotNull List<DialogButton> actions, @Nullable DialogButton exit, int columns) {
        return vanillaLayout(actions, exit, columns, null);
    }

    /**
     * Vanilla dialogs cannot draw headings between buttons, so section markers are dropped.
     * Without pages: one block of one column (few buttons) or two, and the exit (Back or Close) at the bottom.
     * Paged: 3 columns and one last row Prev | exit | Next (greyed when there is no page). Blank buttons only complete the row above the footer, so that it stays a row.
     * {@code lead} is an extra first button, such as Search.
     */
    public static @NotNull VanillaLayout vanillaLayout(@NotNull List<DialogButton> actions, @Nullable DialogButton exit,
            int columns, @Nullable DialogButton lead) {
        List<DialogButton> grid = new ArrayList<>();
        if (lead != null) {
            grid.add(lead);
        }
        DialogButton prev = null;
        DialogButton next = null;
        for (DialogButton b : arrange(withoutIdlePaging(actions))) {
            String id = b.id();
            if (id.startsWith("prev")) {
                prev = b;
            } else if (id.startsWith("next")) {
                next = b;
            } else if (!isSection(id)) {
                grid.add(b);
            }
        }
        if (prev == null && next == null) {
            // Footer rule (owner 2026-12-02): the exit is Back on a screen opened from another screen, Close on a top-level one.
            int fitted = grid.size() <= SINGLE_COLUMN_BUTTONS ? 1 : Math.max(1, Math.min(2, columns));
            return new VanillaLayout(grid, exit, fitted);
        }
        while (grid.size() % PAGED_COLUMNS != 0) {
            grid.add(filler());
        }
        grid.add(prev != null ? prev : filler());
        grid.add(exit != null ? exit : filler());
        grid.add(next != null ? next : filler());
        return new VanillaLayout(grid, null, PAGED_COLUMNS);
    }

    public static @NotNull List<DialogButton> withSettings(@NotNull ZellysNexus plugin, @NotNull org.bukkit.entity.Player player,
                                                         @NotNull String module, @NotNull List<DialogButton> actions,
                                                         @NotNull Runnable reopen) {
        if (!player.hasPermission(SETTINGS_PERMISSION)) {
            return actions;
        }
        Translator t = plugin.translator();
        List<DialogButton> all = new ArrayList<>(actions);
        all.add(new DialogButton(
            SETTINGS_ID,
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_MODULE_SETTINGS)), NexusDialogStyles.PASTEL_GOLD),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_MODULE_SETTINGS_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                DialogNavigation.cameFrom(p, "module:" + module, reopen);
                ConfigEditorDialog.showModule(plugin, p, module, DialogOrigin.ROOT_MENU);
            }
        ));
        return all;
    }
}
