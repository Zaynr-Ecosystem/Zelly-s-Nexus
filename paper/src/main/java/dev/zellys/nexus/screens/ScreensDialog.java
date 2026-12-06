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
package dev.zellys.nexus.screens;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.AdminMenuDialog;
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
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** Admin hub &gt; Disconnect Screens: the list, one page per screen, its editor, preview and links. */
public final class ScreensDialog {
    private static final int EDITOR_WIDTH = 300;

    private ScreensDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        ScreensService screens = plugin.screens();
        ScreenSettings settings = screens.settings();
        Consumer<Player> again = p -> show(plugin, p, origin);

        List<DialogButton> actions = new ArrayList<>();
        actions.add(button(t, "screen_links", TranslationKey.MENU_SCREENS_LINKS, TranslationKey.MENU_SCREENS_LINKS_TIP,
                NexusDialogStyles.SOFT_BLUE, p -> showLinks(plugin, p, origin)));
        actions.add(new DialogButton("screen_date",
                text(t.get(TranslationKey.MENU_SCREENS_DATE_FORMAT), NexusDialogStyles.SOFT_BLUE),
                text(t.get(TranslationKey.MENU_SCREENS_DATE_FORMAT_TIP, settings.dateFormat()), NexusDialogStyles.DARK_GRAY),
                p -> editDate(plugin, p, origin)));
        actions.add(button(t, "screen_preview_all", TranslationKey.MENU_SCREENS_PREVIEW_ALL,
                TranslationKey.MENU_SCREENS_PREVIEW_ALL_TIP, NexusDialogStyles.PASTEL_MINT,
                p -> showPage(plugin, p, 0, origin)));
        for (ScreenKind kind : ScreenKind.values()) {
            boolean custom = screens.isCustom(kind);
            String status = t.get(custom ? TranslationKey.SCREENS_CUSTOM : TranslationKey.SCREENS_DEFAULT);
            actions.add(new DialogButton("screen_kind_" + kind.id(),
                    text(t.get(kind.title()) + ": " + status, custom ? NexusDialogStyles.PASTEL_GOLD : NexusDialogStyles.SOFT_GRAY),
                    screens.preview(kind, player.getName()),
                    p -> showScreen(plugin, p, kind, origin)));
        }
        boolean cb = plugin.config() != null && plugin.config().colorblindDefault();
        actions.add(new DialogButton("screen_enabled",
                NexusDialogStyles.toggleButtonLabel(t.get(TranslationKey.MENU_SCREENS_ENABLED), settings.enabled(), cb),
                text(t.get(TranslationKey.MENU_SCREENS_ENABLED_TIP), NexusDialogStyles.DARK_GRAY),
                guarded(plugin, p -> {
                    screens.setEnabled(!settings.enabled());
                    again.accept(p);
                })));
        actions.add(new DialogButton("screen_maintenance",
                NexusDialogStyles.toggleButtonLabel(t.get(TranslationKey.MENU_SCREENS_MAINTENANCE), settings.maintenanceMode(), cb),
                text(t.get(TranslationKey.MENU_SCREENS_MAINTENANCE_TIP), NexusDialogStyles.DARK_GRAY),
                guarded(plugin, p -> {
                    screens.setMaintenanceMode(!settings.maintenanceMode());
                    again.accept(p);
                })));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, p -> {
            if (origin == DialogOrigin.NONE) {
                bridge.closeDialog(p);
            } else {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            }
        });
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_SCREENS_TITLE)),
                DialogChrome.framed(t, TranslationKey.MENU_SCREENS_TITLE, Material.OAK_SIGN,
                        List.of(line(t.get(TranslationKey.MENU_SCREENS_INTRO)))),
                actions, exit, 2);
    }

    static void showScreen(ZellysNexus plugin, Player player, ScreenKind kind, DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        ScreensService screens = plugin.screens();
        String name = t.get(kind.title());
        boolean custom = screens.isCustom(kind);

        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.icon(kind.icon(), text(t.get(TranslationKey.MENU_SCREENS_STATUS,
                t.get(custom ? TranslationKey.SCREENS_CUSTOM : TranslationKey.SCREENS_DEFAULT)), NexusDialogStyles.SOFT_GRAY)));
        for (String raw : screens.renderer().template(kind).split("\n")) {
            body.add(line(raw));
        }
        List<DialogButton> actions = new ArrayList<>();
        actions.add(button(t, "screen_edit", TranslationKey.MENU_SCREENS_EDIT, TranslationKey.MENU_SCREENS_EDIT_TIP,
                NexusDialogStyles.PASTEL_GOLD, p -> showEditor(plugin, p, kind, origin)));
        actions.add(button(t, "screen_preview", TranslationKey.MENU_SCREENS_PREVIEW, TranslationKey.MENU_SCREENS_PREVIEW_TIP,
                NexusDialogStyles.PASTEL_MINT, p -> showPreview(plugin, p, kind, origin)));
        if (custom) {
            actions.add(button(t, "screen_reset", TranslationKey.MENU_SCREENS_RESET, TranslationKey.MENU_SCREENS_RESET_TIP,
                    NexusDialogStyles.PASTEL_CORAL, p -> confirmReset(plugin, p, kind, origin)));
        }
        bridge.showMultiAction(player, title(name), body, actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> show(plugin, p, origin)), 1);
    }

    public static void showEditor(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull ScreenKind kind,
            @NotNull DialogOrigin origin) {
        editor(plugin, player, kind, origin, plugin.screens().renderer().template(kind));
    }

    private static void editor(ZellysNexus plugin, Player player, ScreenKind kind, DialogOrigin origin, String initial) {
        Translator t = plugin.translator();
        String name = t.get(kind.title());
        DialogTextField field = new DialogTextField("screen_text",
                Component.text(t.get(TranslationKey.MENU_SCREENS_FIELD)), initial,
                // A hand-edited config may be longer than the limit; the input must still hold it.
                Math.max(ScreensService.MAX_LENGTH, initial.length()), EDITOR_WIDTH,
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SAVE)),
                ScreensService.MAX_LINES);
        input(plugin, player, name, t.get(TranslationKey.SCREENS_PLACEHOLDERS_HELP), field, entered -> {
            if (entered.isBlank()) {
                confirmReset(plugin, player, kind, origin);
            } else if (plugin.screens().setTemplate(kind, entered)) {
                tell(plugin, player, TranslationKey.SCREENS_SAVED, name);
                showScreen(plugin, player, kind, origin);
            } else {
                tell(plugin, player, TranslationKey.SCREENS_TOO_LONG, ScreensService.MAX_LINES, ScreensService.MAX_LENGTH);
                editor(plugin, player, kind, origin, entered);
            }
        }, p -> showScreen(plugin, p, kind, origin));
    }

    public static void showPreview(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull ScreenKind kind,
            @NotNull DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        bridge.showMultiAction(player, title(t.get(TranslationKey.SCREENS_PREVIEW_TITLE, t.get(kind.title()))),
                List.of(DialogBodyEntry.text(plugin.screens().preview(kind, player.getName()))),
                List.of(button(t, "screen_edit", TranslationKey.MENU_SCREENS_EDIT, TranslationKey.MENU_SCREENS_EDIT_TIP,
                        NexusDialogStyles.PASTEL_GOLD, p -> showEditor(plugin, p, kind, origin))),
                DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> showScreen(plugin, p, kind, origin)), 1);
    }

    /** "Preview all": one screen per page with the fixed Prev | Home | Next footer. */
    private static void showPage(ZellysNexus plugin, Player player, int page, DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        ScreenKind[] kinds = ScreenKind.values();
        ScreenKind kind = kinds[page];
        List<DialogButton> actions = new ArrayList<>();
        actions.add(pageButton(t, "prev", TranslationKey.DIALOG_PREVIOUS, page > 0,
                p -> showPage(plugin, p, page - 1, origin)));
        actions.add(pageButton(t, "next", TranslationKey.DIALOG_NEXT, page < kinds.length - 1,
                p -> showPage(plugin, p, page + 1, origin)));
        bridge.showMultiAction(player, title(t.get(TranslationKey.SCREENS_PREVIEW_TITLE, t.get(kind.title()))),
                List.of(DialogBodyEntry.text(plugin.screens().preview(kind, player.getName()))),
                actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> {
                    if (page > 0) {
                        showPage(plugin, p, page - 1, origin);
                    } else {
                        show(plugin, p, origin);
                    }
                }), 3);
    }

    private static void confirmReset(ZellysNexus plugin, Player player, ScreenKind kind, DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        String name = t.get(kind.title());
        bridge.showConfirmation(player, title(t.get(TranslationKey.MENU_SCREENS_RESET)),
                List.of(text(t.get(TranslationKey.SCREENS_RESET_CONFIRM, name), NexusDialogStyles.SOFT_GRAY)),
                new DialogButton("confirm_yes", text(t.get(TranslationKey.DIALOG_CONFIRM_YES), NexusDialogStyles.PASTEL_CORAL), null,
                        guarded(plugin, p -> {
                            plugin.screens().reset(kind);
                            tell(plugin, p, TranslationKey.SCREENS_RESET, name);
                            showScreen(plugin, p, kind, origin);
                        })),
                new DialogButton("confirm_no", text(t.get(TranslationKey.DIALOG_CONFIRM_NO), NexusDialogStyles.SOFT_GRAY), null,
                        p -> showScreen(plugin, p, kind, origin)));
    }

    private static void showLinks(ZellysNexus plugin, Player player, DialogOrigin origin) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        Translator t = plugin.translator();
        List<DialogButton> actions = new ArrayList<>();
        for (String link : ScreenSettings.LINKS) {
            String url = plugin.screens().settings().link(link);
            String shown = url.isBlank() ? t.get(TranslationKey.MENU_SCREENS_LINK_EMPTY) : url;
            String label = t.get(linkName(link));
            actions.add(new DialogButton("screen_link_" + link,
                    text(label + ": " + shown, url.isBlank() ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.PASTEL_GOLD),
                    text(t.get(TranslationKey.MENU_SCREENS_LINK_TIP, shown), NexusDialogStyles.DARK_GRAY),
                    p -> editLink(plugin, p, link, origin)));
        }
        bridge.showMultiAction(player, title(t.get(TranslationKey.MENU_SCREENS_LINKS)),
                List.of(line(t.get(TranslationKey.MENU_SCREENS_LINKS_TIP))), actions,
                DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> show(plugin, p, origin)), 1);
    }

    private static void editLink(ZellysNexus plugin, Player player, String link, DialogOrigin origin) {
        Translator t = plugin.translator();
        String url = plugin.screens().settings().link(link);
        String name = t.get(linkName(link));
        DialogTextField field = new DialogTextField("screen_link", Component.text(name), url, 256,
                EDITOR_WIDTH, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SAVE)));
        input(plugin, player, name, t.get(TranslationKey.MENU_SCREENS_LINK_TIP,
                url.isBlank() ? t.get(TranslationKey.MENU_SCREENS_LINK_EMPTY) : url), field, entered -> {
            plugin.screens().setLink(link, entered);
            showLinks(plugin, player, origin);
        }, p -> showLinks(plugin, p, origin));
    }

    private static void editDate(ZellysNexus plugin, Player player, DialogOrigin origin) {
        Translator t = plugin.translator();
        String current = plugin.screens().settings().dateFormat();
        String name = t.get(TranslationKey.MENU_SCREENS_DATE_FORMAT);
        DialogTextField field = new DialogTextField("screen_date", Component.text(name), current, 64,
                EDITOR_WIDTH, NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_SAVE)));
        input(plugin, player, name, t.get(TranslationKey.MENU_SCREENS_DATE_FORMAT_TIP, current), field, entered -> {
            if (plugin.screens().setDateFormat(entered.strip())) {
                show(plugin, player, origin);
            } else {
                tell(plugin, player, TranslationKey.SCREENS_DATE_INVALID, entered);
                editDate(plugin, player, origin);
            }
        }, p -> show(plugin, p, origin));
    }

    private static void input(ZellysNexus plugin, Player player, String heading, String help, DialogTextField field,
            Consumer<String> onSubmit, Consumer<Player> onBack) {
        DialogBridge bridge = bridge(plugin, player);
        if (bridge == null) {
            return;
        }
        bridge.showValueInput(player, title(heading), List.of(line(help)), field, entered -> {
            if (allowed(plugin, player)) {
                onSubmit.accept(entered);
            }
        }, DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, onBack::accept));
    }

    private static TranslationKey linkName(String link) {
        return switch (link) {
            case "help" -> TranslationKey.MENU_SCREENS_LINK_HELP;
            case "appeal" -> TranslationKey.MENU_SCREENS_LINK_APPEAL;
            case "store" -> TranslationKey.MENU_SCREENS_LINK_STORE;
            default -> TranslationKey.MENU_SCREENS_LINK_DISCORD;
        };
    }

    private static DialogBridge bridge(ZellysNexus plugin, Player player) {
        if (!allowed(plugin, player)) {
            return null;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
        }
        return bridge;
    }

    private static boolean allowed(ZellysNexus plugin, Player player) {
        if (player.hasPermission(ScreensService.PERMISSION)) {
            return true;
        }
        tell(plugin, player, TranslationKey.CMD_NO_PERMISSION);
        return false;
    }

    private static DialogButton.DialogClickHandler guarded(ZellysNexus plugin, Consumer<Player> action) {
        return p -> {
            if (allowed(plugin, p)) {
                action.accept(p);
            }
        };
    }

    private static void tell(ZellysNexus plugin, Player player, TranslationKey key, Object... args) {
        Messages.send(player, plugin.translator(), key, args);
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor color,
            Consumer<Player> action) {
        return new DialogButton(id, text(t.get(label), color), text(t.get(tip), NexusDialogStyles.DARK_GRAY), action::accept);
    }

    private static DialogButton pageButton(Translator t, String id, TranslationKey label, boolean active,
            Consumer<Player> action) {
        return new DialogButton(active ? id : id + "_disabled",
                text(t.get(label), active ? NexusDialogStyles.SOFT_GRAY : NexusDialogStyles.DARK_GRAY),
                Component.empty(), action::accept);
    }

    private static Component text(String value, TextColor color) {
        return Component.text(NexusDialogStyles.stripColor(value), color);
    }

    private static Component title(String value) {
        return text(value, NexusDialogStyles.PASTEL_GOLD).decorate(TextDecoration.BOLD);
    }

    /** Literal text: templates show their tags and & codes as typed. */
    private static DialogBodyEntry line(String value) {
        return DialogBodyEntry.text(Component.text(value, NexusDialogStyles.SOFT_GRAY));
    }
}
