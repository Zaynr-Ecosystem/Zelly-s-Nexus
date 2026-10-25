/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.thor;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class ThorService {
    private final ZellysNexus plugin;
    private boolean safeMode = true;
    private boolean fire = false;
    private double damage = 5.0;
    private int strikeCount = 1;
    private boolean particles = true;

    public ThorService(ZellysNexus plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) return;
        File configFile = new File(new File(plugin.getDataFolder(), "modules/thor"), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.safeMode = yaml.getBoolean("default-safe-mode", true);
            this.fire = yaml.getBoolean("default-fire", false);
            this.damage = yaml.getDouble("default-damage", 5.0);
            this.strikeCount = Math.max(1, Math.min(10, yaml.getInt("default-strike-count", 1)));
            this.particles = yaml.getBoolean("particles", true);
        }
    }

    public boolean isSafeMode() {
        return safeMode;
    }

    public void setSafeMode(boolean safeMode) {
        this.safeMode = safeMode;
    }

    public boolean isFire() {
        return fire;
    }

    public void setFire(boolean fire) {
        this.fire = fire;
    }

    public double damage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = Math.max(0.0, damage);
    }

    public int strikeCount() {
        return strikeCount;
    }

    public void setStrikeCount(int count) {
        this.strikeCount = Math.max(1, Math.min(10, count));
    }

    public boolean isParticles() {
        return particles;
    }

    public void setParticles(boolean particles) {
        this.particles = particles;
    }

    public boolean strikePlayer(Player target, int count) {
        if (target == null || target.getLocation() == null) return false;
        int strikes = count > 0 ? Math.min(10, count) : strikeCount;
        strikeLocation(target.getLocation(), strikes, target);
        return true;
    }

    public boolean strikeCursor(Player player, int count) {
        if (player == null) return false;
        Block targetBlock = player.getTargetBlockExact(100);
        if (targetBlock == null) {
            return false;
        }
        Location targetLoc = targetBlock.getLocation().add(0.5, 1.0, 0.5);
        int strikes = count > 0 ? Math.min(10, count) : strikeCount;
        strikeLocation(targetLoc, strikes, null);
        return true;
    }

    public void strikeLocation(Location location, int count, Entity directTarget) {
        if (location == null || location.getWorld() == null) return;
        World world = location.getWorld();

        boolean effectiveSafe = safeMode;
        if (plugin != null && plugin.worldProfiles() != null) {
            var profile = plugin.worldProfiles().resolve(world);
            if (profile != null && !profile.allowPranks()) {
                effectiveSafe = true;
            }
        }
        final boolean runSafe = effectiveSafe;

        ThreadRouter.region(plugin, location, () -> {
            for (int i = 0; i < count; i++) {
                if (runSafe) {
                    world.strikeLightningEffect(location);
                } else {
                    world.strikeLightning(location);
                    if (directTarget instanceof Damageable d) {
                        d.damage(damage);
                    }
                    if (fire) {
                        Block b = location.getBlock();
                        if (b.getType() == Material.AIR) {
                            b.setType(Material.FIRE);
                        }
                    }
                }

                if (particles) {
                    try {
                        world.spawnParticle(Particle.EXPLOSION, location, 3, 0.5, 0.5, 0.5, 0.0);
                        world.spawnParticle(Particle.ELECTRIC_SPARK, location, 15, 0.5, 1.0, 0.5, 0.1);
                        world.playSound(location, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.0f);
                    } catch (Throwable ex) {
                        if (plugin != null && plugin.getLogger() != null) {
                            plugin.getLogger().finest("Particle playback skipped: " + ex.getMessage());
                        }
                    }
                }
            }
        });
    }
}
