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
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.screens.ScreenKind;
import dev.zellys.nexus.screens.ScreensService;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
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
    private String restartScript = "start.sh";

    public ServerControlService(ZellysNexus plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) {
            return;
        }
        File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "servercontrol");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.defaultDelaySeconds = yaml.getInt("default-delay-seconds", 30);
            this.broadcastChat = yaml.getBoolean("broadcast.chat", true);
            this.broadcastTitle = yaml.getBoolean("broadcast.title", true);
            this.broadcastActionbar = yaml.getBoolean("broadcast.actionbar", true);
            this.broadcastBossbar = yaml.getBoolean("broadcast.bossbar", true);
            net.kyori.adventure.bossbar.BossBar.Color color = net.kyori.adventure.bossbar.BossBar.Color.NAMES
                    .value(yaml.getString("broadcast.bossbar-color", "red").toLowerCase(java.util.Locale.ROOT));
            this.bossbarColor = color != null ? color : net.kyori.adventure.bossbar.BossBar.Color.RED;
            String script = yaml.getString("restart-script", "");
            this.restartScript = script == null || script.isBlank()
                    ? (System.getProperty("os.name", "").toLowerCase().contains("win") ? "start.bat" : "start.sh") : script;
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
        String defaultReason = plugin != null ? plugin.translator().get(TranslationKey.SERVERCONTROL_DEFAULT_REASON) : "Scheduled maintenance";
        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : defaultReason;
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
            ThreadRouter.global(plugin, this::hideBar);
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
        if (restartScript != null && !restartScript.isBlank()) {
            File localScript = new File(restartScript);
            if (localScript.exists()) {
                return restartScript;
            }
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
        } catch (Throwable e) { if (plugin != null) ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_SERVERCONTROL_WARNING, e.getMessage()); }
        return null;
    }

    /** Kicks everyone with the stop or restart disconnect screen, or the plain reason when screens are off. */
    private void kickAll(ScreenKind kind, String reason) {
        ScreensService screens = plugin != null ? plugin.screens() : null;
        String eta = screens != null ? String.valueOf(screens.restartEta()) : "";
        for (Player p : Bukkit.getOnlinePlayers()) {
            Component kick = screens != null && screens.settings().enabled()
                    ? screens.renderer().render(kind, Map.of("user", p.getName(), "reason", reason != null ? reason : "", "eta", eta))
                    : Component.text(reason != null ? reason : "");
            ThreadRouter.owner(plugin, p, () -> p.kick(kick));
        }
    }

    public void executeStop(String reason) {
        if (Bukkit.getServer() == null) {
            return;
        }
        kickAll(ScreenKind.STOP, reason);
        if (!ThreadRouter.REGIONIZED) {
            for (World world : Bukkit.getWorlds()) {
                try {
                    world.save();
                } catch (Throwable e) { if (plugin != null) ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_SERVERCONTROL_WARNING, e.getMessage()); }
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
        kickAll(ScreenKind.RESTART, reason);
        if (!ThreadRouter.REGIONIZED) {
            for (World world : Bukkit.getWorlds()) {
                try {
                    world.save();
                } catch (Throwable e) { if (plugin != null) ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_SERVERCONTROL_WARNING, e.getMessage()); }
            }
        }
        List<String> command = restartCommand(script, System.getProperty("os.name", "").toLowerCase().contains("win"));
        // The plugin logger may be gone when the hook runs, so the line is resolved now and only filled in later.
        String failure = dev.zellys.nexus.text.ConsoleLog.text(dev.zellys.nexus.common.translation.TranslationKey.CONSOLE_RESTART_SCRIPT_FAILED, script, "@@");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                new ProcessBuilder(command)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
            } catch (java.io.IOException e) {
                System.err.println(failure.replace("@@", String.valueOf(e.getMessage())));
            }
        }));
        ThreadRouter.global(plugin, () -> Bukkit.shutdown());
    }

    /** The process that starts the restart script, detached enough to outlive the server. */
    public static List<String> restartCommand(String script, boolean windows) {
        return windows ? List.of("cmd", "/c", "start", "\"\"", script) : List.of("sh", script);
    }

    private volatile net.kyori.adventure.bossbar.BossBar.Color bossbarColor = net.kyori.adventure.bossbar.BossBar.Color.RED;
    private volatile net.kyori.adventure.bossbar.BossBar countdownBar;

    private void showBar(int seconds, int total, boolean restart) {
        if (!broadcastBossbar) {
            return;
        }
        Component name = Component.text(String.format(plugin.translator().get(restart
                ? TranslationKey.SERVERCONTROL_ACTIONBAR_RESTARTING : TranslationKey.SERVERCONTROL_ACTIONBAR_STOPPING), seconds));
        float progress = Math.max(0f, Math.min(1f, seconds / (float) Math.max(1, total)));
        net.kyori.adventure.bossbar.BossBar bar = countdownBar;
        if (bar == null) {
            bar = net.kyori.adventure.bossbar.BossBar.bossBar(name, progress, bossbarColor,
                    net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);
            countdownBar = bar;
        } else {
            bar.name(name).progress(progress);
        }
        net.kyori.adventure.bossbar.BossBar shown = bar;
        for (Player player : Bukkit.getOnlinePlayers()) {
            ThreadRouter.owner(plugin, player, () -> player.showBossBar(shown));
        }
    }

    private void hideBar() {
        net.kyori.adventure.bossbar.BossBar bar = countdownBar;
        countdownBar = null;
        if (bar != null && Bukkit.getServer() != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                ThreadRouter.owner(plugin, player, () -> player.hideBossBar(bar));
            }
        }
    }

    private void scheduleTimer(boolean restart, String reason) {
        if (Bukkit.getServer() == null || plugin == null) {
            return;
        }
        int total = remaining.get();
        Runnable tickAction = new Runnable() {
            @Override
            public void run() {
                if (cancelled.get() || state.get() == State.IDLE) {
                    return;
                }
                int secs = remaining.decrementAndGet();
                if (secs <= 0) {
                    state.set(State.IDLE);
                    ThreadRouter.global(plugin, () -> {
                        hideBar();
                        if (restart) {
                            executeRestart(reason);
                        } else {
                            executeStop(reason);
                        }
                    });
                    return;
                }
                ThreadRouter.global(plugin, () -> {
                    if (!cancelled.get() && state.get() != State.IDLE) {
                        showBar(secs, total, restart);
                    }
                });
                if (shouldAnnounce(secs)) {
                    ThreadRouter.global(plugin, () -> broadcastCountdown(secs, reason, restart));
                }
                if (!cancelled.get() && state.get() != State.IDLE && plugin.getServer().getAsyncScheduler() != null) {
                    plugin.getServer().getAsyncScheduler().runDelayed(plugin, task -> run(), 1, java.util.concurrent.TimeUnit.SECONDS);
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
            Component main = Component.text(t.get(restart ? TranslationKey.SERVERCONTROL_TITLE_RESTARTING : TranslationKey.SERVERCONTROL_TITLE_STOPPING), net.kyori.adventure.text.format.NamedTextColor.RED, net.kyori.adventure.text.format.TextDecoration.BOLD);
            Component sub = Component.text(String.format(t.get(TranslationKey.SERVERCONTROL_TITLE_SUBTITLE), seconds, reason), net.kyori.adventure.text.format.NamedTextColor.YELLOW);
            Title title = Title.title(main, sub);
            for (Player player : Bukkit.getOnlinePlayers()) {
                ThreadRouter.owner(plugin, player, () -> player.showTitle(title));
            }
        }
        if (broadcastActionbar) {
            Component action = Component.text(String.format(t.get(restart ? TranslationKey.SERVERCONTROL_ACTIONBAR_RESTARTING : TranslationKey.SERVERCONTROL_ACTIONBAR_STOPPING), seconds), net.kyori.adventure.text.format.NamedTextColor.GOLD);
            for (Player player : Bukkit.getOnlinePlayers()) {
                ThreadRouter.owner(plugin, player, () -> player.sendActionBar(action));
            }
        }
    }
}
