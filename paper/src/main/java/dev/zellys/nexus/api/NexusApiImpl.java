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

package dev.zellys.nexus.api;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.command.ZnRootCommand.ModuleHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import dev.zellys.nexus.clans.ClanService.Clan;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class NexusApiImpl implements NexusApi {

    private final ZellysNexus plugin;

    public NexusApiImpl(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public String version() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public String language() {
        return plugin.config().language();
    }

    @Override
    public boolean dialogsEnabled() {
        return plugin.config().dialogs();
    }

    @Override
    public void registerMenuEntry(Plugin owner, String id, Material icon, Function<Player, Component> label, Consumer<Player> open) {
        plugin.znCommand().menuRegistry().register(new MenuRegistry.MenuEntry(owner.getName().toLowerCase() + "_" + id, label, open));
    }

    @Override
    public void registerSubcommand(Plugin owner, String name, String permission, BiConsumer<CommandSender, String[]> run, BiFunction<CommandSender, String[], List<String>> complete) {
        plugin.znCommand().register(owner.getName().toLowerCase(), name, permission, null, new ModuleHandler() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                run.accept(source.getSender(), args);
            }

            @Override
            public java.util.Collection<String> suggest(CommandSourceStack source, String[] args) {
                List<String> res = complete.apply(source.getSender(), args);
                return res != null ? res : Collections.emptyList();
            }
        });
    }

    @Override
    public Optional<String> clanOf(UUID player) {
        if (plugin.clans() == null) return Optional.empty();
        ClanService.Clan clan = plugin.clans().clanOf(player);
        return clan != null ? Optional.of(clan.name) : Optional.empty();
    }

    @Override
    public Set<UUID> clanMembers(String clanName) {
        if (plugin.clans() == null) return Collections.emptySet();
        return plugin.clans().listClans().stream()
                .filter(c -> c.name.equalsIgnoreCase(clanName))
                .findFirst()
                .map(c -> c.members.stream().map(UUID::fromString).collect(Collectors.toSet()))
                .orElse(Collections.emptySet());
    }

    @Override
    public boolean clanExists(String clanName) {
        if (plugin.clans() == null) return false;
        return plugin.clans().listClans().stream().anyMatch(c -> c.name.equalsIgnoreCase(clanName));
    }

    @Override
    public void openInventoryRollback(Player viewer, UUID target) {
        OfflinePlayer op = plugin.getServer().getOfflinePlayer(target);
        if (op.getName() != null) {
            viewer.performCommand("zn inventory rollback " + op.getName());
        }
    }

    @Override
    public boolean isAuthenticated(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        if (plugin.config() == null || plugin.config().modules() == null
                || !Boolean.TRUE.equals(plugin.config().modules().get("auth"))) {
            return true;
        }
        dev.zellys.nexus.auth.AuthService auth = dev.zellys.nexus.auth.AuthModule.service();
        if (auth == null) {
            return false;
        }
        Player online = plugin.getServer() != null ? plugin.getServer().getPlayer(playerId) : null;
        if (online == null) {
            return false;
        }
        return auth.isAuthed(playerId, dev.zellys.nexus.auth.AuthModule.address(online));
    }

    @Override
    public boolean isAuthWorld(String worldName) {
        dev.zellys.nexus.auth.AuthWorldManager wm = dev.zellys.nexus.auth.AuthModule.worldManager();
        return wm != null && wm.isAuthWorld(worldName);
    }

    @Override
    public boolean prefersModMenus(UUID playerId) {
        return dev.zellys.nexus.integration.ClientModBridge.prefersModMenus(playerId);
    }

    @Override
    public void openModDialog(Player player, String payloadType, String jsonData) {
        if (player == null || payloadType == null || jsonData == null) {
            return;
        }
        dev.zellys.nexus.integration.ClientModBridge.sendPayload(player, payloadType, jsonData);
    }

    @Override
    public void registerModMenuHandler(
        String menuPrefix,
        BiConsumer<Player, String> onAction,
        Consumer<UUID> onClose
    ) {
        dev.zellys.nexus.integration.ClientModBridge.registerExternalHandler(menuPrefix, onAction, onClose);
    }

    @Override
    public ClientModEnvironment clientmodEnvironment() {
        return dev.zellys.nexus.integration.ClientModBridge.currentEnvironment(plugin);
    }

    @Override
    public void activateClientMod(ClientModEnvironment environment) {
        dev.zellys.nexus.integration.ClientModBridge.activateClientMod(plugin, environment);
    }
}
