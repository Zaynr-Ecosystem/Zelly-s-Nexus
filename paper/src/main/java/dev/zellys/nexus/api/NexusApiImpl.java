/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
        return plugin.getDescription().getVersion();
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
        plugin.znCommand().menuRegistry().register(new MenuRegistry.MenuEntry(
                owner.getName().toLowerCase() + "_" + id,
                null,
                null,
                dev.zellys.nexus.common.dialog.DialogPalette.PASTEL_GOLD,
                p -> true,
                100,
                (player, back) -> open.accept(player),
                label
        ));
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
}
