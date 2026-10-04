/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.chat;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.permissions.PermissionDefault;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

final class ChatListener implements Listener {
    private final Set<UUID> shoutEnabled;
    private final Set<UUID> chatHidden;
    private final double localRadiusSquared;

    ChatListener(Set<UUID> shoutEnabled, Set<UUID> chatHidden) {
        this(shoutEnabled, chatHidden, 10000.0);
    }

    ChatListener(Set<UUID> shoutEnabled, Set<UUID> chatHidden, double localRadiusSquared) {
        this.shoutEnabled = shoutEnabled;
        this.chatHidden = chatHidden;
        this.localRadiusSquared = localRadiusSquared;
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        
        event.viewers().removeIf(audience -> audience instanceof Player && chatHidden.contains(((Player) audience).getUniqueId()));

        if (!shoutEnabled.contains(player.getUniqueId())) {
            event.viewers().removeIf(audience -> {
                if (audience instanceof Player p) {
                    if (p.getWorld().equals(player.getWorld())) {
                        return p.getLocation().distanceSquared(player.getLocation()) > localRadiusSquared;
                    }
                    return true;
                }
                return false;
            });
        }

        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        Component msg = event.message();

        if (plain.contains("[item]")) {
            Material material = player.getInventory().getItemInMainHand().getType();
            if (!material.isAir()) {
                msg = msg.replaceText(builder -> builder.matchLiteral("[item]").replacement(Component.translatable(material.translationKey())));
            }
        }

        if (plain.contains("[inv]")) {
            msg = msg.replaceText(builder -> builder.matchLiteral("[inv]").replacement(
                    Component.text("[Inventory]").color(NamedTextColor.GOLD)
                            .clickEvent(ClickEvent.runCommand("/zn inv see " + player.getName()))
                            .hoverEvent(HoverEvent.showText(Component.text("Click to view inventory")))
            ));
        }

        if (plain.contains("[ender]")) {
            msg = msg.replaceText(builder -> builder.matchLiteral("[ender]").replacement(
                    Component.text("[Ender Chest]").color(NamedTextColor.LIGHT_PURPLE)
                            .clickEvent(ClickEvent.runCommand("/zn inv endersee " + player.getName()))
                            .hoverEvent(HoverEvent.showText(Component.text("Click to view ender chest")))
            ));
        }

        event.message(msg);
    }
}

final class ChatSubcommand implements SubcommandHandler {
    static final String SHOUT_PERMISSION = "zn.chat.shout";
    private final Supplier<Translator> translators;
    private final Set<UUID> shoutEnabled;
    private final Set<UUID> chatHidden;
    private final dev.zellys.nexus.dialog.DialogManager dialogs;

    ChatSubcommand(Supplier<Translator> translators, Set<UUID> shoutEnabled, Set<UUID> chatHidden, dev.zellys.nexus.dialog.DialogManager dialogs) {
        this.translators = translators;
        this.shoutEnabled = shoutEnabled;
        this.chatHidden = chatHidden;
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
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.CHAT_USAGE));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        boolean shout = source.getSender().hasPermission(SHOUT_PERMISSION);
        if (args.length <= 1) {
            List<String> visible = shout ? List.of("menu", "shout", "toggle") : List.of("menu", "toggle");
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        if (shout && args[0].equalsIgnoreCase("shout")) {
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
    private ChatModule() {
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, dev.zellys.nexus.config.NexusConfig.ChatSettings settings) {
        long start = System.nanoTime();
        Set<UUID> shoutEnabled = ConcurrentHashMap.newKeySet();
        Set<UUID> chatHidden = ConcurrentHashMap.newKeySet();
        double radiusSq = settings.localRadiusSquared();
        plugin.getServer().getPluginManager().registerEvents(new ChatListener(shoutEnabled, chatHidden, radiusSq), plugin);
        ChatSubcommand cmd = new ChatSubcommand(plugin::translator, shoutEnabled, chatHidden, plugin.dialogs());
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
        Map<String, SubcommandHandler> aliases = new LinkedHashMap<>();
        aliases.put("shout", SubcommandHandler.forward(cmd, ChatSubcommand.SHOUT_PERMISSION, "shout"));
        aliases.put("chattoggle", SubcommandHandler.forward(cmd, null, "toggle"));
        aliases.put("hidechat", SubcommandHandler.forward(cmd, null, "toggle"));
        plugin.registerRootAliases(aliases);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
