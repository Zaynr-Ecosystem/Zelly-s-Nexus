/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class TabListener implements Listener {
    private final TabService service;
    private final Set<UUID> disabled;

    TabListener(TabService service, Set<UUID> disabled) {
        this.service = service;
        this.disabled = disabled;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!disabled.contains(event.getPlayer().getUniqueId())) {
            service.apply(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.remove(event.getPlayer());
    }
}

final class TabSubcommand implements SubcommandHandler {
    static final String RELOAD_PERMISSION = "zn.admin.reload";
    private final ZellysNexus plugin;
    private final TabService service;
    private final Set<UUID> disabled;

    TabSubcommand(ZellysNexus plugin, TabService service, Set<UUID> disabled) {
        this.plugin = plugin;
        this.service = service;
        this.disabled = disabled;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (!(source.getSender() instanceof org.bukkit.entity.Player player)) {
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.TabDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                return;
            }
            TabMenu.show(translator, plugin, disabled, player);
            return;
        }
        String sub = args[0].toLowerCase();
        switch (sub) {
            case "info":
                int teams = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeams().size();
                int online = plugin.getServer().getOnlinePlayers().size();
                player.sendMessage(Messages.of(translator, TranslationKey.TAB_INFO, String.valueOf(teams), String.valueOf(online)));
                break;
            case "reload":
                if (!player.hasPermission(RELOAD_PERMISSION)) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                service.clear();
                for (org.bukkit.entity.Player p : plugin.getServer().getOnlinePlayers()) {
                    if (!disabled.contains(p.getUniqueId())) {
                        ThreadRouter.owner(plugin, p, () -> service.apply(p));
                    }
                }
                player.sendMessage(Messages.of(translator, TranslationKey.TAB_RELOADED));
                break;
            case "toggle":
                if (disabled.contains(player.getUniqueId())) {
                    disabled.remove(player.getUniqueId());
                    service.apply(player);
                    player.sendMessage(Messages.of(translator, TranslationKey.TAB_TOGGLE_ON));
                } else {
                    disabled.add(player.getUniqueId());
                    service.remove(player);
                    player.sendMessage(Messages.of(translator, TranslationKey.TAB_TOGGLE_OFF));
                }
                break;
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.TAB_USAGE));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> visible = source.getSender().hasPermission(RELOAD_PERMISSION)
                    ? List.of("menu", "info", "reload", "toggle")
                    : List.of("menu", "info", "toggle");
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        return List.of();
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}

public final class TabModule {
    private TabModule() {
    }

    public static TabService enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, dev.zellys.nexus.config.NexusConfig.TabSettings settings) {
        TabService service = new TabService(plugin, plugin.getDescription().getVersion(), settings);
        Set<UUID> disabled = new HashSet<>();
        plugin.registerEvents("tab", new TabListener(service, disabled));
        plugin.onReload(() -> {
            for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                if (!disabled.contains(player.getUniqueId())) {
                    service.apply(player);
                }
            }
        });
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            if (!disabled.contains(player.getUniqueId())) {
                ThreadRouter.owner(plugin, player, () -> service.apply(player));
            }
        }
        if (znCommand != null) {
            TabSubcommand cmd = new TabSubcommand(plugin, service, disabled);
            znCommand.registerHandler("tab", "t", cmd);
            znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry(
                    "tab",
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_TAB,
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_TAB_TIP,
                    dev.zellys.nexus.common.dialog.DialogPalette.SOFT_BLUE,
                    cmd::canUse,
                    80,
                    (player, back) -> TabMenu.show(plugin.translator(), plugin, disabled, player, back)
            ));
        }
        plugin.permission(TabSubcommand.RELOAD_PERMISSION, org.bukkit.permissions.PermissionDefault.OP);
        return service;
    }
}
