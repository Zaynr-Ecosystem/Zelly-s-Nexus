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

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Tone;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.economy.EconomyModule;
import dev.zellys.nexus.economy.EconomyService;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.text.Theme;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Every command and dialog button of the trades module ends here. */
public final class TradeService {
    public static final String PERM_USE = "zn.trade";
    public static final String PERM_ADMIN = "zn.trade.admin";

    /** Screen marker of the money input: it is never redrawn over what the player types. */
    static final int TYPING = -1;

    private static final TradeSwap.Items<ItemStack> ITEMS = new TradeSwap.Items<>() {
        @Override
        public boolean similar(ItemStack a, ItemStack b) {
            return a.isSimilar(b);
        }

        @Override
        public int amount(ItemStack item) {
            return item.getAmount();
        }

        @Override
        public int maxStack(ItemStack item) {
            return item.getMaxStackSize();
        }

        @Override
        public ItemStack withAmount(ItemStack item, int amount) {
            return item.asQuantity(amount);
        }
    };

    private final ZellysNexus plugin;
    private final TradeBook<ItemStack> book = new TradeBook<>();
    /** Players not on the main trade screen: their item picker page, or {@link #TYPING}. */
    private final Map<UUID, Integer> screens = new HashMap<>();
    private final NamespacedKey refuseKey;
    private final Path logFile;
    private volatile TradeSettings settings;

    TradeService(@NotNull ZellysNexus plugin, @NotNull TradeSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.refuseKey = new NamespacedKey(plugin, "trade_refuse");
        this.logFile = ModulePaths.logsDir(plugin.getDataFolder().toPath()).resolve("trades.log");
    }

    ZellysNexus plugin() {
        return plugin;
    }

    TradeSettings settings() {
        return settings;
    }

    void settings(TradeSettings updated) {
        settings = updated;
    }

    Path logFile() {
        return logFile;
    }

    /** The economy to trade money with, or {@code null} when money cannot be offered. */
    @Nullable EconomyService economy() {
        return settings.allowMoney() ? EconomyModule.service() : null;
    }

    String format(BigDecimal amount) {
        EconomyService economy = EconomyModule.service();
        return economy == null ? amount.toPlainString() : economy.format(amount, plugin.translator().activeLanguage());
    }

    synchronized @Nullable TradeSession<ItemStack> session(Player player) {
        return book.session(player.getUniqueId());
    }

    synchronized @Nullable Player pendingFrom(Player player) {
        TradeBook.Request request = book.pending(player.getUniqueId(), now());
        return request == null ? null : plugin.getServer().getPlayer(request.from());
    }

    /** Remembers the screen to redraw: {@code null} the trade, a page of the item picker, or {@link #TYPING}. */
    synchronized void screen(Player player, @Nullable Integer screen) {
        if (screen == null) {
            screens.remove(player.getUniqueId());
        } else {
            screens.put(player.getUniqueId(), screen);
        }
    }

    boolean refuses(Player player) {
        return player.getPersistentDataContainer().has(refuseKey, PersistentDataType.BYTE);
    }

    void toggle(Player player) {
        boolean refuse = !refuses(player);
        if (refuse) {
            player.getPersistentDataContainer().set(refuseKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            player.getPersistentDataContainer().remove(refuseKey);
        }
        say(player, refuse ? TranslationKey.TRADE_TOGGLE_OFF : TranslationKey.TRADE_TOGGLE_ON);
    }

    /** Players {@code player} could send a request to right now. */
    List<Player> nearby(Player player) {
        List<Player> out = new ArrayList<>();
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (!other.equals(player) && player.canSee(other) && other.hasPermission(PERM_USE) && !refuses(other)
                    && interruption(player, other, 0L) == null) {
                out.add(other);
            }
        }
        out.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return out;
    }

