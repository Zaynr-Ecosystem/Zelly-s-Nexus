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

package dev.zellys.nexus.network;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.boot.NetworkTable;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** Prints which outgoing calls are on: the boot block table (see {@link #rows}), and {@code /zn data network}. */
public final class NetworkReport {
    private NetworkReport() {
    }

    /** One plain line per call, for the console at boot and for chat. */
    public static @NotNull List<String> lines(@NotNull ZellysNexus plugin) {
        Translator t = plugin.translator();
        List<String> lines = new ArrayList<>();
        for (NetworkCall call : NetworkCall.values()) {
            boolean on = call.enabled(plugin);
            lines.add(String.format(t.get(TranslationKey.NETWORK_LINE),
                    t.getRaw("network.call." + call.id() + ".name"), call.host(),
                    t.get(on ? TranslationKey.NETWORK_ON : TranslationKey.NETWORK_OFF),
                    t.getRaw("network.call." + call.id() + ".sends"), call.configKey()));
        }
        return lines;
    }

    /** The calls as table rows for the ecosystem boot block. */
    public static @NotNull List<NetworkTable.Row> rows(@NotNull ZellysNexus plugin) {
        Translator t = plugin.translator();
        List<NetworkTable.Row> rows = new ArrayList<>();
        for (NetworkCall call : NetworkCall.values()) {
            rows.add(new NetworkTable.Row("Nexus", t.getRaw("network.call." + call.id() + ".name"), call.host(),
                    call.enabled(plugin) ? NetworkTable.ON : NetworkTable.OFF,
                    t.getRaw("network.call." + call.id() + ".sends"), call.configKey()));
        }
        return rows;
    }

    public static void send(@NotNull ZellysNexus plugin, @NotNull CommandSender to) {
        Translator t = plugin.translator();
        Messages.send(to, t, TranslationKey.NETWORK_HEADER);
        lines(plugin).forEach(line -> to.sendMessage(Messages.raw(line, dev.zellys.nexus.common.translation.Tone.INFO)));
        Messages.send(to, t, TranslationKey.NETWORK_FOOTER);
    }
}
