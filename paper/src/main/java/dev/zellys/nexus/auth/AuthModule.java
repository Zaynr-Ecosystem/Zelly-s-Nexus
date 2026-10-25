/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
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
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import dev.zellys.nexus.config.ModulePaths;

public final class AuthModule {
    private static AuthService serviceInstance;
    private static AuthWorldManager worldManagerInstance;

    private AuthModule() {
    }

    public static AuthService service() {
        return serviceInstance;
    }

    public static AuthWorldManager worldManager() {
        return worldManagerInstance;
    }

    public static void disable() {
        serviceInstance = null;
        worldManagerInstance = null;
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.AuthSettings settings) {
        long start = System.nanoTime();
        AuthLockdown lockdown = AuthLockdown.engage(plugin, znCommand.loginGate());
        AuthSecurity security = new AuthSecurity(settings.minPasswordLength(), settings.maxPasswordLength(), settings.maxFailedAttempts(), settings.lockoutSeconds());
        MojangResolver mojang = new MojangResolver(settings.mojang().timeout(), settings.mojang().cacheTtlSeconds(),
                settings.mojang().negativeCacheSeconds(), settings.premium().failClosed());
        Path paperGlobal = plugin.getServer().getWorldContainer().toPath()
                .resolve("config").resolve("paper-global.yml");
        DirectPremiumVerifier directVerifier = settings.premium().directVerification()
                ? DirectPremiumVerifier.detect(plugin.getServer(), message -> plugin.getLogger().warning(message))
                : DirectPremiumVerifier.disabled(message -> plugin.getLogger().warning(message));
        PremiumVerifier verifier = new PremiumVerifier(paperGlobal, settings.premium().proxyTrust(),
                settings.premium().directVerification(),
                directVerifier,
                message -> plugin.getLogger().warning(message));
        FloodgateSupport floodgate = FloodgateSupport.detect(plugin.getServer(),
                message -> plugin.getLogger().warning(message));
        AuthService service = new AuthService(
                new YamlStore(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "auth", "auth.yml")),
                security,
                mojang,
                verifier,
                settings);
        serviceInstance = service;
        worldManagerInstance = new AuthWorldManager(plugin, settings);
        AuthSubcommand cmd = new AuthSubcommand(plugin::translator, service, plugin.getServer(), plugin.dialogs(), verifier, worldManagerInstance);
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
        Set<String> open = new LinkedHashSet<>(plugin.registerRootAliases(rootAliases(cmd)));
        open.add("auth");
        plugin.registerEvents("auth",
                new AuthListener(plugin, service, verifier, floodgate, settings, settings.formDelayTicks(), open, worldManagerInstance));
        znCommand.loginGate().install(
                player -> !service.isAuthed(player.getUniqueId(), address(player)),
                player -> {
                    if (plugin.dialogs().useDialogs()) {
                        AuthForm.show(plugin.translator(), service, player);
                    } else {
                        boolean registered = service.hasAccount(player.getUniqueId());
                        player.sendMessage(Messages.of(plugin.translator(), registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER));
                    }
                });
        lockdown.release();
        return (System.nanoTime() - start) / 1_000_000;
    }

    static Map<String, SubcommandHandler> rootAliases(SubcommandHandler cmd) {
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("auth", cmd);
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

    public static boolean isVerifiedOnline(Player player, org.bukkit.Server server, PremiumVerifier verifier) {
        if (player == null || verifier == null) {
            return false;
        }
        boolean onlineMode = server != null && server.getOnlineMode();
        return verifier.verify(player.getUniqueId(), player.getName(), onlineMode).verified();
    }
}
