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

import dev.zellys.nexus.ban.BanDurations;
import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.ban.SuspendDialog;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SuspendCommand extends ModerationCommand {

    public SuspendCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "suspend");
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "suspend <player> [duration] [reason]");
            return;
        }
        BanService service = banService(source);
        if (service == null) {
            return;
        }
        CommandSender sender = source.getSender();
        String target = args[0];
        String durationText = service.settings().defaultSuspendDuration();
        Duration duration = null;
        boolean hasDuration = false;
        int reasonIndex = 1;
        if (args.length > 1) {
            String candidate = args[1];
            if (BanDurations.matches(candidate)) {
                try {
                    duration = BanDurations.parse(candidate);
                } catch (IllegalArgumentException e) {
                    domain.send(sender, TranslationKey.TOOLKIT_INVALID_DURATION, candidate);
                    return;
                }
                durationText = candidate;
                hasDuration = true;
                reasonIndex = 2;
            } else if (!candidate.isEmpty() && Character.isDigit(candidate.charAt(0))) {
                domain.send(sender, TranslationKey.TOOLKIT_INVALID_DURATION, candidate);
                return;
            }
        }
        if (!hasDuration) {
            duration = service.defaultSuspend();
        }
        String reason = args.length > reasonIndex ? String.join(" ", Arrays.copyOfRange(args, reasonIndex, args.length)) : "";
        if (reason.isBlank() && domain.plugin() != null && sender instanceof Player staff
                && SuspendDialog.show(domain.plugin(), staff, target, duration, durationText)) {
            return;
        }
        service.suspend(target, duration, durationText, reason.isBlank() ? "Suspended by an operator" : reason, sender);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 2) {
            return List.of("30m", "1h", "1d", "7d", "30d", "perm");
        }
        if (args.length > 2) {
            return List.of();
        }
        return domain.playerNames(args, 0);
    }
}
