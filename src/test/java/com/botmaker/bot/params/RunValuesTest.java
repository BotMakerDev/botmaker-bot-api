// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunValuesTest {

    private static final ParamKey KEY = new ParamKey("p.Farm", "battles");

    @Test
    void roundTripsNewlinesTabsAndBackslashes() {
        String java = "new Rec(\"a\\tb\",\n\t\"c\\\\d\")\r";
        RunValues values = RunValues.of(Map.of(RunValues.BOT, Map.of(KEY, new RunValues.Entry(java, 42))));
        RunValues back = RunValues.parse(values.format());
        assertEquals(values, back);
        assertEquals(java, back.get(RunValues.BOT, KEY).orElseThrow().java());
        assertEquals(1, RunValues.lines(values.format()).size());
    }

    @Test
    void parseRejectsTornLineNamingIt() {
        IllegalArgumentException torn = assertThrows(IllegalArgumentException.class,
                () -> RunValues.parse("bot\tp.Farm#battles\t0\t5\nbot\tbroken\n"));
        assertTrue(torn.getMessage().contains("bot\tbroken"));
    }

    @Test
    void laterWinsOverEarlier() {
        RunValues early = RunValues.of(Map.of(RunValues.BOT, Map.of(KEY, new RunValues.Entry("7", 0))));
        RunValues late = RunValues.of(Map.of(RunValues.BOT, Map.of(KEY, new RunValues.Entry("9", 0))));
        assertEquals("9", early.over(late).get(RunValues.BOT, KEY).orElseThrow().java());
        assertEquals("7", late.over(early).get(RunValues.BOT, KEY).orElseThrow().java());
    }

    @Test
    void keyTextRoundTrips() {
        assertEquals(KEY, ParamKey.parse(KEY.text()));
        assertThrows(IllegalArgumentException.class, () -> ParamKey.parse("nohash"));
    }
}
