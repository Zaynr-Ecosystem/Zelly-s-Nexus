/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
    
    public final Map<UUID, TpaRequest> tpaRequests = new ConcurrentHashMap<>();
    public final Map<UUID, Long> lastSeen = new ConcurrentHashMap<>();

    public record Kit(String name, long cooldownSeconds, ItemStack[] items, Map<UUID, Long> lastUsed) {}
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
        this.kitsStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "kits.yml"));
        this.mailStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "mail.yml"));
        this.jailedStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "jailed.yml"));
        this.lastSeenStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "lastseen.yml"));
        this.nicknamesStore = new YamlStore(ModulePaths.resolveDataFile(folder, "toolkit", "nicknames.yml"));
        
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
            java.io.File moduleFile = new java.io.File(new java.io.File(new java.io.File(plugin.getDataFolder(), "modules"), "toolkit"), "config.yml");
            if (!moduleFile.exists()) {
                moduleFile = new java.io.File(new java.io.File(plugin.getDataFolder(), "modules"), "toolkit.yml");
            }
            if (moduleFile.exists()) {
                org.bukkit.configuration.file.YamlConfiguration yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(moduleFile);
                yaml.set("toolkit.rtp-min", tprRange.min());
                yaml.set("toolkit.rtp-max", tprRange.max());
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
            kits.put(entry.getKey().toLowerCase(), new Kit(entry.getKey(), cooldown, items.toArray(new ItemStack[0]), decodeLastUsed(node.get("last-used"))));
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
    
    public void saveSpawns() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> entry : spawnData.entrySet()) {
            if (entry.getValue() instanceof Location loc) {
                out.put(entry.getKey(), encodeLocation(loc));
            }
        }
        spawns.save(out);
    }
    
    public void saveLastSeen() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, Long> entry : lastSeen.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        lastSeenStore.save(out);
    }

    public void saveNicknames() {
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<UUID, String> entry : nicknames.entrySet()) {
            out.put(entry.getKey().toString(), entry.getValue());
        }
        nicknamesStore.save(out);
    }
}
