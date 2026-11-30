// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.params.fixture.Login;
import com.botmaker.bot.params.fixture.params.Direct;
import com.botmaker.bot.params.fixture.params.bot.Own;
import com.botmaker.bot.params.fixture.params.bot.Spare;
import com.botmaker.bot.params.fixture.params.com_x.called.Called;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Which parameter a part's reference names, when the bot's own groups and others hold the type. */
class PartTest {

    @BeforeEach
    void aNewRun() {
        ParamsMemory.startOver();
    }

    @AfterEach
    void noGroups() {
        ParamsMemory.groups(List.of());
    }

    private static Class<?> holder() {
        return ParamsMemory.partOf((Params.Of<Login, String>) Login::name).orElseThrow()
                .parameter().getDeclaringClass();
    }

    @Test
    void aPartPrefersTheBotsOwnGroup() {
        ParamsMemory.groups(List.of(Called.class, Own.class));

        assertEquals(Own.class, holder());
    }

    @Test
    void aGroupDirectlyInParamsIsTheBotsOwn() {
        ParamsMemory.groups(List.of(Called.class, Direct.class));

        assertEquals(Direct.class, holder());
    }

    @Test
    void withNoOwnGroupAnotherGroupAnswers() {
        ParamsMemory.groups(List.of(Called.class));

        assertEquals(Called.class, holder());
    }

    @Test
    void twoOwnParametersOfOneTypeStayRefused() {
        ParamsMemory.groups(List.of(Own.class, Spare.class, Called.class));

        assertThrows(IllegalArgumentException.class, PartTest::holder);
    }
}
