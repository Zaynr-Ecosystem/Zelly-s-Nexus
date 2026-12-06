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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig.ChatSettings;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionDefault;

final class ChatListener implements Listener {
    private volatile ChatSettings settings;
    private final ChatFormatter formatter;
    private final ChatModeration moderation;
    private final Set<UUID> shoutEnabled;
    private record LocationSnapshot(String world, double x, double y, double z) {
    }

    private final Set<UUID> chatHidden;
    private final Set<UUID> mentionsDisabled;
    private final AtomicBoolean chatMuted;
    private final ZellysNexus plugin;
    private final Map<UUID, LocationSnapshot> cachedLocations = new ConcurrentHashMap<>();

    ChatListener(
            ChatSettings settings,
            ChatFormatter formatter,
            ChatModeration moderation,
            Set<UUID> shoutEnabled,
            Set<UUID> chatHidden,
            Set<UUID> mentionsDisabled,
            AtomicBoolean chatMuted,
            ZellysNexus plugin
    ) {
        this.settings = settings;
        this.formatter = formatter;
        this.moderation = moderation;
        this.shoutEnabled = shoutEnabled;
        this.chatHidden = chatHidden;
        this.mentionsDisabled = mentionsDisabled;
        this.chatMuted = chatMuted;
        this.plugin = plugin;
    }

