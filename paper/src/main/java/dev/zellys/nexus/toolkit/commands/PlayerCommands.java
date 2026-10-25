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
import dev.zellys.nexus.toolkit.commands.player.AfkCommand;
import dev.zellys.nexus.toolkit.commands.player.CompassCommand;
import dev.zellys.nexus.toolkit.commands.player.CustomTextCommand;
import dev.zellys.nexus.toolkit.commands.player.DepthCommand;
import dev.zellys.nexus.toolkit.commands.player.ExpCommand;
import dev.zellys.nexus.toolkit.commands.player.FeedCommand;
import dev.zellys.nexus.toolkit.commands.player.FlyCommand;
import dev.zellys.nexus.toolkit.commands.player.GamemodeCommand;
import dev.zellys.nexus.toolkit.commands.player.GetposCommand;
import dev.zellys.nexus.toolkit.commands.player.GmaCommand;
import dev.zellys.nexus.toolkit.commands.player.GmcCommand;
import dev.zellys.nexus.toolkit.commands.player.GmsCommand;
import dev.zellys.nexus.toolkit.commands.player.GmspCommand;
import dev.zellys.nexus.toolkit.commands.player.GodCommand;
import dev.zellys.nexus.toolkit.commands.player.HealCommand;
import dev.zellys.nexus.toolkit.commands.player.HelpCommand;
import dev.zellys.nexus.toolkit.commands.player.HelpopCommand;
import dev.zellys.nexus.toolkit.commands.player.IceCommand;
import dev.zellys.nexus.toolkit.commands.player.IgnoreCommand;
import dev.zellys.nexus.toolkit.commands.player.InfoCommand;
import dev.zellys.nexus.toolkit.commands.player.ListPlayersCommand;
import dev.zellys.nexus.toolkit.commands.player.MailCommand;
import dev.zellys.nexus.toolkit.commands.player.MeCommand;
import dev.zellys.nexus.toolkit.commands.player.MsgCommand;
import dev.zellys.nexus.toolkit.commands.player.MsgtoggleCommand;
import dev.zellys.nexus.toolkit.commands.player.NearCommand;
import dev.zellys.nexus.toolkit.commands.player.NicknameCommand;
import dev.zellys.nexus.toolkit.commands.player.PingCommand;
import dev.zellys.nexus.toolkit.commands.player.PlaytimeCommand;
import dev.zellys.nexus.toolkit.commands.player.PotionCommand;
import dev.zellys.nexus.toolkit.commands.player.PrankCommand;
import dev.zellys.nexus.toolkit.commands.player.PtimeCommand;
import dev.zellys.nexus.toolkit.commands.player.PweatherCommand;
import dev.zellys.nexus.toolkit.commands.player.RealnameCommand;
import dev.zellys.nexus.toolkit.commands.player.ReplyCommand;
import dev.zellys.nexus.toolkit.commands.player.RestCommand;
import dev.zellys.nexus.toolkit.commands.player.RtoggleCommand;
import dev.zellys.nexus.toolkit.commands.player.SeenCommand;
import dev.zellys.nexus.toolkit.commands.player.SocialspyCommand;
import dev.zellys.nexus.toolkit.commands.player.SpeedCommand;
import dev.zellys.nexus.toolkit.commands.player.SuicideCommand;
import java.util.List;
import java.util.Set;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class PlayerCommands extends DomainCommands {

    private static final int DEFAULT_NEAR_RADIUS = 100;
    private static final Set<String> OPEN = Set.of(
            "ping", "near", "msg", "reply", "msgtoggle", "realname", "suicide", "mail",
            "nick", "getpos", "seen", "helpop", "afk", "compass", "depth", "help", "info", "list", "playtime"
    );

    private final int nearRadius;

    public PlayerCommands(ZellysNexus plugin, ToolkitData data) {
        this(plugin, data, plugin != null ? plugin.translator() : new Translator("en"));
    }

    public PlayerCommands(ZellysNexus plugin, ToolkitData data, Translator translator) {
        this(plugin, data, translator, DEFAULT_NEAR_RADIUS);
    }

    public PlayerCommands(ZellysNexus plugin, ToolkitData data, Translator translator, int nearRadius) {
        super(plugin, data, translator, "player");
        this.nearRadius = nearRadius;
        registerHandlers();
        declarePermissions(OPEN);
    }

    @Override
    protected List<String> legacyNodes(String action) {
        return action.equals("socialspy") ? List.of("zn.toolkit.mod") : List.of();
    }

    public int nearRadius() {
        return nearRadius;
    }

    public SubcommandHandler healHandler() { return handler("heal"); }
    public SubcommandHandler feedHandler() { return handler("feed"); }
    public SubcommandHandler flyHandler() { return handler("fly"); }
    public SubcommandHandler godHandler() { return handler("god"); }
    public SubcommandHandler speedHandler() { return handler("speed"); }
    public SubcommandHandler pingHandler() { return handler("ping"); }
    public SubcommandHandler nearHandler() { return handler("near"); }
    public SubcommandHandler msgHandler() { return handler("msg"); }
    public SubcommandHandler replyHandler() { return handler("reply"); }
    public SubcommandHandler msgtoggleHandler() { return handler("msgtoggle"); }
    public SubcommandHandler socialspyHandler() { return handler("socialspy"); }
    public SubcommandHandler nickHandler() { return handler("nick"); }
    public SubcommandHandler realnameHandler() { return handler("realname"); }
    public SubcommandHandler suicideHandler() { return handler("suicide"); }
    public SubcommandHandler mailHandler() { return handler("mail"); }
    public SubcommandHandler prankHandler() { return handler("prank"); }

    public SubcommandHandler workbenchHandler() { return handler("workbench"); }
    public SubcommandHandler enderchestHandler() { return handler("enderchest"); }
    public SubcommandHandler hatHandler() { return handler("hat"); }

    private void registerHandlers() {
        register(new AfkCommand(this, data));
        register(new CompassCommand(this, data));
        register(new CustomTextCommand(this, data));
        register(new DepthCommand(this, data));
        register(new ExpCommand(this, data));
        register(new FeedCommand(this, data));
        register(new FlyCommand(this, data));
        register(new GamemodeCommand(this, data));
        register(new GmaCommand(this, data));
        register(new GmcCommand(this, data));
        register(new GmsCommand(this, data));
        register(new GmspCommand(this, data));
        register(new GetposCommand(this, data));
        register(new GodCommand(this, data));
        register(new HealCommand(this, data));
        register(new HelpCommand(this, data));
        register(new HelpopCommand(this, data));
        register(new IceCommand(this, data));
        register(new IgnoreCommand(this, data));
        register(new InfoCommand(this, data));
        register(new ListPlayersCommand(this, data));
        register(new MailCommand(this, data));
        register(new MeCommand(this, data));
        register(new MsgCommand(this, data));
        register(new MsgtoggleCommand(this, data));
        register(new NearCommand(this, data));
        register(new NicknameCommand(this, data));
        register(new PingCommand(this, data));
        register(new PlaytimeCommand(this, data));
        register(new PotionCommand(this, data));
        register(new PrankCommand(this, data));
        register(new PtimeCommand(this, data));
        register(new PweatherCommand(this, data));
        register(new RealnameCommand(this, data));
        register(new ReplyCommand(this, data));
        register(new RestCommand(this, data));
        register(new RtoggleCommand(this, data));
        register(new SeenCommand(this, data));
        register(new SocialspyCommand(this, data));
        register(new SpeedCommand(this, data));
        register(new SuicideCommand(this, data));
        alias("r", "reply");
        alias("gm", "gamemode");
    }

    public void notifyToggle(CommandSender sender, Player target, TranslationKey key) {
        send(target, key);
        if (!sender.equals(target)) {
            send(sender, key);
        }
    }
}
