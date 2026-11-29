// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.layers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * bot-api names the JDK and itself only (2026-11-29): a job that needs JDT, the grammar or another BotMaker module is
 * the runtime's, behind a door. So a running bot writes no source through bot-api.
 */
class BotApiLayersTest {

    private static final Pattern IMPORT = Pattern.compile("^import (static )?([\\w.]+)");

    @Test
    void botApiImportsNothingButTheJdkAndItself() throws IOException {
        List<String> offences = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(Path.of("src/main/java"))) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                List<String> lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    var named = IMPORT.matcher(lines.get(i).strip());
                    if (!named.find()) continue;
                    String type = named.group(2);
                    if (type.startsWith("java.") || type.startsWith("com.botmaker.bot.")) continue;
                    offences.add(file + ":" + (i + 1) + " imports " + type);
                }
            }
        }
        assertEquals(List.of(), offences);
    }
}
