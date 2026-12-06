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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.boot.SetupNotice;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.ModulesDialog;
import dev.zellys.nexus.setup.ModulesOverview;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /zn modules: every module by group with its state and purpose; a screen for players, chat lines for the console. */
public final class ModulesCommand implements SubcommandHandler {
    public static final String PERMISSION = "zn.modules";
    private final ZellysNexus plugin;

    public ModulesCommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (sender instanceof Player player && plugin.dialogs().useDialogs()) {
            ModulesDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
        } else {
            send(sender, plugin.translator(), plugin.config()::isModuleEnabled, sender.hasPermission("zn.admin"));
        }
        if (sender.hasPermission("zn.admin")) {
            SetupNotice.markSeen(plugin);
        }
    }

    /** The chat form of the overview: a header, then each group with one line per module. */
    public static void send(CommandSender to, Translator t, java.util.function.Predicate<String> enabled, boolean admin) {
        List<ModulesOverview.Section> sections = ModulesOverview.sections(t, enabled);
        Messages.send(to, t, TranslationKey.MODULES_HEADER, ModulesOverview.on(sections), ModulesOverview.total(sections));
        for (ModulesOverview.Section section : sections) {
            Messages.send(to, t, TranslationKey.MODULES_GROUP, t.get(section.group().title()));
            for (ModulesOverview.Row row : section.rows()) {
                Messages.send(to, t, TranslationKey.MODULES_LINE, row.title(),
                        t.get(row.on() ? TranslationKey.STATUS_ON : TranslationKey.STATUS_OFF), row.description());
            }
        }
        Messages.send(to, t, admin ? TranslationKey.MODULES_FOOTER_ADMIN : TranslationKey.MODULES_FOOTER_PLAYER);
    }
}
