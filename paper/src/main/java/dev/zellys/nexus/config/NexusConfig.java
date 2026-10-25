/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.config;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public record NexusConfig(
        int configVersion,
        String language,
        boolean dialogs,
        String guiMode,
        boolean bedrockForms,
        boolean setupNotice,
        boolean applyRecommendedOnStart,
        boolean adminTiersEnabled,
        CommandsSettings commands,
        Map<String, Boolean> modules,
        AuthSettings auth,
        AntibotSettings antibot,
        ToolkitSettings toolkit,
        BanSettings ban,
        JoinSettings join,
        ChatSettings chat,
        ClanSettings clans,
        ItemEditSettings itemedit,
        TabSettings tab,
        UpdaterSettings updater,
        InventorySettings inventory,
        AutoReloadSettings autoReload
) {
    public record AutoReloadSettings(
            boolean enabled,
            int checkIntervalSeconds,
            boolean notifyAdmins
    ) {
        public AutoReloadSettings() {
            this(true, 3, true);
        }
    }
    public enum NameProtection {
        PASSWORD,
        KICK;

        public static NameProtection from(String value) {
            if (value == null) {
                return PASSWORD;
            }
            return "kick".equalsIgnoreCase(value.trim()) ? KICK : PASSWORD;
        }
    }

    public static final List<String> MODULE_IDS = List.of(
            "auth", "antibot", "toolkit", "ban", "join", "chat", "inventory",
            "clans", "itemedit", "tab", "integrations", "updater", "debug",
            "servercontrol", "whitelist", "motd", "jail", "thor", "homes", "warps"
    );

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
            CommandsSettings commands,
            Map<String, Boolean> modules,
            AuthSettings auth,
            AntibotSettings antibot,
            ToolkitSettings toolkit,
            BanSettings ban,
            JoinSettings join,
            ChatSettings chat,
            ClanSettings clans,
            ItemEditSettings itemedit,
            TabSettings tab,
            UpdaterSettings updater,
            InventorySettings inventory
    ) {
        this(
                configVersion, language, dialogs, dialogs ? "dialog" : "inventory", true, true, false, false, commands, modules,
                auth, antibot, toolkit, ban, join, chat, clans, itemedit, tab, updater,
                inventory, new AutoReloadSettings()
        );
    }

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
            CommandsSettings commands,
            Map<String, Boolean> modules,
            AuthSettings auth,
            AntibotSettings antibot,
            ToolkitSettings toolkit,
            BanSettings ban,
            JoinSettings join,
            ChatSettings chat,
            ClanSettings clans,
            ItemEditSettings itemedit,
            TabSettings tab,
            UpdaterSettings updater
    ) {
        this(
                configVersion, language, dialogs, "inventory", true, true, false, false, commands, modules,
                auth, antibot, toolkit, new BanSettings(), new JoinSettings(), chat, clans, itemedit, tab, updater,
                new InventorySettings(), new AutoReloadSettings()
        );
    }

    public boolean useDialogs() {
        return dialogs;
    }

    public boolean isModuleEnabled(String name) {
        return modules.getOrDefault(name.toLowerCase(Locale.ROOT), false);
    }

    public record CommandsSettings(
            boolean registerRootAliases,
            Set<String> disabledRootAliases
    ) {
        public boolean isRootAliasEnabled(String command) {
            if (!registerRootAliases) {
                return false;
            }
            return command != null && !disabledRootAliases.contains(command.toLowerCase());
        }

        public <V> Map<String, V> enabled(Map<String, V> aliases) {
            Map<String, V> enabled = new LinkedHashMap<>();
            aliases.forEach((name, value) -> {
                if (isRootAliasEnabled(name)) {
                    enabled.put(name, value);
                }
            });
            return enabled;
        }
    }

    public record AuthSettings(
            int sessionHours,
            int maxAccountsPerIp,
            int minPasswordLength,
            int maxPasswordLength,
            int maxFailedAttempts,
            long lockoutSeconds,
            long otpExpirySeconds,
            long formDelayTicks,
            MojangSettings mojang,
            PremiumSettings premium,
            boolean autoLoginBedrock,
            boolean autoLoginPremium,
            boolean bedrockLinkedAccounts,
            int loginTimeoutSeconds,
            boolean applyBlindness,
            boolean applySlowness,
            boolean applyInvulnerability,
            boolean muteChatBeforeLogin,
            List<String> allowedCommands,
            boolean isolatedWorld,
            String isolatedWorldName
    ) {
        public AuthSettings(
                int sessionHours,
                int maxAccountsPerIp,
                int minPasswordLength,
                int maxPasswordLength,
                int maxFailedAttempts,
                long lockoutSeconds,
                long otpExpirySeconds,
                long formDelayTicks,
                MojangSettings mojang
        ) {
            this(
                    sessionHours,
                    maxAccountsPerIp,
                    minPasswordLength,
                    maxPasswordLength,
                    maxFailedAttempts,
                    lockoutSeconds,
                    otpExpirySeconds,
                    formDelayTicks,
                    mojang,
                    new PremiumSettings(true, false, NameProtection.PASSWORD, true),
                    true,
                    true,
                    true,
                    60,
                    true,
                    true,
                    true,
                    true,
                    List.of("/login", "/register", "/l", "/reg"),
                    true,
                    "nexus_auth"
            );
        }

        public long sessionSeconds() {
            return (long) sessionHours * 3600L;
        }
    }

    public record PremiumSettings(
            boolean proxyTrust,
            boolean directVerification,
            NameProtection nameProtection,
            boolean failClosed
    ) {}

    public record MojangSettings(
            Duration timeout,
            long cacheTtlSeconds,
            long negativeCacheSeconds
    ) {
        public MojangSettings(Duration timeout, long cacheTtlSeconds) {
            this(timeout, cacheTtlSeconds, 60L);
        }
    }

    public record AntibotSettings(
            long windowSeconds,
            int maxJoinsPerWindow,
            boolean attackModeAutoEnable,
            int attackModeThreshold,
            int attackModeDurationSeconds,
            boolean requirePingBeforeConnect,
            boolean alertStaffOnAttack
    ) {
        public AntibotSettings(long windowSeconds, int maxJoinsPerWindow) {
            this(windowSeconds, maxJoinsPerWindow, true, 8, 60, false, true);
        }
    }

    public record ToolkitSettings(
            int nearRadius,
            int burnTicks,
            int rtpMin,
            int rtpMax,
            long tpaTimeoutSeconds,
            int teleportWarmupSeconds,
            boolean cancelTeleportOnMove,
            boolean cancelTeleportOnDamage,
            int defaultMaxHomes,
            boolean spawnOnFirstJoin,
            boolean spawnOnDeath,
            int backCooldownSeconds,
            boolean backSaveOnDeath,
            int rtpCooldownSeconds
    ) {
        public ToolkitSettings(
                int nearRadius,
                int burnTicks,
                int rtpMin,
                int rtpMax,
                long tpaTimeoutSeconds
        ) {
            this(
                    nearRadius,
                    burnTicks,
                    rtpMin,
                    rtpMax,
                    tpaTimeoutSeconds,
                    3,
                    true,
                    true,
                    3,
                    true,
                    false,
                    10,
                    true,
                    60
            );
        }
    }

    public record BanSettings(
            String serverName,
            String defaultSuspendDuration,
            boolean screens,
            String dateFormat,
            String helpUrl,
            String appealUrl,
            String storeUrl
    ) {
        public BanSettings() {
            this("the server", "7d", true, "yyyy-MM-dd HH:mm", "", "", "");
        }
    }

    public interface JoinEntry {
        int priority();

        String permission();
    }

    public record JoinGroup(
            int priority,
            String permission,
            List<String> messages
    ) implements JoinEntry {
    }

    public record JoinLine(
            int priority,
            String permission,
            String message
    ) implements JoinEntry {
    }

    public record JoinTitle(
            int priority,
            String permission,
            String title,
            String subtitle,
            int fadeIn,
            int stay,
            int fadeOut
    ) implements JoinEntry {
    }

    public record JoinSound(
            int priority,
            String permission,
            String sound,
            float volume,
            float pitch
    ) implements JoinEntry {
    }

    public enum JoinContext {
        FIRST_JOIN("first-join"),
        JOIN("join"),
        QUIT("quit");

        private final String key;

        JoinContext(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    public record JoinChannel<T>(
            boolean enabled,
            Map<JoinContext, List<T>> publicGroups,
            Map<JoinContext, List<T>> privateGroups
    ) {
        public List<T> groups(JoinContext context, boolean publicSide) {
            List<T> groups = (publicSide ? publicGroups : privateGroups).get(context);
            return groups != null ? groups : List.of();
        }
    }

    public record JoinSettings(
            JoinChannel<JoinGroup> chat,
            JoinChannel<JoinTitle> title,
            JoinChannel<JoinLine> actionbar,
            JoinChannel<JoinSound> sound,
            int titleFadeIn,
            int titleStay,
            int titleFadeOut
    ) {
        public JoinSettings() {
            this(emptyChannel(), emptyChannel(), emptyChannel(), emptyChannel(), 10, 80, 10);
        }

        private static <T> JoinChannel<T> emptyChannel() {
            return new JoinChannel<>(false, Map.of(), Map.of());
        }
    }

    public record ChatGroupFormat(
            int priority,
            String permission,
            String localFormat,
            String globalFormat,
            List<String> playerHover,
            String clickAction,
            String clickValue
    ) {}

    public record ChatPlaceholderSettings(
            boolean itemEnabled,
            boolean invEnabled,
            String invFormat,
            String invHover,
            String invCommand,
            boolean enderEnabled,
            String enderFormat,
            String enderHover,
            String enderCommand
    ) {}

    public record ChatMentionsSettings(
            boolean enabled,
            String format,
            boolean soundEnabled,
            String soundType,
            float soundVolume,
            float soundPitch,
            boolean actionbarEnabled,
            String actionbarMessage
    ) {}

    public record ChatModerationSettings(
            double cooldownSeconds,
            String cooldownBypassPermission,
            boolean antiDuplicate,
            boolean antiCaps,
            int antiCapsMinLength,
            int antiCapsMaxPercent,
            boolean swearFilterEnabled,
            boolean swearFilterBlock,
            String swearFilterReplacement,
            List<String> swearFilterBlockedWords
    ) {}

    public record ChatAnnouncementsSettings(
            boolean enabled,
            int intervalSeconds,
            String prefix,
            List<String> messages
    ) {}

    public record ChatSettings(
            boolean enabled,
            String defaultChannel,
            int localRadius,
            String shoutPrefix,
            String shoutPermission,
            String defaultLocalFormat,
            String defaultGlobalFormat,
            List<String> defaultPlayerHover,
            String defaultClickAction,
            String defaultClickValue,
            Map<String, ChatGroupFormat> groups,
            ChatPlaceholderSettings placeholders,
            ChatMentionsSettings mentions,
            ChatModerationSettings moderation,
            ChatAnnouncementsSettings announcements
    ) {
        public ChatSettings(int localRadius) {
            this(
                    true,
                    "local",
                    localRadius,
                    "!",
                    "zn.chat.shout",
                    "<gray>[L] <prefix><player><suffix><gray>: <white><message>",
                    "<gold>[G] <prefix><player><suffix><gray>: <white><message>",
                    List.of("<gold><bold><player></bold></gold>", "<gray>Rank: <yellow><group></yellow>", "<gray>Ping: <green><ping>ms</green>", "", "<yellow>Click to send a private message."),
                    "SUGGEST_COMMAND",
                    "/msg <player> ",
                    Collections.emptyMap(),
                    new ChatPlaceholderSettings(true, true, "<gold>[Inventory]</gold>", "<yellow>Click to inspect inventory</yellow>", "/zn inv see <player>", true, "<light_purple>[EnderChest]</light_purple>", "<yellow>Click to inspect ender chest</yellow>", "/zn inv endersee <player>"),
                    new ChatMentionsSettings(true, "<yellow><bold>@<target></bold></yellow>", true, "block.note_block.bell", 1.0f, 1.5f, true, "<yellow><bold><player></bold> mentioned you in chat!</yellow>"),
                    new ChatModerationSettings(1.5, "zn.chat.bypass.cooldown", true, true, 6, 60, false, false, "****", Collections.emptyList()),
                    new ChatAnnouncementsSettings(false, 180, "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ", Collections.emptyList())
            );
        }

        public double localRadiusSquared() {
            return (double) localRadius * (double) localRadius;
        }

        public ChatGroupFormat resolveGroup(org.bukkit.entity.Player player) {
            ChatGroupFormat best = null;
            if (groups != null && player != null) {
                for (ChatGroupFormat g : groups.values()) {
                    if (g.permission() != null && !g.permission().isBlank() && player.hasPermission(g.permission())) {
                        if (best == null || g.priority() > best.priority()) {
                            best = g;
                        }
                    }
                }
            }
            return best;
        }
    }

    public record ClanSettings(
            long inviteSeconds,
            int maxNameLength,
            boolean friendlyFireDefault,
            int minNameLength,
            int maxTagLength,
            int maxMembers,
            int creationCost,
            int homeWarmupSeconds,
            int maxAllies,
            int maxRivals
    ) {
        public static final int DEFAULT_MAX_NAME_LENGTH = 32;

        public ClanSettings(
                long inviteSeconds,
                int maxNameLength,
                boolean friendlyFireDefault
        ) {
            this(
                    inviteSeconds,
                    maxNameLength,
                    friendlyFireDefault,
                    3,
                    6,
                    10,
                    0,
                    3,
                    3,
                    5
            );
        }
    }

    public record ItemEditSettings(
            int loreLines,
            int maxNameLength,
            int maxLoreLineLength,
            boolean allowColorCodes,
            boolean allowMiniMessage,
            int repairCost
    ) {
        public static final int DEFAULT_LORE_LINES = 8;

        public ItemEditSettings(int loreLines) {
            this(loreLines, 64, 128, true, true, 0);
        }
    }

    public record TabSettings(
            long bossbarDurationTicks,
            BossBar.Color bossbarColor,
            BossBar.Overlay bossbarOverlay,
            boolean tablistEnabled,
            int updateIntervalTicks,
            List<String> headerLines,
            List<String> footerLines,
            boolean colorizePing
    ) {
        public TabSettings(
                long bossbarDurationTicks,
                BossBar.Color bossbarColor,
                BossBar.Overlay bossbarOverlay
        ) {
            this(
                    bossbarDurationTicks,
                    bossbarColor,
                    bossbarOverlay,
                    true,
                    20,
                    List.of("<gold><bold>Zelly's Nexus</bold></gold>", "<gray>Players Online: <green><online></green>/<white><max></white></gray>"),
                    List.of("<gray>Ping: <green><ping>ms</green> <dark_gray>| <gray>TPS: <green><tps></green></gray>", "<yellow>Visit our Discord to join community events!</yellow>"),
                    true
            );
        }
    }

    public record InventorySettings(
            boolean saveOnDeath,
            boolean saveOnDisconnect,
            int maxSnapshotsPerPlayer,
            int snapshotRetentionDays,
            boolean seeinvAllowInteract,
            boolean enderseeAllowInteract
    ) {
        public InventorySettings() {
            this(true, true, 20, 7, true, true);
        }
    }

    public record UpdaterSettings(
            boolean checkOnBoot
    ) {}

    public static NexusConfig load(JavaPlugin plugin) {
        return load(plugin.getDataFolder(), plugin.getConfig());
    }

    public static NexusConfig load(FileConfiguration rootConfig) {
        return load(null, rootConfig);
    }

    public static NexusConfig load(File dataFolder, FileConfiguration rootConfig) {
        int configVersion = rootConfig != null ? rootConfig.getInt("config-version", 1) : 1;
        String language = rootConfig != null ? rootConfig.getString("language", "en") : "en";
        boolean dialogs = resolveUseDialogs(rootConfig);
        String guiMode = dialogs ? "dialog" : "inventory";
        boolean bedrockForms = rootConfig == null || rootConfig.getBoolean("bedrock_forms", true);
        boolean setupNotice = rootConfig == null || rootConfig.getBoolean("setup_notice", true);
        boolean applyRecommendedOnStart = rootConfig != null && rootConfig.getBoolean("apply_recommended_on_start", false);
        boolean adminTiersEnabled = rootConfig != null && rootConfig.getBoolean("admin_tiers.enabled", false);

        boolean registerAliases = rootConfig != null && rootConfig.getBoolean("commands.register-root-aliases", false);
        List<String> disabledList = rootConfig != null ? rootConfig.getStringList("commands.disabled-root-aliases") : List.of();
        Set<String> disabledSet = new HashSet<>();
        for (String alias : disabledList) {
            if (alias != null && !alias.isBlank()) {
                disabledSet.add(alias.trim().toLowerCase(Locale.ROOT));
            }
        }
        CommandsSettings commands = new CommandsSettings(registerAliases, Collections.unmodifiableSet(disabledSet));

        Map<String, Boolean> modules = new HashMap<>();
        for (String module : MODULE_IDS) {
            modules.put(module, moduleEnabled(dataFolder, rootConfig, module));
        }

        ConfigurationSection authSec = resolveModuleSection(dataFolder, rootConfig, "auth");
        int sessionHours = Math.max(1, getInt(authSec, rootConfig, "auth", "session-hours", 12));
        int maxAccounts = Math.max(1, getInt(authSec, rootConfig, "auth", "max-accounts-per-ip", 3));
        int minPass = Math.min(72, Math.max(1, getInt(authSec, rootConfig, "auth", "min-password-length", 4)));
        int maxPass = Math.min(72, Math.max(minPass, getInt(authSec, rootConfig, "auth", "max-password-length", 64)));
        int maxFailed = Math.max(1, getInt(authSec, rootConfig, "auth", "max-failed-attempts", 5));
        long lockout = Math.max(1L, getLong(authSec, rootConfig, "auth", "lockout-seconds", 60L));
        long otpExp = Math.max(10L, getLong(authSec, rootConfig, "auth", "otp-expiry-seconds", 300L));
        long formDelay = Math.max(0L, getLong(authSec, rootConfig, "auth", "form-delay-ticks", 20L));
        int mojangTimeout = Math.max(1, getInt(authSec, rootConfig, "auth", "mojang.timeout-seconds", 4));
        long mojangCache = Math.max(60L, getLong(authSec, rootConfig, "auth", "mojang.cache-seconds", 3600L));
        long mojangNegativeCache = Math.max(1L, getLong(authSec, rootConfig, "auth", "mojang.negative-cache-seconds", 60L));

        boolean proxyTrust = getBoolean(authSec, rootConfig, "auth", "premium.proxy-trust", true);
        boolean directVerification = getBoolean(authSec, rootConfig, "auth", "premium.direct-verification", false);
        NameProtection nameProtection = NameProtection.from(
                getString(authSec, rootConfig, "auth", "premium.name-protection", "password"));
        boolean failClosed = getBoolean(authSec, rootConfig, "auth", "premium.fail-closed", true);
        PremiumSettings premium = new PremiumSettings(proxyTrust, directVerification, nameProtection, failClosed);

        boolean autoLoginBedrock = getBoolean(authSec, rootConfig, "auth", "auto-login-bedrock", true);
        boolean autoLoginPremium = getBoolean(authSec, rootConfig, "auth", "auto-login-premium", true);
        boolean bedrockLinkedAccounts = getBoolean(authSec, rootConfig, "auth", "bedrock.linked-accounts", true);
        int loginTimeout = getInt(authSec, rootConfig, "auth", "login-timeout-seconds", 60);
        boolean applyBlindness = getBoolean(authSec, rootConfig, "auth", "security-effects.blindness", true);
        boolean applySlowness = getBoolean(authSec, rootConfig, "auth", "security-effects.slowness", true);
        boolean applyInvuln = getBoolean(authSec, rootConfig, "auth", "security-effects.invulnerability", true);
        boolean muteChatBeforeLogin = getBoolean(authSec, rootConfig, "auth", "security-effects.mute-chat", true);
        List<String> allowedCommands = authSec != null && authSec.contains("allowed-commands")
                ? authSec.getStringList("allowed-commands")
                : List.of("/login", "/register", "/l", "/reg");

        AuthSettings auth = new AuthSettings(
                sessionHours,
                maxAccounts,
                minPass,
                maxPass,
                maxFailed,
                lockout,
                otpExp,
                formDelay,
                new MojangSettings(Duration.ofSeconds(mojangTimeout), mojangCache, mojangNegativeCache),
                premium,
                autoLoginBedrock,
                autoLoginPremium,
                bedrockLinkedAccounts,
                loginTimeout,
                applyBlindness,
                applySlowness,
                applyInvuln,
                muteChatBeforeLogin,
                allowedCommands,
                getBoolean(authSec, rootConfig, "auth", "isolated-world.enabled", true),
                getString(authSec, rootConfig, "auth", "isolated-world.name", "nexus_auth")
        );

        ConfigurationSection antibotSec = resolveModuleSection(dataFolder, rootConfig, "antibot");
        long windowSec = Math.max(1L, getLong(antibotSec, rootConfig, "antibot", "window-seconds", 10L));
        int maxJoins = Math.max(1, getInt(antibotSec, rootConfig, "antibot", "max-joins-per-window", 4));
        boolean attackAuto = getBoolean(antibotSec, rootConfig, "antibot", "attack-mode.auto-enable", true);
        int attackThresh = getInt(antibotSec, rootConfig, "antibot", "attack-mode.threshold", 8);
        int attackDur = getInt(antibotSec, rootConfig, "antibot", "attack-mode.duration-seconds", 60);
        boolean requirePing = getBoolean(antibotSec, rootConfig, "antibot", "checks.require-ping", false);
        boolean alertStaffAttack = getBoolean(antibotSec, rootConfig, "antibot", "checks.alert-staff", true);

        AntibotSettings antibot = new AntibotSettings(
                windowSec, maxJoins, attackAuto, attackThresh, attackDur, requirePing, alertStaffAttack
        );

        ConfigurationSection toolkitSec = resolveModuleSection(dataFolder, rootConfig, "toolkit");
        int nearRad = Math.max(1, getInt(toolkitSec, rootConfig, "toolkit", "near-radius", 100));
        int burnTicks = Math.max(1, getInt(toolkitSec, rootConfig, "toolkit", "burn-ticks", 100));
        int rtpMin = getInt(toolkitSec, rootConfig, "toolkit", "rtp-min", -1000);
        int rtpMax = getInt(toolkitSec, rootConfig, "toolkit", "rtp-max", 1000);
        long tpaTimeout = Math.max(1L, getLong(toolkitSec, rootConfig, "toolkit", "tpa-timeout-seconds", 120L));
        int tpWarmup = getInt(toolkitSec, rootConfig, "toolkit", "teleport.warmup-seconds", 3);
        boolean tpCancelMove = getBoolean(toolkitSec, rootConfig, "toolkit", "teleport.cancel-on-move", true);
        boolean tpCancelDmg = getBoolean(toolkitSec, rootConfig, "toolkit", "teleport.cancel-on-damage", true);
        int defMaxHomes = getInt(toolkitSec, rootConfig, "toolkit", "homes.default-max-homes", 3);
        boolean spawnFirstJoin = getBoolean(toolkitSec, rootConfig, "toolkit", "spawn.on-first-join", true);
        boolean spawnDeath = getBoolean(toolkitSec, rootConfig, "toolkit", "spawn.on-death", false);
        int backCooldown = getInt(toolkitSec, rootConfig, "toolkit", "back.cooldown-seconds", 10);
        boolean backSaveDeath = getBoolean(toolkitSec, rootConfig, "toolkit", "back.save-on-death", true);
        int rtpCooldown = getInt(toolkitSec, rootConfig, "toolkit", "rtp.cooldown-seconds", 60);

        ToolkitSettings toolkit = new ToolkitSettings(
                nearRad,
                burnTicks,
                Math.min(rtpMin, rtpMax),
                Math.max(rtpMin, rtpMax),
                tpaTimeout,
                tpWarmup,
                tpCancelMove,
                tpCancelDmg,
                defMaxHomes,
                spawnFirstJoin,
                spawnDeath,
                backCooldown,
                backSaveDeath,
                rtpCooldown
        );

        ConfigurationSection chatSec = resolveModuleSection(dataFolder, rootConfig, "chat");
        boolean chatEnabled = chatSec == null || chatSec.getBoolean("enabled", true);
        String defaultChannel = chatSec != null ? chatSec.getString("channels.default-channel", "local") : "local";
        int chatRad = Math.max(1, getInt(chatSec, rootConfig, "chat", "channels.local-radius", getInt(chatSec, rootConfig, "chat", "local-radius", 100)));
        String shoutPrefix = chatSec != null ? chatSec.getString("channels.shout-prefix", "!") : "!";
        String shoutPermission = chatSec != null ? chatSec.getString("channels.shout-permission", "zn.chat.shout") : "zn.chat.shout";

        String defaultLocalFormat = chatSec != null ? chatSec.getString("formatting.local-format", "<gray>[L] <prefix><player><suffix><gray>: <white><message>") : "<gray>[L] <prefix><player><suffix><gray>: <white><message>";
        String defaultGlobalFormat = chatSec != null ? chatSec.getString("formatting.global-format", "<gold>[G] <prefix><player><suffix><gray>: <white><message>") : "<gold>[G] <prefix><player><suffix><gray>: <white><message>";
        List<String> defaultHover = chatSec != null && chatSec.contains("formatting.player-hover")
                ? chatSec.getStringList("formatting.player-hover")
                : List.of("<gold><bold><player></bold></gold>", "<gray>Rank: <yellow><group></yellow>", "<gray>Ping: <green><ping>ms</green>", "", "<yellow>Click to send a private message.");
        String defaultClickAction = chatSec != null ? chatSec.getString("formatting.player-click.action", "SUGGEST_COMMAND") : "SUGGEST_COMMAND";
        String defaultClickValue = chatSec != null ? chatSec.getString("formatting.player-click.value", "/msg <player> ") : "/msg <player> ";

        Map<String, ChatGroupFormat> groups = new HashMap<>();
        if (chatSec != null && chatSec.isConfigurationSection("formatting.groups")) {
            ConfigurationSection groupsSec = chatSec.getConfigurationSection("formatting.groups");
            for (String gKey : groupsSec.getKeys(false)) {
                ConfigurationSection gSec = groupsSec.getConfigurationSection(gKey);
                if (gSec != null) {
                    int prio = gSec.getInt("priority", 0);
                    String perm = gSec.getString("permission", "zn.chat.group." + gKey);
                    String lFmt = gSec.getString("local-format", defaultLocalFormat);
                    String gFmt = gSec.getString("global-format", defaultGlobalFormat);
                    List<String> hvr = gSec.contains("player-hover") ? gSec.getStringList("player-hover") : defaultHover;
                    String cAct = gSec.getString("player-click.action", defaultClickAction);
                    String cVal = gSec.getString("player-click.value", defaultClickValue);
                    groups.put(gKey.toLowerCase(Locale.ROOT), new ChatGroupFormat(prio, perm, lFmt, gFmt, hvr, cAct, cVal));
                }
            }
        }

        boolean itemPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.item.enabled", true);
        boolean invPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.inventory.enabled", true);
        String invFormat = chatSec != null ? chatSec.getString("placeholders.inventory.format", "<gold>[Inventory]</gold>") : "<gold>[Inventory]</gold>";
        String invHover = chatSec != null ? chatSec.getString("placeholders.inventory.hover", "<yellow>Click to inspect inventory</yellow>") : "<yellow>Click to inspect inventory</yellow>";
        String invCmd = chatSec != null ? chatSec.getString("placeholders.inventory.command", "/zn inv see <player>") : "/zn inv see <player>";

        boolean enderPlaceholder = chatSec == null || chatSec.getBoolean("placeholders.enderchest.enabled", true);
        String enderFormat = chatSec != null ? chatSec.getString("placeholders.enderchest.format", "<light_purple>[EnderChest]</light_purple>") : "<light_purple>[EnderChest]</light_purple>";
        String enderHover = chatSec != null ? chatSec.getString("placeholders.enderchest.hover", "<yellow>Click to inspect ender chest</yellow>") : "<yellow>Click to inspect ender chest</yellow>";
        String enderCmd = chatSec != null ? chatSec.getString("placeholders.enderchest.command", "/zn inv endersee <player>") : "/zn inv endersee <player>";

        ChatPlaceholderSettings placeholders = new ChatPlaceholderSettings(
                itemPlaceholder, invPlaceholder, invFormat, invHover, invCmd,
                enderPlaceholder, enderFormat, enderHover, enderCmd
        );

        boolean mentionsEnabled = chatSec == null || chatSec.getBoolean("mentions.enabled", true);
        String mentionsFormat = chatSec != null ? chatSec.getString("mentions.format", "<yellow><bold>@<target></bold></yellow>") : "<yellow><bold>@<target></bold></yellow>";
        boolean mentionsSound = chatSec == null || chatSec.getBoolean("mentions.sound.enabled", true);
        String mentionsSoundType = chatSec != null ? chatSec.getString("mentions.sound.type", "block.note_block.bell") : "block.note_block.bell";
        float mentionsVolume = chatSec != null ? (float) chatSec.getDouble("mentions.sound.volume", 1.0) : 1.0f;
        float mentionsPitch = chatSec != null ? (float) chatSec.getDouble("mentions.sound.pitch", 1.5) : 1.5f;
        boolean mentionsActionbar = chatSec == null || chatSec.getBoolean("mentions.actionbar.enabled", true);
        String mentionsActionbarMsg = chatSec != null ? chatSec.getString("mentions.actionbar.message", "<yellow><bold><player></bold> mentioned you in chat!</yellow>") : "<yellow><bold><player></bold> mentioned you in chat!</yellow>";

        ChatMentionsSettings mentions = new ChatMentionsSettings(
                mentionsEnabled, mentionsFormat, mentionsSound, mentionsSoundType, mentionsVolume, mentionsPitch,
                mentionsActionbar, mentionsActionbarMsg
        );

        double cooldown = chatSec != null ? chatSec.getDouble("moderation.cooldown-seconds", 1.5) : 1.5;
        String cooldownBypass = chatSec != null ? chatSec.getString("moderation.cooldown-bypass-permission", "zn.chat.bypass.cooldown") : "zn.chat.bypass.cooldown";
        boolean antiDup = chatSec == null || chatSec.getBoolean("moderation.anti-duplicate.enabled", true);
        boolean antiCaps = chatSec == null || chatSec.getBoolean("moderation.anti-caps.enabled", true);
        int capsMinLen = chatSec != null ? chatSec.getInt("moderation.anti-caps.min-message-length", 6) : 6;
        int capsMaxPct = chatSec != null ? chatSec.getInt("moderation.anti-caps.max-caps-percent", 60) : 60;
        boolean swearEnabled = chatSec != null && chatSec.getBoolean("moderation.swear-filter.enabled", false);
        boolean swearBlock = chatSec != null && chatSec.getBoolean("moderation.swear-filter.block-message", false);
        String swearReplacement = chatSec != null ? chatSec.getString("moderation.swear-filter.censor-replacement", "****") : "****";
        List<String> swearWords = chatSec != null ? chatSec.getStringList("moderation.swear-filter.blocked-words") : Collections.emptyList();

        ChatModerationSettings moderation = new ChatModerationSettings(
                cooldown, cooldownBypass, antiDup, antiCaps, capsMinLen, capsMaxPct,
                swearEnabled, swearBlock, swearReplacement, swearWords
        );

        boolean announceEnabled = chatSec != null && chatSec.getBoolean("announcements.enabled", false);
        int announceInterval = chatSec != null ? chatSec.getInt("announcements.interval-seconds", 180) : 180;
        String announcePrefix = chatSec != null ? chatSec.getString("announcements.prefix", "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ") : "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ";
        List<String> announceMessages = chatSec != null ? chatSec.getStringList("announcements.messages") : Collections.emptyList();

        ChatAnnouncementsSettings announcements = new ChatAnnouncementsSettings(
                announceEnabled, Math.max(10, announceInterval), announcePrefix, announceMessages
        );

        ChatSettings chat = new ChatSettings(
                chatEnabled, defaultChannel, chatRad, shoutPrefix, shoutPermission,
                defaultLocalFormat, defaultGlobalFormat, defaultHover, defaultClickAction, defaultClickValue,
                groups, placeholders, mentions, moderation, announcements
        );

        ConfigurationSection clansSec = resolveModuleSection(dataFolder, rootConfig, "clans");
        long inviteSec = Math.max(1L, getLong(clansSec, rootConfig, "clans", "invite-seconds", 120L));
        int maxClanName = Math.max(3, getInt(clansSec, rootConfig, "clans", "naming.max-name-length", getInt(clansSec, rootConfig, "clans", "max-name-length", ClanSettings.DEFAULT_MAX_NAME_LENGTH)));
        int minClanName = Math.max(1, getInt(clansSec, rootConfig, "clans", "naming.min-name-length", 3));
        int maxTag = Math.max(2, getInt(clansSec, rootConfig, "clans", "naming.max-tag-length", 6));
        int maxMembers = Math.max(1, getInt(clansSec, rootConfig, "clans", "membership.max-members", 10));
        int creationCost = Math.max(0, getInt(clansSec, rootConfig, "clans", "membership.creation-cost", 0));
        int homeWarmup = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.home-warmup-seconds", 3));
        int maxAllies = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.max-allies", 3));
        int maxRivals = Math.max(0, getInt(clansSec, rootConfig, "clans", "gameplay.max-rivals", 5));
        boolean ffDefault = getBoolean(clansSec, rootConfig, "clans", "gameplay.friendly-fire-default", getBoolean(clansSec, rootConfig, "clans", "friendly-fire-default", false));

        ClanSettings clans = new ClanSettings(
                inviteSec, maxClanName, ffDefault, minClanName, maxTag, maxMembers, creationCost, homeWarmup, maxAllies, maxRivals
        );

        ConfigurationSection itemeditSec = resolveModuleSection(dataFolder, rootConfig, "itemedit");
        int loreLines = Math.max(1, getInt(itemeditSec, rootConfig, "itemedit", "lore-lines", ItemEditSettings.DEFAULT_LORE_LINES));
        int maxItemName = Math.max(10, getInt(itemeditSec, rootConfig, "itemedit", "limits.max-name-length", 64));
        int maxLoreLen = Math.max(10, getInt(itemeditSec, rootConfig, "itemedit", "limits.max-lore-line-length", 128));
        boolean allowColor = getBoolean(itemeditSec, rootConfig, "itemedit", "formatting.allow-color-codes", true);
        boolean allowMiniMsg = getBoolean(itemeditSec, rootConfig, "itemedit", "formatting.allow-minimessage", true);
        int repairCost = Math.max(0, getInt(itemeditSec, rootConfig, "itemedit", "economy.repair-cost", 0));

        ItemEditSettings itemedit = new ItemEditSettings(
                loreLines, maxItemName, maxLoreLen, allowColor, allowMiniMsg, repairCost
        );

        ConfigurationSection tabSec = resolveModuleSection(dataFolder, rootConfig, "tab");
        boolean tablistEnabled = getBoolean(tabSec, rootConfig, "tab", "tablist.enabled", true);
        int tabInterval = Math.max(1, getInt(tabSec, rootConfig, "tab", "tablist.update-interval-ticks", 20));
        boolean colorizePing = getBoolean(tabSec, rootConfig, "tab", "tablist.colorize-ping", true);
        List<String> tabHeader = tabSec != null && tabSec.contains("tablist.header")
                ? tabSec.getStringList("tablist.header")
                : List.of("<gold><bold>Zelly's Nexus</bold></gold>", "<gray>Players Online: <green><online></green>/<white><max></white></gray>");
        List<String> tabFooter = tabSec != null && tabSec.contains("tablist.footer")
                ? tabSec.getStringList("tablist.footer")
                : List.of("<gray>Ping: <green><ping>ms</green> <dark_gray>| <gray>TPS: <green><tps></green></gray>", "<yellow>Visit our Discord to join community events!</yellow>");

        TabSettings tab = new TabSettings(
                Math.max(1L, getLong(tabSec, rootConfig, "tab", "bossbar.duration-ticks", 200L)),
                getEnum(tabSec, rootConfig, "tab", "bossbar.color", BossBar.Color.BLUE),
                getEnum(tabSec, rootConfig, "tab", "bossbar.overlay", BossBar.Overlay.PROGRESS),
                tablistEnabled,
                tabInterval,
                tabHeader,
                tabFooter,
                colorizePing
        );

        ConfigurationSection invSec = resolveModuleSection(dataFolder, rootConfig, "inventory");
        boolean saveDeath = getBoolean(invSec, rootConfig, "inventory", "rollback.save-on-death", true);
        boolean saveDisc = getBoolean(invSec, rootConfig, "inventory", "rollback.save-on-disconnect", true);
        int maxSnap = Math.max(1, getInt(invSec, rootConfig, "inventory", "rollback.max-snapshots-per-player", 20));
        int retDays = Math.max(1, getInt(invSec, rootConfig, "inventory", "rollback.retention-days", 7));
        boolean modSee = getBoolean(invSec, rootConfig, "inventory", "inspector.allow-modification", true);

        InventorySettings inventory = new InventorySettings(saveDeath, saveDisc, maxSnap, retDays, modSee, modSee);

        ConfigurationSection banSec = resolveModuleSection(dataFolder, rootConfig, "ban");
        BanSettings ban = new BanSettings(
                banSec != null ? banSec.getString("server-name", "the server") : "the server",
                banSec != null ? banSec.getString("default-suspend-duration", "7d") : "7d",
                banSec == null || banSec.getBoolean("screens", true),
                banSec != null ? banSec.getString("date-format", "yyyy-MM-dd HH:mm") : "yyyy-MM-dd HH:mm",
                banSec != null ? banSec.getString("help-url", "") : "",
                banSec != null ? banSec.getString("appeal-url", "") : "",
                banSec != null ? banSec.getString("store-url", "") : ""
        );

        ConfigurationSection joinSec = resolveModuleSection(dataFolder, rootConfig, "join");
        JoinSettings join = parseJoin(joinSec);

        boolean checkBoot = rootConfig == null || rootConfig.getBoolean("updater.check-on-boot", true);
        UpdaterSettings updater = new UpdaterSettings(checkBoot);

        ConfigurationSection autoSec = rootConfig != null ? rootConfig.getConfigurationSection("auto_reload") : null;
        boolean autoEnabled = autoSec == null || autoSec.getBoolean("enabled", true);
        int autoInterval = autoSec != null ? Math.max(1, autoSec.getInt("check_interval_seconds", 3)) : 3;
        boolean autoNotify = autoSec == null || autoSec.getBoolean("notify_admins", true);
        AutoReloadSettings autoReload = new AutoReloadSettings(autoEnabled, autoInterval, autoNotify);

        return new NexusConfig(
                configVersion,
                language,
                dialogs,
                guiMode,
                bedrockForms,
                setupNotice,
                applyRecommendedOnStart,
                adminTiersEnabled,
                commands,
                modules,
                auth,
                antibot,
                toolkit,
                ban,
                join,
                chat,
                clans,
                itemedit,
                tab,
                updater,
                inventory,
                autoReload
        );
    }

    private static boolean resolveUseDialogs(FileConfiguration rootConfig) {
        return true;
    }

    static boolean moduleEnabled(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        if (dataFolder != null) {
            File moduleConfig = new File(new File(dataFolder, "modules"), moduleName + "/config.yml");
            if (moduleConfig.exists()) {
                return moduleEnabled(YamlConfiguration.loadConfiguration(moduleConfig), moduleName);
            }
            File legacyFile = new File(new File(dataFolder, "modules"), moduleName + ".yml");
            if (legacyFile.exists()) {
                return moduleEnabled(YamlConfiguration.loadConfiguration(legacyFile), moduleName);
            }
        }
        if (rootConfig != null) {
            return moduleEnabled(rootConfig, moduleName);
        }
        return false;
    }

    private static boolean moduleEnabled(FileConfiguration config, String moduleName) {
        if (config.contains("enabled")) {
            return config.getBoolean("enabled");
        }
        ConfigurationSection nested = config.getConfigurationSection(moduleName);
        if (nested != null && nested.contains("enabled")) {
            return nested.getBoolean("enabled");
        }
        return config.getBoolean("modules." + moduleName + ".enabled", false);
    }

    private static ConfigurationSection resolveModuleSection(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        if (dataFolder != null) {
            File moduleDir = new File(new File(dataFolder, "modules"), moduleName);
            File moduleConfig = new File(moduleDir, "config.yml");
            if (moduleConfig.exists()) {
                YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(moduleConfig);
                if (moduleYaml.isConfigurationSection(moduleName)) {
                    return moduleYaml.getConfigurationSection(moduleName);
                }
                return moduleYaml;
            }

            File legacyFile = new File(new File(dataFolder, "modules"), moduleName + ".yml");
            if (legacyFile.exists()) {
                YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(legacyFile);
                if (moduleYaml.isConfigurationSection(moduleName)) {
                    return moduleYaml.getConfigurationSection(moduleName);
                }
                return moduleYaml;
            }
        }
        if (rootConfig != null && rootConfig.isConfigurationSection(moduleName)) {
            return rootConfig.getConfigurationSection(moduleName);
        }
        return null;
    }

    private static int getInt(ConfigurationSection sec, FileConfiguration root, String prefix, String path, int def) {
        if (sec != null && sec.contains(path)) {
            return sec.getInt(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getInt(prefix + "." + path, def);
        }
        return def;
    }

    private static long getLong(ConfigurationSection sec, FileConfiguration root, String prefix, String path, long def) {
        if (sec != null && sec.contains(path)) {
            return sec.getLong(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getLong(prefix + "." + path, def);
        }
        return def;
    }

    private static boolean getBoolean(ConfigurationSection sec, FileConfiguration root, String prefix, String path, boolean def) {
        if (sec != null && sec.contains(path)) {
            return sec.getBoolean(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getBoolean(prefix + "." + path, def);
        }
        return def;
    }

    private static String getString(ConfigurationSection sec, FileConfiguration root, String prefix, String path, String def) {
        if (sec != null && sec.contains(path)) {
            return sec.getString(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getString(prefix + "." + path, def);
        }
        return def;
    }

    private static <E extends Enum<E>> E getEnum(ConfigurationSection sec, FileConfiguration root, String prefix, String path, E def) {
        String raw = null;
        if (sec != null && sec.contains(path)) {
            raw = sec.getString(path);
        } else if (root != null && root.contains(prefix + "." + path)) {
            raw = root.getString(prefix + "." + path);
        }
        if (raw == null) {
            return def;
        }
        for (E constant : def.getDeclaringClass().getEnumConstants()) {
            if (constant.name().equals(raw.trim().toUpperCase(Locale.ROOT))) {
                return constant;
            }
        }
        return def;
    }

    private static JoinSettings parseJoin(ConfigurationSection sec) {
        int fadeIn = sec != null ? Math.max(0, sec.getInt("title-fade.fade-in", 10)) : 10;
        int stay = sec != null ? Math.max(0, sec.getInt("title-fade.stay", 80)) : 80;
        int fadeOut = sec != null ? Math.max(0, sec.getInt("title-fade.fade-out", 10)) : 10;
        return new JoinSettings(
                parseJoinChannel(sec, "chat", entry -> new JoinGroup(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringList(entry.get("messages")))),
                parseJoinChannel(sec, "title", entry -> new JoinTitle(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("title")),
                        stringValue(entry.get("subtitle")),
                        intValue(entry.get("fade-in"), fadeIn),
                        intValue(entry.get("stay"), stay),
                        intValue(entry.get("fade-out"), fadeOut))),
                parseJoinChannel(sec, "actionbar", entry -> new JoinLine(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("message")))),
                parseJoinChannel(sec, "sound", entry -> new JoinSound(
                        intValue(entry.get("priority"), 0),
                        stringValue(entry.get("permission")),
                        stringValue(entry.get("sound")),
                        floatValue(entry.get("volume"), 1.0f),
                        floatValue(entry.get("pitch"), 1.0f))),
                fadeIn,
                stay,
                fadeOut);
    }

    private static <T> JoinChannel<T> parseJoinChannel(ConfigurationSection sec, String key, Function<Map<?, ?>, T> mapper) {
        ConfigurationSection channel = sec != null ? sec.getConfigurationSection(key) : null;
        if (channel == null) {
            return new JoinChannel<>(false, Map.of(), Map.of());
        }
        Map<JoinContext, List<T>> publicGroups = new EnumMap<>(JoinContext.class);
        Map<JoinContext, List<T>> privateGroups = new EnumMap<>(JoinContext.class);
        for (JoinContext context : JoinContext.values()) {
            publicGroups.put(context, parseJoinEntries(channel, "public." + context.key(), mapper));
            privateGroups.put(context, parseJoinEntries(channel, "private." + context.key(), mapper));
        }
        return new JoinChannel<>(channel.getBoolean("enabled", true), publicGroups, privateGroups);
    }

    private static <T> List<T> parseJoinEntries(ConfigurationSection channel, String path, Function<Map<?, ?>, T> mapper) {
        List<Map<?, ?>> raw = channel.getMapList(path);
        if (raw.isEmpty()) {
            return List.of();
        }
        List<T> out = new ArrayList<>(raw.size());
        for (Map<?, ?> entry : raw) {
            out.add(mapper.apply(entry));
        }
        return List.copyOf(out);
    }

    private static int intValue(Object value, int def) {
        return value instanceof Number number ? number.intValue() : def;
    }

    private static float floatValue(Object value, float def) {
        return value instanceof Number number ? number.floatValue() : def;
    }

    private static String stringValue(Object value) {
        return value != null ? String.valueOf(value) : "";
    }

    private static List<String> stringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<String> out = new ArrayList<>(list.size());
        for (Object item : list) {
            out.add(String.valueOf(item));
        }
        return List.copyOf(out);
    }
}
