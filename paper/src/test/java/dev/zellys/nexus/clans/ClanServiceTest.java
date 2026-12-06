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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.clans.ClanService.ClanResult;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.config.NexusConfig;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public final class ClanServiceTest {
    private ClanService service;

    @BeforeEach
    void setup(@TempDir Path dir) {
        service = new ClanService(new YamlStore(dir.resolve("clans.yml")));
    }

    @Test
    void createInviteAcceptKickLeaveDisband() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        assertEquals(ClanResult.BAD_NAME, service.create(owner, "ab"));
        assertEquals(ClanResult.OK, service.create(owner, "Snowflakes"));
        assertEquals(ClanResult.EXISTS, service.create(UUID.randomUUID(), "Snowflakes"));
        assertEquals(ClanResult.ALREADY, service.create(owner, "Other"));
        assertEquals(ClanResult.SELF, service.invite(owner, owner));
        assertNull(service.pendingInvite(member));
        assertEquals(ClanResult.OK, service.invite(owner, member));
        assertEquals("Snowflakes", service.pendingInvite(member));
        assertEquals(ClanResult.OK, service.accept(member));
        assertNull(service.pendingInvite(member));
        assertNotNull(service.clanOf(member));
        assertEquals(ClanResult.OK, service.kick(owner, member));
        assertNull(service.clanOf(member));
        assertEquals(ClanResult.OWNER_LEAVE, service.leave(owner));
        assertEquals(ClanResult.OK, service.disband(owner));
        assertNull(service.clanOf(owner));
    }

    @Test
    void defaultNameLengthMatchesConfigDefault() {
        String longest = "A".repeat(NexusConfig.ClanSettings.DEFAULT_MAX_NAME_LENGTH);
        assertEquals(ClanResult.BAD_NAME, service.create(UUID.randomUUID(), longest + "B"));
        assertEquals(ClanResult.OK, service.create(UUID.randomUUID(), longest));
    }

    @Test
    void allyRivalAndFriendlyFire() {
        UUID blue = UUID.randomUUID();
        UUID red = UUID.randomUUID();
        service.create(blue, "Blue");
        service.create(red, "Red");
        assertEquals(ClanResult.OK, service.ally(blue, "Red"));
        assertTrue(service.areFriendly(blue, red));
        assertEquals(ClanResult.OK, service.rival(blue, "Red"));
        assertFalse(service.areFriendly(blue, red));
        assertEquals(ClanResult.OK, service.unally(blue, "Red"));
        assertEquals(ClanResult.OK, service.unrival(blue, "Red"));
        service.setGlobalFf(true);
        assertTrue(service.globalFf());
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        service.create(a, "Alpha");
        service.invite(a, b);
        service.accept(b);
        assertFalse(service.areFriendly(a, b));
        service.setGlobalFf(false);
        assertTrue(service.areFriendly(a, b));

        UUID lone1 = UUID.randomUUID();
        UUID lone2 = UUID.randomUUID();
        service.setPersonalFf(lone1, false);
        assertFalse(service.areFriendly(lone1, lone2));

        UUID green = UUID.randomUUID();
        service.create(green, "Green");
        service.ally(blue, "Green");
        assertTrue(service.clanOf(blue).allies.contains("Green"));
        service.disband(green);
        assertFalse(service.clanOf(blue).allies.contains("Green"));
    }

    @Test
    void creationCostIsChargedThroughTheEconomyOnlyWhenAClanIsCreated(@TempDir Path dir) {
        var economy = new dev.zellys.nexus.economy.EconomyService(dir.resolve("money.yml"),
                dev.zellys.nexus.economy.EconomyService.Settings.defaults());
        UUID owner = UUID.randomUUID();
        economy.createAccount(owner, "Owner");
        economy.set(owner, new java.math.BigDecimal("150"));
        service.update(new NexusConfig.ClanSettings(120L, 16, false, 3, 6, 10, 100, 3, 3, 5));
        service.setEconomy(() -> economy);

        assertEquals(ClanResult.BAD_NAME, service.create(owner, "a"));
        assertEquals(0, new java.math.BigDecimal("150").compareTo(economy.balance(owner)));
        assertEquals(ClanResult.OK, service.create(owner, "Paid"));
        assertEquals(0, new java.math.BigDecimal("50").compareTo(economy.balance(owner)));
        assertEquals(ClanResult.OK, service.disband(owner));
        assertEquals(ClanResult.CANNOT_AFFORD, service.create(owner, "Paid"));
        assertNull(service.clanOf(owner));

        service.setEconomy(() -> null);
        assertEquals(ClanResult.OK, service.create(owner, "Free"), "no economy module: creating is free");
    }

    @Test
    void ranksMuteAndProfile() {
        UUID owner = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        service.create(owner, "North");
        service.invite(owner, member);
        service.accept(member);
        assertEquals(ClanResult.RANK_CREATED, service.createRank(owner, "Elder"));
        assertEquals(ClanResult.RANK_SET, service.setRank(owner, member, "Elder"));
        assertTrue(service.listRanks(member).contains("Elder"));
        assertEquals(ClanResult.SELF, service.muteMember(owner, owner));
        assertEquals(ClanResult.NOT_MUTED, service.unmuteMember(owner, member));
        assertEquals(ClanResult.MEMBER_MUTED, service.muteMember(owner, member));
        assertTrue(service.isMuted(member));
        assertEquals(ClanResult.NOT_LEADER, service.unmuteMember(member, member));
        assertEquals(ClanResult.MEMBER_UNMUTED, service.unmuteMember(owner, member));
        assertFalse(service.isMuted(member));
        assertEquals(ClanResult.DESC_SET, service.setDescription(owner, "Cold and proud"));
        assertEquals(ClanResult.VERIFIED, service.verify("North"));
        assertEquals(ClanResult.RENAMED, service.rename(owner, "South"));
        assertNotNull(service.getRoster("South"));
        assertNotNull(service.lookupPlayer(member));
        service.recordKill(member, UUID.randomUUID());
        assertFalse(service.getStats("South").isEmpty());
        service.setTranslator(new dev.zellys.nexus.common.translation.Translator("es"));
        assertTrue(service.getStats("South").contains("Asesinatos"));
        assertFalse(service.getKills(member).isEmpty());
        assertNotNull(service.getMostKilled(member));
        assertEquals(ClanResult.BB_POSTED, service.postBulletin(member, "Hello"));
        assertFalse(service.getBulletins(member).isEmpty());
        assertFalse(service.listClans().isEmpty());
        assertEquals(ClanResult.BANNED, service.banPlayer(member));
        assertEquals(ClanResult.UNBANNED, service.unbanPlayer(member));
        assertEquals(ClanResult.RANK_DELETED, service.deleteRank(owner, "Elder"));
    }

    @Test
    void concurrentCreatesKeepEveryClan() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) {
            int thread = t;
            pool.submit(() -> {
                for (int i = 0; i < 25; i++) {
                    service.create(UUID.randomUUID(), "Clan" + thread + "x" + i);
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS));
        assertEquals(200, service.listClans().size());
    }

    @Test
    void enforcesConfiguredMinNameMaxMembersMaxAlliesAndMaxRivals(@TempDir Path dir) {
        ClanService custom = new ClanService(new YamlStore(dir.resolve("custom-clans.yml")));
        custom.update(new NexusConfig.ClanSettings(120L, 6, false, 2, 4, 2, 25, 4, 1, 2));

        UUID owner = UUID.randomUUID();
        assertEquals(ClanResult.BAD_NAME, custom.create(owner, "a"));
        assertEquals(ClanResult.BAD_NAME, custom.create(owner, "TooLongName"));
        assertEquals(ClanResult.OK, custom.create(owner, "Ab"));
        assertEquals(ClanResult.BAD_NAME, custom.rename(owner, "x"));
        assertEquals(ClanResult.BAD_NAME, custom.rename(owner, "Seven77"));
        assertEquals(ClanResult.RENAMED, custom.rename(owner, "Xy"));

        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();
        assertEquals(ClanResult.OK, custom.invite(owner, member1));
        assertEquals(ClanResult.OK, custom.invite(owner, member2));
        assertEquals(ClanResult.OK, custom.accept(member1));
        assertEquals(ClanResult.LIMIT_REACHED, custom.accept(member2));
        assertEquals(ClanResult.LIMIT_REACHED, custom.invite(owner, UUID.randomUUID()));

        UUID other1 = UUID.randomUUID();
        UUID other2 = UUID.randomUUID();
        UUID other3 = UUID.randomUUID();
        custom.create(other1, "One");
        custom.create(other2, "Two");
        custom.create(other3, "Three");

        assertEquals(ClanResult.OK, custom.ally(owner, "One"));
        assertEquals(ClanResult.LIMIT_REACHED, custom.ally(owner, "Two"));

        assertEquals(ClanResult.OK, custom.rival(owner, "Two"));
        assertEquals(ClanResult.OK, custom.rival(owner, "Three"));
        assertEquals(ClanResult.LIMIT_REACHED, custom.rival(owner, "One"));

        assertEquals(2, custom.minNameLength());
        assertEquals(4, custom.maxTagLength());
        assertEquals(2, custom.maxMembers());
        assertEquals(25, custom.creationCost());
        assertEquals(4, custom.homeWarmupSeconds());
        assertEquals(1, custom.maxAllies());
        assertEquals(2, custom.maxRivals());
    }
}
