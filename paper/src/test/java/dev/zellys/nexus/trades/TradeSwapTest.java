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
package dev.zellys.nexus.trades;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.zellys.nexus.economy.EconomyService;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Escrow: the swap moves everything or nothing, and never drops or duplicates an item. */
class TradeSwapTest {
    record Item(String type, int amount) {
    }

    static final TradeSwap.Items<Item> ITEMS = new TradeSwap.Items<>() {
        @Override
        public boolean similar(Item a, Item b) {
            return a.type().equals(b.type());
        }

        @Override
        public int amount(Item item) {
            return item.amount();
        }

        @Override
        public int maxStack(Item item) {
            return item.type().equals("sword") ? 1 : 64;
        }

        @Override
        public Item withAmount(Item item, int amount) {
            return new Item(item.type(), amount);
        }
    };

    static final class Bag implements TradeSwap.Holder<Item> {
        final UUID id = UUID.randomUUID();
        List<Item> slots = new ArrayList<>(Collections.nCopies(4, null));
        int writes;

        Bag with(int slot, String type, int amount) {
            slots.set(slot, new Item(type, amount));
            return this;
        }

        @Override
        public UUID id() {
            return id;
        }

        @Override
        public List<Item> contents() {
            return new ArrayList<>(slots);
        }

        @Override
        public void contents(List<Item> updated) {
            writes++;
            slots = new ArrayList<>(updated);
        }

        int count(String type) {
            return slots.stream().filter(Objects::nonNull).filter(i -> i.type().equals(type)).mapToInt(Item::amount).sum();
        }
    }

    @TempDir
    Path dir;

    EconomyService economy;
    final Bag a = new Bag();
    final Bag b = new Bag();
    TradeSession<Item> session;

    @BeforeEach
    void setUp() {
        economy = new EconomyService(dir.resolve("balances.yml"), EconomyService.Settings.defaults());
        economy.createAccount(a.id, "Alice");
        economy.createAccount(b.id, "Bob");
        economy.set(a.id, new BigDecimal("100"));
        economy.set(b.id, new BigDecimal("40"));
        session = new TradeSession<>(a.id, b.id, 0L);
    }

    private TradeSwap.Outcome swap() {
        return TradeSwap.execute(ITEMS, a, session.side(a.id), b, session.side(b.id), economy);
    }

    private void assertUntouched() {
        assertEquals(0, a.writes);
        assertEquals(0, b.writes);
        assertEquals(new BigDecimal("100.00"), economy.balance(a.id));
        assertEquals(new BigDecimal("40.00"), economy.balance(b.id));
    }

    @Test
    void swapsItemsAndNetsTheMoney() {
        a.with(0, "diamond", 10);
        b.with(1, "emerald", 5);
        session.offer(a.id, 0, new Item("diamond", 4));
        session.offer(b.id, 1, new Item("emerald", 5));
        session.money(a.id, new BigDecimal("30"));
        session.money(b.id, new BigDecimal("10"));

        assertEquals(TradeSwap.Status.OK, swap().status());

        assertEquals(6, a.count("diamond"));
        assertEquals(4, b.count("diamond"));
        assertEquals(5, a.count("emerald"));
        assertEquals(0, b.count("emerald"));
        assertEquals(new BigDecimal("80.00"), economy.balance(a.id));
        assertEquals(new BigDecimal("60.00"), economy.balance(b.id));
    }

    @Test
    void fullInventoryRefusesAndMovesNothing() {
        a.with(0, "diamond", 10);
        b.with(0, "dirt", 64).with(1, "dirt", 64).with(2, "dirt", 64).with(3, "dirt", 64);
        session.offer(a.id, 0, new Item("diamond", 10));
        session.money(a.id, new BigDecimal("5"));

        TradeSwap.Outcome outcome = swap();

        assertEquals(TradeSwap.Status.NO_SPACE, outcome.status());
        assertEquals(b.id, outcome.culprit());
        assertUntouched();
        assertEquals(10, a.count("diamond"));
    }

