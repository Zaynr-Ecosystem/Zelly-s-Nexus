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

import dev.zellys.nexus.economy.EconomyService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The all-or-nothing exchange. Both inventories are planned on copies; only when the offered items
 * are still there, both have room and the money moved, the copies are written back. Nothing is
 * ever dropped on the ground.
 */
public final class TradeSwap {
    public interface Items<I> {
        boolean similar(I a, I b);

        int amount(I item);

        int maxStack(I item);

        I withAmount(I item, int amount);
    }

    /** A player's storage slots; empty slots are {@code null}. */
    public interface Holder<I> {
        UUID id();

        List<I> contents();

        void contents(List<I> updated);
    }

    public enum Status { OK, ITEMS_CHANGED, NO_SPACE, NO_MONEY, MONEY_FAILED }

    /** {@code culprit} is the player whose side refused the swap, {@code null} on success. */
    public record Outcome(Status status, @Nullable UUID culprit) {
    }

    private TradeSwap() {
    }

    public static <I> Outcome execute(Items<I> items, Holder<I> a, TradeSession.Side<I> offerA,
            Holder<I> b, TradeSession.Side<I> offerB, @Nullable EconomyService economy) {
        List<I> nextA = new ArrayList<>(a.contents());
        List<I> nextB = new ArrayList<>(b.contents());
        if (!take(items, nextA, offerA.items())) {
            return new Outcome(Status.ITEMS_CHANGED, a.id());
        }
        if (!take(items, nextB, offerB.items())) {
            return new Outcome(Status.ITEMS_CHANGED, b.id());
        }
        if (!give(items, nextA, offerB.items().values())) {
            return new Outcome(Status.NO_SPACE, a.id());
        }
        if (!give(items, nextB, offerA.items().values())) {
            return new Outcome(Status.NO_SPACE, b.id());
        }
        Outcome money = money(economy, offerA, offerB);
        if (money != null) {
            return money;
        }
        a.contents(nextA);
        b.contents(nextB);
        return new Outcome(Status.OK, null);
    }

    /** Both must own what they offer; only the difference moves, in one transfer. */
    private static Outcome money(@Nullable EconomyService economy, TradeSession.Side<?> a, TradeSession.Side<?> b) {
        for (TradeSession.Side<?> side : List.of(a, b)) {
            if (side.money().signum() > 0 && (economy == null || !economy.has(side.id(), side.money()))) {
                return new Outcome(Status.NO_MONEY, side.id());
            }
        }
        BigDecimal net = a.money().subtract(b.money());
        if (net.signum() == 0) {
            return null;
        }
        UUID payer = net.signum() > 0 ? a.id() : b.id();
        UUID receiver = net.signum() > 0 ? b.id() : a.id();
        return economy.transfer(payer, receiver, net.abs()) == EconomyService.Result.OK
                ? null : new Outcome(Status.MONEY_FAILED, receiver);
    }

    private static <I> boolean take(Items<I> items, List<I> slots, Map<Integer, I> offer) {
        for (Map.Entry<Integer, I> entry : offer.entrySet()) {
            int slot = entry.getKey();
            I held = slot < slots.size() ? slots.get(slot) : null;
            int wanted = items.amount(entry.getValue());
            if (held == null || !items.similar(held, entry.getValue()) || items.amount(held) < wanted) {
                return false;
            }
            int left = items.amount(held) - wanted;
            slots.set(slot, left == 0 ? null : items.withAmount(held, left));
        }
        return true;
    }

    private static <I> boolean give(Items<I> items, List<I> slots, Collection<I> incoming) {
        for (I stack : incoming) {
            int left = items.amount(stack);
            int max = Math.max(1, items.maxStack(stack));
            for (int i = 0; i < slots.size() && left > 0; i++) {
                I held = slots.get(i);
                if (held != null && items.similar(held, stack) && items.amount(held) < max) {
                    int moved = Math.min(left, max - items.amount(held));
                    slots.set(i, items.withAmount(held, items.amount(held) + moved));
                    left -= moved;
                }
            }
            for (int i = 0; i < slots.size() && left > 0; i++) {
                if (slots.get(i) == null) {
                    int moved = Math.min(left, max);
                    slots.set(i, items.withAmount(stack, moved));
                    left -= moved;
                }
            }
            if (left > 0) {
                return false;
            }
        }
        return true;
    }
}
