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
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ModerationCommands extends DomainCommands {

    private static final int DEFAULT_BURN_TICKS = 100;
    private static final Set<String> MOD_ACTIONS = Set.of(
            "kick", "kickall", "kill", "mute", "unmute", "jail", "unjail", "togglejail",
            "jails", "jailedplayers", "burn", "extinguish", "lightning", "whois"
    );
    private static final Set<String> JAIL_FAMILY = Set.of("unjail", "togglejail", "jails", "jailedplayers");

    private final int burnTicks;

    public ModerationCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_BURN_TICKS);
    }

    public ModerationCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int burnTicks) {
        super(plugin, data, translator, "moderation");
        this.burnTicks = burnTicks;
        registerHandlers();
        declarePermissions(Set.of());
    }

    @Override
    protected List<String> legacyNodes(String action) {
        List<String> nodes = new ArrayList<>();
        if (MOD_ACTIONS.contains(action)) {
            nodes.add("zn.toolkit.mod");
        }
        if (action.equals("unmute")) {
            nodes.add("zn.moderation.mute");
        }
        if (JAIL_FAMILY.contains(action)) {
            nodes.add("zn.moderation.jail");
        }
        return nodes;
    }

    private void registerHandlers() {
        register("kick", this::executeKick, (s, a) -> playerNames(a, 0), true);
        register("kickall", this::executeKickall, (s, a) -> List.of(), true);
        register("kill", this::executeKill, (s, a) -> playerNames(a, 0), true);
        register("vanish", this::executeVanish, (s, a) -> List.of(), false);
        register("mute", this::executeMute, (s, a) -> playerNames(a, 0), true);
        register("unmute", this::executeUnmute, (s, a) -> playerNames(a, 0), true);
        register("jail", this::executeJail, this::suggestJail, true);
        register("togglejail", this::executeTogglejail, this::suggestJail, true);
        register("unjail", this::executeUnjail, (s, a) -> playerNames(a, 0), true);
        register("setjail", this::executeSetjail, (s, a) -> List.of(), false);
        register("deljail", this::executeDeljail, (s, a) -> startingWith(List.copyOf(data.jails.keySet()), a, 0), true);
        register("jails", this::executeJails, (s, a) -> List.of(), true);
        register("jailedplayers", this::executeJailedplayers, (s, a) -> List.of(), true);
        register("sudo", this::executeSudo, (s, a) -> playerNames(a, 0), true);
        register("burn", this::executeBurn, (s, a) -> playerNames(a, 0), true);
        register("extinguish", this::executeExtinguish, (s, a) -> playerNames(a, 0), true);
        alias("ext", "extinguish");
        register("lightning", this::executeLightning, (s, a) -> playerNames(a, 0), true);
        register("whois", this::executeWhois, (s, a) -> playerNames(a, 0), true);
    }

    private Player requireTarget(CommandSourceStack source, String[] args, String action) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, action);
            return null;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
        }
        return target;
    }

    private void executeKick(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "kick");
        if (target == null) {
            return;
        }
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "-";
        runOnOwner(target, () -> target.kick(Component.text(reason)));
        send(source.getSender(), TranslationKey.TOOLKIT_KICKED, target.getName(), reason);
    }

    private void executeKickall(CommandSourceStack source, String[] args) {
        int kicked = 0;
        for (Player online : new ArrayList<>(onlinePlayers())) {
            if (!online.equals(source.getSender())) {
                runOnOwner(online, () -> online.kick());
                kicked++;
            }
        }
        send(source.getSender(), TranslationKey.TOOLKIT_KICKED_ALL, kicked);
    }

    private void executeKill(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> target.setHealth(0.0));
        send(source.getSender(), TranslationKey.TOOLKIT_KILLED, target.getName());
    }

    private void executeVanish(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = !data.vanished.getOrDefault(player.getUniqueId(), false);
        data.vanished.put(player.getUniqueId(), enable);
        player.setInvisible(enable);
        for (Player online : onlinePlayers()) {
            if (!online.equals(player)) {
                runOnOwner(online, () -> {
                    if (enable) {
                        online.hidePlayer(plugin, player);
                    } else {
                        online.showPlayer(plugin, player);
                    }
                });
            }
        }
        send(player, enable ? TranslationKey.TOOLKIT_VANISH_ON : TranslationKey.TOOLKIT_VANISH_OFF);
    }

    private void executeMute(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "mute");
        if (target != null) {
            data.muted.add(target.getUniqueId());
            send(source.getSender(), TranslationKey.TOOLKIT_MUTED, target.getName());
        }
    }

    private void executeUnmute(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "unmute");
        if (target != null) {
            data.muted.remove(target.getUniqueId());
            send(source.getSender(), TranslationKey.TOOLKIT_UNMUTED, target.getName());
        }
    }

    private void executeJail(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "jail");
        if (target != null) {
            imprison(source.getSender(), target, args);
        }
    }

    private void executeTogglejail(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "togglejail");
        if (target == null) {
            return;
        }
        if (data.jailed.containsKey(target.getUniqueId())) {
            release(source.getSender(), target);
        } else {
            imprison(source.getSender(), target, args);
        }
    }

    private void executeUnjail(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "unjail");
        if (target != null) {
            release(source.getSender(), target);
        }
    }

    private void imprison(CommandSender sender, Player target, String[] args) {
        String jailName = args.length >= 2 ? args[1].toLowerCase() : data.jails.keySet().stream().findFirst().orElse(null);
        Location jail = jailName != null ? data.jails.get(jailName) : null;
        if (jail == null) {
            send(sender, TranslationKey.TOOLKIT_NO_JAIL, jailName != null ? jailName : "-");
            return;
        }
        data.jailed.put(target.getUniqueId(), jailName);
        data.saveJailed();
        target.teleportAsync(jail);
        send(sender, TranslationKey.TOOLKIT_JAILED, target.getName(), jailName);
    }

    private void release(CommandSender sender, Player target) {
        data.jailed.remove(target.getUniqueId());
        data.saveJailed();
        send(sender, TranslationKey.TOOLKIT_UNJAILED, target.getName());
    }

    private void executeSetjail(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_JAIL, "setjail");
            return;
        }
        data.jails.put(args[0].toLowerCase(), player.getLocation());
        data.saveJails();
        send(player, TranslationKey.TOOLKIT_JAIL_SET, args[0]);
    }

    private void executeDeljail(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_JAIL, "deljail");
            return;
        }
        if (data.jails.remove(args[0].toLowerCase()) == null) {
            send(source.getSender(), TranslationKey.TOOLKIT_NO_JAIL, args[0]);
            return;
        }
        data.saveJails();
        send(source.getSender(), TranslationKey.TOOLKIT_JAIL_DELETED, args[0]);
    }

    private void executeJails(CommandSourceStack source, String[] args) {
        if (data.jails.isEmpty()) {
            send(source.getSender(), TranslationKey.TOOLKIT_JAIL_NONE);
        } else {
            send(source.getSender(), TranslationKey.TOOLKIT_JAIL_LIST, String.join(", ", data.jails.keySet()));
        }
    }

    private void executeJailedplayers(CommandSourceStack source, String[] args) {
        List<String> names = new ArrayList<>();
        for (UUID id : data.jailed.keySet()) {
            Player online = Bukkit.getServer() != null ? Bukkit.getPlayer(id) : null;
            names.add(online != null ? online.getName() : id.toString());
        }
        send(source.getSender(), TranslationKey.TOOLKIT_JAIL_PLAYERS, names.isEmpty() ? "-" : String.join(", ", names));
    }

    private void executeSudo(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SUDO);
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        String command = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        runOnOwner(target, () -> target.chat(command.startsWith("/") ? command : "/" + command));
        send(source.getSender(), TranslationKey.TOOLKIT_SUDO, target.getName(), command);
    }

    private void executeBurn(CommandSourceStack source, String[] args) {
        Player target = requireTarget(source, args, "burn");
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> target.setFireTicks(burnTicks));
        send(target, TranslationKey.TOOLKIT_BURNED, target.getName(), burnTicks / 20);
        if (!source.getSender().equals(target)) {
            send(source.getSender(), TranslationKey.TOOLKIT_BURNED, target.getName(), burnTicks / 20);
        }
    }

    private void executeExtinguish(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        runOnOwner(target, () -> target.setFireTicks(0));
        send(source.getSender(), TranslationKey.TOOLKIT_EXTINGUISHED, target.getName());
    }

    private void executeLightning(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length > 0) {
            Player target = findPlayer(args[0]);
            if (target == null) {
                send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                return;
            }
            runOnOwner(target, () -> strike(sender, target.getLocation()));
            return;
        }
        if (!(sender instanceof Player player)) {
            send(sender, TranslationKey.CMD_PLAYER_ONLY);
            return;
        }
        Block block = player.getTargetBlockExact(32);
        Location at = block != null ? block.getLocation() : player.getLocation();
        if (plugin != null) {
            ThreadRouter.region(plugin, at, () -> strike(sender, at));
        } else {
            strike(sender, at);
        }
    }

    private void strike(CommandSender sender, Location at) {
        at.getWorld().strikeLightning(at);
        send(sender, TranslationKey.TOOLKIT_LIGHTNING, at.getBlockX() + "," + at.getBlockY() + "," + at.getBlockZ());
    }

    private void executeWhois(CommandSourceStack source, String[] args) {
        Player target = targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        String address = target.getAddress() != null && target.getAddress().getAddress() != null
                ? target.getAddress().getAddress().getHostAddress()
                : "-";
        send(source.getSender(), TranslationKey.TOOLKIT_WHOIS, target.getName(), address, target.getUniqueId().toString(), target.getGameMode().name());
    }

    private Collection<String> suggestJail(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? playerNames(args, 0) : startingWith(List.copyOf(data.jails.keySet()), args, 1);
    }
}
