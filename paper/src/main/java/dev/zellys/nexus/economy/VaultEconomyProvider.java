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
package dev.zellys.nexus.economy;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/** The Vault {@link Economy} contract; its player-name overloads are deprecated upstream but must still be implemented. */
@SuppressWarnings("deprecation")
public final class VaultEconomyProvider implements Economy {
    private static final EconomyResponse NO_BANKS =
        new EconomyResponse(0, 0, EconomyResponse.ResponseType.NOT_IMPLEMENTED, "Banks are not supported");

    private final EconomyService service;
    private final Supplier<String> language;

    public VaultEconomyProvider(EconomyService service, Supplier<String> language) {
        this.service = service;
        this.language = language;
    }

    private UUID idOf(String name) {
        if (name == null) {
            return null;
        }
        UUID known = service.findByName(name);
        if (known != null) {
            return known;
        }
        OfflinePlayer cached = Bukkit.getServer() == null ? null : Bukkit.getOfflinePlayerIfCached(name);
        return cached == null ? null : cached.getUniqueId();
    }

    private UUID idOf(OfflinePlayer player) {
        if (player == null) {
            return null;
        }
        service.createAccount(player.getUniqueId(), player.getName());
        return player.getUniqueId();
    }

    private EconomyResponse apply(UUID id, double amount, boolean deposit) {
        if (id == null) {
            return new EconomyResponse(amount, 0, EconomyResponse.ResponseType.FAILURE, "Account not found");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0) {
            return new EconomyResponse(amount, service.balance(id).doubleValue(), EconomyResponse.ResponseType.FAILURE, "Invalid amount");
        }
        BigDecimal value = BigDecimal.valueOf(amount);
        EconomyService.Result result = deposit ? service.deposit(id, value) : service.withdraw(id, value);
        double balance = service.balance(id).doubleValue();
        if (result == EconomyService.Result.OK) {
            EconomyModule.markDirty();
            return new EconomyResponse(amount, balance, EconomyResponse.ResponseType.SUCCESS, null);
        }
        return new EconomyResponse(amount, balance, EconomyResponse.ResponseType.FAILURE, result.name());
    }

    @Override public boolean isEnabled() { return EconomyModule.service() == service; }
    @Override public String getName() { return "ZellysNexus"; }
    @Override public boolean hasBankSupport() { return false; }
    @Override public int fractionalDigits() { return service.settings().decimals(); }
    @Override public String format(double amount) { return service.format(BigDecimal.valueOf(amount), language.get()); }
    @Override public String currencyNamePlural() { return service.currencyName(false, language.get()); }
    @Override public String currencyNameSingular() { return service.currencyName(true, language.get()); }

    @Override public boolean hasAccount(String playerName) { UUID id = idOf(playerName); return id != null && service.hasAccount(id); }
    @Override public boolean hasAccount(OfflinePlayer player) { return player != null && service.hasAccount(player.getUniqueId()); }
    @Override public boolean hasAccount(String playerName, String worldName) { return hasAccount(playerName); }
    @Override public boolean hasAccount(OfflinePlayer player, String worldName) { return hasAccount(player); }

    @Override public double getBalance(String playerName) { UUID id = idOf(playerName); return id == null ? 0 : service.balance(id).doubleValue(); }
    @Override public double getBalance(OfflinePlayer player) { UUID id = idOf(player); return id == null ? 0 : service.balance(id).doubleValue(); }
    @Override public double getBalance(String playerName, String world) { return getBalance(playerName); }
    @Override public double getBalance(OfflinePlayer player, String world) { return getBalance(player); }

    @Override public boolean has(String playerName, double amount) { return getBalance(playerName) >= amount; }
    @Override public boolean has(OfflinePlayer player, double amount) { return getBalance(player) >= amount; }
    @Override public boolean has(String playerName, String worldName, double amount) { return has(playerName, amount); }
    @Override public boolean has(OfflinePlayer player, String worldName, double amount) { return has(player, amount); }

    @Override public EconomyResponse withdrawPlayer(String playerName, double amount) { return apply(idOf(playerName), amount, false); }
    @Override public EconomyResponse withdrawPlayer(OfflinePlayer player, double amount) { return apply(idOf(player), amount, false); }
    @Override public EconomyResponse withdrawPlayer(String playerName, String worldName, double amount) { return withdrawPlayer(playerName, amount); }
    @Override public EconomyResponse withdrawPlayer(OfflinePlayer player, String worldName, double amount) { return withdrawPlayer(player, amount); }

    @Override public EconomyResponse depositPlayer(String playerName, double amount) { return apply(idOf(playerName), amount, true); }
    @Override public EconomyResponse depositPlayer(OfflinePlayer player, double amount) { return apply(idOf(player), amount, true); }
    @Override public EconomyResponse depositPlayer(String playerName, String worldName, double amount) { return depositPlayer(playerName, amount); }
    @Override public EconomyResponse depositPlayer(OfflinePlayer player, String worldName, double amount) { return depositPlayer(player, amount); }

    @Override public boolean createPlayerAccount(String playerName) { UUID id = idOf(playerName); return id != null && service.createAccount(id, playerName); }
    @Override public boolean createPlayerAccount(OfflinePlayer player) { return player != null && service.createAccount(player.getUniqueId(), player.getName()); }
    @Override public boolean createPlayerAccount(String playerName, String worldName) { return createPlayerAccount(playerName); }
    @Override public boolean createPlayerAccount(OfflinePlayer player, String worldName) { return createPlayerAccount(player); }

    @Override public EconomyResponse createBank(String name, String player) { return NO_BANKS; }
    @Override public EconomyResponse createBank(String name, OfflinePlayer player) { return NO_BANKS; }
    @Override public EconomyResponse deleteBank(String name) { return NO_BANKS; }
    @Override public EconomyResponse bankBalance(String name) { return NO_BANKS; }
    @Override public EconomyResponse bankHas(String name, double amount) { return NO_BANKS; }
    @Override public EconomyResponse bankWithdraw(String name, double amount) { return NO_BANKS; }
    @Override public EconomyResponse bankDeposit(String name, double amount) { return NO_BANKS; }
    @Override public EconomyResponse isBankOwner(String name, String playerName) { return NO_BANKS; }
    @Override public EconomyResponse isBankOwner(String name, OfflinePlayer player) { return NO_BANKS; }
    @Override public EconomyResponse isBankMember(String name, String playerName) { return NO_BANKS; }
    @Override public EconomyResponse isBankMember(String name, OfflinePlayer player) { return NO_BANKS; }
    @Override public List<String> getBanks() { return List.of(); }
}
