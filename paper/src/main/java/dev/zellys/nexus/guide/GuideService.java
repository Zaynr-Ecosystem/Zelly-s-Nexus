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
package dev.zellys.nexus.guide;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.dialog.GuideDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;

/** In-game player guide: topics come from the lang files, delivery (chat, dialog, book) from config.yml. */
public final class GuideService {
    public static final String PERMISSION = "zn.guide";

    /** Topic id and the module (or "guard") that must be active for it to be listed. */
    static final String[][] TOPICS = {
            {"welcome", null, "nexus/players/", "zn help"}, {"menu", null, "nexus/menus/", "zn menu"},
            {"auth", "auth", "nexus/modules/auth/", "zn auth menu"}, {"teleport", "toolkit", "nexus/modules/toolkit/", "zn spawn"},
            {"homes", "homes", "nexus/modules/homes/", "zn homes list"}, {"warps", "warps", "nexus/modules/warps/", "zn warps list"},
            {"clans", "clans", "nexus/modules/clans/", "zn clans menu"}, {"chat", "chat", "nexus/modules/chat/", "zn chat"},
            {"economy", "economy", "nexus/modules/economy/", "zn balance"}, {"trades", "trades", "nexus/modules/trades/", null},
            {"tab", "tab", "nexus/modules/tab/", null}, {"jail", "jail", "nexus/modules/jail/", null},
            {"ban", "ban", "nexus/modules/ban/", null}, {"claims", "guard", "guard/players/", "zg claim menu"},
            {"privacy", null, "nexus/privacy/", null}, {"wiki", null, "nexus/", null}
    };

    private final ZellysNexus plugin;
    private final NamespacedKey bookKey;
    private final NamespacedKey countKey;
    private final NamespacedKey lastKey;
    private final NamespacedKey offeredKey;

    public GuideService(ZellysNexus plugin) {
        this.plugin = plugin;
        this.bookKey = new NamespacedKey(plugin, "guide_book");
        this.countKey = new NamespacedKey(plugin, "guide_requests");
        this.lastKey = new NamespacedKey(plugin, "guide_last");
        this.offeredKey = new NamespacedKey(plugin, "guide_offered");
    }

    private ConfigurationSection cfg() {
        return plugin.getConfig().getConfigurationSection("guide");
    }

