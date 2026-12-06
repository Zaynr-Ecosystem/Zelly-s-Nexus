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
package dev.zellys.nexus.clans;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.zellys.nexus.integration.NexusPlaceholders;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ClanPlaceholdersTest {
    @Test
    void clanValuesForOwnerMemberAndNoClan() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        ClanService.Clan clan = new ClanService.Clan("Lobos", owner.toString());
        clan.members.add(owner.toString());
        clan.members.add(member.toString());
        clan.memberRanks.put(member.toString(), "guard");

        assertEquals("Lobos", NexusPlaceholders.clanValue(clan, member, "clan"));
        assertEquals("2", NexusPlaceholders.clanValue(clan, member, "clan_members"));
        assertEquals("guard", NexusPlaceholders.clanValue(clan, member, "clan_rank"));
        assertEquals("owner", NexusPlaceholders.clanValue(clan, owner, "clan_rank"));
        assertEquals("true", NexusPlaceholders.clanValue(clan, owner, "clan_owner"));
        assertEquals("", NexusPlaceholders.clanValue(null, member, "clan"));
        assertEquals("0", NexusPlaceholders.clanValue(null, member, "clan_members"));
    }
}