    synchronized void request(Player from, String targetName) {
        Player target = plugin.getServer().getPlayerExact(targetName);
        if (target == null || !from.canSee(target)) {
            say(from, TranslationKey.TRADE_NOT_FOUND, targetName);
            return;
        }
        if (target.equals(from)) {
            say(from, TranslationKey.TRADE_SELF);
            return;
        }
        if (refuses(target) || !target.hasPermission(PERM_USE)) {
            say(from, TranslationKey.TRADE_REFUSES, target.getName());
            return;
        }
        if (!canMeet(from, target)) {
            return;
        }
        TradeSettings s = settings;
        long cooldown = s.requestCooldownSeconds() * 1000L;
        switch (book.request(from.getUniqueId(), target.getUniqueId(), now(), cooldown, s.timeoutSeconds() * 1000L)) {
            case SELF -> say(from, TranslationKey.TRADE_SELF);
            case BUSY -> say(from, TranslationKey.TRADE_BUSY, target.getName());
            case COOLDOWN -> say(from, TranslationKey.TRADE_COOLDOWN, seconds(book.cooldownLeft(from.getUniqueId(), now(), cooldown)));
            case OK -> {
                say(from, TranslationKey.TRADE_REQUEST_SENT, target.getName());
                UUID sender = from.getUniqueId();
                ThreadRouter.owner(plugin, target, () -> {
                    target.sendMessage(Messages.of(plugin.translator(), TranslationKey.TRADE_REQUEST, from.getName())
                            .append(Component.space()).append(link(TranslationKey.TRADE_ACCEPT_LINK, "/zn trade accept", Tone.INFO))
                            .append(Component.space()).append(link(TranslationKey.TRADE_DENY_LINK, "/zn trade deny", Tone.ERROR)));
                    TradeDialog.request(this, target, from.getName(), sender);
                });
            }
        }
    }

    private Component link(TranslationKey label, String command, Tone tone) {
        return Component.text(plugin.translator().get(label), TextColor.color(Theme.tone(tone)))
                .clickEvent(ClickEvent.runCommand(command));
    }

    /** {@code expected} guards a request dialog that outlived its request. */
    synchronized void accept(Player player, @Nullable UUID expected) {
        TradeBook.Request request = book.pending(player.getUniqueId(), now());
        if (request == null || (expected != null && !expected.equals(request.from()))) {
            say(player, TranslationKey.TRADE_NO_REQUEST);
            return;
        }
        Player from = plugin.getServer().getPlayer(request.from());
        if (from == null) {
            say(player, TranslationKey.TRADE_NO_REQUEST);
            return;
        }
        if (!canMeet(player, from)) {
            return;
        }
        if (book.accept(player.getUniqueId(), now()) == null) {
            say(player, TranslationKey.TRADE_BUSY, from.getName());
            return;
        }
        say(player, TranslationKey.TRADE_ACCEPTED, from.getName());
        say(from, TranslationKey.TRADE_ACCEPTED, player.getName());
        show(player);
        show(from);
    }

    synchronized void deny(Player player, @Nullable UUID expected) {
        TradeBook.Request request = book.pending(player.getUniqueId(), now());
        if (request == null || (expected != null && !expected.equals(request.from()))) {
            say(player, TranslationKey.TRADE_NO_REQUEST);
            return;
        }
        book.deny(player.getUniqueId(), now());
        Player from = plugin.getServer().getPlayer(request.from());
        say(player, TranslationKey.TRADE_DENIED, from == null ? "?" : from.getName());
        if (from != null) {
            say(from, TranslationKey.TRADE_DENIED_YOU, player.getName());
        }
    }

    /** Offers {@code amount} (0 or less: the whole stack) of a storage slot. */
    synchronized void offer(Player player, int slot, int amount) {
        TradeSession<ItemStack> session = active(player);
        if (session == null) {
            return;
        }
        ItemStack[] contents = player.getInventory().getStorageContents();
        ItemStack held = slot >= 0 && slot < contents.length ? contents[slot] : null;
        if (held == null || held.getType() == Material.AIR) {
            say(player, TranslationKey.TRADE_NOTHING_HELD);
            show(player);
            return;
        }
        if (settings.blocked(held.getType().name())) {
            say(player, TranslationKey.TRADE_BLOCKED_ITEM, TradeText.name(held));
            show(player);
            return;
        }
        boolean agreed = anyReady(session);
        int offered = amount <= 0 ? held.getAmount() : Math.min(amount, held.getAmount());
        session.offer(player.getUniqueId(), slot, held.asQuantity(offered));
        changed(session, player, agreed);
    }

    synchronized void withdraw(Player player, int slot) {
        TradeSession<ItemStack> session = active(player);
        if (session != null) {
            boolean agreed = anyReady(session);
            session.offer(player.getUniqueId(), slot, null);
            changed(session, player, agreed);
        }
    }

    synchronized void withdrawAll(Player player) {
        TradeSession<ItemStack> session = active(player);
        if (session != null) {
            boolean agreed = anyReady(session);
            session.clear(player.getUniqueId());
            changed(session, player, agreed);
        }
    }

