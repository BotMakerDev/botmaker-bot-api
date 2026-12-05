// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A reading another run kept, pushed into this run's memory (plan {@code 2026-12-04-params-variants.md} phase 5g). */
class ParamsMemoryTest {

    private final List<String> told = new ArrayList<>();

    @BeforeEach
    void aNewRun() {
        ParamsMemory.startOver();
        ParamsMemory.keepWith(new ParamsMemory.Kept() {
            @Override
            public void set(Method parameter, Object value, long atMillis) {
                told.add(parameter.getName() + "=" + value);
            }

            @Override
            public void forgot(Method parameter) {
                told.add(parameter.getName() + " forgot");
            }
        });
    }

    @Test
    void olderPushIgnored() throws NoSuchMethodException {
        ParamsMemory.clock(() -> 2_000);
        Params.set(Progress::level, 5);

        assertFalse(ParamsMemory.heard(level(), 9, 1_000));

        assertEquals(5, Params.get(Progress::level), "this run's newer reading stays");
        assertEquals(OptionalLong.of(2_000), ParamsMemory.keptAt(level()));
    }

    @Test
    void newerPushSeen() throws NoSuchMethodException {
        ParamsMemory.clock(() -> 2_000);
        Params.set(Progress::level, 5);
        told.clear();

        assertTrue(ParamsMemory.heard(level(), 9, 3_000));

        assertEquals(9, Params.get(Progress::level));
        assertEquals(OptionalLong.of(3_000), ParamsMemory.keptAt(level()), "the reading keeps its own time");
        assertEquals(List.of(), told, "a reading heard is not told back: its writer kept it");
    }

    @Test
    void aPushOlderThanTheRunsForgetIsIgnored() throws NoSuchMethodException {
        ParamsMemory.clock(() -> 2_000);
        Params.set(Progress::level, 5);
        Params.forget(Progress::level);

        assertFalse(ParamsMemory.heard(level(), 9, 1_500));
        assertTrue(ParamsMemory.heard(level(), 9, 2_500));
        assertEquals(9, Params.get(Progress::level));
    }

    @Test
    void aPushOfEqualTimeIsIgnored() throws NoSuchMethodException {
        ParamsMemory.clock(() -> 2_000);
        Params.set(Progress::level, 5);

        assertFalse(ParamsMemory.heard(level(), 9, 2_000));
    }

    @Test
    void aPushOfAnotherTypeIsIgnored() throws NoSuchMethodException {
        assertFalse(ParamsMemory.heard(level(), null, 3_000), "null for an int");
        assertFalse(ParamsMemory.heard(level(), "nine", 3_000));

        assertEquals(1, Params.get(Progress::level));
    }

    private static Method level() throws NoSuchMethodException {
        return Progress.class.getMethod("level");
    }
}
