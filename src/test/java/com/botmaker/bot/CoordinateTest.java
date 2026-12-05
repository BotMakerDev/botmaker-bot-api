// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CoordinateTest {

    @Test
    void parsesOneColon() {
        Coordinate coordinate = Coordinate.parse("com.github.x:my-bot");
        assertEquals("com.github.x", coordinate.groupId());
        assertEquals("my-bot", coordinate.artifactId());
        assertEquals("com.github.x:my-bot", coordinate.toString());
        assertEquals(Coordinate.of("com.github.x", "my-bot"), coordinate);
        assertThrows(IllegalArgumentException.class, () -> Coordinate.parse("a:b:c"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.parse("nocolon"));
    }

    @Test
    void refusesWhatIsNoFolderName() {
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("..", "bot"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("g", "."));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("g", "a/b"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("", "bot"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of(".git", "bot"));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("g", "..."));
        assertThrows(IllegalArgumentException.class, () -> Coordinate.of("g", "bot."));
    }

    @Test
    void ordersByGroupThenArtifact() {
        assertEquals(-1, Integer.signum(Coordinate.of("a", "z").compareTo(Coordinate.of("b", "a"))));
        assertEquals(1, Integer.signum(Coordinate.of("a", "b").compareTo(Coordinate.of("a", "a"))));
    }
}
