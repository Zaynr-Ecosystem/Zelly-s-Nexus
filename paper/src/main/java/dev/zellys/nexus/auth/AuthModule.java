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
package dev.zellys.nexus.auth;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import java.nio.file.Path;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import dev.zellys.nexus.config.ModulePaths;

public final class AuthModule {
    private static final boolean HAS_REGISTRIES = java.util.ServiceLoader
            .load(io.papermc.paper.registry.RegistryAccess.class)
            .findFirst()
            .isPresent();
    private static ZellysNexus pluginInstance;
    private static AuthService serviceInstance;
    private static AuthWorldManager worldManagerInstance;
    private static AuthSubcommand commandInstance;

    private AuthModule() {
    }

    public static AuthService service() {
        return serviceInstance;
    }

    public static AuthSubcommand command() {
        return commandInstance;
    }

    public static AuthWorldManager worldManager() {
        return worldManagerInstance;
    }

    public static void disable() {
        pluginInstance = null;
        serviceInstance = null;
        worldManagerInstance = null;
        commandInstance = null;
    }

    static void setTestState(ZellysNexus plugin, AuthService service, AuthWorldManager worldManager) {
        pluginInstance = plugin;
        serviceInstance = service;
        worldManagerInstance = worldManager;
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.AuthSettings settings) {
        pluginInstance = plugin;
        long start = System.nanoTime();
        AuthLockdown lockdown = AuthLockdown.engage(plugin, znCommand.loginGate());
        AuthSecurity security = new AuthSecurity(settings.minPasswordLength(), settings.maxPasswordLength(), settings.maxFailedAttempts(), settings.lockoutSeconds());
        MojangResolver mojang = new MojangResolver(settings.mojang().timeout(), settings.mojang().cacheTtlSeconds(),
                settings.mojang().negativeCacheSeconds(), settings.premium().failClosed());
        mojang.setLookupGate(() -> dev.zellys.nexus.network.NetworkCall.MOJANG.enabled(plugin));
        Path paperGlobal = plugin.getServer().getWorldContainer().toPath()
                .resolve("config").resolve("paper-global.yml");
        boolean direct = settings.premium().directVerification();
        // Detected even when off, so turning the setting on works without a restart; only warn when it is wanted.
        DirectPremiumVerifier directVerifier = DirectPremiumVerifier.detect(plugin.getServer(), message -> {
            if (direct) {
                plugin.getLogger().warning(message);
            }
        });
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
        Path authConfig = dev.zellys.nexus.config.ModuleLayout.moduleDir(plugin.getDataFolder().toPath(), "auth").resolve("config.yml");
        RecoverySettings.load(authConfig).applyTo(service);
        AccessAudit recoveryAudit = plugin.accessAudit();
        service.setAudit(recoveryAudit::record);
        Path authDataDir = dev.zellys.nexus.config.ModuleLayout.dataDir(plugin.getDataFolder().toPath(), "auth");
        try {
            service.useSecretBox(SecretBox.open(authDataDir.resolve("secret.key")));
            if (service.dropContactData(() -> backupAccounts(plugin))) {
                ConsoleLog.info(plugin, TranslationKey.CONSOLE_AUTH_CONTACTS_REMOVED);
            }
        } catch (java.io.IOException e) {
            ConsoleLog.severe(plugin, TranslationKey.CONSOLE_AUTH_KEY_FAILED, e.getMessage());
        }
        if (service.renameRetiredMode(() -> backupAccounts(plugin))) {
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_AUTH_MODE_RENAMED);
        }
        znCommand.registerHandler("authdata", null,
                new AuthDataSubcommand(plugin::translator, service, plugin::adminAccess, plugin.accessAudit(), plugin.getServer()));
        serviceInstance = service;
        worldManagerInstance = new AuthWorldManager(plugin, settings);
        AuthSubcommand cmd = new AuthSubcommand(plugin::translator, service, plugin.getServer(), plugin.dialogs(), verifier, worldManagerInstance);
        cmd.useAdminAccess(plugin::adminAccess);
        commandInstance = cmd;
        znCommand.registerHandler("auth", null, cmd);
        plugin.permission(AuthSubcommand.PLAYER_PERMISSION, PermissionDefault.TRUE);
        plugin.permission(AuthSubcommand.ADMIN_PERMISSION, PermissionDefault.OP);
        Set<String> open = Set.of();
        if (directVerifier instanceof PacketEventsDirectVerifier peVerifier) {
            peVerifier.attachLoginHandshake(plugin, mojang, service, verifier::directVerificationEnabled);
            dev.zellys.nexus.integration.ReflectionRegistry.register("auth.login-bridge", peVerifier::reflectionProblems);
        }
        AuthListener listener = new AuthListener(plugin, service, verifier, floodgate, settings, settings.formDelayTicks(), open, worldManagerInstance);
        plugin.registerEvents("auth", listener);
        cmd.onSignOut(player -> dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> listener.gate(player, null)));
        plugin.onModuleReload("auth", () -> {
            NexusConfig.AuthSettings s = plugin.config().auth();
            if (s != null) {
                mojang.update(s.mojang().timeout(), s.mojang().cacheTtlSeconds(), s.mojang().negativeCacheSeconds(),
                        s.premium().failClosed());
                verifier.update(s.premium().proxyTrust(), s.premium().directVerification());
                service.update(s);
                RecoverySettings.load(authConfig).applyTo(service);
                listener.update(s);
                worldManagerInstance.update(s);
            }
        });
        znCommand.loginGate().install(
                player -> !service.isAuthed(player.getUniqueId(), address(player)),
                player -> {
                    if (plugin.dialogs().useDialogs()) {
                        AuthForm.show(plugin.translator(), service, player);
                    } else {
                        boolean registered = service.hasAccount(player.getUniqueId());
                        Messages.send(player, plugin.translator(), registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER);
                    }
                });
        lockdown.release();
        listener.admitOnline();
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static boolean backupAccounts(ZellysNexus plugin) {
        java.nio.file.Path data = plugin.getDataFolder().toPath();
        try {
            java.nio.file.Path backups = java.nio.file.Files.createDirectories(data.resolve("backups"));
            java.nio.file.Files.copy(ModulePaths.resolveDataFile(data, "auth", "auth.yml"),
                    backups.resolve("auth-data-" + System.currentTimeMillis() + ".yml"));
            return true;
        } catch (java.io.IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_AUTH_BACKUP_FAILED, e.getMessage());
            return false;
        }
    }

    public static void clearLoginEffects(Player player) {
        if (player == null || !HAS_REGISTRIES) return;
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.BLINDNESS);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);
    }

    public static boolean isPlayerAuthed(Player player) {
        if (player == null) {
            return false;
        }
        AuthService auth = serviceInstance;
        if (auth == null) {
            boolean enabled = pluginInstance != null
                    && pluginInstance.config() != null
                    && pluginInstance.config().modules() != null
                    && Boolean.TRUE.equals(pluginInstance.config().modules().get("auth"));
            return !enabled;
        }
        return auth.isAuthed(player.getUniqueId(), address(player));
    }

    public static boolean isInAuthWorld(Player player) {
        if (player == null || worldManagerInstance == null) {
            return false;
        }
        return worldManagerInstance.isAuthWorld(player.getWorld());
    }

    public static void onLoginSuccess(ZellysNexus plugin, Player player) {
        if (player == null) {
            return;
        }
        ZellysNexus resolved = plugin != null ? plugin : pluginInstance;
        clearLoginEffects(player);
        if (worldManagerInstance != null) {
            worldManagerInstance.teleportBack(player);
        }
        dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, "auth_status", "{\"active\":true,\"authenticated\":true}");
        AuthService auth = serviceInstance;
        if (resolved != null && auth != null) {
            announceRecovery(resolved, auth, player);
        }
        if (resolved != null) {
            if (resolved.tab() != null) {
                resolved.tab().onPlayerLogin(player);
            }
            if (resolved.join() != null) {
                resolved.join().deliverPostLogin(player);
            }
        }
    }

    /** After a sign-in: tells the player about a reset or recovery on the account, or offers a first code. */
    private static void announceRecovery(ZellysNexus plugin, AuthService auth, Player player) {
        java.util.UUID id = player.getUniqueId();
        dev.zellys.nexus.common.translation.Translator t = plugin.translator();
        AuthService.ResetNotice notice = auth.takeResetNotice(id);
        if (notice != null) {
            String when = AuthService.formatTime(notice.at());
            if (notice.byAdmin()) {
                Messages.send(player, t, TranslationKey.AUTH_RECOVERY_NOTICE_ADMIN, notice.actor(), when);
            } else {
                Messages.send(player, t, TranslationKey.AUTH_RECOVERY_NOTICE_CODE, when);
            }
            if (!auth.recoveryStatus(id).active()) {
                Messages.send(player, t, TranslationKey.AUTH_RECOVERY_NEW_CODE_HINT);
            }
            return;
        }
        if (auth.recoveryOfferDue(id) && plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
            dev.zellys.nexus.thread.ThreadRouter.ownerLater(plugin, player, 60L, () -> {
                if (player.isOnline()) {
                    dev.zellys.nexus.dialog.RecoveryDialog.showOffer(plugin, player);
                }
            });
        }
    }

    /** Keeps an admin signed in after auth was switched on from the menu; false when auth is off or the admin has no account yet. */
    public static boolean keepSignedIn(Player player) {
        AuthService service = serviceInstance;
        return service != null && service.forceLogin(player.getUniqueId(), address(player));
    }

    public static String address(Player player) {
        if (player.getAddress() == null || player.getAddress().getAddress() == null) {
            return "";
        }
        return player.getAddress().getAddress().getHostAddress();
    }

    private static final java.util.Set<java.util.UUID> AUTH_IN_FLIGHT =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static boolean isVerifiedOnline(Player player, org.bukkit.Server server, PremiumVerifier verifier) {
        if (player == null || verifier == null) {
            return false;
        }
        boolean onlineMode = server != null && server.getOnlineMode();
        return verifier.verify(player.getUniqueId(), player.getName(), onlineMode).verified();
    }

    public static <T> void runAsyncAuth(org.bukkit.Server server, Player player,
                                        java.util.function.Supplier<T> work,
                                        java.util.function.Consumer<T> onDone) {
        if (player == null) {
            return;
        }
        org.bukkit.plugin.Plugin resolved = resolvePlugin(server);
        if (resolved != null && resolved.isEnabled()
                && resolved.getServer() != null
                && resolved.getServer().getAsyncScheduler() != null) {
            java.util.UUID uuid = player.getUniqueId();
            if (!AUTH_IN_FLIGHT.add(uuid)) {
                return;
            }
            dev.zellys.nexus.thread.ThreadRouter.async(resolved, () -> {
                T result;
                try {
                    result = work.get();
                } finally {
                    AUTH_IN_FLIGHT.remove(uuid);
                }
                dev.zellys.nexus.thread.ThreadRouter.owner(resolved, player, () -> {
                    if (player.isOnline()) {
                        onDone.accept(result);
                    }
                });
            });
            return;
        }
        onDone.accept(work.get());
    }

    private static org.bukkit.plugin.Plugin resolvePlugin(org.bukkit.Server server) {
        if (server != null && server.getPluginManager() != null) {
            org.bukkit.plugin.Plugin found = server.getPluginManager().getPlugin("ZellysNexus");
            if (found != null) {
                return found;
            }
        }
        return pluginInstance;
    }
}
