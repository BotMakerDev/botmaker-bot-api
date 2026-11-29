// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The run's memory of its parameters, with no SDK: the writer and the refresh are doors (2026-11-29). */
class ParamsTest {

    @BeforeEach
    void aNewRun() {
        ParamsMemory.startOver();
        HeardWriter.HEARD.clear();
    }

    @Test
    void aSetValueIsReadBack() {
        assertEquals(1, Params.get(Progress::level), "the method's value before any set");

        Params.set(Progress::level, 5);

        assertEquals(5, Params.get(Progress::level));
        assertEquals(Optional.of(5), Params.known(Progress::level));
    }

    @Test
    void aKeptValueReachesTheWriter() {
        Params.set(Progress::level, 5);
        Params.set(Progress::level, 5);
        Params.forget(Progress::level);

        assertEquals(List.of("keep level 5", "forget level"), HeardWriter.HEARD, "the same value again is not rewritten");
        assertEquals(1, Params.get(Progress::level), "forgotten: the compiled value again");
    }

    @Test
    void noSdkRefreshIsKnown() {
        Params.set(Progress::level, 7);

        assertEquals(Optional.of(7), Params.refresh(Progress::level));
    }

    @Test
    void aParameterThatChangesOutsideARunIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Params.set(Progress::cap, 3));
        assertThrows(IllegalArgumentException.class, () -> Params.forget(Progress::cap));
    }

    @Test
    void aValueOfAnotherTypeIsRefused() {
        @SuppressWarnings({"unchecked", "rawtypes"})
        Params.Of<Progress, Object> loose = (Params.Of) (Params.Of<Progress, Integer>) Progress::level;

        assertThrows(IllegalArgumentException.class, () -> Params.set(loose, "System.exit(0)"));
        assertEquals(List.of(), HeardWriter.HEARD);
    }

    @Test
    void aLambdaIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Params.get((Progress group) -> group.level()));
    }
}