    void update(ChatSettings updated) {
        if (updated != null) {
            this.settings = updated;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        if (chatMuted.get() && !player.hasPermission("zn.chat.bypass.mute")) {
            event.setCancelled(true);
            Messages.send(player, plugin.translator(), TranslationKey.CHAT_MUTED);
            return;
        }

        String rawPlain = PlainTextComponentSerializer.plainText().serialize(event.message());

        ChatModeration.ModerationResult mod = moderation.check(player, rawPlain);
        if (mod.cancelled()) {
            event.setCancelled(true);
            if (mod.cancelReason() != null && mod.cancelReason().startsWith("cooldown:")) {
                String sec = mod.cancelReason().substring("cooldown:".length());
                Messages.send(player, plugin.translator(), TranslationKey.CHAT_COOLDOWN, sec);
            } else if ("duplicate".equals(mod.cancelReason())) {
                Messages.send(player, plugin.translator(), TranslationKey.CHAT_DUPLICATE);
            } else if ("swear".equals(mod.cancelReason())) {
                Messages.send(player, plugin.translator(), TranslationKey.CHAT_SWEAR);
            }
            return;
        }

        boolean isGlobal = false;
        String processedText = mod.processedMessage();
        String shoutPrefix = settings.shoutPrefix();

        if (shoutPrefix != null && !shoutPrefix.isBlank() && processedText.startsWith(shoutPrefix)) {
            String shoutPerm = settings.shoutPermission() != null && !settings.shoutPermission().isBlank()
                    ? settings.shoutPermission()
                    : ChatSubcommand.SHOUT_PERMISSION;
            if (player.hasPermission(shoutPerm)) {
                isGlobal = true;
                processedText = processedText.substring(shoutPrefix.length()).stripLeading();
            }
        } else if (shoutEnabled.contains(player.getUniqueId()) || "global".equalsIgnoreCase(settings.defaultChannel())) {
            isGlobal = true;
        }

        Component messageComp = ChatModule.playerMessage(
                processedText,
                player.hasPermission("zn.chat.color"),
                player.hasPermission("zn.chat.minimessage"));

        event.viewers().removeIf(audience -> {
            if (audience instanceof Player p) {
                if (chatHidden.contains(p.getUniqueId())) {
                    return true;
                }
                dev.zellys.nexus.auth.AuthService auth = dev.zellys.nexus.auth.AuthModule.service();
                if (auth != null && !auth.isAuthed(p.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(p))) {
                    return true;
                }
            }
            return false;
        });

        if (!isGlobal) {
            double radiusSq = settings.localRadiusSquared();
            LocationSnapshot senderSnap = cachedLocations.get(player.getUniqueId());
            if (senderSnap == null && !dev.zellys.nexus.thread.ThreadRouter.REGIONIZED
                    && player.getWorld() != null && player.getLocation() != null) {
                org.bukkit.Location loc = player.getLocation();
                senderSnap = new LocationSnapshot(player.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ());
            }
            final LocationSnapshot origin = senderSnap;
            event.viewers().removeIf(audience -> {
                if (audience instanceof Player p) {
                    if (origin == null) {
                        return !p.getUniqueId().equals(player.getUniqueId());
                    }
                    LocationSnapshot targetSnap = cachedLocations.get(p.getUniqueId());
                    if (targetSnap == null && !dev.zellys.nexus.thread.ThreadRouter.REGIONIZED
                            && p.getWorld() != null && p.getLocation() != null) {
                        org.bukkit.Location targetLoc = p.getLocation();
                        targetSnap = new LocationSnapshot(p.getWorld().getName(), targetLoc.getX(), targetLoc.getY(), targetLoc.getZ());
                    }
                    if (targetSnap != null && origin.world().equals(targetSnap.world())) {
                        double dx = targetSnap.x() - origin.x();
                        double dy = targetSnap.y() - origin.y();
                        double dz = targetSnap.z() - origin.z();
                        return (dx * dx + dy * dy + dz * dz) > radiusSq;
                    }
                    return true;
                }
                return false;
            });
        }

        final boolean globalFlag = isGlobal;
        final Component finalMsg = messageComp;
        event.renderer((source, sourceDisplayName, originalMsg, viewer) -> formatter.format(source, sourceDisplayName, finalMsg, globalFlag, mentionsDisabled));

        formatter.triggerMentionAlerts(player, processedText, mentionsDisabled);
    }

    private void snapshotLocation(Player player) {
        if (player == null || player.getWorld() == null || player.getLocation() == null) {
            return;
        }
        org.bukkit.Location loc = player.getLocation();
        cachedLocations.put(player.getUniqueId(), new LocationSnapshot(player.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ()));
    }

    @EventHandler
    public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        formatter.snapshotPlayer(event.getPlayer());
        snapshotLocation(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        formatter.snapshotPlayer(event.getPlayer());
        snapshotLocation(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(org.bukkit.event.player.PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockY() != event.getTo().getBlockY()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ()
                || !java.util.Objects.equals(event.getFrom().getWorld(), event.getTo().getWorld())) {
            org.bukkit.Location to = event.getTo();
            if (to.getWorld() != null) {
                cachedLocations.put(event.getPlayer().getUniqueId(), new LocationSnapshot(to.getWorld().getName(), to.getX(), to.getY(), to.getZ()));
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {
        if (event.getTo() != null && event.getTo().getWorld() != null) {
            org.bukkit.Location to = event.getTo();
            cachedLocations.put(event.getPlayer().getUniqueId(), new LocationSnapshot(to.getWorld().getName(), to.getX(), to.getY(), to.getZ()));
        }
    }

    @EventHandler
    public void onItemHeld(org.bukkit.event.player.PlayerItemHeldEvent event) {
        if (plugin != null) {
            dev.zellys.nexus.thread.ThreadRouter.owner(plugin, event.getPlayer(), () -> formatter.snapshotPlayer(event.getPlayer()));
        } else {
            formatter.snapshotPlayer(event.getPlayer());
        }
    }

    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            formatter.snapshotPlayer(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        cachedLocations.remove(id);
        moderation.clearPlayer(id);
        formatter.clearPlayer(id);
        shoutEnabled.remove(id);
        chatHidden.remove(id);
        mentionsDisabled.remove(id);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Component originalDeath = event.deathMessage();
        if (originalDeath == null) {
            return;
        }

        boolean showCoords = settings != null
                ? settings.deathShowCoordinates()
                : (plugin != null && plugin.config() != null && plugin.config().chat().deathShowCoordinates());

        Component deathComp = dev.zellys.nexus.text.Formats.render("chat.death.prefix")
                .append(originalDeath.colorIfAbsent(dev.zellys.nexus.text.Formats.color("chat.death.message-color",
                        net.kyori.adventure.text.format.NamedTextColor.GRAY)));

        if (showCoords && victim.getLocation() != null) {
            org.bukkit.Location loc = victim.getLocation();
            deathComp = deathComp.append(dev.zellys.nexus.text.Formats.render("chat.death.coords-format",
                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("x", String.valueOf(loc.getBlockX())),
                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("y", String.valueOf(loc.getBlockY())),
                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("z", String.valueOf(loc.getBlockZ()))));
        }

        event.deathMessage(deathComp);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        org.bukkit.advancement.Advancement adv = event.getAdvancement();
        io.papermc.paper.advancement.AdvancementDisplay display = adv.getDisplay();
        if (display == null || !display.doesShowToast()) {
            return;
        }

        Player player = event.getPlayer();
        io.papermc.paper.advancement.AdvancementDisplay.Frame frame = display.frame();
        Translator translator = (plugin != null && plugin.translator() != null)
                ? plugin.translator()
                : new Translator(Translator.FALLBACK_LANGUAGE);
        String hasCompleted = translator.get(TranslationKey.CHAT_ADVANCEMENT_HAS_COMPLETED);
        String frameDesc = switch (frame) {
            case CHALLENGE -> translator.get(TranslationKey.CHAT_ADVANCEMENT_CHALLENGE);
            case GOAL -> translator.get(TranslationKey.CHAT_ADVANCEMENT_GOAL);
            default -> translator.get(TranslationKey.CHAT_ADVANCEMENT_TASK);
        };

        Component advTitle = display.title();
        Component advDesc = display.description();

        Component hoverInfo = advTitle
                .append(Component.newline())
                .append(advDesc);

        net.kyori.adventure.text.format.TextColor titleColor = (frame == io.papermc.paper.advancement.AdvancementDisplay.Frame.CHALLENGE)
                ? dev.zellys.nexus.text.Formats.color("chat.advancement.challenge-color", net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE)
                : dev.zellys.nexus.text.Formats.color("chat.advancement.title-color", net.kyori.adventure.text.format.NamedTextColor.GREEN);

        Component msg = dev.zellys.nexus.text.Formats.render("chat.advancement.format",
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("player", player.getName()),
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("action", hasCompleted + " " + frameDesc),
                        net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component("title", advTitle.colorIfAbsent(titleColor)))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(hoverInfo));

        if (plugin != null) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (!chatHidden.contains(p.getUniqueId()) && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                    p.sendMessage(msg);
                }
            }
        }
    }
}

final class ChatSubcommand implements SubcommandHandler {
    static final String SHOUT_PERMISSION = "zn.chat.shout";
    static final String CLEAR_PERMISSION = "zn.chat.admin.clear";
    static final String MUTE_PERMISSION = "zn.chat.admin.mute";
    static final String TOGGLE_PERMISSION = "zn.chat.toggle";

    private final ZellysNexus plugin;
    private final Supplier<Translator> translators;
    private final Set<UUID> shoutEnabled;
    private final Set<UUID> chatHidden;
    private final Set<UUID> mentionsDisabled;
    private final AtomicBoolean chatMuted;
    private volatile ChatSettings settings;

    ChatSubcommand(
            ZellysNexus plugin,
            Supplier<Translator> translators,
            Set<UUID> shoutEnabled,
            Set<UUID> chatHidden,
            Set<UUID> mentionsDisabled,
            AtomicBoolean chatMuted
    ) {
        this(plugin, translators, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, null);
    }

    ChatSubcommand(
            ZellysNexus plugin,
            Supplier<Translator> translators,
            Set<UUID> shoutEnabled,
            Set<UUID> chatHidden,
            Set<UUID> mentionsDisabled,
            AtomicBoolean chatMuted,
            ChatSettings settings
    ) {
        this.plugin = plugin;
        this.translators = translators;
        this.shoutEnabled = shoutEnabled;
        this.chatHidden = chatHidden;
        this.mentionsDisabled = mentionsDisabled;
        this.chatMuted = chatMuted;
        this.settings = settings;
    }

    void update(ChatSettings updated) {
        if (updated != null) {
            this.settings = updated;
        }
    }

    private String shoutPermission() {
        ChatSettings active = settings != null ? settings
                : (plugin != null && plugin.config() != null ? plugin.config().chat() : null);
        if (active != null && active.shoutPermission() != null && !active.shoutPermission().isBlank()) {
            return active.shoutPermission();
        }
        return SHOUT_PERMISSION;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin != null) {
                dev.zellys.nexus.menu.MenuOpener.openChatMenu(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                return;
            }
            Messages.send(player, translator, TranslationKey.CHAT_USAGE);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "shout":
                if (!player.hasPermission(shoutPermission())) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length > 1) {
                    if (args[1].equalsIgnoreCase("on")) {
                        shoutEnabled.add(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_SHOUT_ON);
                    } else if (args[1].equalsIgnoreCase("off")) {
                        shoutEnabled.remove(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_SHOUT_OFF);
                    }
                } else {
                    if (shoutEnabled.contains(player.getUniqueId())) {
                        shoutEnabled.remove(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_SHOUT_OFF);
                    } else {
                        shoutEnabled.add(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_SHOUT_ON);
                    }
                }
                break;
            case "toggle":
                if (args.length > 1) {
                    if (args[1].equalsIgnoreCase("on")) {
                        chatHidden.remove(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_TOGGLE_OFF);
                    } else if (args[1].equalsIgnoreCase("off")) {
                        chatHidden.add(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_TOGGLE_ON);
                    }
                } else if (chatHidden.contains(player.getUniqueId())) {
                    chatHidden.remove(player.getUniqueId());
                    Messages.send(player, translator, TranslationKey.CHAT_TOGGLE_OFF);
                } else {
                    chatHidden.add(player.getUniqueId());
                    Messages.send(player, translator, TranslationKey.CHAT_TOGGLE_ON);
                }
                break;
            case "mentions":
                if (args.length > 1) {
                    if (args[1].equalsIgnoreCase("on")) {
                        mentionsDisabled.remove(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_MENTIONS_ON);
                    } else if (args[1].equalsIgnoreCase("off")) {
                        mentionsDisabled.add(player.getUniqueId());
                        Messages.send(player, translator, TranslationKey.CHAT_MENTIONS_OFF);
                    }
                } else if (mentionsDisabled.contains(player.getUniqueId())) {
                    mentionsDisabled.remove(player.getUniqueId());
                    Messages.send(player, translator, TranslationKey.CHAT_MENTIONS_ON);
                } else {
                    mentionsDisabled.add(player.getUniqueId());
                    Messages.send(player, translator, TranslationKey.CHAT_MENTIONS_OFF);
                }
                break;
            case "clear":
                if (!player.hasPermission(CLEAR_PERMISSION)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                for (Player target : plugin.getServer().getOnlinePlayers()) {
                    if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(target)
                            && !target.hasPermission("zn.chat.bypass.clear")) {
                        for (int i = 0; i < 100; i++) {
                            target.sendMessage(Component.empty());
                        }
                    }
                }
                ChatModule.broadcastAuthed(plugin, Messages.of(plugin.translator(), TranslationKey.CHAT_CLEARED, player.getName()));
                break;
            case "mute":
                if (!player.hasPermission(MUTE_PERMISSION)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                boolean nowMuted = !chatMuted.get();
                chatMuted.set(nowMuted);
                if (nowMuted) {
                    ChatModule.broadcastAuthed(plugin, Messages.of(plugin.translator(), TranslationKey.CHAT_MUTED_BROADCAST, player.getName()));
                } else {
                    ChatModule.broadcastAuthed(plugin, Messages.of(plugin.translator(), TranslationKey.CHAT_UNMUTED_BROADCAST, player.getName()));
                }
                break;
            default:
                Messages.send(player, translator, TranslationKey.CHAT_USAGE);
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean shout = source.getSender().hasPermission(shoutPermission());
        boolean admin = source.getSender().hasPermission(CLEAR_PERMISSION);
        if (args.length <= 1) {
            List<String> visible;
            if (admin) {
                visible = List.of("menu", "shout", "toggle", "mentions", "clear", "mute");
            } else if (shout) {
                visible = List.of("menu", "shout", "toggle", "mentions");
            } else {
                visible = List.of("menu", "toggle", "mentions");
            }
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        if (shout && args[0].equalsIgnoreCase("shout")) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        if (args[0].equalsIgnoreCase("toggle") || args[0].equalsIgnoreCase("mentions") || (admin && args[0].equalsIgnoreCase("mute"))) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        return List.of();
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}

public final class ChatModule {
    private static io.papermc.paper.threadedregions.scheduler.ScheduledTask announcementTask;

    private static final MiniMessage COLOR_TAGS = MiniMessage.builder()
            .tags(TagResolver.resolver(StandardTags.color(), StandardTags.decorations(), StandardTags.reset()))
            .build();

    private static final MiniMessage FORMAT_TAGS = MiniMessage.builder()
            .tags(TagResolver.resolver(
                    StandardTags.color(),
                    StandardTags.decorations(),
                    StandardTags.reset(),
                    StandardTags.gradient(),
                    StandardTags.rainbow(),
                    StandardTags.transition()))
            .build();

    private ChatModule() {
    }

    static Component playerMessage(String text, boolean colorPermission, boolean miniMessagePermission) {
        if (miniMessagePermission) {
            return FORMAT_TAGS.deserialize(text);
        }
        if (colorPermission) {
            return COLOR_TAGS.deserialize(text);
        }
        return Component.text(text);
    }

    public static void disable() {
        if (announcementTask != null) {
            announcementTask.cancel();
            announcementTask = null;
        }
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, ChatSettings settings) {
        long start = System.nanoTime();
        Set<UUID> shoutEnabled = ConcurrentHashMap.newKeySet();
        Set<UUID> chatHidden = ConcurrentHashMap.newKeySet();
        Set<UUID> mentionsDisabled = ConcurrentHashMap.newKeySet();
        AtomicBoolean chatMuted = new AtomicBoolean(false);

        ChatFormatter formatter = new ChatFormatter(settings, plugin);
        ChatModeration moderation = new ChatModeration(settings.moderation());

        ChatListener listener = new ChatListener(settings, formatter, moderation, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, plugin);
        plugin.registerEvents("chat", listener);
        ChatSubcommand cmd = new ChatSubcommand(plugin, plugin::translator, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, settings);
        plugin.onModuleReload("chat", () -> {
            ChatSettings updated = plugin.config().chat();
            listener.update(updated);
            formatter.update(updated);
            moderation.update(updated.moderation());
            cmd.update(updated);
            startAnnouncements(plugin, updated);
        });

        if (znCommand != null) {
            znCommand.registerHandler("chat", null, cmd);
        }

        plugin.permission(ChatSubcommand.SHOUT_PERMISSION, PermissionDefault.OP);
        plugin.permission(ChatSubcommand.CLEAR_PERMISSION, PermissionDefault.OP);
        plugin.permission(ChatSubcommand.MUTE_PERMISSION, PermissionDefault.OP);
        plugin.permission(ChatSubcommand.TOGGLE_PERMISSION, PermissionDefault.TRUE);
        plugin.permission("zn.chat.color", PermissionDefault.OP);
        plugin.permission("zn.chat.minimessage", PermissionDefault.OP);
        plugin.permission("zn.chat.bypass.cooldown", PermissionDefault.OP);
        plugin.permission("zn.chat.bypass.mute", PermissionDefault.OP);
        plugin.permission("zn.chat.bypass.clear", PermissionDefault.OP);

        startAnnouncements(plugin, settings);

        return (System.nanoTime() - start) / 1_000_000;
    }

    private static synchronized void startAnnouncements(ZellysNexus plugin, ChatSettings settings) {
        disable();
        if (settings.announcements().enabled() && !settings.announcements().messages().isEmpty()) {
            List<String> messages = settings.announcements().messages();
            String prefix = settings.announcements().prefix();
            AtomicInteger index = new AtomicInteger(0);
            long intervalSec = Math.max(10, settings.announcements().intervalSeconds());
            announcementTask = plugin.getServer().getAsyncScheduler().runAtFixedRate(plugin, task -> {
                if (messages.isEmpty() || plugin.getServer().getOnlinePlayers().isEmpty()) {
                    return;
                }
                int idx = index.getAndUpdate(cur -> (cur + 1) % messages.size());
                String raw = prefix + messages.get(idx);
                broadcastAuthed(plugin, MiniMessage.miniMessage().deserialize(raw));
            }, intervalSec, intervalSec, TimeUnit.SECONDS);
        }
    }

    static void broadcastAuthed(ZellysNexus plugin, Component message) {
        if (plugin == null || plugin.getServer() == null) {
            return;
        }
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                p.sendMessage(message);
            }
        }
        plugin.getServer().getConsoleSender().sendMessage(message);
    }
}