    synchronized void money(Player player, String raw) {
        TradeSession<ItemStack> session = active(player);
        if (session == null) {
            return;
        }
        screens.remove(player.getUniqueId());
        EconomyService economy = economy();
        if (economy == null) {
            say(player, TranslationKey.TRADE_MONEY_DISABLED);
            show(player);
            return;
        }
        BigDecimal parsed = EconomyService.parse(raw);
        BigDecimal amount = parsed != null && parsed.signum() == 0 ? BigDecimal.ZERO : economy.parseAmount(raw);
        if (amount == null) {
            say(player, TranslationKey.ECONOMY_INVALID_AMOUNT, raw);
            show(player);
            return;
        }
        economy.createAccount(player.getUniqueId(), player.getName());
        if (!economy.has(player.getUniqueId(), amount)) {
            say(player, TranslationKey.ECONOMY_INSUFFICIENT);
            show(player);
            return;
        }
        boolean agreed = anyReady(session);
        session.money(player.getUniqueId(), amount);
        changed(session, player, agreed);
    }

    /** {@code seen} is the offer revision the player was shown. */
    synchronized void ready(Player player, int seen, boolean ready) {
        TradeSession<ItemStack> session = active(player);
        if (session == null) {
            return;
        }
        if (!session.ready(player.getUniqueId(), seen, ready, now())) {
            say(player, TranslationKey.TRADE_CHANGED);
            show(player);
            return;
        }
        Player partner = partner(session, player);
        if (partner != null) {
            say(partner, ready ? TranslationKey.TRADE_READY : TranslationKey.TRADE_UNREADY, player.getName());
            show(partner);
        }
        show(player);
        long delay = settings.confirmDelaySeconds();
        if (session.bothReady() && delay > 0) {
            // Redraw once the Confirm button unlocks.
            ThreadRouter.ownerLater(plugin, player, delay * 20L + 1L, () -> redraw(session, seen, player));
            if (partner != null) {
                ThreadRouter.ownerLater(plugin, partner, delay * 20L + 1L, () -> redraw(session, seen, partner));
            }
        }
    }

    private synchronized void redraw(TradeSession<ItemStack> session, int revision, Player player) {
        if (session(player) == session && session.revision() == revision && session.bothReady()) {
            show(player);
        }
    }

    synchronized void confirm(Player player, int seen) {
        TradeSession<ItemStack> session = active(player);
        if (session == null) {
            return;
        }
        long delay = settings.confirmDelaySeconds() * 1000L;
        switch (session.confirm(player.getUniqueId(), seen, now(), delay)) {
            case STALE -> say(player, TranslationKey.TRADE_CHANGED);
            case NOT_READY -> say(player, TranslationKey.TRADE_NOT_READY);
            case WAIT -> say(player, TranslationKey.TRADE_WAIT, seconds(session.waitMillis(now(), delay)));
            case PENDING -> {
                say(player, TranslationKey.TRADE_CONFIRM, player.getName());
                Player partner = partner(session, player);
                if (partner != null) {
                    say(partner, TranslationKey.TRADE_CONFIRM, player.getName());
                    show(partner);
                }
            }
            case EXECUTE -> {
                execute(session);
                return;
            }
        }
        show(player);
    }

    private void execute(TradeSession<ItemStack> session) {
        Player a = plugin.getServer().getPlayer(session.first().id());
        Player b = plugin.getServer().getPlayer(session.second().id());
        if (a == null || b == null) {
            end(a == null ? session.first().id() : session.second().id(), TradeSession.Cancel.QUIT);
            return;
        }
        TradeSession.Cancel reason = interruption(a, b, now() - session.startedAt());
        if (reason != null) {
            end(a.getUniqueId(), reason);
            return;
        }
        // Folia: both inventories must belong to this thread's region, or the swap would not be atomic.
        if (!ThreadRouter.ownsEntity(plugin, a) || !ThreadRouter.ownsEntity(plugin, b)) {
            session.reopen();
            both(a, b, TranslationKey.TRADE_TOO_FAR);
            return;
        }
        EconomyService economy = economy();
        if (economy != null) {
            economy.createAccount(a.getUniqueId(), a.getName());
            economy.createAccount(b.getUniqueId(), b.getName());
        }
        TradeSwap.Outcome outcome = TradeSwap.execute(ITEMS, holder(a), session.first(), holder(b), session.second(), economy);
        if (outcome.status() != TradeSwap.Status.OK) {
            Player culprit = a.getUniqueId().equals(outcome.culprit()) ? a : b;
            if (outcome.status() == TradeSwap.Status.ITEMS_CHANGED) {
                dropStale(session, culprit);
            }
            session.reopen();
            both(a, b, switch (outcome.status()) {
                case ITEMS_CHANGED -> TranslationKey.TRADE_ITEMS_CHANGED;
                case NO_SPACE -> TranslationKey.TRADE_NO_SPACE;
                case NO_MONEY -> TranslationKey.TRADE_NO_MONEY;
                default -> TranslationKey.TRADE_MONEY_FAILED;
            }, culprit.getName());
            return;
        }
        book.end(a.getUniqueId());
        // Write both inventories and the balances now, so a crash cannot keep only one half of the trade.
        // not one transaction across the three files; add a journal if a crash in between ever shows up.
        a.saveData();
        b.saveData();
        if (economy != null) {
            try {
                economy.saveIfDirty();
            } catch (IOException e) {
                ConsoleLog.severe(plugin, TranslationKey.CONSOLE_TRADES_SAVE_FAILED, e.getMessage());
            }
        }
        log(a, session.first(), b, session.second());
        finish(a, TranslationKey.TRADE_DONE, b.getName());
        finish(b, TranslationKey.TRADE_DONE, a.getName());
    }

