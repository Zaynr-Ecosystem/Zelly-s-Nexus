/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class ServerControlService {
    public enum State {
        IDLE,
        COUNTDOWN_STOP,
        COUNTDOWN_RESTART
    }

    private final ZellysNexus plugin;
    private final AtomicReference<State> state = new AtomicReference<>(State.IDLE);
    private final AtomicInteger remaining = new AtomicInteger(0);
    private final AtomicReference<String> activeReason = new AtomicReference<>("");
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private Object activeTask;

    private int defaultDelaySeconds = 30;
    private boolean broadcastChat = true;
    private boolean broadcastTitle = true;
    private boolean broadcastActionbar = true;
    private boolean broadcastBossbar = true;
    private String kickMessage = "<red>Server is stopping or restarting.<newline><gray>Please rejoin shortly.";
    private String restartScript = "start.sh";

    public ServerControlService(ZellysNexus plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) {
            return;
        }
        File configFile = new File(new File(plugin.getDataFolder(), "modules/servercontrol"), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.defaultDelaySeconds = yaml.getInt("default-delay-seconds", 30);
            this.broadcastChat = yaml.getBoolean("broadcast.chat", true);
            this.broadcastTitle = yaml.getBoolean("broadcast.title", true);
            this.broadcastActionbar = yaml.getBoolean("broadcast.actionbar", true);
            this.broadcastBossbar = yaml.getBoolean("broadcast.bossbar", true);
            this.kickMessage = yaml.getString("kick-message", kickMessage);
            this.restartScript = yaml.getString("restart-script", "start.sh");
        }
    }

    public State state() {
        return state.get();
    }

    public boolean isCountdownActive() {
        return state.get() != State.IDLE;
    }

    public int remainingSeconds() {
        return remaining.get();
    }

    public String reason() {
        return activeReason.get();
    }

    public int defaultDelaySeconds() {
        return defaultDelaySeconds;
    }

    public boolean startCountdown(boolean restart, int seconds, String reason, CommandSender initiator) {
        if (state.get() != State.IDLE) {
            return false;
        }
        int delay = seconds > 0 ? seconds : defaultDelaySeconds;
        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Scheduled maintenance";
        this.activeReason.set(finalReason);
        this.remaining.set(delay);
        this.cancelled.set(false);
        this.state.set(restart ? State.COUNTDOWN_RESTART : State.COUNTDOWN_STOP);

        broadcastCountdown(delay, finalReason, restart);
        scheduleTimer(restart, finalReason);
        return true;
    }

    public boolean cancelCountdown() {
        if (state.get() == State.IDLE) {
            return false;
        }
        cancelled.set(true);
        state.set(State.IDLE);
        remaining.set(0);
        if (plugin != null) {
            Translator t = plugin.translator();
            Component cancelMsg = Messages.of(t, TranslationKey.SERVERCONTROL_CANCELLED);
            if (Bukkit.getServer() != null) {
                Bukkit.broadcast(cancelMsg);
            }
        }
        return true;
    }

    public String detectRestartScript() {
        if (Bukkit.getServer() == null) {
            return null;
        }
        try {
            File spigotYml = new File("spigot.yml");
            if (spigotYml.exists()) {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(spigotYml);
                String script = yaml.getString("settings.restart-script");
                if (script != null && !script.isBlank()) {
                    File scriptFile = new File(script);
                    if (scriptFile.exists()) {
                        return script;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (restartScript != null && !restartScript.isBlank()) {
            File localScript = new File(restartScript);
            if (localScript.exists()) {
                return restartScript;
            }
        }
        return null;
    }

    public void executeStop(String reason) {
        if (Bukkit.getServer() == null) {
            return;
        }
        Component kick = MiniMessage.miniMessage().deserialize(kickMessage);
        for (Player p : Bukkit.getOnlinePlayers()) {
            ThreadRouter.owner(plugin, p, () -> p.kick(kick));
        }
        for (World world : Bukkit.getWorlds()) {
            try {
                world.save();
            } catch (Throwable ignored) {
            }
        }
        ThreadRouter.global(plugin, () -> Bukkit.shutdown());
    }

    public void executeRestart(String reason) {
        if (Bukkit.getServer() == null) {
            return;
        }
        String script = detectRestartScript();
        if (script == null) {
            if (plugin != null) {
                plugin.getLogger().warning(plugin.translator().get(TranslationKey.SERVERCONTROL_SCRIPT_NOT_FOUND));
            }
            executeStop(reason);
            return;
        }
        Component kick = MiniMessage.miniMessage().deserialize(kickMessage);
        for (Player p : Bukkit.getOnlinePlayers()) {
            ThreadRouter.owner(plugin, p, () -> p.kick(kick));
        }
        for (World world : Bukkit.getWorlds()) {
            try {
                world.save();
            } catch (Throwable ignored) {
            }
        }
        ThreadRouter.global(plugin, () -> {
            try {
                Bukkit.spigot().restart();
            } catch (Throwable t) {
                Bukkit.shutdown();
            }
        });
    }

    private void scheduleTimer(boolean restart, String reason) {
        if (Bukkit.getServer() == null || plugin == null) {
            return;
        }
        Runnable tickAction = new Runnable() {
            @Override
            public void run() {
                if (cancelled.get() || state.get() == State.IDLE) {
                    return;
                }
                int secs = remaining.decrementAndGet();
                if (secs <= 0) {
                    state.set(State.IDLE);
                    if (restart) {
                        executeRestart(reason);
                    } else {
                        executeStop(reason);
                    }
                    return;
                }
                if (shouldAnnounce(secs)) {
                    broadcastCountdown(secs, reason, restart);
                }
                if (!cancelled.get() && state.get() != State.IDLE) {
                    ThreadRouter.global(plugin, () -> {
                        if (plugin.getServer().getAsyncScheduler() != null) {
                            plugin.getServer().getAsyncScheduler().runDelayed(plugin, task -> run(), 1, java.util.concurrent.TimeUnit.SECONDS);
                        }
                    });
                }
            }
        };

        if (plugin.getServer() != null && plugin.getServer().getAsyncScheduler() != null) {
            plugin.getServer().getAsyncScheduler().runDelayed(plugin, task -> tickAction.run(), 1, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    private boolean shouldAnnounce(int seconds) {
        return seconds == 60 || seconds == 45 || seconds == 30 || seconds == 15 || seconds == 10 || (seconds <= 5 && seconds >= 1);
    }

    private void broadcastCountdown(int seconds, String reason, boolean restart) {
        if (Bukkit.getServer() == null || plugin == null) {
            return;
        }
        Translator t = plugin.translator();
        TranslationKey key = restart ? TranslationKey.SERVERCONTROL_RESTARTING : TranslationKey.SERVERCONTROL_STOPPING;
        Component msg = Messages.of(t, key, seconds, reason);

        if (broadcastChat) {
            Bukkit.broadcast(msg);
        }
        if (broadcastTitle) {
            Component main = Component.text(restart ? "Restarting" : "Stopping", net.kyori.adventure.text.format.NamedTextColor.RED, net.kyori.adventure.text.format.TextDecoration.BOLD);
            Component sub = Component.text(seconds + "s - " + reason, net.kyori.adventure.text.format.NamedTextColor.YELLOW);
            Title title = Title.title(main, sub);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.showTitle(title);
            }
        }
        if (broadcastActionbar) {
            Component action = Component.text((restart ? "Restarting" : "Stopping") + " in " + seconds + "s...", net.kyori.adventure.text.format.NamedTextColor.GOLD);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendActionBar(action);
            }
        }
    }
}
