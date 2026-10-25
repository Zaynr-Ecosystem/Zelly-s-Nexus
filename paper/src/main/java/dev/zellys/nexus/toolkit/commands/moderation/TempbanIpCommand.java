/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;

public final class TempbanIpCommand extends ModerationCommand {

    public TempbanIpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tempbanip");
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "tempbanip <ip|player> <minutes> [reason]");
            return;
        }
        BanService service = banService(source);
        if (service == null) {
            return;
        }
        String target = args[0];
        int minutes = 60;
        try {
            minutes = Integer.parseInt(args[1]);
        } catch (NumberFormatException ignored) {
        }
        String reason = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "Temporary IP Ban";
        service.tempbanIp(target, Duration.ofMinutes(minutes), minutes + "m", reason, source.getSender());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