    public boolean enabled() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("enabled", true);
    }

    public String mode() {
        ConfigurationSection c = cfg();
        String mode = c == null ? "dialog" : c.getString("mode", "dialog");
        mode = mode.toLowerCase(Locale.ROOT);
        return mode.equals("chat") || mode.equals("book") ? mode : "dialog";
    }

    public boolean offerOnFirstJoin() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("offer_on_first_join", true);
    }

    public int offerDelayTicks() {
        ConfigurationSection c = cfg();
        return c == null ? 100 : Math.max(0, c.getInt("offer_delay_ticks", 100));
    }

    public boolean lockBook() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("book.lock", true);
    }

    public boolean removeWhenFinished() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("book.remove_when_finished", true);
    }

    private int maxRequests() {
        ConfigurationSection c = cfg();
        return c == null ? 3 : c.getInt("book.max_requests", 3);
    }

    private int cooldownSeconds() {
        ConfigurationSection c = cfg();
        return c == null ? 300 : Math.max(0, c.getInt("book.cooldown_seconds", 300));
    }

    // ---- topics -------------------------------------------------------------------------------------------

    private boolean available(String module) {
        if (module == null) {
            return true;
        }
        if (module.equals("guard")) {
            return plugin.getServer().getPluginManager().getPlugin("ZellysGuard") != null;
        }
        return plugin.isModuleEnabled(module);
    }

    public List<String> topics() {
        List<String> list = new ArrayList<>();
        for (String[] topic : TOPICS) {
            if (available(topic[1])) {
                list.add(topic[0]);
            }
        }
        return list;
    }

    public String title(String topic) {
        return plugin.translator().getRaw("guide.topic_" + topic + "_title");
    }

    public String text(String topic) {
        return plugin.translator().getRaw("guide.topic_" + topic + "_text")
            .replace("<wiki_players>", plugin.getConfig().getString("links.wiki-players", ""))
            .replace("<wiki_admins>", plugin.getConfig().getString("links.wiki-admins", ""));
    }

    private String[] row(String topic) {
        for (String[] t : TOPICS) {
            if (t[0].equals(topic)) {
                return t;
            }
        }
        return null;
    }

    /** True when the topic screens carry a "Read more on the wiki" button. */
    public boolean wikiButtons() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("wiki_buttons", true);
    }

    /** The wiki page of a topic in the server language, or null when the topic is unknown. */
    public String wikiUrl(String topic) {
        String[] row = row(topic);
        if (row == null) {
            return null;
        }
        String base = plugin.getConfig().getString("links.wiki-base", "https://zaynr-ecosystem.github.io/");
        if (!base.endsWith("/")) {
            base += "/";
        }
        boolean spanish = plugin.translator().activeLanguage().toLowerCase(Locale.ROOT).startsWith("es");
        return base + (spanish ? "es/" : "") + row[2];
    }

    /** The command a "Try it" button runs for the topic (without the slash), or null when there is none. */
    public String tryCommand(String topic) {
        String[] row = row(topic);
        return row == null ? null : row[3];
    }

    public String t(String key, Object... args) {
        String raw = plugin.translator().getRaw("guide." + key);
        return args.length == 0 ? raw : String.format(raw, args);
    }

    /** Resolves a typed topic id or 1-based number to a topic id, or null. */
    public String resolve(String input) {
        List<String> topics = topics();
        String lower = input.toLowerCase(Locale.ROOT);
        if (topics.contains(lower)) {
            return lower;
        }
        try {
            int n = Integer.parseInt(input);
            return n >= 1 && n <= topics.size() ? topics.get(n - 1) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---- delivery -----------------------------------------------------------------------------------------

    public void open(Player player, String topic) {
        if (!enabled()) {
            player.sendMessage(Component.text(t("disabled"), NamedTextColor.RED));
            return;
        }
        switch (mode()) {
            case "dialog" -> GuideDialog.show(plugin, this, player, topic);
            case "book" -> openBook(player);
            default -> sendChat(player, topic);
        }
    }

    public void sendChat(Player player, String topic) {
        TextColor accent = TextColor.color(0xC3A6FF);
        TextColor text = TextColor.color(0xF2F2F2);
        TextColor link = TextColor.color(0x8FD3FF);
        player.sendMessage(Component.text("--- " + t("title") + " ---", accent, TextDecoration.BOLD));
        List<String> topics = topics();
        if (topic == null) {
            player.sendMessage(Component.text(t("index_hint"), text));
            for (int i = 0; i < topics.size(); i++) {
                String id = topics.get(i);
                player.sendMessage(Component.text("  " + (i + 1) + ". " + title(id), link)
                        .clickEvent(ClickEvent.runCommand("/zn guide " + id))
                        .hoverEvent(HoverEvent.showText(Component.text("/zn guide " + id))));
            }
            return;
        }
        int at = topics.indexOf(topic);
        player.sendMessage(Component.text(title(topic), accent, TextDecoration.BOLD));
        player.sendMessage(Component.text(text(topic), text));
        Component nav = Component.empty();
        if (at > 0) {
            nav = nav.append(Component.text("[" + t("prev") + "] ", link).clickEvent(ClickEvent.runCommand("/zn guide " + topics.get(at - 1))));
        }
        nav = nav.append(Component.text("[" + t("index") + "] ", link).clickEvent(ClickEvent.runCommand("/zn guide")));
        if (at >= 0 && at < topics.size() - 1) {
            nav = nav.append(Component.text("[" + t("next") + "]", link).clickEvent(ClickEvent.runCommand("/zn guide " + topics.get(at + 1))));
        }
        player.sendMessage(nav);
    }

    // ---- book ---------------------------------------------------------------------------------------------

    public boolean isGuideBook(ItemStack item) {
        return item != null && item.getType() == Material.WRITTEN_BOOK && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(bookKey, PersistentDataType.BYTE);
    }

    private boolean hasBook(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isGuideBook(item)) {
                return true;
            }
        }
        return false;
    }

    private Book buildBook() {
        List<Component> pages = new ArrayList<>();
        List<String> topics = topics();
        Component intro = Component.text(t("book_intro") + "\n\n", NamedTextColor.BLACK);
        for (int i = 0; i < topics.size(); i++) {
            intro = intro.append(Component.text((i + 1) + ". " + title(topics.get(i)) + "\n", NamedTextColor.DARK_BLUE)
                    .clickEvent(ClickEvent.changePage(i + 2)));
        }
        pages.add(intro);
        for (String id : topics) {
            pages.add(Component.text(title(id) + "\n\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                    .append(Component.text(text(id), NamedTextColor.BLACK).decoration(TextDecoration.BOLD, false)));
        }
        Component end = Component.text(t("book_end") + "\n\n", NamedTextColor.BLACK);
        if (removeWhenFinished()) {
            end = end.append(Component.text("[" + t("book_finish") + "]", NamedTextColor.DARK_RED)
                    .clickEvent(ClickEvent.runCommand("/zn guide done")));
        }
        pages.add(end);
        return Book.book(Component.text(t("book_title")), Component.text("Zelly's Nexus"), pages);
    }

    private ItemStack newBookItem() {
        ItemStack item = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) item.getItemMeta();
        Book book = buildBook();
        meta.title(book.title());
        meta.author(book.author());
        meta.pages(book.pages());
        meta.getPersistentDataContainer().set(bookKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    /** True when the player already got the book {@code max} times; 0 or less means unlimited. */
    static boolean limitReached(int max, int count) {
        return max > 0 && count >= max;
    }

    /** Whole seconds (rounded up) until the next book may be given; 0 when the cooldown is over. */
    static long cooldownLeftSeconds(long lastMillis, int cooldownSeconds, long nowMillis) {
        long wait = lastMillis + cooldownSeconds * 1000L - nowMillis;
        return wait > 0 ? (wait + 999) / 1000 : 0;
    }

    private void openBook(Player player) {
        if (!hasBook(player)) {
            int max = maxRequests();
            int count = player.getPersistentDataContainer().getOrDefault(countKey, PersistentDataType.INTEGER, 0);
            if (limitReached(max, count)) {
                player.sendMessage(Component.text(t("book_limit", max), NamedTextColor.RED));
                return;
            }
            long last = player.getPersistentDataContainer().getOrDefault(lastKey, PersistentDataType.LONG, 0L);
            long wait = cooldownLeftSeconds(last, cooldownSeconds(), System.currentTimeMillis());
            if (wait > 0) {
                player.sendMessage(Component.text(t("book_cooldown", wait), NamedTextColor.RED));
                return;
            }
            if (player.getInventory().firstEmpty() < 0) {
                player.sendMessage(Component.text(t("book_full"), NamedTextColor.RED));
                return;
            }
            player.getInventory().addItem(newBookItem());
            player.getPersistentDataContainer().set(countKey, PersistentDataType.INTEGER, count + 1);
            player.getPersistentDataContainer().set(lastKey, PersistentDataType.LONG, System.currentTimeMillis());
        }
        player.openBook(buildBook());
    }

    /** Removes every guide book from the player; returns how many were removed. */
    public int removeBooks(Player player) {
        int removed = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isGuideBook(contents[i])) {
                player.getInventory().setItem(i, null);
                removed++;
            }
        }
        return removed;
    }

    /** The finish link on the last page: only works when book.remove_when_finished is on. */
    public void finish(Player player) {
        if (removeWhenFinished() && removeBooks(player) > 0) {
            player.sendMessage(Component.text(t("book_removed"), NamedTextColor.GREEN));
        }
    }

    // ---- first join offer ---------------------------------------------------------------------------------

    public void offer(Player player) {
        if (!enabled() || !offerOnFirstJoin() || !player.hasPermission(PERMISSION)
                || player.getPersistentDataContainer().has(offeredKey, PersistentDataType.BYTE)
                || dev.zellys.nexus.setup.SetupState.load(plugin).guideOffered(player.getUniqueId())) {
            return;
        }
        player.getPersistentDataContainer().set(offeredKey, PersistentDataType.BYTE, (byte) 1);
        dev.zellys.nexus.setup.SetupState.load(plugin).markGuideOffered(player.getUniqueId());
        if (mode().equals("dialog")) {
            GuideDialog.show(plugin, this, player, null);
            return;
        }
        player.sendMessage(dev.zellys.nexus.text.Messages.prefixed(Component.text(t("offer") + " ", TextColor.color(0xF2F2F2))
                .append(Component.text("[" + t("offer_click") + "]", TextColor.color(0x8FEDB7), TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/zn guide")))));
    }
}
