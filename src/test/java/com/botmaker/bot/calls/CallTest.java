// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.Coordinate;
import com.botmaker.bot.params.ParamKey;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CallTest {

    private static final CalledBot BOT = CalledBot.from("g:SignIn:1.0");

    private static final ParamKey WORK = new ParamKey(Coordinate.of("g", "SignIn"), "WORK");
    private static final ParamKey SLOT = new ParamKey(Coordinate.of("g", "SignIn"), "SLOT");

    @Test
    void setKeepsTheValuesInOrderAndAnswersANewCall() {
        Call call = Calls.bot(BOT);
        Call set = call.set(WORK, "a").set(SLOT, 3);
        assertTrue(call.sets().isEmpty(), "set answers a new call");
        assertEquals(List.of(WORK, SLOT), List.copyOf(set.sets().keySet()));
        assertEquals(BOT, set.bot());
    }

    @Test
    void aNullValueOrASecondSetIsRefused() {
        Call call = Calls.bot(BOT).set(WORK, "a");
        assertThrows(IllegalArgumentException.class,
                () -> call.set(new ParamKey(Coordinate.of("g", "SignIn"), "WORK"), "b"));
        assertThrows(NullPointerException.class, () -> call.set(SLOT, null));
    }
}
