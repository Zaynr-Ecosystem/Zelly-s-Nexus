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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.teleport.BackCommand;
import dev.zellys.nexus.toolkit.commands.teleport.BottomCommand;
import dev.zellys.nexus.toolkit.commands.teleport.DelHomeCommand;
import dev.zellys.nexus.toolkit.commands.teleport.DelWarpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.HomeCommand;
import dev.zellys.nexus.toolkit.commands.teleport.HomesCommand;
import dev.zellys.nexus.toolkit.commands.teleport.JumpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.RenameHomeCommand;
import dev.zellys.nexus.toolkit.commands.teleport.RtpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SetHomeCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SetSpawnCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SetWarpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SettprCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SpawnCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TopCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpaAllCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpaCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpacancelCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpacceptCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpahereCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpallCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpautoCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpdenyCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TphereCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpoCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpofflineCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpohereCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpposCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TptoggleCommand;
import dev.zellys.nexus.toolkit.commands.teleport.WarpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.WarpInfoCommand;
import dev.zellys.nexus.toolkit.commands.teleport.WarpsCommand;
import dev.zellys.nexus.toolkit.commands.teleport.WorldCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

public final class TeleportCommands extends DomainCommands {

    private static final long DEFAULT_TPA_TIMEOUT_SECONDS = 120L;
    private static final Set<String> OPEN = Set.of("spawn", "home", "warp", "tpa");

    private final long tpaTimeoutSeconds;

    public TeleportCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public TeleportCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_TPA_TIMEOUT_SECONDS);
    }

    public TeleportCommands(ZellysNexus plugin, ToolkitData data, Translator translator, long tpaTimeoutSeconds) {
        super(plugin, data, translator, "teleport");
        this.tpaTimeoutSeconds = tpaTimeoutSeconds;
        registerHandlers();
        declarePermissions(OPEN);
        if (plugin != null) {
            plugin.permission("zn.teleport.rtp", PermissionDefault.OP);
        }
    }

    @Override
    protected List<String> legacyNodes(String action) {
        return switch (action) {
            case "sethome", "delhome", "homes", "renamehome" -> List.of("zn.teleport.home");
            case "warps", "warpinfo" -> List.of("zn.teleport.warp");
            case "tpahere", "tpaccept", "tpdeny", "tpacancel", "tptoggle" -> List.of("zn.teleport.tpa");
            case "tpr" -> List.of("zn.teleport.rtp", "zn.toolkit.rtp");
            default -> List.of();
        };
    }

    public SubcommandHandler spawnHandler() {
        return handler("spawn");
    }

    public SubcommandHandler setspawnHandler() {
        return handler("setspawn");
    }

    public SubcommandHandler homeHandler() {
        return handler("home");
    }

    public SubcommandHandler sethomeHandler() {
        return handler("sethome");
    }

    public SubcommandHandler delhomeHandler() {
        return handler("delhome");
    }

    public SubcommandHandler homesHandler() {
        return handler("homes");
    }

    public SubcommandHandler renamehomeHandler() {
        return handler("renamehome");
    }

    public SubcommandHandler warpHandler() {
        return handler("warp");
    }

    public SubcommandHandler setwarpHandler() {
        return handler("setwarp");
    }

    public SubcommandHandler delwarpHandler() {
        return handler("delwarp");
    }

    public SubcommandHandler warpsHandler() {
        return handler("warps");
    }

    public SubcommandHandler warpinfoHandler() {
        return handler("warpinfo");
    }

    public SubcommandHandler tpaHandler() {
        return handler("tpa");
    }

    public SubcommandHandler tpahereHandler() {
        return handler("tpahere");
    }

    public SubcommandHandler tpacceptHandler() {
        return handler("tpaccept");
    }

    public SubcommandHandler tpdenyHandler() {
        return handler("tpdeny");
    }

    public SubcommandHandler tpacancelHandler() {
        return handler("tpacancel");
    }

    public SubcommandHandler tpaallHandler() {
        return handler("tpaall");
    }

    public SubcommandHandler tptoggleHandler() {
        return handler("tptoggle");
    }

    public SubcommandHandler tprHandler() {
        return handler("tpr");
    }

    public SubcommandHandler rtpHandler() {
        return handler("rtp");
    }

    public SubcommandHandler settprHandler() {
        return handler("settpr");
    }

    public SubcommandHandler backHandler() {
        return handler("back");
    }

    public SubcommandHandler topHandler() {
        return handler("top");
    }

    public SubcommandHandler bottomHandler() {
        return handler("bottom");
    }

    public SubcommandHandler jumpHandler() {
        return handler("jump");
    }

    public SubcommandHandler tpoHandler() {
        return handler("tpo");
    }

    public SubcommandHandler tphereHandler() {
        return handler("tphere");
    }

    public SubcommandHandler tpallHandler() {
        return handler("tpall");
    }

    public SubcommandHandler tpposHandler() {
        return handler("tppos");
    }

    private void registerHandlers() {
        register(new SpawnCommand(this, data));
        register(new SetSpawnCommand(this, data));
        register(new HomeCommand(this, data));
        register(new SetHomeCommand(this, data));
        register(new DelHomeCommand(this, data));
        register(new HomesCommand(this, data));
        register(new RenameHomeCommand(this, data));
        register(new WarpCommand(this, data));
        register(new SetWarpCommand(this, data));
        register(new DelWarpCommand(this, data));
        register(new WarpsCommand(this, data));
        register(new WarpInfoCommand(this, data));
        register(new RtpCommand(this, data));
        register(new SettprCommand(this, data));
        register(new BackCommand(this, data));
        register(new TopCommand(this, data));
        register(new BottomCommand(this, data));
        register(new JumpCommand(this, data));
        register(new TpCommand(this, data));
        register(new TphereCommand(this, data));
        register(new TpoCommand(this, data));
        register(new TpohereCommand(this, data));
        register(new TpofflineCommand(this, data));
        register(new TpposCommand(this, data));
        register(new TptoggleCommand(this, data));
        register(new TpaCommand(this, data));
        register(new TpahereCommand(this, data));
        register(new TpacceptCommand(this, data));
        register(new TpdenyCommand(this, data));
        register(new TpacancelCommand(this, data));
        register(new TpaAllCommand(this, data));
        register(new TpallCommand(this, data));
        register(new TpautoCommand(this, data));
        register(new WorldCommand(this, data));
        alias("tpr", "rtp");
    }

    public void teleport(Player player, Location destination, TranslationKey key, Object... values) {
        player.teleportAsync(destination).thenAccept(success -> {
            if (Boolean.TRUE.equals(success)) {
                send(player, key, values);
            }
        });
    }

    public boolean expired(ToolkitData.TpaRequest request) {
        return request == null || System.currentTimeMillis() - request.timestamp() > tpaTimeoutSeconds * 1000L;
    }

    public Collection<String> suggestOthers(CommandSourceStack source, String[] args) {
        return startingWith(onlinePlayers().stream()
                .filter(p -> !p.equals(source.getSender()))
                .map(Player::getName)
                .toList(), args, 0);
    }
}
