// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.params.Param;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CallTest {

    @Param
    static class Google {
        String work() {
            return "";
        }

        String home() {
            return "";
        }
    }

    @Param
    static class Game {
        Integer slot() {
            return 0;
        }
    }

    private static final CalledBot BOT = CalledBot.from("g:SignIn");

    @Test
    void withNamesTheCallersMethodsInOrder() {
        List<Method> withs = Calls.bot(BOT).with(Google::work).with(Game::slot).withs();
        assertEquals(List.of("Google.work", "Game.slot"),
                withs.stream().map(m -> m.getDeclaringClass().getSimpleName() + "." + m.getName()).toList());
        assertTrue(Calls.bot(BOT).withs().isEmpty());
    }

    @Test
    void aSecondWithOfOneTypeIsRefused() {
        Call call = Calls.bot(BOT).with(Google::work);
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> call.with(Google::home));
        assertTrue(refused.getMessage().contains("Google.work") && refused.getMessage().contains("Google.home"),
                refused.getMessage());
    }

    @Test
    void aWithKeepsTheCallItCameFrom() {
        Call call = Calls.bot(BOT);
        call.with(Google::work);
        assertTrue(call.withs().isEmpty(), "with answers a new call");
        assertEquals(BOT, call.with(Google::work).bot());
    }
}