    @Test
    void slotsFreedByTheOwnOfferCountAsSpace() {
        for (int i = 0; i < 4; i++) {
            a.with(i, "dirt", 64);
            b.with(i, "sand", 64);
        }
        session.offer(a.id, 0, new Item("dirt", 64));
        session.offer(b.id, 0, new Item("sand", 64));

        assertEquals(TradeSwap.Status.OK, swap().status());
        assertEquals(64, a.count("sand"));
        assertEquals(64, b.count("dirt"));
    }

    @Test
    void receivedItemsMergeIntoPartialStacksAndRespectTheStackLimit() {
        a.with(0, "diamond", 64).with(1, "sword", 1);
        b.with(0, "diamond", 60).with(1, "dirt", 1);
        session.offer(a.id, 0, new Item("diamond", 64));
        session.offer(a.id, 1, new Item("sword", 1));

        // b has 4 free in the partial stack and two empty slots: 60 diamonds in one, the sword in the other
        assertEquals(TradeSwap.Status.OK, swap().status());
        assertEquals(124, b.count("diamond"));
        assertEquals(1, b.count("sword"));
        assertEquals(new Item("diamond", 64), b.slots.get(0));
        assertEquals(0, a.count("diamond"));
    }

    @Test
    void movedOrSpentItemsRefuseTheSwap() {
        a.with(0, "diamond", 3);
        session.offer(a.id, 0, new Item("diamond", 4));
        TradeSwap.Outcome outcome = swap();
        assertEquals(TradeSwap.Status.ITEMS_CHANGED, outcome.status());
        assertEquals(a.id, outcome.culprit());
        assertUntouched();

        a.slots.set(0, new Item("dirt", 64));
        assertEquals(TradeSwap.Status.ITEMS_CHANGED, swap().status());
        a.slots.set(0, null);
        assertEquals(TradeSwap.Status.ITEMS_CHANGED, swap().status());
        assertUntouched();
    }

    @Test
    void missingMoneyRefusesTheSwapEvenWhenTheNetWouldFit() {
        a.with(0, "diamond", 1);
        session.offer(a.id, 0, new Item("diamond", 1));
        session.money(a.id, new BigDecimal("101"));
        session.money(b.id, new BigDecimal("40"));

        TradeSwap.Outcome outcome = swap();

        assertEquals(TradeSwap.Status.NO_MONEY, outcome.status());
        assertEquals(a.id, outcome.culprit());
        assertUntouched();
    }

    @Test
    void economyRefusalKeepsTheItems() {
        EconomyService.Settings d = EconomyService.Settings.defaults();
        economy.update(new EconomyService.Settings(BigDecimal.ZERO, 2, new BigDecimal("50"), d.minPay(), 10,
                d.singular(), d.plural(), false));
        a.with(0, "diamond", 1);
        session.offer(a.id, 0, new Item("diamond", 1));
        session.money(a.id, new BigDecimal("20"));

        TradeSwap.Outcome outcome = swap();

        assertEquals(TradeSwap.Status.MONEY_FAILED, outcome.status());
        assertEquals(b.id, outcome.culprit());
        assertUntouched();
    }

    @Test
    void moneyWithoutAnEconomyIsRefusedAndItemsAloneStillTrade() {
        a.with(0, "diamond", 1);
        session.offer(a.id, 0, new Item("diamond", 1));
        session.money(a.id, BigDecimal.ONE);
        assertEquals(TradeSwap.Status.NO_MONEY,
                TradeSwap.execute(ITEMS, a, session.side(a.id), b, session.side(b.id), null).status());
        assertEquals(0, a.writes);

        session.money(a.id, BigDecimal.ZERO);
        assertEquals(TradeSwap.Status.OK,
                TradeSwap.execute(ITEMS, a, session.side(a.id), b, session.side(b.id), null).status());
        assertEquals(1, b.count("diamond"));
    }
}
