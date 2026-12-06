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

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class EconomyService {
    public enum Result { OK, INVALID, INSUFFICIENT, MAX_BALANCE, NO_ACCOUNT }

    public record Settings(BigDecimal startingBalance, int decimals, BigDecimal maxBalance, BigDecimal minPay, int topSize,
                           Map<String, String> singular, Map<String, String> plural, boolean vault,
                           String symbol, String format) {
        public static final String DEFAULT_FORMAT = "{amount} {currency}";

        public Settings(BigDecimal startingBalance, int decimals, BigDecimal maxBalance, BigDecimal minPay, int topSize,
                        Map<String, String> singular, Map<String, String> plural, boolean vault) {
            this(startingBalance, decimals, maxBalance, minPay, topSize, singular, plural, vault, "", DEFAULT_FORMAT);
        }

        public static Settings defaults() {
            return new Settings(BigDecimal.ZERO, 2, new BigDecimal("1000000000000"), new BigDecimal("0.01"), 10,
                Map.of("en", "Coin", "es", "Moneda"), Map.of("en", "Coins", "es", "Monedas"), true);
        }

        public static Settings load(@Nullable File file) {
            Settings d = defaults();
            if (file == null || !file.isFile()) {
                return d;
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            int decimals = Math.max(0, Math.min(8, yaml.getInt("decimal-places", d.decimals())));
            return new Settings(
                decimal(yaml.getString("starting-balance"), d.startingBalance()).max(BigDecimal.ZERO),
                decimals,
                decimal(yaml.getString("max-balance"), d.maxBalance()).max(BigDecimal.ONE),
                decimal(yaml.getString("min-pay"), d.minPay()).max(BigDecimal.ZERO),
                Math.max(1, Math.min(100, yaml.getInt("baltop-size", d.topSize()))),
                names(yaml.getConfigurationSection("currency.singular"), d.singular()),
                names(yaml.getConfigurationSection("currency.plural"), d.plural()),
                yaml.getBoolean("vault-provider", false),
                yaml.getString("symbol", ""),
                yaml.getString("format", DEFAULT_FORMAT));
        }

        private static BigDecimal decimal(@Nullable String raw, BigDecimal fallback) {
            BigDecimal parsed = parse(raw);
            return parsed == null ? fallback : parsed;
        }

        private static Map<String, String> names(@Nullable ConfigurationSection section, Map<String, String> fallback) {
            if (section == null) {
                return fallback;
            }
            Map<String, String> out = new HashMap<>(fallback);
            for (String key : section.getKeys(false)) {
                out.put(key.toLowerCase(Locale.ROOT), section.getString(key, ""));
            }
            return Map.copyOf(out);
        }
    }

    private final Path file;
    private final Map<UUID, BigDecimal> balances = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final java.util.Set<UUID> refusingPay = new java.util.HashSet<>();
    private final Object ioLock = new Object();
    private volatile Settings settings;
    private boolean dirty;

    public EconomyService(@NotNull Path file, @NotNull Settings settings) {
        this.file = file;
        this.settings = settings;
        load();
    }

    public Settings settings() {
        return settings;
    }

    public void update(@NotNull Settings updated) {
        this.settings = updated;
    }

    /** Longest amount text taken; a bigger one is never a real amount. */
    static final int MAX_AMOUNT_TEXT = 40;
    /** Whole-number digits and decimal places an amount may have; stops "1e99999999" before any scaling work. */
    static final int MAX_AMOUNT_DIGITS = 38;
    static final int MAX_AMOUNT_SCALE = 64;

    public static @Nullable BigDecimal parse(@Nullable String raw) {
        if (raw == null || raw.isBlank() || raw.length() > MAX_AMOUNT_TEXT) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(raw.trim().replace(",", "."));
            boolean tooBig = value.precision() - value.scale() > MAX_AMOUNT_DIGITS || value.scale() > MAX_AMOUNT_SCALE;
            return tooBig ? null : value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public @Nullable BigDecimal parseAmount(@Nullable String raw) {
        BigDecimal value = parse(raw);
        if (value == null) {
            return null;
        }
        value = value.setScale(settings.decimals(), RoundingMode.DOWN);
        return value.signum() > 0 ? value : null;
    }

    public synchronized boolean hasAccount(@NotNull UUID id) {
        return balances.containsKey(id);
    }

    public synchronized boolean createAccount(@NotNull UUID id, @Nullable String name) {
        if (name != null && !name.isBlank() && !name.equals(names.get(id))) {
            names.put(id, name);
            dirty = true;
        }
        if (balances.containsKey(id)) {
            return false;
        }
        balances.put(id, scale(settings.startingBalance()));
        dirty = true;
        return true;
    }

    public synchronized @NotNull BigDecimal balance(@NotNull UUID id) {
        return balances.getOrDefault(id, BigDecimal.ZERO.setScale(settings.decimals(), RoundingMode.DOWN));
    }

    public synchronized @Nullable String nameOf(@NotNull UUID id) {
        return names.get(id);
    }

    public synchronized @Nullable UUID findByName(@NotNull String name) {
        for (Map.Entry<UUID, String> entry : names.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public synchronized boolean has(@NotNull UUID id, @NotNull BigDecimal amount) {
        return balance(id).compareTo(amount) >= 0;
    }

    public synchronized Result deposit(@NotNull UUID id, @Nullable BigDecimal amount) {
        if (!balances.containsKey(id)) return Result.NO_ACCOUNT;
        if (amount == null || amount.signum() < 0) return Result.INVALID;
        BigDecimal next = balances.get(id).add(amount);
        if (next.compareTo(settings.maxBalance()) > 0) return Result.MAX_BALANCE;
        put(id, next);
        return Result.OK;
    }

    public synchronized Result withdraw(@NotNull UUID id, @Nullable BigDecimal amount) {
        if (!balances.containsKey(id)) return Result.NO_ACCOUNT;
        if (amount == null || amount.signum() < 0) return Result.INVALID;
        BigDecimal next = balances.get(id).subtract(amount);
        if (next.signum() < 0) return Result.INSUFFICIENT;
        put(id, next);
        return Result.OK;
    }

    public synchronized Result set(@NotNull UUID id, @Nullable BigDecimal amount) {
        if (!balances.containsKey(id)) return Result.NO_ACCOUNT;
        if (amount == null || amount.signum() < 0) return Result.INVALID;
        if (amount.compareTo(settings.maxBalance()) > 0) return Result.MAX_BALANCE;
        put(id, amount);
        return Result.OK;
    }

    public synchronized Result transfer(@NotNull UUID from, @NotNull UUID to, @Nullable BigDecimal amount) {
        if (!balances.containsKey(from) || !balances.containsKey(to)) return Result.NO_ACCOUNT;
        if (amount == null || amount.signum() <= 0 || from.equals(to)) return Result.INVALID;
        if (balances.get(from).compareTo(amount) < 0) return Result.INSUFFICIENT;
        if (balances.get(to).add(amount).compareTo(settings.maxBalance()) > 0) return Result.MAX_BALANCE;
        put(from, balances.get(from).subtract(amount));
        put(to, balances.get(to).add(amount));
        return Result.OK;
    }

    public synchronized boolean acceptsPay(@NotNull UUID id) {
        return !refusingPay.contains(id);
    }

    public synchronized void setAcceptsPay(@NotNull UUID id, boolean accepts) {
        if (accepts ? refusingPay.remove(id) : refusingPay.add(id)) {
            dirty = true;
        }
    }

    public synchronized List<Map.Entry<UUID, BigDecimal>> top() {
        List<Map.Entry<UUID, BigDecimal>> list = new ArrayList<>(balances.entrySet());
        list.sort(Map.Entry.<UUID, BigDecimal>comparingByValue(Comparator.reverseOrder())
            .thenComparing(e -> names.getOrDefault(e.getKey(), e.getKey().toString()), String.CASE_INSENSITIVE_ORDER));
        return list.stream().map(e -> Map.entry(e.getKey(), e.getValue())).toList();
    }

    public synchronized int accounts() {
        return balances.size();
    }

    public @NotNull String format(@NotNull BigDecimal amount, @NotNull String language) {
        Settings s = settings;
        String pattern = s.decimals() == 0 ? "#,##0" : "#,##0." + "0".repeat(s.decimals());
        DecimalFormat df = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT));
        df.setRoundingMode(RoundingMode.DOWN);
        boolean one = amount.compareTo(BigDecimal.ONE) == 0;
        String template = s.format() == null || s.format().isBlank() ? Settings.DEFAULT_FORMAT : s.format();
        return template
                .replace("{amount}", df.format(amount))
                .replace("{symbol}", s.symbol() == null ? "" : s.symbol())
                .replace("{currency}", currencyName(one, language));
    }

    public @NotNull String currencyName(boolean singular, @NotNull String language) {
        Map<String, String> map = singular ? settings.singular() : settings.plural();
        String lang = language.toLowerCase(Locale.ROOT);
        String value = map.get(lang);
        if (value == null && lang.contains("_")) {
            value = map.get(lang.substring(0, lang.indexOf('_')));
        }
        return value != null ? value : map.getOrDefault("en", "");
    }

    private void put(UUID id, BigDecimal value) {
        balances.put(id, scale(value));
        dirty = true;
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(settings.decimals(), RoundingMode.DOWN);
    }

    private synchronized void load() {
        balances.clear();
        names.clear();
        refusingPay.clear();
        if (!Files.isRegularFile(file)) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        ConfigurationSection section = yaml.getConfigurationSection("accounts");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            BigDecimal value = parse(section.getString(key + ".balance"));
            if (value == null || value.signum() < 0) {
                continue;
            }
            balances.put(id, scale(value));
            String name = section.getString(key + ".name");
            if (name != null && !name.isBlank()) {
                names.put(id, name);
            }
            if (!section.getBoolean(key + ".accepts-pay", true)) {
                refusingPay.add(id);
            }
        }
    }

    public boolean saveIfDirty() throws IOException {
        synchronized (ioLock) {
            return writeSnapshot();
        }
    }

    private boolean writeSnapshot() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        synchronized (this) {
            if (!dirty) {
                return false;
            }
            for (Map.Entry<UUID, BigDecimal> entry : balances.entrySet()) {
                String path = "accounts." + entry.getKey();
                yaml.set(path + ".balance", entry.getValue().toPlainString());
                String name = names.get(entry.getKey());
                if (name != null) {
                    yaml.set(path + ".name", name);
                }
                if (refusingPay.contains(entry.getKey())) {
                    yaml.set(path + ".accepts-pay", false);
                }
            }
            dirty = false;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, yaml.saveToString());
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            synchronized (this) {
                dirty = true;
            }
            throw e;
        }
    }

    /** Removes these accounts and saves at once. */
    public void forget(java.util.Set<UUID> ids) {
        synchronized (this) {
            for (UUID id : ids) {
                dirty |= balances.remove(id) != null;
                dirty |= names.remove(id) != null;
                dirty |= refusingPay.remove(id);
            }
        }
        try {
            saveIfDirty();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
