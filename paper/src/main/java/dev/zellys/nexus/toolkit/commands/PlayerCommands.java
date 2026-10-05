/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

public final class PlayerCommands extends DomainCommands {

    private static final int DEFAULT_NEAR_RADIUS = 100;
    private static final List<String> SPEEDS = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
    private static final List<String> MAIL_ACTIONS = List.of("read", "send", "clear");

    private static final List<String> GAMEMODES = List.of("adventure", "creative", "spectator", "survival");

    private static final Set<String> OPEN = Set.of("ping", "near", "msg", "reply", "msgtoggle", "realname", "suicide", "mail", "nick", "getpos", "seen", "helpop");

    private final int nearRadius;

    public PlayerCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public PlayerCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_NEAR_RADIUS);
    }

    public PlayerCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int nearRadius) {
        super(plugin, data, translator, "player");
        this.nearRadius = nearRadius;
        registerHandlers();
        declarePermissions(OPEN);
    }

    @Override
    protected List<String> legacyNodes(String action) {
        return action.equals("socialspy") ? List.of("zn.toolkit.mod") : List.of();
    }

    public SubcommandHandler healHandler() {
        return handler("heal");
    }

    public SubcommandHandler feedHandler() {
        return handler("feed");
    }

    public SubcommandHandler flyHandler() {
        return handler("fly");
    }

    public SubcommandHandler godHandler() {
        return handler("god");
    }

    public SubcommandHandler speedHandler() {
        return handler("speed");
    }

    public SubcommandHandler workbenchHandler() {
        return handler("workbench");
    }

    public SubcommandHandler enderchestHandler() {
        return handler("enderchest");
    }

    public SubcommandHandler disposalHandler() {
        return handler("disposal");
    }

    public SubcommandHandler hatHandler() {
        return handler("hat");
    }

    public SubcommandHandler pingHandler() {
        return handler("ping");
    }

    public SubcommandHandler nearHandler() {
        return handler("near");
    }

    public SubcommandHandler msgHandler() {
        return handler("msg");
    }

    public SubcommandHandler replyHandler() {
        return handler("reply");
    }

    public SubcommandHandler msgtoggleHandler() {
        return handler("msgtoggle");
    }

    public SubcommandHandler socialspyHandler() {
        return handler("socialspy");
    }

    public SubcommandHandler nickHandler() {
        return handler("nick");
    }

    public SubcommandHandler realnameHandler() {
        return handler("realname");
    }

    public SubcommandHandler suicideHandler() {
        return handler("suicide");
    }

    public SubcommandHandler mailHandler() {
        return handler("mail");
    }

    private void registerHandlers() {
        register("heal", this::executeHeal, (s, a) -> playerNames(a, 0), true);
        register("feed", this::executeFeed, (s, a) -> playerNames(a, 0), true);
        register("fly", this::executeFly, (s, a) -> playerNames(a, 0), true);
        register("god", this::executeGod, (s, a) -> playerNames(a, 0), true);
        register("speed", this::executeSpeed, this::suggestSpeed, true);
        register("workbench", this::executeWorkbench, (s, a) -> List.of(), false);
        register("enderchest", this::executeEnderchest, (s, a) -> List.of(), false);
        register("disposal", this::executeDisposal, (s, a) -> List.of(), false);
        register("hat", this::executeHat, (s, a) -> List.of(), false);
        register("ping", this::executePing, (s, a) -> playerNames(a, 0), true);
        register("near", this::executeNear, (s, a) -> List.of(), false);
        register("msg", this::executeMsg, (s, a) -> playerNames(a, 0), true);
        register("reply", this::executeReply, (s, a) -> List.of(), false);
        alias("r", "reply");
        register("msgtoggle", this::executeMsgtoggle, (s, a) -> List.of(), false);
        register("socialspy", this::executeSocialspy, (s, a) -> List.of(), false);
        register("nick", this::executeNick, (s, a) -> List.of(), false);
        register("realname", this::executeRealname, (s, a) -> playerNames(a, 0), true);
        register("suicide", this::executeSuicide, (s, a) -> List.of(), false);
        register("mail", this::executeMail, this::suggestMail, true);
        register("getpos", this::executeGetpos, (s, a) -> List.of(), false);
        register("seen", this::executeSeen, (s, a) -> playerNames(a, 0), true);
        register("helpop", this::executeHelpop, (s, a) -> List.of(), true);
        register("more", this::executeMore, (s, a) -> List.of(), false);
        register("repair", this::executeRepair, (s, a) -> List.of(), false);
        register("unlimited", this::executeUnlimited, (s, a) -> List.of(), false);
        register("gamemode", this::executeGamemode, this::suggestGamemode, true);
    }

    private void executeGetpos(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location l = player.getLocation();
        send(player, TranslationKey.TOOLKIT_GETPOS, player.getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ(), l.getWorld().getName());
    }

    private void executeSeen(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            send(sender, TranslationKey.TOOLKIT_USAGE_TARGET, "seen");
            return;
        }
        if (findPlayer(args[0]) != null) {
            send(sender, TranslationKey.TOOLKIT_SEEN, args[0], "0s");
            return;
        }
        Long last = null;
        for (Map.Entry<UUID, Long> entry : data.lastSeen.entrySet()) {
            String name = Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(entry.getKey()).getName() : null;
            if (name != null && name.equalsIgnoreCase(args[0])) {
                last = entry.getValue();
            }
        }
        if (last == null) {
            send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        send(sender, TranslationKey.TOOLKIT_SEEN, args[0], formatElapsed(System.currentTimeMillis() - last));
    }

    private static String formatElapsed(long millis) {
        long seconds = Math.max(0L, millis / 1000);
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        }
        return secs + "s";
    }

    private void executeHelpop(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TEXT, "helpop");
            return;
        }
        String text = String.join(" ", args);
        for (Player online : onlinePlayers()) {
            if (online.hasPermission("zn.moderation.kick") || online.hasPermission("zn.toolkit.mod") || online.hasPermission("zn.toolkit.admin") || online.hasPermission("zn.admin")) {
                send(online, TranslationKey.TOOLKIT_HELPOP, source.getSender().getName(), text);
            }
        }
    }

    private void executeMore(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            return;
        }
        hand.setAmount(hand.getMaxStackSize());
        send(player, TranslationKey.TOOLKIT_MORE);
    }

    private void executeRepair(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR || !(hand.getItemMeta() instanceof Damageable damageable)) {
            send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            return;
        }
        damageable.setDamage(0);
        hand.setItemMeta(damageable);
        send(player, TranslationKey.TOOLKIT_REPAIRED);
    }

    private void executeUnlimited(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (data.unlimited.remove(player.getUniqueId())) {
            send(player, TranslationKey.TOOLKIT_UNLIMITED_OFF, "");
        } else {
            data.unlimited.add(player.getUniqueId());
            send(player, TranslationKey.TOOLKIT_UNLIMITED_ON, "");
        }
    }

    private void executeGamemode(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_GAMEMODE);
            return;
        }
        GameMode mode;
        try {
            mode = GameMode.valueOf(args[0].toUpperCase());
        } catch (IllegalArgumentException e) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_GAMEMODE);
            return;
        }
        Player target = targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> target.setGameMode(mode));
        send(source.getSender(), TranslationKey.TOOLKIT_GAMEMODE_SET, mode.name());
    }

    private Collection<String> suggestGamemode(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? startingWith(GAMEMODES, args, 0) : playerNames(args, 1);
    }

    private void executeHeal(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> {
            var attr = target.getAttribute(Attribute.MAX_HEALTH);
            target.setHealth(attr != null ? attr.getValue() : 20.0);
        });
        send(source.getSender(), TranslationKey.TOOLKIT_HEALED, target.getName());
    }

    private void executeFeed(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> target.setFoodLevel(20));
        send(source.getSender(), TranslationKey.TOOLKIT_FED, target.getName());
    }

    private void executeFly(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.flyMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        runOnOwner(target, () -> target.setAllowFlight(enable));
        notifyToggle(source.getSender(), target, enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
    }

    private void executeGod(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.godMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        notifyToggle(source.getSender(), target, enable ? TranslationKey.TOOLKIT_GOD_ON : TranslationKey.TOOLKIT_GOD_OFF);
    }

    private void notifyToggle(CommandSender sender, Player target, TranslationKey key) {
        send(target, key);
        if (!sender.equals(target)) {
            send(sender, key);
        }
    }

    private void executeSpeed(CommandSourceStack source, String[] args) {
        float value;
        try {
            value = args.length > 0 ? Float.parseFloat(args[0]) : -1.0f;
        } catch (NumberFormatException e) {
            value = -1.0f;
        }
        if (value < 1.0f || value > 10.0f) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SPEED);
            return;
        }
        Player target = targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        float scaled = value / 10.0f;
        runOnOwner(target, () -> {
            target.setWalkSpeed(scaled);
            target.setFlySpeed(scaled);
        });
        send(source.getSender(), TranslationKey.TOOLKIT_SPEED_SET, args[0]);
    }

    private void executeWorkbench(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openWorkbench(null, true);
        send(player, TranslationKey.TOOLKIT_WORKBENCH);
    }

    private void executeEnderchest(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openInventory(player.getEnderChest());
        send(player, TranslationKey.TOOLKIT_ENDERCHEST_OPENED);
    }

    private void executeDisposal(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openInventory(Bukkit.createInventory(null, 54, Component.text(translator().get(TranslationKey.TOOLKIT_DISPOSAL_TITLE))));
        send(player, TranslationKey.TOOLKIT_DISPOSAL);
    }

    private void executeHat(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            return;
        }
        ItemStack helmet = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand);
        player.getInventory().setItemInMainHand(helmet);
        send(player, TranslationKey.TOOLKIT_HAT_SET);
    }

    private void executePing(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target != null) {
            send(source.getSender(), TranslationKey.TOOLKIT_PING, target.getName(), target.getPing());
        }
    }

    private void executeNear(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        Location origin = player.getLocation();
        double radiusSquared = (double) nearRadius * nearRadius;
        List<Player> candidates = onlinePlayers().stream()
                .filter(online -> !online.equals(player))
                .map(online -> (Player) online)
                .toList();
        ConcurrentLinkedQueue<String> names = new ConcurrentLinkedQueue<>();
        if (candidates.isEmpty()) {
            sendNear(player, names);
            return;
        }
        AtomicInteger pending = new AtomicInteger(candidates.size());
        for (Player candidate : candidates) {
            runOnOwner(candidate, () -> {
                Location at = candidate.getLocation();
                if (world.equals(at.getWorld()) && at.distanceSquared(origin) <= radiusSquared) {
                    names.add(candidate.getName());
                }
                if (pending.decrementAndGet() == 0) {
                    sendNear(player, names);
                }
            });
        }
    }

    private void sendNear(Player player, ConcurrentLinkedQueue<String> names) {
        List<String> sorted = names.stream().sorted().toList();
        runOnOwner(player, () -> {
            if (sorted.isEmpty()) {
                send(player, TranslationKey.TOOLKIT_NEAR_NONE);
            } else {
                send(player, TranslationKey.TOOLKIT_NEAR, String.join(", ", sorted));
            }
        });
    }

    private void executeMsg(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_MSG);
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        deliver(source.getSender(), target, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
    }

    private void executeReply(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_REPLY);
            return;
        }
        UUID last = data.lastMessager.get(player.getUniqueId());
        Player target = last != null && Bukkit.getServer() != null ? Bukkit.getPlayer(last) : null;
        if (target == null) {
            send(player, TranslationKey.TOOLKIT_NO_REPLY);
            return;
        }
        deliver(player, target, String.join(" ", args));
    }

    private void deliver(CommandSender from, Player target, String text) {
        if (data.msgToggle.getOrDefault(target.getUniqueId(), false)) {
            return;
        }
        send(target, TranslationKey.TOOLKIT_MSG_RECEIVED, from.getName(), text);
        send(from, TranslationKey.TOOLKIT_MSG_SENT, target.getName(), text);
        if (from instanceof Player sender) {
            data.lastMessager.put(target.getUniqueId(), sender.getUniqueId());
            data.lastMessager.put(sender.getUniqueId(), target.getUniqueId());
        }
        for (Player online : onlinePlayers()) {
            if (!online.equals(from) && !online.equals(target) && data.socialSpy.getOrDefault(online.getUniqueId(), false)) {
                send(online, TranslationKey.TOOLKIT_MSG_RECEIVED, from.getName() + " -> " + target.getName(), text);
            }
        }
    }

    private void executeMsgtoggle(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = data.msgToggle.merge(player.getUniqueId(), true, (old, unused) -> !old);
        send(player, enable ? TranslationKey.TOOLKIT_MSG_TOGGLE_ON : TranslationKey.TOOLKIT_MSG_TOGGLE_OFF);
    }

    private void executeSocialspy(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = data.socialSpy.merge(player.getUniqueId(), true, (old, unused) -> !old);
        send(player, enable ? TranslationKey.TOOLKIT_SOCIALSPY_ON : TranslationKey.TOOLKIT_SOCIALSPY_OFF);
    }

    private void executeNick(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            data.nicknames.remove(player.getUniqueId());
            data.saveNicknames();
            player.displayName(null);
            send(player, TranslationKey.TOOLKIT_NICK_RESET, player.getName());
            return;
        }
        String nick = String.join(" ", args);
        data.nicknames.put(player.getUniqueId(), nick);
        data.saveNicknames();
        player.displayName(Component.text(nick));
        send(player, TranslationKey.TOOLKIT_NICK_SET, player.getName(), nick);
    }

    private void executeRealname(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_REALNAME);
            return;
        }
        String result = args[0];
        for (Map.Entry<UUID, String> entry : data.nicknames.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(args[0])) {
                Player found = Bukkit.getServer() != null ? Bukkit.getPlayer(entry.getKey()) : null;
                result = found != null ? found.getName() : entry.getKey().toString();
            }
        }
        send(source.getSender(), TranslationKey.TOOLKIT_REALNAME, result);
    }

    private void executeSuicide(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.setHealth(0.0);
        send(player, TranslationKey.TOOLKIT_SUICIDE);
    }

    private void executeMail(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String action = args.length > 0 ? args[0].toLowerCase() : "";
        switch (action) {
            case "read" -> {
                if (sender instanceof Player player) {
                    List<String> inbox = data.mail.getOrDefault(player.getUniqueId(), List.of());
                    if (inbox.isEmpty()) {
                        send(player, TranslationKey.TOOLKIT_MAIL_NONE);
                    } else {
                        for (String line : inbox) {
                            send(player, TranslationKey.TOOLKIT_MAIL_READ, line);
                        }
                    }
                } else {
                    send(sender, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "clear" -> {
                if (sender instanceof Player player) {
                    data.mail.remove(player.getUniqueId());
                    data.saveMail();
                    send(player, TranslationKey.TOOLKIT_MAIL_CLEARED);
                } else {
                    send(sender, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "send" -> {
                if (args.length < 3) {
                    send(sender, TranslationKey.TOOLKIT_MAIL_USAGE);
                    return;
                }
                Player target = findPlayer(args[1]);
                if (target == null) {
                    send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                    return;
                }
                String text = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                data.mail.computeIfAbsent(target.getUniqueId(), k -> new CopyOnWriteArrayList<>()).add(sender.getName() + ": " + text);
                data.saveMail();
                send(sender, TranslationKey.TOOLKIT_MAIL_SENT, target.getName());
            }
            default -> send(sender, TranslationKey.TOOLKIT_MAIL_USAGE);
        }
    }

    private Collection<String> suggestSpeed(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? startingWith(SPEEDS, args, 0) : playerNames(args, 1);
    }

    private Collection<String> suggestMail(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return startingWith(MAIL_ACTIONS, args, 0);
        }
        return args[0].equalsIgnoreCase("send") ? playerNames(args, 1) : List.of();
    }
}
