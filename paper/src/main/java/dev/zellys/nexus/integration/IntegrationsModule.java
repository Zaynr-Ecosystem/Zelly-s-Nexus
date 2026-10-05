/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class IntegrationsModule {
    private IntegrationsModule() {
    }

    public static long enable(ZellysNexus plugin) {
        return enable(plugin, plugin.znCommand());
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand) {
        long start = System.nanoTime();
        plugin.permission(IntegrationsSubcommand.PERMISSION, org.bukkit.permissions.PermissionDefault.OP);
        if (znCommand != null) {
            IntegrationsSubcommand cmd = new IntegrationsSubcommand(plugin);
            znCommand.registerHandler("integrations", "int", cmd);
            znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry(
                    "integrations",
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_INTEGRATIONS,
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_INTEGRATIONS_TIP,
                    dev.zellys.nexus.common.dialog.DialogPalette.PASTEL_MINT,
                    cmd::canUse,
                    90,
                    (player, back) -> IntegrationsMenu.show(plugin.translator(), plugin, player, back)
            ));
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
            player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                IntegrationsMenu.show(translator, plugin, player);
                return;
            }
            player.sendMessage(Messages.of(translator, TranslationKey.INT_USAGE));
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "perms":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INT_USAGE));
                    return;
                }
                Player target = plugin.getServer().getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE, args[1]));
                    return;
                }
                try {
                    Class<?> lpClass = Class.forName("net.luckperms.api.LuckPerms");
                    RegisteredServiceProvider<?> provider = plugin.getServer().getServicesManager().getRegistration(lpClass);
                    if (provider != null) {
                        Object api = provider.getProvider();
                        Object userManager = api.getClass().getMethod("getUserManager").invoke(api);
                        Object user = userManager.getClass().getMethod("getUser", java.util.UUID.class).invoke(userManager, target.getUniqueId());
                        if (user != null) {
                            String group = (String) user.getClass().getMethod("getPrimaryGroup").invoke(user);
                            Object cachedData = user.getClass().getMethod("getCachedData").invoke(user);
                            Object metaData = cachedData.getClass().getMethod("getMetaData").invoke(cachedData);
                            String prefix = (String) metaData.getClass().getMethod("getPrefix").invoke(metaData);
                            player.sendMessage(Messages.of(translator, TranslationKey.INT_PERMS_INFO, target.getName(), group, prefix != null ? prefix : "", ""));
                        } else {
                            player.sendMessage(Messages.of(translator, TranslationKey.INT_PERMS_UNAVAILABLE));
                        }
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.INT_PERMS_UNAVAILABLE));
                    }
                } catch (Exception | NoClassDefFoundError e) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INT_PERMS_UNAVAILABLE));
                }
                break;
            case "bedrock":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INT_USAGE));
                    return;
                }
                Player targetBedrock = plugin.getServer().getPlayer(args[1]);
                if (targetBedrock == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.TOOLKIT_PLAYER_OFFLINE, args[1]));
                    return;
                }
                try {
                    Class<?> floodgateApiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                    Object api = floodgateApiClass.getMethod("getInstance").invoke(null);
                    boolean isBedrock = (boolean) api.getClass().getMethod("isFloodgatePlayer", java.util.UUID.class).invoke(api, targetBedrock.getUniqueId());
                    if (isBedrock) {
                        player.sendMessage(Messages.of(translator, TranslationKey.INT_BEDROCK_YES, targetBedrock.getName()));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.INT_BEDROCK_NO, targetBedrock.getName()));
                    }
                } catch (Exception | NoClassDefFoundError e) {
                    player.sendMessage(Messages.of(translator, TranslationKey.INT_BEDROCK_UNAVAILABLE));
                }
                break;
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.INT_USAGE));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(List.of("menu", "perms", "bedrock"), args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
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
