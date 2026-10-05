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
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ServerCommands extends DomainCommands {

    private static final Set<String> OPEN = Set.of("motd", "rules");
    private static final List<String> TIME_PRESETS = List.of("day", "noon", "night", "midnight");
    private static final List<String> TIME_TICKS = List.of("0", "1000", "6000", "13000", "18000");
    private static final List<String> WEATHER_TYPES = List.of("clear", "rain", "thunder");
    private static final List<String> POWERTOOL_ACTIONS = List.of("clear", "list", "toggle");

    public ServerCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public ServerCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        super(plugin, data, translator, "server");
        registerHandlers();
        declarePermissions(OPEN);
    }

    public SubcommandHandler timeHandler() {
        return handler("time");
    }

    public SubcommandHandler weatherHandler() {
        return handler("weather");
    }

    public SubcommandHandler broadcastHandler() {
        return handler("broadcast");
    }

    public SubcommandHandler motdHandler() {
        return handler("motd");
    }

    public SubcommandHandler rulesHandler() {
        return handler("rules");
    }

    public SubcommandHandler powertoolHandler() {
        return handler("powertool");
    }

    private void registerHandlers() {
        register("time", this::executeTime, this::suggestTime, true);
        register("weather", this::executeWeather, this::suggestWeather, true);
        register("thunder", this::executeThunder, (s, a) -> startingWith(worldNames(), a, 0), true);
        register("broadcast", this::executeBroadcast, (s, a) -> List.of(), true);
        register("motd", this::executeMotd, (s, a) -> List.of(), true);
        register("rules", this::executeRules, (s, a) -> List.of(), true);
        register("powertool", this::executePowertool, (s, a) -> startingWith(POWERTOOL_ACTIONS, a, 0), false);
    }

    private void executeTime(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TIME);
            return;
        }
        long ticks = switch (args[0].toLowerCase()) {
            case "day" -> 1000L;
            case "noon" -> 6000L;
            case "night" -> 13000L;
            case "midnight" -> 18000L;
            default -> parseTicks(args[0]);
        };
        if (ticks < 0) {
            send(source.getSender(), TranslationKey.TOOLKIT_INVALID_TIME, args[0]);
            return;
        }
        World world = resolveWorld(source, args, 1);
        if (world == null) {
            return;
        }
        runGlobal(() -> world.setTime(ticks));
        send(source.getSender(), TranslationKey.TOOLKIT_TIME_SET, args[0]);
    }

    private static long parseTicks(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private void executeWeather(CommandSourceStack source, String[] args) {
        String type = args.length > 0 ? args[0].toLowerCase() : "";
        boolean thunder = type.equals("thunder");
        boolean storm = thunder || type.equals("rain") || type.equals("storm");
        if (!storm && !type.equals("clear")) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WEATHER);
            return;
        }
        World world = resolveWorld(source, args, 1);
        if (world == null) {
            return;
        }
        runGlobal(() -> {
            world.setStorm(storm);
            world.setThundering(thunder);
        });
        send(source.getSender(), TranslationKey.TOOLKIT_WEATHER_SET, args[0]);
    }

    private void executeThunder(CommandSourceStack source, String[] args) {
        World world = resolveWorld(source, args, 0);
        if (world == null) {
            return;
        }
        boolean on = !world.hasStorm();
        runGlobal(() -> world.setThundering(on));
        send(source.getSender(), TranslationKey.TOOLKIT_THUNDER, translator().get(on ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED));
    }

    private World resolveWorld(CommandSourceStack source, String[] args, int index) {
        World world;
        if (args.length > index) {
            world = Bukkit.getWorld(args[index]);
        } else if (source.getSender() instanceof Player player) {
            world = player.getWorld();
        } else {
            List<World> worlds = Bukkit.getWorlds();
            world = worlds.isEmpty() ? null : worlds.getFirst();
        }
        if (world == null) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD);
        }
        return world;
    }

    private void executeBroadcast(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_BROADCAST);
            return;
        }
        Bukkit.broadcast(Messages.of(translator(), TranslationKey.TOOLKIT_BROADCAST, String.join(" ", args)));
    }

    private void executeMotd(CommandSourceStack source, String[] args) {
        send(source.getSender(), TranslationKey.TOOLKIT_MOTD, Bukkit.getMotd());
    }

    private void executeRules(CommandSourceStack source, String[] args) {
        send(source.getSender(), TranslationKey.TOOLKIT_RULES, translator().get(TranslationKey.TOOLKIT_RULES_TEXT));
    }

    private void executePowertool(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_POWERTOOL);
            return;
        }
        String action = args[0].toLowerCase();
        if (action.equals("toggle")) {
            if (data.powertoolsEnabled.remove(player.getUniqueId())) {
                send(player, TranslationKey.TOOLKIT_POWERTOOL_OFF);
            } else {
                data.powertoolsEnabled.add(player.getUniqueId());
                send(player, TranslationKey.TOOLKIT_POWERTOOL_ON);
            }
            return;
        }
        Map<Material, String> bindings = data.powertools.get(player.getUniqueId());
        if (action.equals("list")) {
            if (bindings == null || bindings.isEmpty()) {
                send(player, TranslationKey.TOOLKIT_POWERTOOL_NONE);
            } else {
                List<String> lines = new ArrayList<>();
                for (Map.Entry<Material, String> entry : bindings.entrySet()) {
                    lines.add(entry.getKey().name() + "=" + entry.getValue());
                }
                send(player, TranslationKey.TOOLKIT_POWERTOOL_LIST, String.join(", ", lines));
            }
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            return;
        }
        if (action.equals("clear")) {
            if (bindings != null) {
                bindings.remove(hand.getType());
            }
            send(player, TranslationKey.TOOLKIT_POWERTOOL_CLEARED);
            return;
        }
        String command = String.join(" ", args);
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        data.powertools.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>()).put(hand.getType(), command);
        send(player, TranslationKey.TOOLKIT_POWERTOOL_SET, command);
    }

    private Collection<String> suggestTime(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> options = new ArrayList<>(TIME_PRESETS);
            options.addAll(TIME_TICKS);
            return startingWith(options, args, 0);
        }
        return startingWith(worldNames(), args, 1);
    }

    private Collection<String> suggestWeather(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? startingWith(WEATHER_TYPES, args, 0) : startingWith(worldNames(), args, 1);
    }

    private List<String> worldNames() {
        return Bukkit.getServer() == null ? List.of() : Bukkit.getWorlds().stream().map(World::getName).toList();
    }
}
