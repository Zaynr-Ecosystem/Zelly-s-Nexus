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
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public final class AuthListener implements Listener {
    private static final Set<String> OPEN_ZN_MODULES = Set.of(
            "help", "menu", "auth", "a", "login", "l", "register", "reg",
            "changepassword", "changepw", "logout", "pin", "totp", "email"
    );

    private final ZellysNexus plugin;
    private final AuthService service;
    private final PremiumVerifier verifier;
    private final FloodgateSupport floodgate;
    private final NexusConfig.AuthSettings settings;
    private final long formDelayTicks;
    private final Set<String> openCommands;
    private final AuthWorldManager worldManager;

    public AuthListener(ZellysNexus plugin, AuthService service, PremiumVerifier verifier,
                        FloodgateSupport floodgate, NexusConfig.AuthSettings settings, long formDelayTicks,
                        Set<String> openAliases) {
        this(plugin, service, verifier, floodgate, settings, formDelayTicks, openAliases, null);
    }

    public AuthListener(ZellysNexus plugin, AuthService service, PremiumVerifier verifier,
                        FloodgateSupport floodgate, NexusConfig.AuthSettings settings, long formDelayTicks,
                        Set<String> openAliases, AuthWorldManager worldManager) {
        this.plugin = plugin;
        this.service = service;
        this.verifier = verifier;
        this.floodgate = floodgate;
        this.settings = settings;
        this.formDelayTicks = formDelayTicks;
        this.openCommands = openCommands(openAliases);
        this.worldManager = worldManager;
    }

    static Set<String> openCommands(Set<String> aliases) {
        return aliases.stream().map(alias -> "/" + alias.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    static boolean allowedBeforeLogin(Set<String> openCommands, String message) {
        String[] parts = message.toLowerCase(Locale.ROOT).trim().split("\\s+");
        if (parts[0].equals("/zn")) {
            return parts.length == 1 || OPEN_ZN_MODULES.contains(parts[1]);
        }
        return openCommands.contains(parts[0]);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        Translator translator = plugin.translator();
        String name = event.getName();
        String ip = event.getAddress().getHostAddress();
        AuthSecurity.LockStatus lock = service.security().checkLock(event.getUniqueId(), ip);
        if (lock.locked()) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds()));
            return;
        }
        if (floodgate.isFloodgateId(event.getUniqueId())) {
            return;
        }
        MojangResolver.MojangProfile profile;
        if (settings.premium().nameProtection() == NexusConfig.NameProtection.KICK) {
            try {
                profile = service.mojangResolver().resolve(name).join();
            } catch (RuntimeException error) {
                profile = MojangResolver.MojangProfile.unknown(name);
            }
        } else {
            service.mojangResolver().resolve(name);
            profile = service.mojangResolver().getCached(name);
        }
        if (profile != null && profile.premium()
                && settings.premium().nameProtection() == NexusConfig.NameProtection.KICK
                && !verifier.verify(event.getUniqueId(), name, plugin.getServer().getOnlineMode()).verified()) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Translator translator = plugin.translator();
        Player player = event.getPlayer();
        String ip = AuthModule.address(player);
        if (service.isAuthed(player.getUniqueId(), ip)) {
            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WELCOME_BACK));
            if (worldManager != null && worldManager.isAuthWorld(player.getWorld())) {
                worldManager.teleportBack(player);
            }
            dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
            return;
        }

        if (worldManager != null) {
            worldManager.handleUnauthedJoin(player);
        }

        Optional<FloodgateSupport.BedrockIdentity> bedrock = floodgate.identify(player.getUniqueId());
        if (bedrock.isPresent()) {
            if (settings.autoLoginBedrock() && autoLoginBedrock(service, floodgate, player.getUniqueId(), ip,
                    true, settings.bedrockLinkedAccounts())) {
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_BEDROCK_AUTOLOGIN));
                if (worldManager != null) {
                    worldManager.teleportBack(player);
                }
                dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
                return;
            }
            if (settings.autoLoginBedrock() && bedrock.get().linked() && !settings.bedrockLinkedAccounts()) {
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_BEDROCK_LINKED_DISABLED));
            }
        }

        boolean verifiedOnline = bedrock.isEmpty()
                && AuthModule.isVerifiedOnline(player, plugin.getServer(), verifier);
        MojangResolver.MojangProfile profile = bedrock.isEmpty()
                ? service.mojangResolver().getCached(player.getName())
                : null;
        if (!verifiedOnline && profile != null) {
            if (profile.premium()) {
                if (settings.premium().nameProtection() == NexusConfig.NameProtection.KICK) {
                    player.kick(Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
                    return;
                }
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_PASSWORD));
            } else if (profile.status() == MojangResolver.Status.UNKNOWN && settings.premium().failClosed()) {
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_CHECK_FAILED));
            }
        }

        if (settings.autoLoginPremium()
                && service.autoLoginIfPremium(player.getUniqueId(), player.getName(), ip, verifiedOnline)) {
            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_AUTOLOGIN));
            if (worldManager != null) {
                worldManager.teleportBack(player);
            }
            dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
            return;
        }

        boolean registered = service.hasAccount(player.getUniqueId());
        player.sendMessage(Messages.of(translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER));
        dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status",
                "{\"authenticated\":false,\"registered\":" + registered + "}");
        if (plugin.dialogs().useDialogs()) {
            ThreadRouter.ownerLater(plugin, player, formDelayTicks, () -> {
                if (player.isOnline() && !service.isAuthed(player.getUniqueId(), AuthModule.address(player)) && !dev.zellys.nexus.integration.HollowKraftBridge.isHollowKraftUser(player)) {
                    AuthForm.show(translator, service, player);
                }
            });
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || authed(event.getPlayer())) {
            return;
        }
        Player player = event.getPlayer();
        if (worldManager != null && worldManager.isAuthWorld(player.getWorld())) {
            if (event.getTo().getY() < 60) {
                player.teleport(worldManager.spawnLocation());
                return;
            }
        }
        if (event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockY() != event.getTo().getBlockY()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodChange(org.bukkit.event.entity.FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (!authed(player) || (worldManager != null && worldManager.isAuthWorld(player.getWorld()))) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onRespawn(org.bukkit.event.player.PlayerRespawnEvent event) {
        if (!authed(event.getPlayer()) && worldManager != null && worldManager.spawnLocation() != null) {
            event.setRespawnLocation(worldManager.spawnLocation());
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Translator translator = plugin.translator();
        if (authed(event.getPlayer())) {
            return;
        }
        if (!allowedBeforeLogin(openCommands, event.getMessage())) {
            event.setCancelled(true);
            boolean registered = service.hasAccount(event.getPlayer().getUniqueId());
            event.getPlayer().sendMessage(Messages.of(translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER));
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    static boolean autoLoginBedrock(AuthService service, FloodgateSupport floodgate, UUID playerId, String ip,
                                    boolean autoLogin, boolean linkedAccounts) {
        if (!autoLogin) {
            return false;
        }
        FloodgateSupport.BedrockIdentity identity = floodgate.identify(playerId).orElse(null);
        if (identity == null) {
            return false;
        }
        if (identity.linked() && !linkedAccounts) {
            return false;
        }
        return service.autoLoginBedrock(identity.correctUniqueId(), playerId, ip);
    }

    private boolean authed(Player player) {
        return service.isAuthed(player.getUniqueId(), AuthModule.address(player));
    }
}