    private void dropStale(TradeSession<ItemStack> session, Player player) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (Map.Entry<Integer, ItemStack> entry : List.copyOf(session.side(player.getUniqueId()).items().entrySet())) {
            ItemStack held = contents[entry.getKey()];
            if (held == null || !held.isSimilar(entry.getValue()) || held.getAmount() < entry.getValue().getAmount()) {
                session.offer(player.getUniqueId(), entry.getKey(), null);
            }
        }
    }

    private static TradeSwap.Holder<ItemStack> holder(Player player) {
        return new TradeSwap.Holder<>() {
            @Override
            public UUID id() {
                return player.getUniqueId();
            }

            @Override
            public List<ItemStack> contents() {
                List<ItemStack> out = new ArrayList<>();
                for (ItemStack item : player.getInventory().getStorageContents()) {
                    out.add(item == null || item.getType() == Material.AIR ? null : item.clone());
                }
                return out;
            }

            @Override
            public void contents(List<ItemStack> updated) {
                player.getInventory().setStorageContents(updated.toArray(new ItemStack[0]));
            }
        };
    }

    private void log(Player a, TradeSession.Side<ItemStack> offerA, Player b, TradeSession.Side<ItemStack> offerB) {
        String line = TradeLog.line(LocalDateTime.now(), party(a, offerA), party(b, offerB));
        ThreadRouter.async(plugin, () -> {
            try {
                TradeLog.append(logFile, line);
            } catch (IOException e) {
                ConsoleLog.severe(plugin, TranslationKey.CONSOLE_TRADES_LOG_WRITE_FAILED, logFile, e.getMessage(), line);
            }
        });
    }

    private TradeLog.Party party(Player player, TradeSession.Side<ItemStack> offer) {
        return new TradeLog.Party(player.getName(), player.getUniqueId(),
                offer.items().values().stream().map(TradeText::logEntry).toList(),
                offer.money().signum() > 0 ? format(offer.money()) : "");
    }

    synchronized void cancel(Player player) {
        if (active(player) != null) {
            end(player.getUniqueId(), TradeSession.Cancel.PLAYER);
        }
    }

    /** Stops the trade of {@code causer}, if any. A logout also drops their pending requests. */
    synchronized void end(UUID causer, TradeSession.Cancel reason) {
        boolean quit = reason == TradeSession.Cancel.QUIT;
        TradeSession<ItemStack> session = quit ? book.leave(causer) : book.end(causer);
        if (quit) {
            screens.remove(causer);
        }
        if (session == null) {
            return;
        }
        Player cause = plugin.getServer().getPlayer(causer);
        String name = cause == null ? "?" : cause.getName();
        TranslationKey key = switch (reason) {
            case PLAYER -> TranslationKey.TRADE_CANCELLED_PLAYER;
            case QUIT -> TranslationKey.TRADE_CANCELLED_QUIT;
            case DAMAGE -> TranslationKey.TRADE_CANCELLED_DAMAGE;
            case TELEPORT -> TranslationKey.TRADE_CANCELLED_TELEPORT;
            case DISTANCE -> TranslationKey.TRADE_CANCELLED_DISTANCE;
            case WORLD -> TranslationKey.TRADE_CANCELLED_WORLD;
            case TIMEOUT -> TranslationKey.TRADE_CANCELLED_TIMEOUT;
            case DISABLED -> TranslationKey.TRADE_CANCELLED_DISABLED;
        };
        for (UUID id : List.of(session.first().id(), session.second().id())) {
            Player player = plugin.getServer().getPlayer(id);
            if (player != null && !(quit && id.equals(causer))) {
                finish(player, key, name);
            }
        }
    }

    /** Once a second: expired requests, and trades whose players left, walked away or ran out of time. */
    synchronized void tick() {
        for (TradeBook.Request request : book.expire(now())) {
            Player from = plugin.getServer().getPlayer(request.from());
            Player to = plugin.getServer().getPlayer(request.to());
            if (from != null) {
                say(from, TranslationKey.TRADE_REQUEST_EXPIRED, to == null ? "?" : to.getName());
            }
        }
        for (TradeSession<ItemStack> session : book.sessions()) {
            Player a = plugin.getServer().getPlayer(session.first().id());
            Player b = plugin.getServer().getPlayer(session.second().id());
            if (a == null || b == null) {
                end(a == null ? session.first().id() : session.second().id(), TradeSession.Cancel.QUIT);
                continue;
            }
            TradeSession.Cancel reason = interruption(a, b, now() - session.startedAt());
            if (reason != null) {
                end(a.getUniqueId(), reason);
            }
        }
    }

    synchronized void shutdown() {
        for (TradeSession<ItemStack> session : book.sessions()) {
            end(session.first().id(), TradeSession.Cancel.DISABLED);
        }
    }

    private TradeSession.@Nullable Cancel interruption(Player a, Player b, long elapsed) {
        boolean sameWorld = a.getWorld().equals(b.getWorld());
        double distance = sameWorld ? a.getLocation().distance(b.getLocation()) : 0.0;
        return settings.interruption(a.getWorld().getName(), b.getWorld().getName(), distance, elapsed);
    }

    private boolean canMeet(Player player, Player other) {
        if (!settings.worldAllowed(player.getWorld().getName()) || !settings.worldAllowed(other.getWorld().getName())) {
            say(player, TranslationKey.TRADE_WORLD_DISABLED);
            return false;
        }
        if (interruption(player, other, 0L) != null) {
            say(player, TranslationKey.TRADE_TOO_FAR);
            return false;
        }
        return true;
    }

    private @Nullable TradeSession<ItemStack> active(Player player) {
        TradeSession<ItemStack> session = book.session(player.getUniqueId());
        if (session == null) {
            say(player, TranslationKey.TRADE_NOT_TRADING);
        }
        return session;
    }

    private static boolean anyReady(TradeSession<?> session) {
        return session.first().ready() || session.second().ready();
    }

    private void changed(TradeSession<ItemStack> session, Player player, boolean agreed) {
        Player partner = partner(session, player);
        if (partner != null) {
            if (agreed) {
                say(partner, TranslationKey.TRADE_OFFER_CHANGED, player.getName());
            }
            show(partner);
        }
        show(player);
    }

    private @Nullable Player partner(TradeSession<ItemStack> session, Player player) {
        return plugin.getServer().getPlayer(session.partner(player.getUniqueId()));
    }

    /** Draws the player's current trade screen again. */
    private void show(Player player) {
        Integer screen = screens.get(player.getUniqueId());
        if (screen != null && screen == TYPING) {
            return;
        }
        ThreadRouter.owner(plugin, player, () -> {
            if (screen != null) {
                TradeDialog.items(this, player, screen);
            } else {
                TradeDialog.show(this, player);
            }
        });
    }

    private void finish(Player player, TranslationKey key, Object... args) {
        screens.remove(player.getUniqueId());
        ThreadRouter.owner(plugin, player, () -> {
            DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
            if (bridge != null) {
                bridge.closeDialog(player);
            }
            say(player, key, args);
        });
    }

    private void both(Player a, Player b, TranslationKey key, Object... args) {
        say(a, key, args);
        say(b, key, args);
        show(a);
        show(b);
    }

    void say(Player player, TranslationKey key, Object... args) {
        Object[] safe = args.clone();
        for (int i = 0; i < safe.length; i++) {
            if (safe[i] instanceof Component component) {
                safe[i] = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(component);
            }
        }
        Messages.send(player, plugin.translator(), key, safe);
    }

    private static long seconds(long millis) {
        return (millis + 999L) / 1000L;
    }

    private static long now() {
        // Monotonic: a wall clock change must not skip the confirm delay.
        return System.nanoTime() / 1_000_000L;
    }
}
