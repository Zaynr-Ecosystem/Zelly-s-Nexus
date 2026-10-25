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

public interface NexusApi {
    String version();
    String language();
    boolean dialogsEnabled();
    void registerMenuEntry(org.bukkit.plugin.Plugin owner, String id, org.bukkit.Material icon, java.util.function.Function<org.bukkit.entity.Player, net.kyori.adventure.text.Component> label, java.util.function.Consumer<org.bukkit.entity.Player> open);
    void registerSubcommand(org.bukkit.plugin.Plugin owner, String name, String permission, java.util.function.BiConsumer<org.bukkit.command.CommandSender, String[]> run, java.util.function.BiFunction<org.bukkit.command.CommandSender, String[], java.util.List<String>> complete);
    java.util.Optional<String> clanOf(java.util.UUID player);
    java.util.Set<java.util.UUID> clanMembers(String clan);
    boolean clanExists(String clan);
    void openInventoryRollback(org.bukkit.entity.Player viewer, java.util.UUID target);
}
