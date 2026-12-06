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
package dev.zellys.nexus.kits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.kits.KitClaim.Verdict;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.kits.EditKitCommand;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class KitBuilderRulesTest {
    private static final long NOW = 10_000L;

    @Test
    void freeKitWithNoHistoryIsClaimable() {
        assertEquals(Verdict.OK, KitClaim.check(0, KitRules.NONE, null, NOW, false, true));
    }

    @Test
    void cooldownBlocksUntilItEnds() {
        assertEquals(Verdict.COOLDOWN, KitClaim.check(60, KitRules.NONE, NOW - 10, NOW, false, true));
        assertEquals(50, KitClaim.cooldownLeft(60, NOW - 10, NOW));
        assertEquals(Verdict.OK, KitClaim.check(60, KitRules.NONE, NOW - 60, NOW, false, true));
    }

    @Test
    void oneTimeKitCannotBeClaimedTwiceEvenWithoutCooldown() {
        KitRules once = new KitRules(0, true, false);
        assertEquals(Verdict.OK, KitClaim.check(0, once, null, NOW, false, true));
        assertEquals(Verdict.ONE_TIME_USED, KitClaim.check(0, once, 1L, NOW, false, true));
    }

    @Test
    void paidKitNeedsFunds() {
        KitRules paid = new KitRules(25, false, false);
        assertEquals(Verdict.NO_FUNDS, KitClaim.check(0, paid, null, NOW, false, false));
        assertEquals(Verdict.OK, KitClaim.check(0, paid, null, NOW, false, true));
    }

    @Test
    void adminsIgnoreEveryRule() {
        KitRules strict = new KitRules(25, true, true);
        assertEquals(Verdict.OK, KitClaim.check(3600, strict, NOW - 1, NOW, true, false));
    }

    @Test
    void rulesSurviveStorageAndBadValuesAreClamped() {
        KitRules rules = new KitRules(12.5, true, true);
        assertEquals(rules, KitRules.decode(rules.encode()));
        assertEquals(KitRules.NONE, KitRules.decode(null));
        assertEquals(0.0, new KitRules(-5, false, false).price());
        assertEquals(0.0, new KitRules(Double.NaN, false, false).price());
        assertEquals(KitRules.MAX_PRICE, new KitRules(1e30, false, false).price());
        assertTrue(rules.paid());
        assertFalse(KitRules.NONE.paid());
    }

    @Test
    void kitNamesAreCommandSafe() {
        assertTrue(KitDraft.validName("pvp_start-2"));
        assertFalse(KitDraft.validName(""));
        assertFalse(KitDraft.validName("has space"));
        assertFalse(KitDraft.validName("x".repeat(KitDraft.MAX_NAME + 1)));
        assertFalse(KitDraft.validName(null));
    }

    @Test
    void editingKeepsClaimHistoryUnlessRenamed() {
        var history = new ConcurrentHashMap<java.util.UUID, Long>();
        history.put(java.util.UUID.randomUUID(), 5L);
        ToolkitData.Kit kit = new ToolkitData.Kit("Starter", 60, new ItemStack[0], history, new KitRules(1, false, false));
        KitDraft draft = KitDraft.of(kit);
        draft.cooldownSeconds(120);
        assertEquals(history, draft.build(kit).lastUsed());
        assertEquals(120, draft.build(kit).cooldownSeconds());
        draft.name("Other");
        assertTrue(draft.renamed());
        assertTrue(draft.build(kit).lastUsed().isEmpty());
        draft.cooldownSeconds(-4);
        assertEquals(0, draft.cooldownSeconds());
    }

    @Test
    void gearNamesMatchRealMaterials() {
        for (String tier : KitGear.ARMOUR_TIERS) {
            KitGear.armourSet(tier).forEach(name -> assertTrue(org.bukkit.Material.matchMaterial(name) != null, name));
        }
        for (String tier : KitGear.TOOL_TIERS) {
            KitGear.toolSet(tier).forEach(name -> assertTrue(org.bukkit.Material.matchMaterial(name) != null, name));
            assertTrue(org.bukkit.Material.matchMaterial(KitGear.sword(tier)) != null);
        }
        KitGear.FOODS.forEach(name -> assertTrue(org.bukkit.Material.matchMaterial(name) != null, name));
        assertTrue(KitGear.isArmour("DIAMOND_BOOTS"));
        assertFalse(KitGear.isArmour("DIAMOND_SWORD"));
        assertEquals(0xFF8800, KitGear.parseRgb("#ff8800"));
        assertEquals(-1, KitGear.parseRgb("orange"));
        assertEquals(-1, KitGear.parseRgb(null));
    }

    @Test
    void quickEnchantSetsFitTheItem() {
        assertEquals(List.of("sharpness", "unbreaking", "mending"),
            List.copyOf(KitEnchantSets.forMaterial("DIAMOND_SWORD", true).keySet()));
        assertTrue(KitEnchantSets.forMaterial("DIAMOND_SWORD", false).containsKey("looting"));
        assertTrue(KitEnchantSets.forMaterial("NETHERITE_BOOTS", false).containsKey("feather_falling"));
        assertFalse(KitEnchantSets.forMaterial("NETHERITE_CHESTPLATE", false).containsKey("respiration"));
        assertTrue(KitEnchantSets.forMaterial("APPLE", false).isEmpty());
        assertEquals(KitEnchantSets.MAX, KitEnchantSets.forMaterial("BOW", true).get("power"));
        assertFalse(KitEnchantSets.forMaterial("BOW", true).containsKey("mending"), "bow keeps infinity-compatible set");
    }

    @Test
    void numbersTypedInDialogsAreParsedStrictly() {
        assertEquals(30, KitInput.seconds(" 30 "));
        assertEquals(-1, KitInput.seconds("abc"));
        assertEquals(2.5, KitInput.price("2,5"));
        assertEquals(-1.0, KitInput.price("NaN"));
        assertEquals(-1.0, KitInput.price("Infinity"));
        assertTrue(KitInput.bool("Sí"));
        assertFalse(KitInput.bool("nope"));
    }

    @Test
    void ruleCommandChangesOneRuleAndIgnoresBadNumbers() {
        ToolkitData.Kit kit = new ToolkitData.Kit("a", 60, new ItemStack[0], new ConcurrentHashMap<>(), new KitRules(5, false, false));
        assertEquals(10.0, EditKitCommand.withRule(kit, "price", "10").rules().price());
        assertEquals(5.0, EditKitCommand.withRule(kit, "price", "free").rules().price());
        assertEquals(15, EditKitCommand.withRule(kit, "cooldown", "15").cooldownSeconds());
        assertTrue(EditKitCommand.withRule(kit, "onetime", "true").rules().oneTime());
        assertTrue(EditKitCommand.withRule(kit, "firstjoin", "on").rules().firstJoin());
    }

    @Test
    void everyKitUiTextExistsInEnglishAndSpanish() {
        for (String lang : List.of("en", "es")) {
            Translator t = new Translator(lang);
            for (dev.zellys.nexus.common.translation.TranslationKey key : dev.zellys.nexus.common.translation.TranslationKey.values()) {
                if (key.key().startsWith("toolkit.kit_")) {
                    assertFalse(t.getRaw(key.key()).equals(key.key()), lang + " " + key.key());
                }
            }
            for (String id : KitPresets.ids()) {
                assertFalse(t.getRaw("toolkit.kit_ui_preset_" + id).startsWith("toolkit."), lang + " preset " + id);
            }
            for (String tier : Map.of("a", "leather").values()) {
                assertFalse(t.getRaw("toolkit.kit_ui_tier_" + tier).startsWith("toolkit."), lang + " " + tier);
            }
        }
    }
}
