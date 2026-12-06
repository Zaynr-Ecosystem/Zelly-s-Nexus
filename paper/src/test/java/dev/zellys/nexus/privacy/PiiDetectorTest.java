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
package dev.zellys.nexus.privacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.privacy.PiiDetector.Kind;
import dev.zellys.nexus.privacy.PiiDetector.Options;
import dev.zellys.nexus.privacy.PiiDetector.Result;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PiiDetectorTest {
    private static Result scan(String text) {
        return PiiDetector.scan(text, Options.ALL);
    }

    @Test
    void findsPlainAndObfuscatedEmails() {
        for (String text : List.of("write me at bob@example.com ok", "bob (at) example (dot) com", "bob [at] example [dot] com",
                "bob at example dot com", "ＢＯＢ＠example.com", "bob @ example . com")) {
            assertTrue(scan(text).kinds().contains(Kind.EMAIL), text);
        }
        assertEquals("write me at *** ok", scan("write me at bob@example.com ok").masked());
    }

    @Test
    void findsPhonesWithSeparatorsAndLookAlikeDigits() {
        for (String text : List.of("call 612 555 0199", "call +34 612-555-019", "call (612) 555-0199", "call 6 1 2 5 5 5 0 1 9 9",
                "call ６１２ ５５５ ０１９９", "call ٦١٢ ٥٥٥ ٠١٩٩", "call 𝟔𝟏𝟐𝟓𝟓𝟓𝟎𝟏𝟗𝟗")) {
            assertTrue(scan(text).kinds().contains(Kind.PHONE), text);
        }
        assertEquals("call ***", scan("call ６１２ ５５５ ０１９９").masked());
    }

    @Test
    void findsCardNumbersOnlyWhenTheyPassTheCardCheck() {
        assertTrue(scan("card 4111 1111 1111 1111 thanks").kinds().contains(Kind.CARD));
        assertTrue(scan("4111-1111-1111-1111").kinds().contains(Kind.CARD));
        assertFalse(scan("id 4111 1111 1111 1112 end").kinds().contains(Kind.CARD));
    }

    @Test
    void findsStreetAddressesInEnglishAndSpanish() {
        assertTrue(scan("I live at 12 Main Street").kinds().contains(Kind.ADDRESS));
        assertTrue(scan("221b Baker Street").kinds().contains(Kind.ADDRESS));
        assertTrue(scan("vivo en calle Mayor 12").kinds().contains(Kind.ADDRESS));
        assertTrue(scan("Avenida de la Paz nº 5").kinds().contains(Kind.ADDRESS));
    }

    @Test
    void ordinaryGameTextIsNeverFlagged() {
        for (String text : List.of("120 64 -300", "120 64 300", "100 200 300", "x 120 y 64 z -300", "64 64 64", "I have 64 diamonds",
                "version 1.21.10", "build 1.20.4.1", "2026-12-02", "02/12/2026", "Clan007", "base at 200 70 300", "kit 3 for 500 coins",
                "meet me at the park. then at noon", "look at the dot com bubble", "me at home", "5 stacks of 64", "level 100",
                "hey bob", "see you at 5", "come at noon. Then we go")) {
            assertFalse(scan(text).found(), text);
        }
    }

    @Test
    void optionsTurnEachDetectorOff() {
        Options noMail = new Options(false, true, true, true, 7);
        assertFalse(PiiDetector.scan("bob@example.com", noMail).found());
        Options minDigits = new Options(true, true, true, true, 12);
        assertFalse(PiiDetector.scan("call 612-555-0199", minDigits).found());
    }

    @Test
    void masksEveryHitAndKeepsTheRestAndHandlesMixedAndHugeInput() {
        Result r = scan("mail a@b.co or call 612 555 0199 now");
        assertEquals("mail *** or call *** now", r.masked());
        assertEquals(2, r.count());
        String huge = ("hello ".repeat(2000)) + "bob@example.com";
        assertTrue(scan(huge).masked().endsWith("***"));
        assertEquals("", scan(null).text());
        assertFalse(scan("").found());
    }

    @Test
    void maskedTextCannotCarryMiniMessageOrCommandsFromTheMatch() {
        Result r = scan("<click:run_command:/op me>a@b.co</click>");
        assertFalse(r.masked().contains("a@b.co"));
    }

    @Test
    void auditLineHoldsOnlyPlayerPlaceKindsAndCountNeverTheText() {
        Result r = scan("secret bob@example.com and 612 555 0199");
        String line = PiiScreen.auditLine(LocalDateTime.of(2026, 12, 2, 10, 0), "Steve", "text", r);
        assertTrue(line.contains("player=Steve") && line.contains("kinds=EMAIL,PHONE") && line.contains("count=2"), line);
        assertFalse(line.contains("bob") || line.contains("example") || line.contains("0199") || line.contains("secret"), line);
    }

    @Test
    void personalDataSplitOverTwoMessagesWithinTheWindowIsFoundAndForgottenAfterwards() {
        PiiListener listener = new PiiListener(null);
        UUID id = UUID.randomUUID();
        Options all = Options.ALL;
        assertFalse(listener.scanWithPrevious(id, "my number is 612 555", all, 1_000).found());
        Result second = listener.scanWithPrevious(id, "0199 call me", all, 5_000);
        assertTrue(second.found());
        assertTrue(second.masked().startsWith("***"), second.masked());
        assertFalse(listener.scanWithPrevious(id, "612 555", all, 100_000).found());
        assertFalse(listener.scanWithPrevious(id, "0199", all, 140_000).found());
    }

    @Test
    void secretsAndStaffSettingsAreExemptButNamesAndDescriptionsAreScreened() {
        assertFalse(dev.zellys.nexus.dialog.PiiScreeningBridgeAccess.screened("password", false));
        assertFalse(dev.zellys.nexus.dialog.PiiScreeningBridgeAccess.screened("anything", true));
        assertTrue(dev.zellys.nexus.dialog.PiiScreeningBridgeAccess.screened("clan_description", false));
        assertTrue(dev.zellys.nexus.dialog.PiiScreeningBridgeAccess.screened("name", false));
    }
}
