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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class IntegrationsModule {
    private IntegrationsModule() {
    }

    public static long enable(ZellysNexus plugin) {
        return enable(plugin, plugin.znCommand());
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand) {
        long start = System.nanoTime();
        LuckPermsHook.init(plugin);
        DiscordRelay.enable(plugin);
        plugin.permission(IntegrationsSubcommand.PERMISSION, org.bukkit.permissions.PermissionDefault.OP);
        if (znCommand != null) {
            IntegrationsSubcommand cmd = new IntegrationsSubcommand(plugin);
            znCommand.registerHandler("integrations", null, cmd);
        }
        return (System.nanoTime() - start) / 1_000_000;
    }
}

final class IntegrationsSubcommand implements SubcommandHandler {
    static final String PERMISSION = "zn.admin.integrations";
    private final ZellysNexus plugin;

    IntegrationsSubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }
        if (!player.hasPermission(PERMISSION)) {
            Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.IntegrationsDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                return;
            }
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "perms":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.INT_USAGE);
                    return;
                }
                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE, args[1]);
                    return;
                }
                if (LuckPermsHook.isAvailable()) {
                    String group = LuckPermsHook.getPrimaryGroup(target);
                    String prefix = LuckPermsHook.getPrefix(target);
                    Messages.send(player, translator, TranslationKey.INT_PERMS_INFO, target.getName(), group, prefix, "");
                } else {
                    Messages.send(player, translator, TranslationKey.INT_PERMS_UNAVAILABLE);
                }
                break;
            case "bedrock":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.INT_USAGE);
                    return;
                }
                Player targetBedrock = plugin.getServer().getPlayer(args[1]);
                if (targetBedrock == null) {
                    Messages.send(player, translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE, args[1]);
                    return;
                }
                try {
                    Class<?> floodgateApiClass = Class.forName(ReflectionRegistry.FLOODGATE_API);
                    Object api = floodgateApiClass.getMethod("getInstance").invoke(null);
                    boolean isBedrock = (boolean) PublicReflect.method(api.getClass(), "isFloodgatePlayer", java.util.UUID.class).invoke(api, targetBedrock.getUniqueId());
                    if (isBedrock) {
                        Messages.send(player, translator, TranslationKey.INT_BEDROCK_YES, targetBedrock.getName());
                    } else {
                        Messages.send(player, translator, TranslationKey.INT_BEDROCK_NO, targetBedrock.getName());
                    }
                } catch (Exception | NoClassDefFoundError e) {
                    Messages.send(player, translator, TranslationKey.INT_BEDROCK_UNAVAILABLE);
                }
                break;
            case "discord": {
                Boolean wanted = args.length >= 2 ? dev.zellys.nexus.config.ModuleFlags.parse(args[1]) : null;
                if (args.length >= 2 && wanted == null) {
                    Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn integrations discord [on|off]");
                    break;
                }
                if (wanted != null && !dev.zellys.nexus.config.ModuleFlags.set(plugin, "integrations", "discordsrv.enabled", wanted)) {
                    Messages.send(player, translator, TranslationKey.CMD_CONFIG_SAVE_FAILED);
                    break;
                }
                boolean on = dev.zellys.nexus.config.ModuleFlags.get(plugin, "integrations", "discordsrv.enabled", false);
                Messages.send(player, translator, TranslationKey.INT_DISCORD_STATUS,
                    translator.get(on ? TranslationKey.STATUS_ON : TranslationKey.STATUS_OFF),
                    translator.get(hasPlugin("DiscordSRV") ? TranslationKey.STATUS_FOUND : TranslationKey.STATUS_NOT_FOUND));
                break;
            }
            case "status":
                Messages.send(player, translator, TranslationKey.INT_STATUS_HEADER);
                reportStatus(player, translator, "LuckPerms", LuckPermsHook.isAvailable() || hasPlugin("LuckPerms"));
                reportStatus(player, translator, "Floodgate", hasPlugin("floodgate") || hasPlugin("Floodgate"));
                reportStatus(player, translator, "PlaceholderAPI", hasPlugin("PlaceholderAPI"));
                reportStatus(player, translator, "ZellysGuard", hasPlugin("ZellysGuard"));
                reportStatus(player, translator, "Multiverse-Core", hasPlugin("Multiverse-Core"));
                reportStatus(player, translator, "Vault", hasPlugin("Vault"));
                reportStatus(player, translator, "DiscordSRV", hasPlugin("DiscordSRV"));
                reportStatus(player, translator, "ViaVersion", hasPlugin("ViaVersion"));
                break;
            default:
                Messages.send(player, translator, TranslationKey.INT_USAGE);
                break;
        }
    }

    private static boolean hasPlugin(String pluginName) {
        return Bukkit.getServer() != null
                && Bukkit.getPluginManager() != null
                && Bukkit.getPluginManager().getPlugin(pluginName) != null;
    }

    private static void reportStatus(Player player, Translator translator, String pluginName, boolean installed) {
        String state = translator.get(installed ? TranslationKey.STATUS_FOUND : TranslationKey.STATUS_NOT_FOUND);
        Messages.send(player, translator, TranslationKey.INT_STATUS_ENTRY, pluginName, state);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(List.of("menu", "status", "perms", "bedrock", "discord"), args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("discord") && args.length == 2) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        return sub.equals("perms") || sub.equals("bedrock") ? SubcommandHandler.players(args, 1) : List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}
