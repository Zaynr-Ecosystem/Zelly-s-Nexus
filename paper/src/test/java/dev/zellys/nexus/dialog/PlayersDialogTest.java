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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.dialog.PlayersDialog.Action;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlayersDialogTest {
    @Test
    void staffSeesEveryActionWithOneInfoButtonAndDestructiveOnesLast() {
        List<Action> actions = PlayersDialog.actions(a -> true, false);
        assertEquals(List.of(Action.MSG, Action.TPA, Action.INFO, Action.INVITE, Action.TP, Action.INVENTORY,
                Action.MUTE, Action.KICK, Action.BAN), actions);
        assertEquals(List.of("kick_remove", "ban_remove"),
                actions.stream().map(a -> a.id).filter(DialogChrome::isDanger).toList());
    }

    @Test
    void aPlayerOnlyGetsWhatTheirPermissionsAllow() {
        List<Action> actions = PlayersDialog.actions(a -> List.of("msg", "tpa", "seen", "invite").contains(a.node), false);
        assertEquals(List.of(Action.MSG, Action.TPA, Action.SEEN, Action.INVITE), actions);
    }

    @Test
    void aMutedTargetOffersUnmute() {
        List<Action> actions = PlayersDialog.actions(a -> true, true);
        assertTrue(actions.contains(Action.UNMUTE) && !actions.contains(Action.MUTE));
    }

    @Test
    void reasonCannotStartASecondCommand() {
        assertEquals("zn ban Steve 7d grief op me", PlayersDialog.command(Action.BAN, "Steve", "7d", "grief\n/op me"));
        assertEquals("zn toolkit kick Steve", PlayersDialog.command(Action.KICK, "Steve", "", " "));
    }
}
