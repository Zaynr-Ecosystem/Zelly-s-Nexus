/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

public final class AuthModule {
    private AuthModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.AuthSettings settings) {
        long start = System.nanoTime();
        AuthLockdown lockdown = AuthLockdown.engage(plugin, znCommand.loginGate());
        AuthSecurity security = new AuthSecurity(settings.minPasswordLength(), settings.maxPasswordLength(), settings.maxFailedAttempts(), settings.lockoutSeconds());
        MojangResolver mojang = new MojangResolver(settings.mojang().timeout(), settings.mojang().cacheTtlSeconds());
        AuthService service = new AuthService(
                new YamlStore(plugin.getDataFolder().toPath().resolve("auth.yml")),
                security,
                mojang,
                settings);
        AuthSubcommand cmd = new AuthSubcommand(plugin::translator, service, plugin.getServer(), plugin.dialogs());
        znCommand.registerHandler("auth", "a", cmd);
        znCommand.menuRegistry().register(new MenuRegistry.MenuEntry(
                "auth",
                TranslationKey.DIALOG_ROOT_AUTH,
                TranslationKey.DIALOG_ROOT_AUTH_TIP,
                DialogPalette.PASTEL_BLUE,
                cmd::canUse,
                10,
                (player, back) -> AuthMenu.show(plugin.translator(), service, plugin.getServer(), player, back)
        ));
        plugin.permission(AuthSubcommand.PLAYER_PERMISSION, PermissionDefault.TRUE);
        plugin.permission(AuthSubcommand.ADMIN_PERMISSION, PermissionDefault.OP);
        plugin.registerRootAlias("auth", cmd);
        Set<String> open = new LinkedHashSet<>(plugin.registerRootAliases(rootAliases(cmd)));
        open.add("auth");
        plugin.getServer().getPluginManager().registerEvents(new AuthListener(plugin, service, settings.formDelayTicks(), open), plugin);
        znCommand.loginGate().install(
                player -> !service.isAuthed(player.getUniqueId(), address(player)),
                player -> {
                    if (plugin.dialogs().useDialogs()) {
                        AuthForm.show(plugin.translator(), service, player);
                    } else {
                        player.sendMessage(Messages.of(plugin.translator(), TranslationKey.AUTH_NEED_LOGIN));
                    }
                });
        lockdown.release();
        return (System.nanoTime() - start) / 1_000_000;
    }

    static Map<String, SubcommandHandler> rootAliases(SubcommandHandler cmd) {
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("login", SubcommandHandler.forward(cmd, null, "login"));
        aliases.put("l", SubcommandHandler.forward(cmd, null, "login"));
        aliases.put("register", SubcommandHandler.forward(cmd, null, "register"));
        aliases.put("reg", SubcommandHandler.forward(cmd, null, "register"));
        aliases.put("changepassword", SubcommandHandler.forward(cmd, null, "changepassword"));
        aliases.put("changepw", SubcommandHandler.forward(cmd, null, "changepassword"));
        aliases.put("logout", SubcommandHandler.forward(cmd, null, "logout"));
        aliases.put("pin", SubcommandHandler.forward(cmd, null, "pin"));
        aliases.put("totp", SubcommandHandler.forward(cmd, null, "totp"));
        aliases.put("email", SubcommandHandler.forward(cmd, null, "email"));
        return aliases;
    }

    public static String address(Player player) {
        if (player.getAddress() == null || player.getAddress().getAddress() == null) {
            return "";
        }
        return player.getAddress().getAddress().getHostAddress();
    }

    public static boolean isVerifiedOnline(Player player, org.bukkit.Server server, MojangResolver resolver) {
        if (server != null && server.getOnlineMode()) {
            return true;
        }
        if (player == null) {
            return false;
        }
        java.util.UUID uuid = player.getUniqueId();
        if (uuid.version() == 4 && !uuid.equals(AuthService.offlineUuid(player.getName()))) {
            if (resolver != null) {
                MojangResolver.MojangProfile profile = resolver.getCached(player.getName());
                if (profile != null && profile.premium() && uuid.equals(profile.id())) {
                    return true;
                }
            }
            return true;
        }
        return false;
    }
}
