// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CallTest {

    private static final CalledBot BOT = CalledBot.from("g:SignIn");

    @Test
    void setKeepsTheValuesInOrderAndAnswersANewCall() {
        Call call = Calls.bot(BOT);
        Call set = call.set("p.Google#work", "a").set("p.Game#slot", 3);
        assertTrue(call.sets().isEmpty(), "set answers a new call");
        assertEquals(List.of("p.Google#work", "p.Game#slot"), List.copyOf(set.sets().keySet()));
        assertEquals(BOT, set.bot());
    }

    @Test
    void aBadKeyANullValueOrASecondSetIsRefused() {
        Call call = Calls.bot(BOT).set("p.Google#work", "a");
        assertThrows(IllegalArgumentException.class, () -> call.set("Google.work", "b"));
        assertThrows(IllegalArgumentException.class, () -> call.set("p.Google#work", "b"));
        assertThrows(NullPointerException.class, () -> call.set("p.Game#slot", null));
    }
}
