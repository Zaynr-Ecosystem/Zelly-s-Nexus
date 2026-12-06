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
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.zellys.nexus.config.ModulePaths;

public final class ToolkitData {
    public final Map<UUID, Location> backLocations = new ConcurrentHashMap<>();
    public final Map<UUID, Location> preJailLocations = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> tpToggles = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> godMode = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> flyMode = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> vanished = new ConcurrentHashMap<>();
    public final Set<UUID> muted = ConcurrentHashMap.newKeySet();
    public final Map<UUID, String> jailed = new ConcurrentHashMap<>();
    public final Map<UUID, String> nicknames = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> socialSpy = new ConcurrentHashMap<>();
    public final Map<UUID, Boolean> msgToggle = new ConcurrentHashMap<>();
    public final Map<UUID, UUID> lastMessager = new ConcurrentHashMap<>();
    public final Map<UUID, Map<Material, String>> powertools = new ConcurrentHashMap<>();
    public final Set<UUID> powertoolsEnabled = ConcurrentHashMap.newKeySet();
    public final Map<String, Location> jails = new ConcurrentHashMap<>();
    public final Map<String, Kit> kits = new ConcurrentHashMap<>();
    public final Map<UUID, List<String>> mail = new ConcurrentHashMap<>();
    private volatile TprRange tprRange = new TprRange(-1000, 1000);
    public final Set<UUID> unlimited = ConcurrentHashMap.newKeySet();
    public final Set<UUID> afk = ConcurrentHashMap.newKeySet();
    public final Map<UUID, Set<UUID>> ignored = new ConcurrentHashMap<>();
    /** Players who accept teleport requests automatically (/zn tpauto). Lasts until the server restarts. */
    public final Set<UUID> tpAuto = ConcurrentHashMap.newKeySet();
    public final Map<UUID, UUID> rtoggle = new ConcurrentHashMap<>();
    public final Map<UUID, Long> ptime = new ConcurrentHashMap<>();
    public final Map<UUID, org.bukkit.WeatherType> pweather = new ConcurrentHashMap<>();

    public final Map<String, Object> spawnData = new ConcurrentHashMap<>();
    public final Map<String, Object> homesData = new ConcurrentHashMap<>();
    public final Map<String, Object> warpsData = new ConcurrentHashMap<>();

    private final ZellysNexus plugin;
    private final YamlStore spawns;
    private final YamlStore homes;
    private final YamlStore warps;
    private final YamlStore jailsStore;
    private final YamlStore kitsStore;
    private final YamlStore mailStore;
    private final YamlStore jailedStore;
    private final YamlStore lastSeenStore;
    private final YamlStore nicknamesStore;
    private final YamlStore ignoredStore;
    
    public final Map<UUID, TpaRequest> tpaRequests = new ConcurrentHashMap<>();
    public final Map<UUID, Long> lastSeen = new ConcurrentHashMap<>();
    private final java.util.concurrent.atomic.AtomicBoolean kitsDirty = new java.util.concurrent.atomic.AtomicBoolean(false);
    private final java.util.concurrent.atomic.AtomicBoolean lastSeenDirty = new java.util.concurrent.atomic.AtomicBoolean(false);

    public record Kit(String name, long cooldownSeconds, ItemStack[] items, Map<UUID, Long> lastUsed, dev.zellys.nexus.kits.KitRules rules) {
        public Kit(String name, long cooldownSeconds, ItemStack[] items, Map<UUID, Long> lastUsed) {
            this(name, cooldownSeconds, items, lastUsed, dev.zellys.nexus.kits.KitRules.NONE);
        }
    }
    public record TpaRequest(UUID sender, UUID target, boolean here, long timestamp) {}
    public record TprRange(int min, int max) {}

    public static long kitCooldownLeft(long cooldownSeconds, Long lastUsedEpochSeconds, long nowEpochSeconds) {
        if (cooldownSeconds <= 0 || lastUsedEpochSeconds == null) {
            return 0L;
        }
        long left = cooldownSeconds - (nowEpochSeconds - lastUsedEpochSeconds);
        return Math.max(0L, left);
    }

    public ToolkitData(ZellysNexus plugin) {
        this(plugin, plugin.getDataFolder().toPath());
    }

