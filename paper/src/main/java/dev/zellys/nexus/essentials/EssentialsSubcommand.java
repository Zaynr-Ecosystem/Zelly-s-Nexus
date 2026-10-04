/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.essentials;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.essentials.commands.DomainCommands;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class EssentialsSubcommand implements BasicCommand {
    private final ZellysNexus plugin;
    private final EssentialsData data;
    private final List<DomainCommands> domains;

    public EssentialsSubcommand(ZellysNexus plugin, EssentialsData data, List<DomainCommands> domains) {
        this.plugin = plugin;
        this.data = data;
        this.domains = List.copyOf(domains);
    }

    public List<DomainCommands> domains() {
        return domains;
    }

    public DomainCommands domainOf(String action) {
        for (DomainCommands domain : domains) {
            if (domain.handler(action) != null) {
                return domain;
            }
        }
        return null;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (source.getSender() instanceof Player player && plugin != null && plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                UtilitiesMenu.showMain(plugin.translator(), this, data, player);
                return;
            }
            source.getSender().sendMessage(Messages.of(domains.getFirst().translator(), TranslationKey.ESS_USAGE));
            return;
        }
        DomainCommands domain = domainOf(args[0]);
        if (domain == null) {
            source.getSender().sendMessage(Messages.of(domains.getFirst().translator(), TranslationKey.CMD_UNKNOWN_SUB, args[0].toLowerCase()));
            return;
        }
        domain.execute(source, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domains.stream().flatMap(domain -> domain.suggest(source, args).stream()).sorted().toList();
        }
        DomainCommands domain = domainOf(args[0]);
        return domain != null ? domain.suggest(source, args) : List.of();
    }
}
