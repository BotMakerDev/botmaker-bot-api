// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChoiceTest {

    @Param
    @Facts
    public static final class Seen {
        @Param.Shown(changes = Param.Changes.DURING_RUN)
        public List<String> devices() { return List.of(); }
        @Param.Shown(changes = Param.Changes.DURING_RUN)
        public String lastDevice() { return ""; }
    }

    @Param
    public static final class Account {
        @Param.Shown(changes = Param.Changes.DURING_RUN)
        public List<String> codeDevices() { return List.of(); }
    }

    @Test
    void saysBackBothEnds() throws NoSuchMethodException {
        Choice<String> choice = Choice.from(Seen::devices).ranks(Account::codeDevices);

        assertEquals(Seen.class.getDeclaredMethod("devices"), choice.fact());
        assertEquals(Account.class.getDeclaredMethod("codeDevices"), choice.parameter().orElseThrow());
        assertTrue(Choice.from(Seen::devices).parameter().isEmpty());
    }

    @Test
    void refusesWhatIsNotAListFactOrAListParameter() {
        assertThrows(IllegalArgumentException.class, () -> Choice.from(Account::codeDevices));
        assertThrows(IllegalArgumentException.class, () -> Choice.from(Seen::devices).ranks(Seen::devices));
        assertThrows(IllegalStateException.class,
                () -> Choice.from(Seen::devices).ranks(Account::codeDevices).ranks(Account::codeDevices));
    }
}
