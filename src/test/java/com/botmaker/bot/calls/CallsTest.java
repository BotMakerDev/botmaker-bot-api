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
    void aCopyIsACoordinateAndAVersion() {
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b:"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from(":b:1.0"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b:../x"), "a version is a file name");
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b:1/2"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b: 1.0"));
        assertThrows(IllegalArgumentException.class, () -> CalledBot.from("a:b:1.0\""), "a version is a literal");
        assertThrows(NullPointerException.class, () -> CalledBot.from(null));
        CalledBot copy = CalledBot.from("com.github.x:bot:0.1.0-SNAPSHOT");
        assertEquals("com.github.x", copy.groupId());
        assertEquals("bot", copy.artifactId());
        assertEquals("0.1.0-SNAPSHOT", copy.version());
        assertEquals("com.github.x:bot:0.1.0-SNAPSHOT", copy.toString());
    }

    @Test
    void equalByCoordinateAndVersion() {
        assertEquals(CalledBot.from("g:a:1.0"), CalledBot.from("g:a:1.0"));
        assertEquals(CalledBot.from("g:a:1.0").hashCode(), CalledBot.from("g:a:1.0").hashCode());
        assertNotEquals(CalledBot.from("g:a:1.0"), CalledBot.from("g:b:1.0"));
        assertNotEquals(CalledBot.from("g:a:1.0"), CalledBot.from("g:a:2.0"), "two copies of one bot");
        assertEquals(CalledBot.of(Coordinate.of("g", "a"), "1.0"), CalledBot.from("g:a:1.0"));
        assertEquals(Coordinate.of("g", "a"), CalledBot.from("g:a:1.0").coordinate());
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
        CallResult unserved = Calls.bot(CalledBot.from("g:a:1.0")).run();
        assertTrue(assertInstanceOf(CallResult.Failed.class, unserved).why().contains("BotMaker run"));
        Ending.Failed failed = assertThrows(Ending.Failed.class, () -> Calls.call(CalledBot.from("g:SignOut:1.0")),
                "the block's call fails this run when the called bot did not end done");
        assertTrue(failed.why().startsWith("SignOut 1.0 failed: "), failed.why());

        Calls.serve((bot, sets) -> new CallResult.Done());
        assertInstanceOf(CallResult.Done.class, Calls.bot(CalledBot.from("g:a:1.0")).run());
        Calls.call(CalledBot.from("g:SignOut:1.0"));
        assertThrows(IllegalStateException.class, () -> Calls.serve((bot, sets) -> new CallResult.Stopped()));
    }
}
