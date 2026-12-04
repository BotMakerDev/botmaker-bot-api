// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.Coordinate;
import com.botmaker.plugin.api.managed.ManagedMarker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParamKeyTest {

    @Param.Marker
    @Retention(RetentionPolicy.RUNTIME)
    @interface FarmParam {
        Id value();

        enum Id { DELAY, RETRIES }
    }

    @ManagedMarker
    @Retention(RetentionPolicy.RUNTIME)
    @interface PluginValue {
        Id value();

        enum Id { CONFIDENCE }
    }

    @Param
    static class Farm {
        @FarmParam(FarmParam.Id.DELAY)
        public int delay() { return 500; }

        @PluginValue(PluginValue.Id.CONFIDENCE)
        public double confidence() { return 0.8; }

        @FarmParam(FarmParam.Id.RETRIES)
        @PluginValue(PluginValue.Id.CONFIDENCE)
        public int twice() { return 1; }

        public int unmarked() { return 0; }
    }

    @AfterEach
    void clearBot() {
        System.clearProperty(ParamKey.BOT_PROPERTY);
    }

    @Test
    void botMarkIsOwnedByTheRunningBot() throws NoSuchMethodException {
        System.setProperty(ParamKey.BOT_PROPERTY, "com.farm:Farm");
        assertEquals(Optional.of(new ParamKey(Coordinate.of("com.farm", "Farm"), "DELAY")),
                ParamKey.of(Farm.class.getMethod("delay")));
    }

    @Test
    void pluginMarkIsOwnedByThePluginItsJarDeclares() throws NoSuchMethodException {
        assertEquals(Optional.of(new ParamKey(Coordinate.of("com.example", "a-plugin"), "CONFIDENCE")),
                ParamKey.of(Farm.class.getMethod("confidence")));
    }

    @Test
    void noOrTwoMarksHaveNoKey() throws NoSuchMethodException {
        System.setProperty(ParamKey.BOT_PROPERTY, "com.farm:Farm");
        assertEquals(Optional.empty(), ParamKey.of(Farm.class.getMethod("unmarked")));
        assertEquals(Optional.empty(), ParamKey.of(Farm.class.getMethod("twice")));
    }

    @Test
    void botMarkWithoutTheBotPropertyHasNoKey() throws NoSuchMethodException {
        assertEquals(Optional.empty(), ParamKey.of(Farm.class.getMethod("delay")));
    }

    @Test
    void aBlankIdOrNoOwnerIsRefused() {
        Coordinate sdk = Coordinate.of("com.github.BotMakerDev", "botmaker-sdk");
        assertEquals("com.github.BotMakerDev:botmaker-sdk#CONFIDENCE", new ParamKey(sdk, "CONFIDENCE").toString());
        assertThrows(IllegalArgumentException.class, () -> new ParamKey(sdk, " "));
        assertThrows(NullPointerException.class, () -> new ParamKey(null, "CONFIDENCE"));
    }
}
