// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.Coordinate;
import com.botmaker.plugin.api.managed.ManagedMarker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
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

    /**
     * A library-bot's marker is owned by the library whose pom its classes carry (plan params-variants phase 5h), in
     * whatever bot runs it.
     */
    @Test
    void libraryMarkIsOwnedByTheLibraryItsClassesDeclare(@TempDir Path dir) throws Exception {
        System.setProperty(ParamKey.BOT_PROPERTY, "com.farm:Farm");
        Path src = dir.resolve("src/com/market");
        Files.createDirectories(src);
        Files.writeString(src.resolve("MarketParam.java"), """
                package com.market;
                @com.botmaker.bot.params.Param.Marker
                @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
                public @interface MarketParam { Id value(); enum Id { PRICE } }
                """);
        Files.writeString(src.resolve("Prices.java"), """
                package com.market;
                public class Prices { @MarketParam(MarketParam.Id.PRICE) public static int price() { return 0; } }
                """);
        Path classes = dir.resolve("classes");
        int compiled = ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(),
                "-cp", System.getProperty("java.class.path"),
                src.resolve("MarketParam.java").toString(), src.resolve("Prices.java").toString());
        assertEquals(0, compiled);
        Path pom = classes.resolve("META-INF/maven/com.example/market/pom.xml");
        Files.createDirectories(pom.getParent());
        Files.writeString(pom, "<project><properties><botmaker.library>true</botmaker.library></properties></project>");

        try (URLClassLoader loader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                ParamKeyTest.class.getClassLoader())) {
            assertEquals(Optional.of(new ParamKey(Coordinate.of("com.example", "market"), "PRICE")),
                    ParamKey.of(loader.loadClass("com.market.Prices").getMethod("price")));
        }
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
