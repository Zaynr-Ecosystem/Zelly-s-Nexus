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
    boolean isAuthenticated(java.util.UUID playerId);
    boolean isAuthWorld(String worldName);
    boolean prefersModMenus(java.util.UUID playerId);
    void openModDialog(org.bukkit.entity.Player player, String payloadType, String jsonData);
    void registerModMenuHandler(
        String menuPrefix,
        java.util.function.BiConsumer<org.bukkit.entity.Player, String> onAction,
        java.util.function.Consumer<java.util.UUID> onClose
    );

    default ClientModEnvironment clientmodEnvironment() {
        return ClientModEnvironment.consumerDefault();
    }

    default void activateClientMod(ClientModEnvironment environment) {
    }
}
