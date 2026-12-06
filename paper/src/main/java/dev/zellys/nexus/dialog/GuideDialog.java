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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.guide.GuideService;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Dialog delivery of the player guide: an index of topics, then one screen per topic. */
public final class GuideDialog {
    private GuideDialog() {}

    public static void show(ZellysNexus plugin, GuideService guide, Player player, String topic) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Component title = Component.text(guide.t("title"), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<String> topics = guide.topics();
        List<DialogBodyEntry> body = new ArrayList<>();
        List<DialogButton> actions = new ArrayList<>();
        DialogButton exit;
        if (topic == null) {
            body.add(DialogChrome.icon(Material.WRITTEN_BOOK, guide.t("index_hint")));
            for (String id : topics) {
                actions.add(new DialogButton(id, Component.text(guide.title(id), NexusDialogStyles.SOFT_BLUE),
                        Component.text(guide.t("open_topic"), NexusDialogStyles.DARK_GRAY), p -> show(plugin, guide, p, id)));
            }
            exit = DialogNavigation.backButton(plugin, DialogOrigin.NONE, bridge::closeDialog);
        } else {
            int at = topics.indexOf(topic);
            body.add(DialogBodyEntry.text(Component.text(guide.title(topic), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD)));
            body.add(DialogBodyEntry.text(Component.text(guide.text(topic), NexusDialogStyles.SOFT_GRAY)));
            String command = guide.tryCommand(topic);
            if (command != null) {
                actions.add(new DialogButton("try", Component.text(guide.t("try"), NexusDialogStyles.PASTEL_MINT),
                        Component.text("/" + command, NexusDialogStyles.DARK_GRAY), p -> {
                            bridge.closeDialog(p);
                            p.performCommand(command);
                        }));
            }
            String url = guide.wikiUrl(topic);
            if (url != null && guide.wikiButtons()) {
                actions.add(DialogButton.link("wiki", Component.text(guide.t("wiki"), NexusDialogStyles.PASTEL_GOLD),
                        Component.text(guide.t("wiki_tip"), NexusDialogStyles.DARK_GRAY), url,
                        p -> p.sendMessage(dev.zellys.nexus.text.Messages.prefixed(Component.text(guide.t("wiki") + ": ", NexusDialogStyles.SOFT_GRAY)
                                .append(Component.text(url, NexusDialogStyles.SOFT_BLUE)
                                        .clickEvent(net.kyori.adventure.text.event.ClickEvent.openUrl(url)))))));
            }
            if (at > 0) {
                String prev = topics.get(at - 1);
                actions.add(new DialogButton("prev", Component.text(guide.t("prev"), NexusDialogStyles.SOFT_BLUE), null,
                        p -> show(plugin, guide, p, prev)));
            }
            if (at >= 0 && at < topics.size() - 1) {
                String next = topics.get(at + 1);
                actions.add(new DialogButton("next", Component.text(guide.t("next"), NexusDialogStyles.SOFT_BLUE), null,
                        p -> show(plugin, guide, p, next)));
            }
            exit = new DialogButton("index", Component.text(guide.t("index"), NexusDialogStyles.SOFT_GRAY), null,
                    p -> show(plugin, guide, p, null));
        }
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
