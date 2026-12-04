// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What an earlier run kept stays known through the run's memory, and an installed keeper takes what this run keeps. */
class RememberedTest {

    @AfterEach
    void startOver() {
        ParamsMemory.install(null);
        ParamsMemory.startOver();
    }

    @Test
    void aRememberedTimeAnswersKeptAt() throws NoSuchMethodException {
        Method level = Progress.class.getMethod("level");
        ParamsMemory.remembered(ParamKey.of(level), 12_345);

        assertEquals(OptionalLong.of(12_345), ParamsMemory.keptAt(level));
    }

    @Test
    void anInstalledKeeperTakesWhatTheRunKeeps() {
        List<String> kept = new ArrayList<>();
        ParamsMemory.install(new ParamsWriter() {
            @Override
            public void keep(Method parameter, Object value, Instant at) {
                kept.add(parameter.getName() + "=" + value);
            }

            @Override
            public void forget(Method parameter) {
                kept.add(parameter.getName() + " forgotten");
            }
        });

        Params.set(Progress::level, 7);
        Params.forget(Progress::level);

        assertEquals(List.of("level=7", "level forgotten"), kept);
    }
}
