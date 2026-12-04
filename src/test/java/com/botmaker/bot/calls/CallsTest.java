// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.botmaker.bot.Coordinate;
import org.junit.jupiter.api.Test;

class CallsTest {

    @Test
    void aCoordinateNeedsOneColon() {
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b:c"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from(":b"));
        assertEquals("com.github.x", CalledBot.from("com.github.x:bot").groupId());
    }

    @Test
    void equalByCoordinate() {
        assertEquals(CalledBot.from("g:a"), CalledBot.from("g:a"));
        assertEquals(CalledBot.from("g:a").hashCode(), CalledBot.from("g:a").hashCode());
        assertNotEquals(CalledBot.from("g:a"), CalledBot.from("g:b"));
        assertEquals(Coordinate.of("g", "a"), CalledBot.from("g:a").coordinate());
    }

    @Test
    void aFailedResultSaysWhy() {
        Ending.Failed failed = assertThrows(Ending.Failed.class, () -> Ending.fail("no account"));
        assertEquals("no account", failed.why());
        assertEquals("failed: no account", new CallResult.Failed("no account").words());
    }

    // The two tests of the served service share one JVM-wide slot: one test covers both, in order.
    @Test
    void noServiceAnswersFailedAndAServiceIsServedOnce() {
        CallResult unserved = Calls.bot(CalledBot.from("g:a")).run();
        assertTrue(assertInstanceOf(CallResult.Failed.class, unserved).why().contains("BotMaker run"));
        Ending.Failed failed = assertThrows(Ending.Failed.class, () -> Calls.call(CalledBot.from("g:SignOut")),
                "the block's call fails this run when the called bot did not end done");
        assertTrue(failed.why().startsWith("SignOut failed: "), failed.why());

        Calls.serve((bot, sets) -> new CallResult.Done());
        assertInstanceOf(CallResult.Done.class, Calls.bot(CalledBot.from("g:a")).run());
        Calls.call(CalledBot.from("g:SignOut"));
        assertThrows(IllegalStateException.class, () -> Calls.serve((bot, sets) -> new CallResult.Stopped()));
    }
}
