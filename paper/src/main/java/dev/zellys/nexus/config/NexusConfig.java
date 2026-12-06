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
package dev.zellys.nexus.config;

import java.io.File;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import static dev.zellys.nexus.config.ConfigReads.resolveModuleSection;

public record NexusConfig(
        int configVersion,
        String language,
        boolean dialogs,
        boolean bedrockForms,
        boolean colorblindDefault,
        boolean setupNotice,
        boolean applyRecommendedOnStart,
        boolean adminTiersEnabled,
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
        AutoReloadSettings autoReload,
        ClientModSettings clientmod
) {
    public record ClientModSettings(
            String profile,
            boolean uiMenus,
            boolean hub,
            boolean authGate,
            boolean animations,
            boolean customTitle
    ) {
        public ClientModSettings() {
            this(dev.zellys.nexus.api.ClientModEnvironment.PROFILE_CONSUMER, true, true, true, true, true);
        }

        public ClientModSettings {
            String normalized = profile == null ? "" : profile.trim().toLowerCase(Locale.ROOT);
            profile = dev.zellys.nexus.api.ClientModEnvironment.PROFILE_CLIENTMOD.equals(normalized)
                    ? dev.zellys.nexus.api.ClientModEnvironment.PROFILE_CLIENTMOD
                    : dev.zellys.nexus.api.ClientModEnvironment.PROFILE_CONSUMER;
        }

        public dev.zellys.nexus.api.ClientModEnvironment toEnvironment() {
            Set<String> enabled = new java.util.LinkedHashSet<>();
            if (uiMenus) enabled.add("ui_menus");
            if (hub) enabled.add("hub");
            if (authGate) enabled.add("auth_gate");
            if (animations) enabled.add("animations");
            if (customTitle) enabled.add("custom_title");
            return new dev.zellys.nexus.api.ClientModEnvironment(profile, enabled);
        }
    }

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

    /** Every module id in the one fixed order of {@link dev.zellys.nexus.common.boot.ModuleGroups}. */
    public static final List<String> MODULE_IDS = dev.zellys.nexus.common.boot.ModuleGroups.orderedIds();

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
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
                configVersion, language, dialogs, true, false, true, false, false, modules,
                auth, antibot, toolkit, ban, join, chat, clans, itemedit, tab, updater,
                inventory, new AutoReloadSettings(), new ClientModSettings()
        );
    }

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
            boolean bedrockForms,
            boolean colorblindDefault,
            boolean setupNotice,
            boolean applyRecommendedOnStart,
            boolean adminTiersEnabled,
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
        this(
                configVersion, language, dialogs, bedrockForms, colorblindDefault, setupNotice, applyRecommendedOnStart,
                adminTiersEnabled, modules, auth, antibot, toolkit, ban, join, chat, clans, itemedit, tab,
                updater, inventory, autoReload, new ClientModSettings()
        );
    }

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
            boolean bedrockForms,
            boolean setupNotice,
            boolean applyRecommendedOnStart,
            boolean adminTiersEnabled,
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
        this(
                configVersion, language, dialogs, bedrockForms, false, setupNotice, applyRecommendedOnStart,
                adminTiersEnabled, modules, auth, antibot, toolkit, ban, join, chat, clans, itemedit, tab,
                updater, inventory, autoReload, new ClientModSettings()
        );
    }

    public NexusConfig(
            int configVersion,
            String language,
            boolean dialogs,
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
                configVersion, language, dialogs, true, false, true, false, false, modules,
                auth, antibot, toolkit, ban, join, chat, clans, itemedit, tab, updater,
                new InventorySettings(), new AutoReloadSettings(), new ClientModSettings()
        );
    }

    public boolean useDialogs() {
        return dialogs;
    }

    public boolean isModuleEnabled(String name) {
        return modules.getOrDefault(name.toLowerCase(Locale.ROOT), false);
    }

    public boolean clientmodEnabled() {
        return clientmod != null && clientmod.toEnvironment().isClientModActive();
    }

    public record AuthSettings(
            int sessionHours,
            int maxAccountsPerIp,
            int minPasswordLength,
            int maxPasswordLength,
            int maxFailedAttempts,
            long lockoutSeconds,
            long formDelayTicks,
            MojangSettings mojang,
            PremiumSettings premium,
            boolean autoLoginBedrock,
            boolean autoLoginPremium,
            boolean autoRegisterBedrock,
            boolean autoRegisterPremium,
            boolean requirePasswordForStaff,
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
                long formDelayTicks,
                MojangSettings mojang,
                PremiumSettings premium,
                boolean autoLoginBedrock,
                boolean autoLoginPremium,
                boolean autoRegisterBedrock,
                boolean autoRegisterPremium,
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
            this(
                    sessionHours,
                    maxAccountsPerIp,
                    minPasswordLength,
                    maxPasswordLength,
                    maxFailedAttempts,
                    lockoutSeconds,
                    formDelayTicks,
                    mojang,
                    premium,
                    autoLoginBedrock,
                    autoLoginPremium,
                    autoRegisterBedrock,
                    autoRegisterPremium,
                    true,
                    bedrockLinkedAccounts,
                    loginTimeoutSeconds,
                    applyBlindness,
                    applySlowness,
                    applyInvulnerability,
                    muteChatBeforeLogin,
                    allowedCommands,
                    isolatedWorld,
                    isolatedWorldName
            );
        }

        public AuthSettings(
                int sessionHours,
                int maxAccountsPerIp,
                int minPasswordLength,
                int maxPasswordLength,
                int maxFailedAttempts,
                long lockoutSeconds,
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
                    formDelayTicks,
                    mojang,
                    new PremiumSettings(true, false, NameProtection.PASSWORD, true),
                    true,
                    true,
                    true,
                    true,
                    true,
                    true,
                    60,
                    true,
                    true,
                    true,
                    true,
                    List.of("/zn auth", "/zn help"),
                    true,
                    "nexus_auth"
            );
        }

        public AuthSettings(
                int sessionHours,
                int maxAccountsPerIp,
                int minPasswordLength,
                int maxPasswordLength,
                int maxFailedAttempts,
                long lockoutSeconds,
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
            this(
                    sessionHours,
                    maxAccountsPerIp,
                    minPasswordLength,
                    maxPasswordLength,
                    maxFailedAttempts,
                    lockoutSeconds,
                    formDelayTicks,
                    mojang,
                    premium,
                    autoLoginBedrock,
                    autoLoginPremium,
                    true,
                    true,
                    bedrockLinkedAccounts,
                    loginTimeoutSeconds,
                    applyBlindness,
                    applySlowness,
                    applyInvulnerability,
                    muteChatBeforeLogin,
                    allowedCommands,
                    isolatedWorld,
                    isolatedWorldName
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
            boolean spawnOnFirstJoin,
            boolean spawnOnDeath,
            int backCooldownSeconds,
            boolean backSaveOnDeath,
            int rtpCooldownSeconds,
            List<String> prankWorlds,
            boolean backOpenToAll,
            boolean safeLanding,
            int safeLandingRadius
    ) {
        /** Search radius cap in blocks: the scan grows with its cube, so a typo cannot freeze a region thread. */
        public static final int MAX_SAFE_LANDING_RADIUS = 8;

        public ToolkitSettings {
            safeLandingRadius = Math.max(0, Math.min(MAX_SAFE_LANDING_RADIUS, safeLandingRadius));
        }

        public ToolkitSettings(
                int nearRadius,
                int burnTicks,
                int rtpMin,
                int rtpMax,
                long tpaTimeoutSeconds,
                int teleportWarmupSeconds,
                boolean cancelTeleportOnMove,
                boolean cancelTeleportOnDamage,
                boolean spawnOnFirstJoin,
                boolean spawnOnDeath,
                int backCooldownSeconds,
                boolean backSaveOnDeath,
                int rtpCooldownSeconds,
                List<String> prankWorlds,
                boolean backOpenToAll
        ) {
            this(nearRadius, burnTicks, rtpMin, rtpMax, tpaTimeoutSeconds, teleportWarmupSeconds, cancelTeleportOnMove,
                    cancelTeleportOnDamage, spawnOnFirstJoin, spawnOnDeath, backCooldownSeconds, backSaveOnDeath,
                    rtpCooldownSeconds, prankWorlds, backOpenToAll, true, 3);
        }

        public ToolkitSettings(
                int nearRadius,
                int burnTicks,
                int rtpMin,
                int rtpMax,
                long tpaTimeoutSeconds,
                int teleportWarmupSeconds,
                boolean cancelTeleportOnMove,
                boolean cancelTeleportOnDamage,
                boolean spawnOnFirstJoin,
                boolean spawnOnDeath,
                int backCooldownSeconds,
                boolean backSaveOnDeath,
                int rtpCooldownSeconds,
                List<String> prankWorlds
        ) {
            this(nearRadius, burnTicks, rtpMin, rtpMax, tpaTimeoutSeconds, teleportWarmupSeconds, cancelTeleportOnMove,
                    cancelTeleportOnDamage, spawnOnFirstJoin, spawnOnDeath, backCooldownSeconds, backSaveOnDeath,
                    rtpCooldownSeconds, prankWorlds, true);
        }

        /** {@code "*"} allows every world; otherwise only the listed world names (an empty list allows none). */
        public boolean prankAllowedIn(String world) {
            return prankWorlds.contains("*") || prankWorlds.stream().anyMatch(w -> w.equalsIgnoreCase(world));
        }

        public ToolkitSettings(
                int nearRadius,
                int burnTicks,
                int rtpMin,
                int rtpMax,
                long tpaTimeoutSeconds,
                int teleportWarmupSeconds,
                boolean cancelTeleportOnMove,
                boolean cancelTeleportOnDamage,
                boolean spawnOnFirstJoin,
                boolean spawnOnDeath,
                int backCooldownSeconds,
                boolean backSaveOnDeath,
                int rtpCooldownSeconds
        ) {
            this(nearRadius, burnTicks, rtpMin, rtpMax, tpaTimeoutSeconds, teleportWarmupSeconds, cancelTeleportOnMove,
                    cancelTeleportOnDamage, spawnOnFirstJoin, spawnOnDeath, backCooldownSeconds, backSaveOnDeath,
                    rtpCooldownSeconds, List.of("*"));
        }

        public ToolkitSettings(
                int nearRadius,
                int burnTicks,
                int rtpMin,
                int rtpMax,
                long tpaTimeoutSeconds
        ) {
            this(nearRadius, burnTicks, rtpMin, rtpMax, tpaTimeoutSeconds,
                    3, true, true, true, false, 10, true, 60);
        }
    }

    public record BanSettings(
            String serverName,
            String defaultSuspendDuration
    ) {
        public BanSettings() {
            this("the server", "7d");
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

    /**
     * Chat join/quit layout. When a context has no configured chat group (or only the
     * pre-round-8 English defaults), the lang format {@code join.format.<context>} is used,
     * so the line follows the server language. Colours fill the {@code <symbol>},
     * {@code <name>}, {@code <verb>} and {@code <extra>} styling tags of that format.
     */
    public record JoinFormat(
            boolean langFormat,
            boolean vanillaPassthrough,
            Map<JoinContext, Boolean> events,
            String symbolFirstJoin,
            String symbolJoin,
            String symbolQuit,
            String name,
            String verb,
            String extra
    ) {
        public static final JoinFormat DEFAULTS = new JoinFormat(true, false, Map.of(),
                "#FFD166", "#7FD18B", "#E57373", "#FFFFFF", "#B8B8C8", "#6E6E7E");

        public boolean event(JoinContext context) {
            return events.getOrDefault(context, true);
        }

        public String symbol(JoinContext context) {
            return switch (context) {
                case FIRST_JOIN -> symbolFirstJoin;
                case JOIN -> symbolJoin;
                case QUIT -> symbolQuit;
            };
        }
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
            int titleFadeOut,
            JoinFormat format
    ) {
        public JoinSettings() {
            this(emptyChannel(), emptyChannel(), emptyChannel(), emptyChannel(), 10, 80, 10, JoinFormat.DEFAULTS);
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
            ChatAnnouncementsSettings announcements,
            boolean deathShowCoordinates
    ) {
        public ChatSettings(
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
            this(
                    enabled,
                    defaultChannel,
                    localRadius,
                    shoutPrefix,
                    shoutPermission,
                    defaultLocalFormat,
                    defaultGlobalFormat,
                    defaultPlayerHover,
                    defaultClickAction,
                    defaultClickValue,
                    groups,
                    placeholders,
                    mentions,
                    moderation,
                    announcements,
                    false
            );
        }

        public ChatSettings(int localRadius) {
            this(
                    true,
                    "local",
                    localRadius,
                    "!",
                    "zn.chat.shout",
                    "<channel><tag><prefix><player><suffix><gray>: <white><message>",
                    "<channel><tag><prefix><player><suffix><gray>: <white><message>",
                    List.of("<gold><bold><player></bold></gold>", "<gray>Rank: <yellow><group></yellow>", "<gray>Ping: <green><ping>ms</green>", "", "<yellow>Click to send a private message."),
                    "SUGGEST_COMMAND",
                    "/msg <player> ",
                    Collections.emptyMap(),
                    new ChatPlaceholderSettings(true, true, "<gold>[Inventory]</gold>", "<yellow>Click to inspect inventory</yellow>", "/zn inventory see <player>", true, "<light_purple>[EnderChest]</light_purple>", "<yellow>Click to inspect ender chest</yellow>", "/zn inventory endersee <player>"),
                    new ChatMentionsSettings(true, "<yellow><bold>@<target></bold></yellow>", true, "block.note_block.bell", 1.0f, 1.5f, true, "<yellow><bold><player></bold> mentioned you in chat!</yellow>"),
                    new ChatModerationSettings(1.5, "zn.chat.bypass.cooldown", true, true, 6, 60, false, false, "****", Collections.emptyList()),
                    new ChatAnnouncementsSettings(false, 180, "<gold><bold>Nexus</bold></gold> <dark_gray>»</dark_gray> ", Collections.emptyList()),
                    false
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
            boolean colorizePing,
            boolean sortByWeight,
            String afkTag,
            boolean showSuffix,
            String nametagColorAdmin,
            String nametagColorDefault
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
                    List.of("<gold><bold>Zelly's Nexus</bold></gold>", "<gray><players_label> <green><online></green>/<white><max></white></gray>"),
                    List.of("<gray>Ping: <green><ping>ms</green> <dark_gray>| <gray>TPS: <green><tps></green></gray>"),
                    true,
                    true,
                    "<gray>[AFK]</gray>",
                    true,
                    "",
                    ""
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
            boolean checkOnBoot,
            String repository
    ) {
        public static final String DEFAULT_REPOSITORY = "Zaynr-Ecosystem/Zelly-s-Nexus";

        public UpdaterSettings(boolean checkOnBoot) {
            this(checkOnBoot, DEFAULT_REPOSITORY);
        }
    }

    public static NexusConfig load(JavaPlugin plugin) {
        return load(plugin.getDataFolder(), plugin.getConfig());
    }

    public static NexusConfig load(FileConfiguration rootConfig) {
        return load(null, rootConfig);
    }

    public static NexusConfig load(File dataFolder, FileConfiguration rootConfig) {
        dev.zellys.nexus.text.Theme.apply(rootConfig != null ? rootConfig.getConfigurationSection("theme") : null);
        dev.zellys.nexus.text.DeliverySettings.apply(
                rootConfig != null ? rootConfig.getConfigurationSection(dev.zellys.nexus.common.delivery.Delivery.PATH) : null);
        dev.zellys.nexus.text.Formats.apply(resolveModuleSection(dataFolder, rootConfig, "chat"),
                resolveModuleSection(dataFolder, rootConfig, "tab"), resolveModuleSection(dataFolder, rootConfig, "clans"));
        int configVersion = rootConfig != null ? rootConfig.getInt("config-version", 1) : 1;
        String language = rootConfig != null ? rootConfig.getString("language", "en") : "en";
        boolean dialogs = true /* use_dialogs was removed; dialogs are always used */;
        boolean bedrockForms = rootConfig == null || rootConfig.getBoolean("bedrock_forms", true);
        boolean colorblindDefault = rootConfig != null && rootConfig.getBoolean("colorblind_default", false);
        boolean setupNotice = rootConfig == null || rootConfig.getBoolean("setup_notice", true);
        boolean applyRecommendedOnStart = rootConfig != null && rootConfig.getBoolean("apply_recommended_on_start", false);
        boolean adminTiersEnabled = rootConfig != null && rootConfig.getBoolean("admin_tiers.enabled", false);

        Map<String, Boolean> modules = new HashMap<>();
        for (String module : MODULE_IDS) {
            modules.put(module, moduleEnabled(dataFolder, rootConfig, module));
        }

        AuthSettings auth = AccessConfigSections.auth(dataFolder, rootConfig);

        AntibotSettings antibot = AccessConfigSections.antibot(dataFolder, rootConfig);

        ToolkitSettings toolkit = AccessConfigSections.toolkit(dataFolder, rootConfig);

        ChatSettings chat = CommunityConfigSections.chat(dataFolder, rootConfig);

        ClanSettings clans = CommunityConfigSections.clans(dataFolder, rootConfig);

        ItemEditSettings itemedit = CommunityConfigSections.itemedit(dataFolder, rootConfig);

        TabSettings tab = CommunityConfigSections.tab(dataFolder, rootConfig);

        InventorySettings inventory = CommunityConfigSections.inventory(dataFolder, rootConfig);

        BanSettings ban = AccessConfigSections.ban(dataFolder, rootConfig);

        JoinSettings join = CommunityConfigSections.join(dataFolder, rootConfig);

        UpdaterSettings updater = AccessConfigSections.updater(dataFolder, rootConfig);

        AutoReloadSettings autoReload = AccessConfigSections.autoReload(dataFolder, rootConfig);

        ClientModSettings clientmod = AccessConfigSections.clientmod(dataFolder, rootConfig);

        return new NexusConfig(
                configVersion,
                language,
                dialogs,
                bedrockForms,
                colorblindDefault,
                setupNotice,
                applyRecommendedOnStart,
                adminTiersEnabled,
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
                autoReload,
                clientmod
        );
    }

    static boolean moduleEnabled(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        return ConfigReads.moduleEnabled(dataFolder, rootConfig, moduleName);
    }
}
