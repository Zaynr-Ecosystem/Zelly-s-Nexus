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
package dev.zellys.nexus.toolkit.commands;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.player.AfkCommand;
import dev.zellys.nexus.toolkit.commands.player.CompassCommand;
import dev.zellys.nexus.toolkit.commands.player.DepthCommand;
import dev.zellys.nexus.toolkit.commands.player.ExpCommand;
import dev.zellys.nexus.toolkit.commands.player.FeedCommand;
import dev.zellys.nexus.toolkit.commands.player.FlyCommand;
import dev.zellys.nexus.toolkit.commands.player.GamemodeCommand;
import dev.zellys.nexus.toolkit.commands.player.GetposCommand;
import dev.zellys.nexus.toolkit.commands.player.GodCommand;
import dev.zellys.nexus.toolkit.commands.player.HealCommand;
import dev.zellys.nexus.toolkit.commands.player.HelpopCommand;
import dev.zellys.nexus.toolkit.commands.player.IgnoreCommand;
import dev.zellys.nexus.toolkit.commands.player.MailCommand;
import dev.zellys.nexus.toolkit.commands.player.MsgCommand;
import dev.zellys.nexus.toolkit.commands.player.MsgtoggleCommand;
import dev.zellys.nexus.toolkit.commands.player.NearCommand;
import dev.zellys.nexus.toolkit.commands.player.NicknameCommand;
import dev.zellys.nexus.toolkit.commands.player.PingCommand;
import dev.zellys.nexus.toolkit.commands.player.PlaytimeCommand;
import dev.zellys.nexus.toolkit.commands.player.PrankCommand;
import dev.zellys.nexus.toolkit.commands.player.PtimeCommand;
import dev.zellys.nexus.toolkit.commands.player.PweatherCommand;
import dev.zellys.nexus.toolkit.commands.player.RealnameCommand;
import dev.zellys.nexus.toolkit.commands.player.ReplyCommand;
import dev.zellys.nexus.toolkit.commands.player.SeenCommand;
import dev.zellys.nexus.toolkit.commands.player.SocialspyCommand;
import dev.zellys.nexus.toolkit.commands.player.SpeedCommand;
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

    private volatile int nearRadius;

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

    public void update(int nearRadius) {
        this.nearRadius = nearRadius;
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
        register(new DepthCommand(this, data));
        register(new ExpCommand(this, data));
        register(new FeedCommand(this, data));
        register(new FlyCommand(this, data));
        register(new GamemodeCommand(this, data));
        register(new GetposCommand(this, data));
        register(new GodCommand(this, data));
        register(new HealCommand(this, data));
        register(new HelpopCommand(this, data));
        register(new IgnoreCommand(this, data));
        register(new MailCommand(this, data));
        register(new MsgCommand(this, data));
        register(new MsgtoggleCommand(this, data));
        register(new NearCommand(this, data));
        register(new NicknameCommand(this, data));
        register(new PingCommand(this, data));
        register(new PlaytimeCommand(this, data));
        register(new PrankCommand(this, data));
        register(new PtimeCommand(this, data));
        register(new PweatherCommand(this, data));
        register(new RealnameCommand(this, data));
        register(new ReplyCommand(this, data));
        register(new SeenCommand(this, data));
        register(new SocialspyCommand(this, data));
        register(new SpeedCommand(this, data));
    }

    public void notifyToggle(CommandSender sender, Player target, TranslationKey key) {
        send(target, key);
        if (!sender.equals(target)) {
            send(sender, key);
        }
    }
}