    ToolkitData(ZellysNexus plugin, Path folder) {
        this.plugin = plugin;
        this.spawns = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "spawn.yml"));
        this.homes = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "homes.yml"));
        this.warps = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "warps.yml"));
        this.jailsStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "jails.yml"));
        this.kitsStore = new YamlStore(ModulePaths.resolveDataFile(folder, "kits", "kits.yml"));
        this.mailStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "mail.yml"));
        this.jailedStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "jailed.yml"));
        this.lastSeenStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "lastseen.yml"));
        this.nicknamesStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "nicknames.yml"));
        this.ignoredStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "ignored.yml"));
        
        load();
    }

    public TprRange tprRange() {
        return tprRange;
    }

    public void clearPowerTool(UUID uuid, Material material) {
        Map<Material, String> map = powertools.get(uuid);
        if (map != null) {
            map.remove(material);
        }
    }

    public void setPowerTool(UUID uuid, Material material, String command) {
        powertools.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>()).put(material, command);
        powertoolsEnabled.add(uuid);
    }

    public Map<Material, String> getPowerTools(UUID uuid) {
        Map<Material, String> map = powertools.get(uuid);
        return map != null ? java.util.Collections.unmodifiableMap(map) : java.util.Collections.emptyMap();
    }

    public boolean togglePowerTools(UUID uuid) {
        if (powertoolsEnabled.contains(uuid)) {
            powertoolsEnabled.remove(uuid);
            return false;
        } else {
            powertoolsEnabled.add(uuid);
            return true;
        }
    }

    public boolean toggleUnlimited(UUID uuid) {
        if (unlimited.contains(uuid)) {
            unlimited.remove(uuid);
            return false;
        } else {
            unlimited.add(uuid);
            return true;
        }
    }

    public boolean toggleUnlimited(UUID uuid, Material material) {
        return toggleUnlimited(uuid);
    }

    public void setTprRange(int first, int second) {
        tprRange = new TprRange(Math.min(first, second), Math.max(first, second));
        if (plugin != null) {
            java.io.File moduleFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "toolkit");
            if (!moduleFile.exists()) {
                moduleFile = new java.io.File(new java.io.File(plugin.getDataFolder(), "modules"), "toolkit.yml");
            }
            if (moduleFile.exists()) {
                org.bukkit.configuration.file.YamlConfiguration yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(moduleFile);
                yaml.set("toolkit.rtp.rtp-min", tprRange.min());
                yaml.set("toolkit.rtp.rtp-max", tprRange.max());
                try {
                    yaml.save(moduleFile);
                } catch (java.io.IOException e) {
                    throw new RuntimeException("Failed to save toolkit configuration", e);
                }
            }
        }
    }

    public void load() {
        spawnData.clear();
        for (Map.Entry<String, Object> entry : spawns.load().entrySet()) {
            Location loc = decodeLocation(entry.getValue());
            if (loc != null) spawnData.put(entry.getKey(), loc);
            else skipped(entry.getKey(), "spawn.yml");
        }
        
        homesData.clear();
        for (Map.Entry<String, Object> entry : homes.load().entrySet()) {
            if (entry.getValue() instanceof Map<?, ?> userHomes) {
                Map<String, Object> decoded = new ConcurrentHashMap<>();
                for (Map.Entry<?, ?> homeEntry : userHomes.entrySet()) {
                    Location loc = decodeLocation(homeEntry.getValue());
                    if (loc != null) decoded.put(homeEntry.getKey().toString(), loc);
                    else skipped(entry.getKey() + "." + homeEntry.getKey(), "homes.yml");
                }
                homesData.put(entry.getKey(), decoded);
            }
        }
        
        warpsData.clear();
        for (Map.Entry<String, Object> entry : warps.load().entrySet()) {
            Location loc = decodeLocation(entry.getValue());
            if (loc != null) warpsData.put(entry.getKey(), loc);
            else skipped(entry.getKey(), "warps.yml");
        }
        
        Map<String, Object> jMap = jailsStore.load();
        loadKits(kitsStore.load());
        loadMail(mailStore.load());
        loadJailed(jailedStore.load());
        
        lastSeen.clear();
        for (Map.Entry<String, Object> entry : lastSeenStore.load().entrySet()) {
            if (entry.getValue() instanceof Number n) {
                try { lastSeen.put(UUID.fromString(entry.getKey()), n.longValue()); } catch (IllegalArgumentException e) { skipped(entry.getKey(), "lastseen.yml"); }
            }
        }
        nicknames.clear();
        for (Map.Entry<String, Object> entry : nicknamesStore.load().entrySet()) {
            if (entry.getValue() instanceof String s) {
                try { nicknames.put(UUID.fromString(entry.getKey()), s); } catch (IllegalArgumentException e) { skipped(entry.getKey(), "nicknames.yml"); }
            }
        }
        
        loadIgnored(ignoredStore.load());

        if (jMap != null) {
            for (Map.Entry<String, Object> entry : jMap.entrySet()) {
                Location loc = decodeLocation(entry.getValue());
                if (loc != null) jails.put(entry.getKey(), loc);
                else skipped(entry.getKey(), "jails.yml");
            }
        }
    }

    public void saveJails() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Location> entry : jails.entrySet()) {
            out.put(entry.getKey(), encodeLocation(entry.getValue()));
        }
        jailsStore.save(out);
    }

    @SuppressWarnings("unchecked")
    private void loadKits(Map<String, Object> root) {
        kits.clear();
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            if (!(entry.getValue() instanceof Map)) {
                continue;
            }
            Map<String, Object> node = (Map<String, Object>) entry.getValue();
            long cooldown = 0L;
            if (node.get("cooldown") instanceof Number number) {
                cooldown = number.longValue();
            }
            List<ItemStack> items = new ArrayList<>();
            if (node.get("items") instanceof Iterable<?> raw) {
                for (Object o : raw) {
                    ItemStack stack = decodeItem(o);
                    if (stack != null) {
                        items.add(stack);
                    } else {
                        skipped(entry.getKey() + ".items", "kits.yml");
                    }
                }
            }
            kits.put(entry.getKey().toLowerCase(), new Kit(entry.getKey(), cooldown, items.toArray(new ItemStack[0]), decodeLastUsed(node.get("last-used")), dev.zellys.nexus.kits.KitRules.decode(node.get("rules"))));
        }
    }

    private static final java.util.regex.Pattern UUID_PATTERN = java.util.regex.Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public void saveKits() {
        Map<String, Object> out = new HashMap<>();
        for (Kit kit : kits.values()) {
            Map<String, Object> node = new HashMap<>();
            node.put("cooldown", kit.cooldownSeconds());
            List<Map<String, Object>> items = new ArrayList<>();
            for (ItemStack stack : kit.items()) {
                if (stack != null && !stack.getType().isAir()) {
                    items.add(encodeItem(stack));
                }
            }
            node.put("items", items);
            node.put("last-used", encodeLastUsed(kit.lastUsed()));
            node.put("rules", kit.rules().encode());
            out.put(kit.name(), node);
        }
        kitsStore.save(out);
    }

    static Map<String, Object> encodeLastUsed(Map<UUID, Long> lastUsed) {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, Long> entry : lastUsed.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        return out;
    }

    static Map<UUID, Long> decodeLastUsed(Object raw) {
        Map<UUID, Long> out = new ConcurrentHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (entry.getValue() instanceof Number number && UUID_PATTERN.matcher(key).matches()) {
                    out.put(UUID.fromString(key), number.longValue());
                }
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private void loadMail(Map<String, Object> root) {
        mail.clear();
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            try {
                UUID id = UUID.fromString(entry.getKey());
                List<String> inbox = new CopyOnWriteArrayList<>();
                if (entry.getValue() instanceof Iterable<?> raw) {
                    for (Object o : raw) {
                        if (o instanceof String line) {
                            inbox.add(line);
                        }
                    }
                }
                if (!inbox.isEmpty()) {
                    mail.put(id, inbox);
                }
            } catch (IllegalArgumentException e) {
                skipped(entry.getKey(), "mail.yml");
            }
        }
    }

    public void saveMail() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, List<String>> entry : mail.entrySet()) {
            out.put(entry.getKey().toString(), new ArrayList<>(entry.getValue()));
        }
        mailStore.save(out);
    }

    private void loadJailed(Map<String, Object> root) {
        jailed.clear();
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            try {
                UUID id = UUID.fromString(entry.getKey());
                if (entry.getValue() instanceof String jail) {
                    jailed.put(id, jail);
                }
            } catch (IllegalArgumentException e) {
                skipped(entry.getKey(), "jailed.yml");
            }
        }
    }

    public void saveJailed() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, String> entry : jailed.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        jailedStore.save(out);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> encodeItem(ItemStack stack) {
        return stack.clone().serialize();
    }

    @SuppressWarnings("unchecked")
    private static ItemStack decodeItem(Object raw) {
        try {
            if (raw instanceof Map) {
                return ItemStack.deserialize((Map<String, Object>) raw);
            }
            return null;
        } catch (IllegalArgumentException | ClassCastException e) {
            return null;
        }
    }
    
    public static Map<String, Object> encodeLocation(Location loc) {
        if (loc == null) return null;
        Map<String, Object> lmap = new HashMap<>();
        lmap.put("world", loc.getWorld() != null ? loc.getWorld().getName() : "world");
        lmap.put("x", loc.getX());
        lmap.put("y", loc.getY());
        lmap.put("z", loc.getZ());
        lmap.put("yaw", loc.getYaw());
        lmap.put("pitch", loc.getPitch());
        return lmap;
    }

    public static Location decodeLocation(Object obj) {
        if (obj instanceof Map<?, ?> lmap) {
            try {
                org.bukkit.World w = org.bukkit.Bukkit.getWorld(lmap.get("world").toString());
                double x = ((Number) lmap.get("x")).doubleValue();
                double y = ((Number) lmap.get("y")).doubleValue();
                double z = ((Number) lmap.get("z")).doubleValue();
                float yaw = ((Number) lmap.get("yaw")).floatValue();
                float pitch = ((Number) lmap.get("pitch")).floatValue();
                return new Location(w, x, y, z, yaw, pitch);
            } catch (ClassCastException | NullPointerException e) {
                return null;
            }
        }
        return null;
    }

    private void skipped(String entry, String file) {
        plugin.getLogger().warning(plugin.translator().get(TranslationKey.STORE_SKIPPED, entry, file));
    }

    @SuppressWarnings("unchecked")
    public void saveHomes() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> entry : homesData.entrySet()) {
            if (entry.getValue() instanceof Map<?, ?> userHomes) {
                Map<String, Object> encoded = new HashMap<>();
                for (Map.Entry<?, ?> homeEntry : userHomes.entrySet()) {
                    if (homeEntry.getValue() instanceof Location loc) {
                        encoded.put(homeEntry.getKey().toString(), encodeLocation(loc));
                    }
                }
                out.put(entry.getKey(), encoded);
            }
        }
        homes.save(out);
    }
    
    public void saveWarps() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> entry : warpsData.entrySet()) {
            if (entry.getValue() instanceof Location loc) {
                out.put(entry.getKey(), encodeLocation(loc));
            }
        }
        warps.save(out);
    }
    
    public Location getSpawn(org.bukkit.World world) {
        if (world != null) {
            Object raw = spawnData.get(world.getName());
            if (raw instanceof Location loc) return loc;
        }
        if (!spawnData.isEmpty()) {
            Object first = spawnData.values().iterator().next();
            if (first instanceof Location loc) return loc;
        }
        org.bukkit.World defaultWorld = org.bukkit.Bukkit.getWorlds().isEmpty() ? null : org.bukkit.Bukkit.getWorlds().get(0);
        if (defaultWorld != null) return defaultWorld.getSpawnLocation();
        return world != null ? world.getSpawnLocation() : null;
    }

    public void saveSpawns() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> entry : spawnData.entrySet()) {
            if (entry.getValue() instanceof Location loc) {
                out.put(entry.getKey(), encodeLocation(loc));
            }
        }
        spawns.save(out);
    }
    
    public void clearSessionState(UUID playerId) {
        if (playerId == null) {
            return;
        }
        tpaRequests.values().removeIf(req -> req.sender().equals(playerId) || req.target().equals(playerId));
        backLocations.remove(playerId);
        lastMessager.remove(playerId);
        lastMessager.values().removeIf(playerId::equals);
        rtoggle.remove(playerId);
        rtoggle.values().removeIf(playerId::equals);
        afk.remove(playerId);
        unlimited.remove(playerId);
        socialSpy.remove(playerId);
        ptime.remove(playerId);
        pweather.remove(playerId);
        powertools.remove(playerId);
        powertoolsEnabled.remove(playerId);
    }

    public void saveLastSeen() {
        Map<String, Object> out = snapshotLastSeen();
        lastSeenDirty.set(false);
        lastSeenStore.save(out);
    }

    public void saveLastSeenAsync() {
        lastSeenDirty.set(true);
        if (plugin != null && plugin.getServer() != null && plugin.getServer().getAsyncScheduler() != null) {
            Map<String, Object> snapshot = snapshotLastSeen();
            dev.zellys.nexus.thread.ThreadRouter.async(plugin, () -> {
                lastSeenDirty.set(false);
                lastSeenStore.save(snapshot);
            });
            return;
        }
        saveLastSeen();
    }

    /** A claim changed the claim times: they are written when the module stops (no disk work on the player's thread). */
    public void markKitsDirty() {
        kitsDirty.set(true);
    }

    public void flush() {
        if (kitsDirty.getAndSet(false)) {
            saveKits();
        }
        if (lastSeenDirty.getAndSet(false)) {
            lastSeenStore.save(snapshotLastSeen());
        }
    }

    private Map<String, Object> snapshotLastSeen() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, Long> entry : lastSeen.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        return out;
    }

    /** Whether {@code receiver} asked not to hear from {@code sender}. */
    public boolean isIgnoring(UUID receiver, UUID sender) {
        Set<UUID> set = ignored.get(receiver);
        return set != null && set.contains(sender);
    }

    /** Adds or removes {@code target} from the ignore list and saves it. Returns true when now ignored. */
    public boolean toggleIgnore(UUID player, UUID target) {
        Set<UUID> set = ignored.computeIfAbsent(player, k -> ConcurrentHashMap.newKeySet());
        boolean added = !set.remove(target) && set.add(target);
        if (set.isEmpty()) {
            ignored.remove(player);
        }
        saveIgnored();
        return added;
    }

    private void loadIgnored(Map<String, Object> root) {
        ignored.clear();
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            if (!(entry.getValue() instanceof Iterable<?> raw)) {
                continue;
            }
            try {
                Set<UUID> set = ConcurrentHashMap.newKeySet();
                for (Object id : raw) {
                    set.add(UUID.fromString(String.valueOf(id)));
                }
                ignored.put(UUID.fromString(entry.getKey()), set);
            } catch (IllegalArgumentException e) {
                skipped(entry.getKey(), "ignored.yml");
            }
        }
    }

    public void saveIgnored() {
        Map<String, Object> out = new HashMap<>();
        ignored.forEach((id, set) -> out.put(id.toString(), set.stream().map(UUID::toString).toList()));
        ignoredStore.save(out);
    }

    public void saveNicknames() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, String> entry : nicknames.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        nicknamesStore.save(out);
    }

    /** Removes these players, and mail that names them, from memory and disk. */
    public void forget(Set<UUID> ids, Set<String> names) {
        for (UUID id : ids) {
            clearSessionState(id);
            for (Map<UUID, ?> map : java.util.List.<Map<UUID, ?>>of(lastSeen, nicknames, mail, jailed, preJailLocations,
                    godMode, flyMode, vanished, tpToggles, msgToggle, ignored)) {
                map.remove(id);
            }
            homesData.remove(id.toString());
            tpAuto.remove(id);
            ignored.values().forEach(set -> set.remove(id));
            kits.values().forEach(kit -> kit.lastUsed().remove(id));
        }
        java.util.regex.Pattern named = dev.zellys.nexus.privacy.DataScrubber.words(names);
        if (named != null) {
            mail.values().forEach(lines -> lines.removeIf(line -> named.matcher(line).find()));
        }
        lastSeenDirty.set(false);
        saveLastSeen();
        saveNicknames();
        saveIgnored();
        saveMail();
        saveJailed();
        saveHomes();
        saveKits();
    }
}
