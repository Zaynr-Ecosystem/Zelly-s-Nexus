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
package dev.zellys.nexus.command;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class RootAliasCommand implements BasicCommand {

    private final SubcommandHandler handler;
    private final LoginGate gate;
    private Translator translator;
    private final BooleanSupplier activeSupplier;
    private final String moduleName;

    public RootAliasCommand(SubcommandHandler handler, Translator translator, LoginGate gate) {
        this(handler, translator, gate, () -> true, null);
    }

    public RootAliasCommand(SubcommandHandler handler, Translator translator, LoginGate gate, BooleanSupplier activeSupplier, String moduleName) {
        this.handler = Objects.requireNonNull(handler, "handler must not be null");
        this.translator = Objects.requireNonNull(translator, "translator must not be null");
        this.gate = Objects.requireNonNull(gate, "gate must not be null");
        this.activeSupplier = activeSupplier != null ? activeSupplier : () -> true;
        this.moduleName = moduleName;
    }

    public void updateTranslator(Translator translator) {
        this.translator = Objects.requireNonNull(translator, "translator must not be null");
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!activeSupplier.getAsBoolean()) {
            String mod = moduleName != null ? moduleName : "module";
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_MODULE_DISABLED, mod));
            return;
        }
        if (!handler.openBeforeLogin() && gate.blocks(source.getSender())) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.AUTH_NEED_LOGIN));
            return;
        }
        if (!handler.canUse(source.getSender())) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
            return;
        }

        if (!handler.allowConsole() && !(source.getSender() instanceof Player)) {
            source.getSender().sendMessage(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY));
            return;
        }

        handler.execute(source, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!activeSupplier.getAsBoolean()) {
            return List.of();
        }
        if (!handler.openBeforeLogin() && gate.blocks(source.getSender())) {
            return List.of();
        }
        Collection<String> suggestions = handler.suggest(source, args);
        return suggestions != null ? suggestions : List.of();
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return activeSupplier.getAsBoolean() && handler.canUse(sender);
    }

    @Override
    public String permission() {
        return handler.permission();
    }

    public SubcommandHandler handler() {
        return handler;
    }
}
