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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.milkbowl.vault.economy.EconomyResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EconomyServiceTest {
    @TempDir
    Path dir;

    private EconomyService.Settings settings(String start) {
        EconomyService.Settings d = EconomyService.Settings.defaults();
        return new EconomyService.Settings(new BigDecimal(start), 2, new BigDecimal("1000"), d.minPay(), 10, d.singular(), d.plural(), true);
    }

    @Test
    void formatUsesSymbolCurrencyNameAndTemplate() {
        EconomyService.Settings d = EconomyService.Settings.defaults();
        EconomyService.Settings custom = new EconomyService.Settings(BigDecimal.ZERO, 0, d.maxBalance(), d.minPay(), 10,
                d.singular(), d.plural(), false, "$", "{symbol}{amount} ({currency})");
        EconomyService service = new EconomyService(dir.resolve("f.yml"), custom);
        assertEquals("$1,500 (Coins)", service.format(new BigDecimal("1500"), "en"));
        assertEquals("$1 (Moneda)", service.format(BigDecimal.ONE, "es"));
        EconomyService plain = new EconomyService(dir.resolve("g.yml"), settings("0"));
        assertEquals("2.00 Coins", plain.format(new BigDecimal("2"), "en"));
    }

    @Test
    void accountsStartWithConfiguredBalanceAndPersist() throws Exception {
        Path file = dir.resolve("balances.yml");
        EconomyService service = new EconomyService(file, settings("25.5"));
        UUID a = UUID.randomUUID();
        assertTrue(service.createAccount(a, "Alice"));
        assertFalse(service.createAccount(a, "Alice"));
        assertEquals(new BigDecimal("25.50"), service.balance(a));
        assertTrue(service.saveIfDirty());
        assertFalse(service.saveIfDirty());
        assertFalse(Files.exists(dir.resolve("balances.yml.tmp")));

        EconomyService reloaded = new EconomyService(file, settings("0"));
        assertEquals(new BigDecimal("25.50"), reloaded.balance(a));
        assertEquals(a, reloaded.findByName("alice"));
    }

    @Test
    void transfersRespectFundsSelfAndMaximum() {
        EconomyService service = new EconomyService(dir.resolve("b.yml"), settings("100"));
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        service.createAccount(a, "A");
        service.createAccount(b, "B");
        assertEquals(EconomyService.Result.OK, service.transfer(a, b, new BigDecimal("40")));
        assertEquals(new BigDecimal("60.00"), service.balance(a));
        assertEquals(new BigDecimal("140.00"), service.balance(b));
        assertEquals(EconomyService.Result.INSUFFICIENT, service.transfer(a, b, new BigDecimal("61")));
        assertEquals(EconomyService.Result.INVALID, service.transfer(a, a, BigDecimal.ONE));
        assertEquals(EconomyService.Result.MAX_BALANCE, service.deposit(b, new BigDecimal("900")));
        assertEquals(EconomyService.Result.NO_ACCOUNT, service.deposit(UUID.randomUUID(), BigDecimal.ONE));
        assertEquals(EconomyService.Result.OK, service.set(a, BigDecimal.ZERO));
        assertEquals(EconomyService.Result.INSUFFICIENT, service.withdraw(a, new BigDecimal("0.01")));
        assertEquals(b, service.top().get(0).getKey());
    }

    @Test
    void refusingPaymentsPersistsAndCanBeUndone() throws Exception {
        Path file = dir.resolve("p.yml");
        EconomyService service = new EconomyService(file, settings("0"));
        UUID id = UUID.randomUUID();
        service.createAccount(id, "Refuser");
        assertTrue(service.acceptsPay(id));
        service.setAcceptsPay(id, false);
        assertFalse(service.acceptsPay(id));
        assertTrue(service.saveIfDirty());
        EconomyService reloaded = new EconomyService(file, settings("0"));
        assertFalse(reloaded.acceptsPay(id));
        reloaded.setAcceptsPay(id, true);
        assertTrue(reloaded.saveIfDirty());
        assertTrue(new EconomyService(file, settings("0")).acceptsPay(id));
    }

    @Test
    void parsingRoundsDownAndRejectsNonPositive() {
        EconomyService service = new EconomyService(dir.resolve("c.yml"), settings("0"));
        assertEquals(new BigDecimal("1.99"), service.parseAmount("1.999"));
        assertEquals(new BigDecimal("2.50"), service.parseAmount("2,5"));
        assertNull(service.parseAmount("0.001"));
        assertNull(service.parseAmount("-3"));
        assertNull(service.parseAmount("abc"));
        assertNull(service.parseAmount("NaN"));
    }

    @Test
    void formattingUsesCurrencyNamesPerLanguage() {
        EconomyService service = new EconomyService(dir.resolve("d.yml"), settings("0"));
        assertEquals("1.00 Coin", service.format(BigDecimal.ONE, "en"));
        assertEquals("1,234.50 Monedas", service.format(new BigDecimal("1234.5"), "es"));
        assertEquals("2.00 Coins", service.format(new BigDecimal("2"), "fr"));
    }

    @Test
    void settingsLoadClampsValuesAndReadsNames() throws Exception {
        Path cfg = dir.resolve("config.yml");
        Files.writeString(cfg, "starting-balance: \"-5\"\ndecimal-places: 20\nbaltop-size: 0\ncurrency:\n  singular:\n    es: \"Lingote\"\n");
        EconomyService.Settings s = EconomyService.Settings.load(cfg.toFile());
        assertEquals(0, s.startingBalance().signum());
        assertEquals(8, s.decimals());
        assertEquals(1, s.topSize());
        assertEquals("Lingote", s.singular().get("es"));
        assertEquals("Coin", s.singular().get("en"));
    }

    @Test
    void vaultProviderDepositsWithdrawsAndRejectsBadInput() {
        EconomyService service = new EconomyService(dir.resolve("e.yml"), settings("10"));
        UUID a = UUID.randomUUID();
        service.createAccount(a, "Alice");
        VaultEconomyProvider vault = new VaultEconomyProvider(service, () -> "en");
        assertTrue(vault.hasAccount("Alice"));
        assertEquals(EconomyResponse.ResponseType.SUCCESS, vault.depositPlayer("Alice", 5).type);
        assertEquals(15.0, vault.getBalance("Alice"));
        assertEquals(EconomyResponse.ResponseType.FAILURE, vault.withdrawPlayer("Alice", 100).type);
        assertEquals(EconomyResponse.ResponseType.FAILURE, vault.depositPlayer("Alice", Double.NaN).type);
        assertEquals(EconomyResponse.ResponseType.FAILURE, vault.depositPlayer("Nobody", 1).type);
        assertEquals(2, vault.fractionalDigits());
        assertEquals("Coins", vault.currencyNamePlural());
        assertFalse(vault.hasBankSupport());
    }
}
