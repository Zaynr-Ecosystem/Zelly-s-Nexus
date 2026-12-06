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

import dev.zellys.nexus.thread.AsyncFailures;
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
            "help", "menu", "auth"
    );

    private final ZellysNexus plugin;
    private final AuthService service;
    private final PremiumVerifier verifier;
    private final FloodgateSupport floodgate;
    private volatile NexusConfig.AuthSettings settings;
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

        public void update(NexusConfig.AuthSettings updated) {
        if (updated != null) {
            this.settings = updated;
        }
    }

    static boolean allowedBeforeLogin(Set<String> openCommands, String message) {
        return allowedBeforeLogin(openCommands, message, java.util.List.of());
    }

    static boolean allowedBeforeLogin(Set<String> openCommands, String message, java.util.List<String> allowedCommands) {
        if (message == null || message.isBlank()) {
            return false;
        }
        String[] parts = message.trim().toLowerCase(Locale.ROOT).split("\\s+");
        String collapsed = String.join(" ", parts);
        if (allowedCommands != null) {
            for (String allowed : allowedCommands) {
                if (allowed == null || allowed.isBlank()) {
                    continue;
                }
                String normalized = String.join(" ", allowed.trim().toLowerCase(Locale.ROOT).split("\\s+"));
                if (!normalized.startsWith("/")) {
                    normalized = "/" + normalized;
                }
                if (collapsed.equals(normalized) || collapsed.startsWith(normalized + " ")) {
                    return true;
                }
            }
        }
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
        if (verifier.directVerifier() instanceof PacketEventsDirectVerifier peVerifier) {
            peVerifier.completeHandshakeOnPreLogin(event, service,
                    plugin.getServer().getOnlineMode(), verifier.proxyOnlineMode());
        }
        AuthSecurity.LockStatus lock = service.security().checkLock(event.getUniqueId(), ip);
        if (lock.locked()) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds()));
            return;
        }
        if (floodgate.isFloodgateId(event.getUniqueId())) {
            return;
        }
        boolean verified = verifier.verify(event.getUniqueId(), name, plugin.getServer().getOnlineMode()).verified();
        if (!verified && "premium".equals(service.accountMode(event.getUniqueId()))) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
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
            AsyncFailures.logged(service.mojangResolver().resolve(name));
            profile = service.mojangResolver().getCached(name);
        }
        if (profile != null && profile.premium()
                && settings.premium().nameProtection() == NexusConfig.NameProtection.KICK
                && !verified) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        admit(event.getPlayer(), event);
    }

    /** Auth switched on while the server runs: everyone online goes through the same gate as on join. */
    void admitOnline() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            ThreadRouter.ownerLater(plugin, player, 1L, () -> {
                if (player.isOnline()) {
                    admit(player, null);
                }
            });
        }
    }

    private void admit(Player player, PlayerJoinEvent event) {
        Translator translator = plugin.translator();
        String ip = AuthModule.address(player);
        boolean staff = settings.requirePasswordForStaff()
                && (player.hasPermission("zn.admin") || player.hasPermission("zn.auth.admin"));
        // "Remember me" never lets staff in when the staff password rule is on.
        if (staff ? service.hasSession(player.getUniqueId(), ip) : service.isAuthed(player.getUniqueId(), ip)) {
            AuthModule.clearLoginEffects(player);
            Messages.send(player, translator, TranslationKey.AUTH_WELCOME_BACK);
            if (worldManager != null && worldManager.isAuthWorld(player.getWorld())) {
                worldManager.teleportBack(player);
            }
            dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, "auth_status", "{\"active\":true,\"authenticated\":true}");
            return;
        }

        if (worldManager != null) {
            worldManager.handleUnauthedJoin(player);
        }

        Optional<FloodgateSupport.BedrockIdentity> bedrock = floodgate.identify(player.getUniqueId());
        boolean staffRequiresPassword = settings.requirePasswordForStaff()
                && (player.hasPermission("zn.admin") || player.hasPermission("zn.auth.admin"));
        if (bedrock.isPresent() && !staffRequiresPassword) {
            AuthService.AutoLoginOutcome bedrockOutcome = autoLoginBedrockOutcome(
                    service, floodgate, player.getUniqueId(), ip,
                    settings.autoLoginBedrock(), settings.autoRegisterBedrock(), settings.bedrockLinkedAccounts());
            if (bedrockOutcome.authenticated()) {
                AuthModule.clearLoginEffects(player);
                Messages.send(player, translator, bedrockOutcome == AuthService.AutoLoginOutcome.AUTO_CREATED
                        ? TranslationKey.AUTH_BEDROCK_AUTO_CREATED
                        : TranslationKey.AUTH_BEDROCK_AUTOLOGIN);
                if (worldManager != null) {
                    worldManager.teleportBack(player);
                }
                dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, "auth_status", "{\"active\":true,\"authenticated\":true}");
                return;
            }
            if (settings.autoLoginBedrock() && bedrock.get().linked() && !settings.bedrockLinkedAccounts()) {
                Messages.send(player, translator, TranslationKey.AUTH_BEDROCK_LINKED_DISABLED);
            }
        }

        boolean verifiedOnline = bedrock.isEmpty()
                && AuthModule.isVerifiedOnline(player, plugin.getServer(), verifier);
        if (!verifiedOnline && bedrock.isEmpty() && "premium".equals(service.accountMode(player.getUniqueId()))) {
            player.kick(Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
            return;
        }
        MojangResolver.MojangProfile profile = bedrock.isEmpty()
                ? service.mojangResolver().getCached(player.getName())
                : null;
        if (!verifiedOnline && profile != null) {
            if (profile.premium()) {
                if (settings.premium().nameProtection() == NexusConfig.NameProtection.KICK) {
                    player.kick(Messages.of(translator, TranslationKey.AUTH_PREMIUM_NAME_KICK));
                    return;
                }
                Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_NAME_PASSWORD);
            } else if (profile.status() == MojangResolver.Status.UNKNOWN && settings.premium().failClosed()) {
                Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_CHECK_FAILED);
            }
        }

        if (settings.autoLoginPremium() && !staffRequiresPassword) {
            AuthService.AutoLoginOutcome premiumOutcome = service.autoLoginPremiumAccount(
                    player.getUniqueId(), player.getName(), ip, verifiedOnline, settings.autoRegisterPremium());
            if (premiumOutcome.authenticated()) {
                AuthModule.clearLoginEffects(player);
                Messages.send(player, translator, premiumOutcome == AuthService.AutoLoginOutcome.AUTO_CREATED
                        ? TranslationKey.AUTH_PREMIUM_AUTO_CREATED
                        : TranslationKey.AUTH_PREMIUM_AUTOLOGIN);
                if (worldManager != null) {
                    worldManager.teleportBack(player);
                }
                dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, "auth_status", "{\"active\":true,\"authenticated\":true}");
                return;
            }
        }

        gate(player, event);
    }

    /** Holds a player who is not signed in: prompt, effects, time limit, reminder and form. */
    void gate(Player player, PlayerJoinEvent event) {
        Translator translator = plugin.translator();
        boolean registered = service.hasAccount(player.getUniqueId());
        Messages.forgetLoginPrompt(player.getUniqueId());
        Messages.send(player, translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER);
        dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, "auth_status",
                "{\"active\":true,\"authenticated\":false,\"registered\":" + registered + "}");
        if (settings.applyBlindness()) {
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.BLINDNESS, org.bukkit.potion.PotionEffect.INFINITE_DURATION, 0, false, false));
        }
        if (settings.applySlowness()) {
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS, org.bukkit.potion.PotionEffect.INFINITE_DURATION, 1, false, false));
        }
        if (settings.loginTimeoutSeconds() > 0) {
            Object turn = new Object();
            gateTurn.put(player.getUniqueId(), turn);
            ThreadRouter.ownerLater(plugin, player, settings.loginTimeoutSeconds() * 20L, () -> {
                if (gateTurn.get(player.getUniqueId()) == turn && player.isOnline()
                        && !service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
                    player.kick(Messages.of(plugin.translator(), TranslationKey.AUTH_TIMEOUT, settings.loginTimeoutSeconds()));
                }
            });
        }
        if (event != null) {
            event.joinMessage(null);
        }
        remind(player);
        if (plugin.dialogs().useDialogs()) {
            ThreadRouter.ownerLater(plugin, player, formDelayTicks, () -> {
                if (player.isOnline() && !service.isAuthed(player.getUniqueId(), AuthModule.address(player)) && !dev.zellys.nexus.integration.ClientModBridge.isClientModUser(player)) {
                    AuthForm.show(translator, service, player);
                }
            });
        }
    }

    private final java.util.Map<UUID, Object> gateTurn = new java.util.concurrent.ConcurrentHashMap<>();

    /** Keeps the one step left on the action bar until the player takes it. */
    private void remind(Player player) {
        if (!player.isOnline() || service.isAuthed(player.getUniqueId(), AuthModule.address(player))
                || !dev.zellys.nexus.config.ModuleFlags.get(plugin, "auth", "action-bar-reminder", true)) {
            return;
        }
        player.sendActionBar(Messages.of(plugin.translator(), service.hasAccount(player.getUniqueId())
                ? TranslationKey.AUTH_REMINDER_LOGIN : TranslationKey.AUTH_REMINDER_REGISTER));
        // Without an entity scheduler (a diagnostics player) ownerLater runs at once and would recurse.
        if (player.getScheduler() != null) {
            ThreadRouter.ownerLater(plugin, player, 40L, () -> remind(player));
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
                AsyncFailures.logged(player.teleportAsync(worldManager.spawnLocation()));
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

    @EventHandler(priority = EventPriority.HIGHEST)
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
        if (!authed(event.getPlayer()) && settings.muteChatBeforeLogin()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Translator translator = plugin.translator();
        if (authed(event.getPlayer())) {
            return;
        }
        if (!allowedBeforeLogin(openCommands, event.getMessage(), settings.allowedCommands())) {
            event.setCancelled(true);
            boolean registered = service.hasAccount(event.getPlayer().getUniqueId());
            Messages.send(event.getPlayer(), translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER);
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
            if (settings.applyInvulnerability()) {
                event.setCancelled(true);
            }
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

    @EventHandler
    public void onInventoryOpen(org.bukkit.event.inventory.InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteractEntity(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onArmorStandManipulate(org.bukkit.event.player.PlayerArmorStandManipulateEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHandItems(org.bukkit.event.player.PlayerSwapHandItemsEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemHeld(org.bukkit.event.player.PlayerItemHeldEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPortal(org.bukkit.event.player.PlayerPortalEvent event) {
        if (!authed(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityPortal(org.bukkit.event.entity.EntityPortalEvent event) {
        if (event.getEntity() instanceof Player player && !authed(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCommandSend(org.bukkit.event.player.PlayerCommandSendEvent event) {
        if (!authed(event.getPlayer())) {
            event.getCommands().removeIf(cmd ->
                    !allowedBeforeLogin(openCommands, "/" + cmd, settings.allowedCommands()));
        }
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        Player player = event.getPlayer();
        gateTurn.remove(player.getUniqueId());
        if (!authed(player)) {
            event.quitMessage(null);
            AuthModule.clearLoginEffects(player);
        } else if (worldManager != null && worldManager.isAuthWorld(player.getWorld())) {
            AuthModule.clearLoginEffects(player);
        }
        if (verifier.directVerifier() instanceof PacketEventsDirectVerifier peVerifier) {
            peVerifier.clearSession(player.getUniqueId());
        }
    }

    static boolean autoLoginBedrock(AuthService service, FloodgateSupport floodgate, UUID playerId, String ip,
                                    boolean autoLogin, boolean linkedAccounts) {
        return autoLoginBedrockOutcome(service, floodgate, playerId, ip, autoLogin, true, linkedAccounts).authenticated();
    }

    static AuthService.AutoLoginOutcome autoLoginBedrockOutcome(AuthService service, FloodgateSupport floodgate,
                                                                UUID playerId, String ip, boolean autoLogin,
                                                                boolean autoRegister, boolean linkedAccounts) {
        if (!autoLogin) {
            return AuthService.AutoLoginOutcome.FAILED;
        }
        FloodgateSupport.BedrockIdentity identity = floodgate.identify(playerId).orElse(null);
        if (identity == null) {
            return AuthService.AutoLoginOutcome.FAILED;
        }
        if (identity.linked() && !linkedAccounts) {
            return AuthService.AutoLoginOutcome.FAILED;
        }
        return service.autoLoginBedrockAccount(identity.correctUniqueId(), playerId, ip, autoRegister);
    }

    private boolean authed(Player player) {
        return service.isAuthed(player.getUniqueId(), AuthModule.address(player));
    }
}
