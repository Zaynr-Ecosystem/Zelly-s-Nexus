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
package dev.zellys.nexus.inventory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SnapshotStore {
    public enum Cause { DEATH, QUIT, JOIN, WORLD_CHANGE, MANUAL;
        public static @Nullable Cause parse(@Nullable String raw) {
            if (raw == null) {
                return null;
            }
            try {
                return valueOf(raw.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    public record Snapshot(long id, Cause cause, String world, double x, double y, double z, int level, float exp,
                           double health, int food, int items, byte[] inventory, byte[] ender) {
    }

    public record State(String name, int level, float exp, byte[] inventory, byte[] ender) {
    }

    private final Path snapshotsDir;
    private final Path stateDir;
    private final Path pendingDir;
    private final Map<UUID, List<Snapshot>> cache = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final List<String> corrupt = new ArrayList<>();

    public SnapshotStore(@NotNull Path root) {
        this.snapshotsDir = root.resolve("snapshots");
        this.stateDir = root.resolve("state");
        this.pendingDir = root.resolve("pending");
    }

    public synchronized @NotNull List<Snapshot> list(@NotNull UUID player) {
        return List.copyOf(load(player));
    }

    public synchronized @Nullable Snapshot get(@NotNull UUID player, long id) {
        for (Snapshot s : load(player)) {
            if (s.id() == id) {
                return s;
            }
        }
        return null;
    }

    public synchronized @Nullable Snapshot latest(@NotNull UUID player) {
        List<Snapshot> all = load(player);
        return all.isEmpty() ? null : all.get(0);
    }

    public synchronized @NotNull Snapshot add(@NotNull UUID player, @NotNull String name, @NotNull Snapshot snapshot, int max, int retentionDays, long now) throws IOException {
        List<Snapshot> all = new ArrayList<>(load(player));
        long id = snapshot.id();
        while (containsId(all, id)) {
            id++;
        }
        Snapshot stored = id == snapshot.id() ? snapshot : new Snapshot(id, snapshot.cause(), snapshot.world(), snapshot.x(), snapshot.y(),
            snapshot.z(), snapshot.level(), snapshot.exp(), snapshot.health(), snapshot.food(), snapshot.items(), snapshot.inventory(), snapshot.ender());
        all.add(stored);
        names.put(player, name);
        cache.put(player, trim(all, max, retentionDays, now));
        write(player);
        return stored;
    }

    public synchronized int prune(int max, int retentionDays, long now) throws IOException {
        int removed = 0;
        for (UUID player : knownPlayers()) {
            List<Snapshot> before = load(player);
            List<Snapshot> after = trim(before, max, retentionDays, now);
            if (after.size() != before.size()) {
                removed += before.size() - after.size();
                cache.put(player, after);
                write(player);
            }
        }
        return removed;
    }

    public synchronized @NotNull List<UUID> knownPlayers() {
        List<UUID> out = new ArrayList<>();
        if (!Files.isDirectory(snapshotsDir)) {
            return out;
        }
        try (Stream<Path> files = Files.list(snapshotsDir)) {
            files.map(p -> p.getFileName().toString())
                .filter(n -> n.endsWith(".yml"))
                .map(n -> uuid(n.substring(0, n.length() - 4)))
                .filter(java.util.Objects::nonNull)
                .forEach(out::add);
        } catch (IOException e) {
            return out;
        }
        return out;
    }

    public synchronized @Nullable String nameOf(@NotNull UUID player) {
        load(player);
        String name = names.get(player);
        if (name == null) {
            State state = state(player);
            name = state == null ? null : state.name();
        }
        return name;
    }

    public synchronized @Nullable UUID findByName(@NotNull String name) {
        for (UUID id : knownPlayers()) {
            if (name.equalsIgnoreCase(nameOf(id))) {
                return id;
            }
        }
        if (Files.isDirectory(stateDir)) {
            try (Stream<Path> files = Files.list(stateDir)) {
                for (Path file : files.toList()) {
                    String n = file.getFileName().toString();
                    if (!n.endsWith(".yml")) {
                        continue;
                    }
                    YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
                    if (name.equalsIgnoreCase(yaml.getString("name"))) {
                        return uuid(n.substring(0, n.length() - 4));
                    }
                }
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    public synchronized void saveState(@NotNull UUID player, @NotNull State state) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        writeState(yaml, state);
        atomicWrite(stateDir.resolve(player + ".yml"), yaml.saveToString());
    }

    public synchronized @Nullable State state(@NotNull UUID player) {
        return readState(stateDir.resolve(player + ".yml"));
    }

    public synchronized void savePending(@NotNull UUID player, @NotNull State state) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        writeState(yaml, state);
        atomicWrite(pendingDir.resolve(player + ".yml"), yaml.saveToString());
        saveState(player, state);
    }

    public synchronized @Nullable State pending(@NotNull UUID player) {
        return readState(pendingDir.resolve(player + ".yml"));
    }

    public synchronized void clearPending(@NotNull UUID player) throws IOException {
        Files.deleteIfExists(pendingDir.resolve(player + ".yml"));
    }

    public synchronized @Nullable State offlineView(@NotNull UUID player) {
        State pending = pending(player);
        return pending != null ? pending : state(player);
    }

    static List<Snapshot> trim(List<Snapshot> all, int max, int retentionDays, long now) {
        long cutoff = now - Math.max(1, retentionDays) * 86_400_000L;
        return all.stream()
            .filter(s -> s.id() >= cutoff)
            .sorted(Comparator.comparingLong(Snapshot::id).reversed())
            .limit(Math.max(1, max))
            .toList();
    }

    private static boolean containsId(List<Snapshot> all, long id) {
        return all.stream().anyMatch(s -> s.id() == id);
    }

    private List<Snapshot> load(UUID player) {
        List<Snapshot> cached = cache.get(player);
        if (cached != null) {
            return cached;
        }
        List<Snapshot> out = new ArrayList<>();
        Path file = snapshotsDir.resolve(player + ".yml");
        if (Files.isRegularFile(file)) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
            String name = yaml.getString("name");
            if (name != null) {
                names.put(player, name);
            }
            ConfigurationSection section = yaml.getConfigurationSection("snapshots");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    ConfigurationSection s = section.getConfigurationSection(key);
                    Cause cause = s == null ? null : Cause.parse(s.getString("cause"));
                    long id = id(key);
                    if (cause == null || id < 0) {
                        continue;
                    }
                    try {
                        out.add(new Snapshot(id, cause, s.getString("world", ""), s.getDouble("x"), s.getDouble("y"),
                            s.getDouble("z"), s.getInt("level"), (float) s.getDouble("exp"), s.getDouble("health"), s.getInt("food"),
                            s.getInt("items"), decode(s.getString("inventory")), decode(s.getString("ender"))));
                    } catch (IllegalArgumentException e) {
                        corrupt.add(player + "/" + key);
                    }
                }
            }
        }
        out.sort(Comparator.comparingLong(Snapshot::id).reversed());
        cache.put(player, out);
        return out;
    }

    private void write(UUID player) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        String name = names.get(player);
        if (name != null) {
            yaml.set("name", name);
        }
        for (Snapshot s : cache.getOrDefault(player, List.of())) {
            String p = "snapshots." + s.id() + ".";
            yaml.set(p + "cause", s.cause().name());
            yaml.set(p + "world", s.world());
            yaml.set(p + "x", s.x());
            yaml.set(p + "y", s.y());
            yaml.set(p + "z", s.z());
            yaml.set(p + "level", s.level());
            yaml.set(p + "exp", (double) s.exp());
            yaml.set(p + "health", s.health());
            yaml.set(p + "food", s.food());
            yaml.set(p + "items", s.items());
            yaml.set(p + "inventory", encode(s.inventory()));
            yaml.set(p + "ender", encode(s.ender()));
        }
        atomicWrite(snapshotsDir.resolve(player + ".yml"), yaml.saveToString());
    }

    private static void writeState(YamlConfiguration yaml, State state) {
        yaml.set("name", state.name());
        yaml.set("level", state.level());
        yaml.set("exp", (double) state.exp());
        yaml.set("inventory", encode(state.inventory()));
        yaml.set("ender", encode(state.ender()));
    }

    private static @Nullable State readState(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        try {
            return new State(yaml.getString("name", ""), yaml.getInt("level"), (float) yaml.getDouble("exp"),
                decode(yaml.getString("inventory")), decode(yaml.getString("ender")));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void atomicWrite(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, text);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String encode(byte[] data) {
        return data == null ? "" : Base64.getEncoder().encodeToString(data);
    }

    private static byte[] decode(@Nullable String raw) {
        return raw == null || raw.isEmpty() ? new byte[0] : Base64.getDecoder().decode(raw);
    }

    public synchronized @NotNull List<String> corruptEntries() {
        return List.copyOf(corrupt);
    }

    private static @Nullable UUID uuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static long id(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Drops the cached copies; the files themselves are deleted by the erase pass. */
    public synchronized void forget(java.util.Set<UUID> ids) {
        cache.keySet().removeAll(ids);
        names.keySet().removeAll(ids);
    }
}
