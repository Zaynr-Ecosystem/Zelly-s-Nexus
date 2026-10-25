/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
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
import java.util.LinkedHashMap;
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
    private final ChatSettings settings;
    private final ChatFormatter formatter;
    private final ChatModeration moderation;
    private final Set<UUID> shoutEnabled;
    private final Set<UUID> chatHidden;
    private final Set<UUID> mentionsDisabled;
    private final AtomicBoolean chatMuted;
    private final ZellysNexus plugin;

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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        if (chatMuted.get() && !player.hasPermission("zn.chat.bypass.mute")) {
            event.setCancelled(true);
            player.sendMessage(MiniMessage.miniMessage().deserialize("<red>The chat is currently muted by an administrator.</red>"));
            return;
        }

        String rawPlain = PlainTextComponentSerializer.plainText().serialize(event.message());

        ChatModeration.ModerationResult mod = moderation.check(player, rawPlain);
        if (mod.cancelled()) {
            event.setCancelled(true);
            if (mod.cancelReason() != null && mod.cancelReason().startsWith("cooldown:")) {
                String sec = mod.cancelReason().substring("cooldown:".length());
                player.sendMessage(MiniMessage.miniMessage().deserialize("<red>Please wait <yellow>" + sec + "s</yellow> before sending another message.</red>"));
            } else if ("duplicate".equals(mod.cancelReason())) {
                player.sendMessage(MiniMessage.miniMessage().deserialize("<red>Please do not send identical messages consecutively.</red>"));
            } else if ("swear".equals(mod.cancelReason())) {
                player.sendMessage(MiniMessage.miniMessage().deserialize("<red>Your message contains prohibited language.</red>"));
            }
            return;
        }

        boolean isGlobal = false;
        String processedText = mod.processedMessage();
        String shoutPrefix = settings.shoutPrefix();

        if (shoutPrefix != null && !shoutPrefix.isBlank() && processedText.startsWith(shoutPrefix)) {
            if (player.hasPermission(ChatSubcommand.SHOUT_PERMISSION)) {
                isGlobal = true;
                processedText = processedText.substring(shoutPrefix.length()).stripLeading();
            }
        } else if (shoutEnabled.contains(player.getUniqueId()) || "global".equalsIgnoreCase(settings.defaultChannel())) {
            isGlobal = true;
        }

        Component messageComp;
        if (player.hasPermission("zn.chat.color") || player.hasPermission("zn.chat.minimessage")) {
            messageComp = MiniMessage.miniMessage().deserialize(processedText);
        } else {
            messageComp = Component.text(processedText);
        }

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
            event.viewers().removeIf(audience -> {
                if (audience instanceof Player p) {
                    if (p.getWorld().equals(player.getWorld())) {
                        return p.getLocation().distanceSquared(player.getLocation()) > radiusSq;
                    }
                    return true;
                }
                return false;
            });
        }

        final boolean globalFlag = isGlobal;
        final Component finalMsg = messageComp;
        event.renderer((source, sourceDisplayName, originalMsg, viewer) -> formatter.format(source, sourceDisplayName, finalMsg, globalFlag));

        formatter.triggerMentionAlerts(player, processedText, mentionsDisabled);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        moderation.clearPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Component originalDeath = event.deathMessage();
        if (originalDeath == null) {
            return;
        }

        boolean showCoords = false;
        if (plugin != null) {
            showCoords = plugin.getConfig().getBoolean("chat.death.show-coordinates", false);
        }

        Component deathComp = Component.text("☠ ", net.kyori.adventure.text.format.NamedTextColor.RED)
                .append(originalDeath.colorIfAbsent(net.kyori.adventure.text.format.NamedTextColor.GRAY));

        if (showCoords && victim.getLocation() != null) {
            org.bukkit.Location loc = victim.getLocation();
            String coords = String.format(" (%d, %d, %d)", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            deathComp = deathComp.append(Component.text(coords, net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY));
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
        Translator translator = plugin != null ? plugin.translator() : null;
        String hasCompleted = (translator != null)
                ? translator.get(TranslationKey.CHAT_ADVANCEMENT_HAS_COMPLETED)
                : "has completed";
        String frameDesc = switch (frame) {
            case CHALLENGE -> (translator != null) ? translator.get(TranslationKey.CHAT_ADVANCEMENT_CHALLENGE) : "the challenge";
            case GOAL -> (translator != null) ? translator.get(TranslationKey.CHAT_ADVANCEMENT_GOAL) : "the goal";
            default -> (translator != null) ? translator.get(TranslationKey.CHAT_ADVANCEMENT_TASK) : "the advancement";
        };

        Component advTitle = display.title();
        Component advDesc = display.description();

        Component hoverInfo = Component.text()
                .append(advTitle)
                .append(Component.newline())
                .append(advDesc)
                .build();

        net.kyori.adventure.text.format.NamedTextColor titleColor = (frame == io.papermc.paper.advancement.AdvancementDisplay.Frame.CHALLENGE)
                ? net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE
                : net.kyori.adventure.text.format.NamedTextColor.GREEN;

        Component msg = Component.text(player.getName(), net.kyori.adventure.text.format.NamedTextColor.YELLOW)
                .append(Component.text(" " + hasCompleted + " " + frameDesc + " [", net.kyori.adventure.text.format.NamedTextColor.WHITE))
                .append(advTitle.colorIfAbsent(titleColor))
                .append(Component.text("]", net.kyori.adventure.text.format.NamedTextColor.WHITE))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(hoverInfo));

        if (plugin != null) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (!chatHidden.contains(p.getUniqueId())) {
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
    private final dev.zellys.nexus.dialog.DialogManager dialogs;

    ChatSubcommand(
            ZellysNexus plugin,
            Supplier<Translator> translators,
            Set<UUID> shoutEnabled,
            Set<UUID> chatHidden,
            Set<UUID> mentionsDisabled,
            AtomicBoolean chatMuted,
            dev.zellys.nexus.dialog.DialogManager dialogs
    ) {
        this.plugin = plugin;
        this.translators = translators;
        this.shoutEnabled = shoutEnabled;
        this.chatHidden = chatHidden;
        this.mentionsDisabled = mentionsDisabled;
        this.chatMuted = chatMuted;
        this.dialogs = dialogs;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (dialogs != null && dialogs.useDialogs()) {
                ChatMenu.show(translator, player, shoutEnabled, chatHidden);
                return;
            }
            player.sendMessage(Messages.of(translator, TranslationKey.CHAT_USAGE));
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "shout":
                if (!player.hasPermission(SHOUT_PERMISSION)) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                if (args.length > 1) {
                    if (args[1].equalsIgnoreCase("on")) {
                        shoutEnabled.add(player.getUniqueId());
                        player.sendMessage(Messages.of(translator, TranslationKey.CHAT_SHOUT_ON));
                    } else if (args[1].equalsIgnoreCase("off")) {
                        shoutEnabled.remove(player.getUniqueId());
                        player.sendMessage(Messages.of(translator, TranslationKey.CHAT_SHOUT_OFF));
                    }
                } else {
                    if (shoutEnabled.contains(player.getUniqueId())) {
                        shoutEnabled.remove(player.getUniqueId());
                        player.sendMessage(Messages.of(translator, TranslationKey.CHAT_SHOUT_OFF));
                    } else {
                        shoutEnabled.add(player.getUniqueId());
                        player.sendMessage(Messages.of(translator, TranslationKey.CHAT_SHOUT_ON));
                    }
                }
                break;
            case "toggle":
                if (chatHidden.contains(player.getUniqueId())) {
                    chatHidden.remove(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.CHAT_TOGGLE_OFF));
                } else {
                    chatHidden.add(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.CHAT_TOGGLE_ON));
                }
                break;
            case "mentions":
                if (mentionsDisabled.contains(player.getUniqueId())) {
                    mentionsDisabled.remove(player.getUniqueId());
                    player.sendMessage(MiniMessage.miniMessage().deserialize("<green>Chat mentions enabled.</green>"));
                } else {
                    mentionsDisabled.add(player.getUniqueId());
                    player.sendMessage(MiniMessage.miniMessage().deserialize("<yellow>Chat mentions disabled.</yellow>"));
                }
                break;
            case "clear":
                if (!player.hasPermission(CLEAR_PERMISSION)) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                for (Player target : plugin.getServer().getOnlinePlayers()) {
                    if (!target.hasPermission("zn.chat.bypass.clear")) {
                        for (int i = 0; i < 100; i++) {
                            target.sendMessage(Component.empty());
                        }
                    }
                }
                plugin.getServer().broadcast(MiniMessage.miniMessage().deserialize("<gold>Chat has been cleared by <yellow>" + player.getName() + "</yellow>.</gold>"));
                break;
            case "mute":
                if (!player.hasPermission(MUTE_PERMISSION)) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                boolean nowMuted = !chatMuted.get();
                chatMuted.set(nowMuted);
                if (nowMuted) {
                    plugin.getServer().broadcast(MiniMessage.miniMessage().deserialize("<red><bold>Chat has been globally muted by " + player.getName() + ".</bold></red>"));
                } else {
                    plugin.getServer().broadcast(MiniMessage.miniMessage().deserialize("<green><bold>Chat has been globally unmuted by " + player.getName() + ".</bold></green>"));
                }
                break;
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.CHAT_USAGE));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean shout = source.getSender().hasPermission(SHOUT_PERMISSION);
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

    private ChatModule() {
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

        plugin.registerEvents("chat",
                new ChatListener(settings, formatter, moderation, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, plugin)
        );

        ChatSubcommand cmd = new ChatSubcommand(plugin, plugin::translator, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, plugin.dialogs());

        if (znCommand != null) {
            znCommand.registerHandler("chat", "c", cmd);
            znCommand.menuRegistry().register(new dev.zellys.nexus.command.MenuRegistry.MenuEntry(
                    "chat",
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_CHAT,
                    dev.zellys.nexus.common.translation.TranslationKey.DIALOG_ROOT_CHAT_TIP,
                    dev.zellys.nexus.common.dialog.DialogPalette.SOFT_BLUE,
                    cmd::canUse,
                    40,
                    (player, back) -> ChatMenu.show(plugin.translator(), player, shoutEnabled, chatHidden, back)
            ));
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

        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("shout", SubcommandHandler.forward(cmd, ChatSubcommand.SHOUT_PERMISSION, "shout"));
        aliases.put("chattoggle", SubcommandHandler.forward(cmd, ChatSubcommand.TOGGLE_PERMISSION, "toggle"));
        aliases.put("hidechat", SubcommandHandler.forward(cmd, ChatSubcommand.TOGGLE_PERMISSION, "toggle"));
        aliases.put("chatclear", SubcommandHandler.forward(cmd, ChatSubcommand.CLEAR_PERMISSION, "clear"));
        aliases.put("chatmute", SubcommandHandler.forward(cmd, ChatSubcommand.MUTE_PERMISSION, "mute"));
        plugin.registerRootAliases(aliases);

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
                plugin.getServer().broadcast(MiniMessage.miniMessage().deserialize(raw));
            }, intervalSec, intervalSec, TimeUnit.SECONDS);
        }

        return (System.nanoTime() - start) / 1_000_000;
    }
}
