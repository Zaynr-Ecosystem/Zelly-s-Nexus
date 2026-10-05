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
import dev.zellys.nexus.thread.ThreadRouter;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

public final class TeleportCommands extends DomainCommands {

    private static final long DEFAULT_TPA_TIMEOUT_SECONDS = 120L;
    private static final Set<String> OPEN = Set.of("spawn", "home", "warp", "tpa");

    private final long tpaTimeoutSeconds;

    public TeleportCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public TeleportCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_TPA_TIMEOUT_SECONDS);
    }

    public TeleportCommands(ZellysNexus plugin, ToolkitData data, Translator translator, long tpaTimeoutSeconds) {
        super(plugin, data, translator, "teleport");
        this.tpaTimeoutSeconds = tpaTimeoutSeconds;
        registerHandlers();
        declarePermissions(OPEN);
        if (plugin != null) {
            plugin.permission("zn.teleport.rtp", PermissionDefault.OP);
        }
    }

    @Override
    protected List<String> legacyNodes(String action) {
        return switch (action) {
            case "sethome", "delhome", "homes", "renamehome" -> List.of("zn.teleport.home");
            case "warps", "warpinfo" -> List.of("zn.teleport.warp");
            case "tpahere", "tpaccept", "tpdeny", "tpacancel", "tptoggle" -> List.of("zn.teleport.tpa");
            case "tpr" -> List.of("zn.teleport.rtp", "zn.toolkit.rtp");
            default -> List.of();
        };
    }

    public SubcommandHandler spawnHandler() {
        return handler("spawn");
    }

    public SubcommandHandler setspawnHandler() {
        return handler("setspawn");
    }

    public SubcommandHandler homeHandler() {
        return handler("home");
    }

    public SubcommandHandler sethomeHandler() {
        return handler("sethome");
    }

    public SubcommandHandler delhomeHandler() {
        return handler("delhome");
    }

    public SubcommandHandler homesHandler() {
        return handler("homes");
    }

    public SubcommandHandler renamehomeHandler() {
        return handler("renamehome");
    }

    public SubcommandHandler warpHandler() {
        return handler("warp");
    }

    public SubcommandHandler setwarpHandler() {
        return handler("setwarp");
    }

    public SubcommandHandler delwarpHandler() {
        return handler("delwarp");
    }

    public SubcommandHandler warpsHandler() {
        return handler("warps");
    }

    public SubcommandHandler warpinfoHandler() {
        return handler("warpinfo");
    }

    public SubcommandHandler tpaHandler() {
        return handler("tpa");
    }

    public SubcommandHandler tpahereHandler() {
        return handler("tpahere");
    }

    public SubcommandHandler tpacceptHandler() {
        return handler("tpaccept");
    }

    public SubcommandHandler tpdenyHandler() {
        return handler("tpdeny");
    }

    public SubcommandHandler tpacancelHandler() {
        return handler("tpacancel");
    }

    public SubcommandHandler tpaallHandler() {
        return handler("tpaall");
    }

    public SubcommandHandler tptoggleHandler() {
        return handler("tptoggle");
    }

    public SubcommandHandler tprHandler() {
        return handler("tpr");
    }

    public SubcommandHandler rtpHandler() {
        return handler("rtp");
    }

    public SubcommandHandler settprHandler() {
        return handler("settpr");
    }

    public SubcommandHandler backHandler() {
        return handler("back");
    }

    public SubcommandHandler topHandler() {
        return handler("top");
    }

    public SubcommandHandler bottomHandler() {
        return handler("bottom");
    }

    public SubcommandHandler jumpHandler() {
        return handler("jump");
    }

    public SubcommandHandler tpoHandler() {
        return handler("tpo");
    }

    public SubcommandHandler tphereHandler() {
        return handler("tphere");
    }

    public SubcommandHandler tpallHandler() {
        return handler("tpall");
    }

    public SubcommandHandler tpposHandler() {
        return handler("tppos");
    }

    private void registerHandlers() {
        register("spawn", this::executeSpawn, (s, a) -> List.of(), false);
        register("setspawn", this::executeSetspawn, (s, a) -> List.of(), false);
        register("home", this::executeHome, this::suggestHomes, false);
        register("sethome", this::executeSethome, (s, a) -> List.of(), false);
        register("delhome", this::executeDelhome, this::suggestHomes, false);
        register("homes", this::executeHomes, (s, a) -> List.of(), false);
        register("renamehome", this::executeRenamehome, this::suggestHomes, false);
        register("warp", this::executeWarp, this::suggestWarps, false);
        register("setwarp", this::executeSetwarp, (s, a) -> List.of(), false);
        register("delwarp", this::executeDelwarp, this::suggestWarps, false);
        register("warps", this::executeWarps, (s, a) -> List.of(), true);
        register("warpinfo", this::executeWarpinfo, this::suggestWarps, true);
        register("tpa", this::executeTpa, this::suggestOthers, false);
        register("tpahere", this::executeTpahere, this::suggestOthers, false);
        register("tpaccept", this::executeTpaccept, (s, a) -> List.of(), false);
        register("tpdeny", this::executeTpdeny, (s, a) -> List.of(), false);
        register("tpacancel", this::executeTpacancel, (s, a) -> List.of(), false);
        register("tpaall", this::executeTpaall, (s, a) -> List.of(), false);
        register("tptoggle", this::executeTptoggle, (s, a) -> List.of(), false);
        register("tpr", this::executeTpr, (s, a) -> List.of(), false);
        alias("rtp", "tpr");
        register("settpr", this::executeSettpr, (s, a) -> List.of(), true);
        register("back", this::executeBack, (s, a) -> List.of(), false);
        register("top", this::executeTop, (s, a) -> List.of(), false);
        register("bottom", this::executeBottom, (s, a) -> List.of(), false);
        register("jump", this::executeJump, (s, a) -> List.of(), false);
        register("tpo", this::executeTpo, this::suggestOthers, false);
        register("tphere", this::executeTphere, this::suggestOthers, false);
        register("tpall", this::executeTpall, (s, a) -> List.of(), false);
        register("tppos", this::executeTppos, (s, a) -> List.of(), false);
    }

    private void teleport(Player player, Location destination, TranslationKey key, Object... values) {
        player.teleportAsync(destination).thenAccept(success -> {
            if (Boolean.TRUE.equals(success)) {
                send(player, key, values);
            }
        });
    }

    private void executeSpawn(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location loc = (Location) data.spawnData.get("spawn");
        if (loc != null && loc.getWorld() != null) {
            teleport(player, loc, TranslationKey.TOOLKIT_SPAWN_TELEPORT);
        } else {
            send(player, TranslationKey.TOOLKIT_NO_SPAWN);
        }
    }

    private void executeSetspawn(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        data.spawnData.put("spawn", player.getLocation());
        data.saveSpawns();
        send(player, TranslationKey.TOOLKIT_SPAWN_SET);
    }

    private void executeHome(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        String name = args.length > 0 ? args[0] : "home";
        if (data.homesData.get(player.getUniqueId().toString()) instanceof Map<?, ?> userHomes
                && userHomes.get(name) instanceof Location loc
                && loc.getWorld() != null) {
            teleport(player, loc, TranslationKey.TOOLKIT_HOME_TELEPORT);
            return;
        }
        send(player, TranslationKey.TOOLKIT_NO_HOME, name);
    }

    private void executeSethome(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        String name = args.length > 0 ? args[0] : "home";
        data.homesData.computeIfAbsent(player.getUniqueId().toString(), k -> new ConcurrentHashMap<>());
        @SuppressWarnings("unchecked")
        Map<String, Object> userHomes = (Map<String, Object>) data.homesData.get(player.getUniqueId().toString());
        userHomes.put(name, player.getLocation());
        data.saveHomes();
        send(player, TranslationKey.TOOLKIT_HOME_SET, name);
    }

    private void executeDelhome(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_HOME, "delhome");
            return;
        }
        String name = args[0];
        if (data.homesData.get(player.getUniqueId().toString()) instanceof Map<?, ?> userHomes
                && userHomes.remove(name) != null) {
            data.saveHomes();
            send(player, TranslationKey.TOOLKIT_HOME_DELETED, name);
            return;
        }
        send(player, TranslationKey.TOOLKIT_NO_HOME, name);
    }

    private void executeHomes(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (data.homesData.get(player.getUniqueId().toString()) instanceof Map<?, ?> userHomes && !userHomes.isEmpty()) {
            send(player, TranslationKey.TOOLKIT_HOME_LIST, String.join(", ", userHomes.keySet().stream().map(Object::toString).toList()));
        } else {
            send(player, TranslationKey.TOOLKIT_HOME_NONE);
        }
    }

    private void executeRenamehome(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 2) {
            send(player, TranslationKey.TOOLKIT_USAGE_RENAMEHOME);
            return;
        }
        if (data.homesData.get(player.getUniqueId().toString()) instanceof Map<?, ?> userHomes) {
            Object loc = userHomes.remove(args[0]);
            if (loc != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> homes = (Map<String, Object>) userHomes;
                homes.put(args[1], loc);
                data.saveHomes();
                send(player, TranslationKey.TOOLKIT_HOME_RENAMED, args[0], args[1]);
                return;
            }
        }
        send(player, TranslationKey.TOOLKIT_NO_HOME, args[0]);
    }

    private void executeWarp(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            executeWarps(source, args);
            return;
        }
        String warpName = args[0];
        if (data.warpsData.get(warpName) instanceof Location loc && loc.getWorld() != null) {
            teleport(player, loc, TranslationKey.TOOLKIT_WARP_TELEPORT, warpName);
        } else {
            send(player, TranslationKey.TOOLKIT_NO_WARP, warpName);
        }
    }

    private void executeSetwarp(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_WARP, "setwarp");
            return;
        }
        data.warpsData.put(args[0], player.getLocation());
        data.saveWarps();
        send(player, TranslationKey.TOOLKIT_WARP_SET, args[0]);
    }

    private void executeDelwarp(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WARP, "delwarp");
            return;
        }
        if (data.warpsData.remove(args[0]) != null) {
            data.saveWarps();
            send(source.getSender(), TranslationKey.TOOLKIT_WARP_DELETED, args[0]);
        } else {
            send(source.getSender(), TranslationKey.TOOLKIT_NO_WARP, args[0]);
        }
    }

    private void executeWarps(CommandSourceStack source, String[] args) {
        if (data.warpsData.isEmpty()) {
            send(source.getSender(), TranslationKey.TOOLKIT_WARP_NONE);
        } else {
            send(source.getSender(), TranslationKey.TOOLKIT_WARP_LIST, String.join(", ", data.warpsData.keySet()));
        }
    }

    private void executeWarpinfo(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WARP, "warpinfo");
            return;
        }
        if (data.warpsData.get(args[0]) instanceof Location loc) {
            String world = loc.getWorld() != null ? loc.getWorld().getName() : "-";
            send(source.getSender(), TranslationKey.TOOLKIT_WARP_INFO, args[0],
                    loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ() + " " + world);
        } else {
            send(source.getSender(), TranslationKey.TOOLKIT_NO_WARP, args[0]);
        }
    }

    private void executeTpa(CommandSourceStack source, String[] args) {
        request((Player) source.getSender(), args, false, "tpa");
    }

    private void executeTpahere(CommandSourceStack source, String[] args) {
        request((Player) source.getSender(), args, true, "tpahere");
    }

    private void request(Player player, String[] args, boolean here, String action) {
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_TARGET, action);
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (!data.tpToggles.getOrDefault(target.getUniqueId(), true)) {
            send(player, TranslationKey.TOOLKIT_TP_DISABLED, target.getName());
            return;
        }
        data.tpaRequests.put(target.getUniqueId(), new ToolkitData.TpaRequest(player.getUniqueId(), target.getUniqueId(), here, System.currentTimeMillis()));
        send(player, TranslationKey.TOOLKIT_REQUEST_SENT, target.getName());
        send(target, here ? TranslationKey.TOOLKIT_REQUEST_HERE : TranslationKey.TOOLKIT_REQUEST_RECEIVED, player.getName());
    }

    public boolean expired(ToolkitData.TpaRequest request) {
        return System.currentTimeMillis() - request.timestamp() > tpaTimeoutSeconds * 1000L;
    }

    private ToolkitData.TpaRequest takeRequest(Player player) {
        ToolkitData.TpaRequest req = data.tpaRequests.remove(player.getUniqueId());
        if (req == null) {
            send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return null;
        }
        if (expired(req)) {
            send(player, TranslationKey.TOOLKIT_REQUEST_EXPIRED);
            return null;
        }
        return req;
    }

    private void executeTpaccept(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ToolkitData.TpaRequest req = takeRequest(player);
        if (req == null) {
            return;
        }
        Player sender = Bukkit.getServer() != null ? Bukkit.getPlayer(req.sender()) : null;
        if (sender == null) {
            send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (req.here()) {
            player.teleportAsync(sender.getLocation());
        } else {
            sender.teleportAsync(player.getLocation());
        }
        send(player, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
        send(sender, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
    }

    private void executeTpdeny(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ToolkitData.TpaRequest req = takeRequest(player);
        if (req == null) {
            return;
        }
        send(player, TranslationKey.TOOLKIT_REQUEST_DENIED);
        Player sender = Bukkit.getServer() != null ? Bukkit.getPlayer(req.sender()) : null;
        if (sender != null) {
            send(sender, TranslationKey.TOOLKIT_REQUEST_DENIED);
        }
    }

    private void executeTpacancel(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        data.tpaRequests.values().removeIf(this::expired);
        boolean removed = data.tpaRequests.values().removeIf(req -> req.sender().equals(player.getUniqueId()));
        send(player, removed ? TranslationKey.TOOLKIT_REQUEST_CANCELLED : TranslationKey.TOOLKIT_NO_REQUEST);
    }

    private void executeTpaall(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        List<String> names = new ArrayList<>();
        for (Player online : onlinePlayers()) {
            if (!online.equals(player) && data.tpToggles.getOrDefault(online.getUniqueId(), true)) {
                data.tpaRequests.put(online.getUniqueId(), new ToolkitData.TpaRequest(player.getUniqueId(), online.getUniqueId(), false, System.currentTimeMillis()));
                send(online, TranslationKey.TOOLKIT_REQUEST_RECEIVED, player.getName());
                names.add(online.getName());
            }
        }
        if (names.isEmpty()) {
            send(player, TranslationKey.TOOLKIT_NO_REQUEST);
        } else {
            send(player, TranslationKey.TOOLKIT_REQUEST_SENT, String.join(", ", names));
        }
    }

    private void executeTptoggle(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = !data.tpToggles.getOrDefault(player.getUniqueId(), true);
        data.tpToggles.put(player.getUniqueId(), enable);
        send(player, enable ? TranslationKey.TOOLKIT_TP_TOGGLE_ON : TranslationKey.TOOLKIT_TP_TOGGLE_OFF);
    }

    private void executeTpr(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ToolkitData.TprRange range = data.tprRange();
        int min = range.min();
        int max = range.max();
        int diff = Math.max(1, max - min);
        int x = min + (int) (Math.random() * diff);
        int z = min + (int) (Math.random() * diff);
        World world = player.getWorld();
        if (world == null) {
            return;
        }
        Runnable land = () -> teleport(player, new Location(world, x, world.getHighestBlockYAt(x, z) + 1, z), TranslationKey.TOOLKIT_TP_RANDOM);
        if (plugin == null) {
            land.run();
            return;
        }
        Location column = new Location(world, x, 0, z);
        world.getChunkAtAsync(column).thenRun(() -> ThreadRouter.region(plugin, column, land));
    }

    private void executeSettpr(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
            return;
        }
        try {
            int first = Integer.parseInt(args[0]);
            int second = Integer.parseInt(args[1]);
            data.setTprRange(first, second);
            send(source.getSender(), TranslationKey.TOOLKIT_TP_RANDOM_SET, args[0], args[1]);
        } catch (NumberFormatException e) {
            send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
        }
    }

    private void executeBack(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location back = data.backLocations.get(player.getUniqueId());
        if (back != null && back.getWorld() != null) {
            teleport(player, back, TranslationKey.TOOLKIT_BACK);
        } else {
            send(player, TranslationKey.TOOLKIT_NO_BACK);
        }
    }

    private void executeTop(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        if (world != null) {
            teleport(player, world.getHighestBlockAt(player.getLocation()).getLocation().add(0, 1, 0), TranslationKey.TOOLKIT_TOP);
        }
    }

    private void executeBottom(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        if (world != null) {
            Location l = player.getLocation();
            teleport(player, new Location(world, l.getX(), world.getMinHeight() + 1, l.getZ()), TranslationKey.TOOLKIT_BOTTOM);
        }
    }

    private void executeJump(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Block target = player.getTargetBlockExact(32);
        if (target != null && target.getWorld() != null) {
            teleport(player, target.getLocation().add(0, 1, 0), TranslationKey.TOOLKIT_JUMP);
        }
    }

    private void executeTpo(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tpo");
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        teleport(player, target.getLocation(), TranslationKey.TOOLKIT_TP_OVERRIDE, target.getName());
    }

    private void executeTphere(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tphere");
            return;
        }
        Player target = findPlayer(args[0]);
        if (target == null) {
            send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        target.teleportAsync(player.getLocation()).thenAccept(success -> {
            if (Boolean.TRUE.equals(success)) {
                send(player, TranslationKey.TOOLKIT_TP_HERE, target.getName());
            }
        });
    }

    private void executeTpall(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        for (Player online : onlinePlayers()) {
            if (!online.equals(player)) {
                online.teleportAsync(player.getLocation());
            }
        }
        send(player, TranslationKey.TOOLKIT_TP_ALL);
    }

    private void executeTppos(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 3) {
            send(player, TranslationKey.TOOLKIT_USAGE_TPPOS);
            return;
        }
        if (player.getWorld() == null) {
            return;
        }
        try {
            double x = Double.parseDouble(args[0]);
            double y = Double.parseDouble(args[1]);
            double z = Double.parseDouble(args[2]);
            Location here = player.getLocation();
            teleport(player, new Location(player.getWorld(), x, y, z, here.getYaw(), here.getPitch()), TranslationKey.TOOLKIT_TP_POS, x, y, z);
        } catch (NumberFormatException e) {
            send(player, TranslationKey.TOOLKIT_USAGE_TPPOS);
        }
    }

    private Collection<String> suggestHomes(CommandSourceStack source, String[] args) {
        if (source.getSender() instanceof Player player
                && data.homesData.get(player.getUniqueId().toString()) instanceof Map<?, ?> userHomes) {
            return startingWith(userHomes.keySet().stream().map(Object::toString).toList(), args, 0);
        }
        return List.of();
    }

    private Collection<String> suggestWarps(CommandSourceStack source, String[] args) {
        return startingWith(List.copyOf(data.warpsData.keySet()), args, 0);
    }

    private Collection<String> suggestOthers(CommandSourceStack source, String[] args) {
        return startingWith(onlinePlayers().stream()
                .filter(p -> !p.equals(source.getSender()))
                .map(Player::getName)
                .toList(), args, 0);
    }
}
