// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.Coordinate;

import java.util.Objects;

/**
 * A bot this bot's pom links to call, named by its Maven {@link Coordinate}: no version (the pom pins it) and no
 * folder (the host finds it). The host writes one constant per linked bot into the bot's {@code calls/Bots.java}; a
 * call names that constant, so unlinking a bot fails every call of it at compile time. Equal by coordinate.
 */
public final class CalledBot {

    private final Coordinate coordinate;

    private CalledBot(Coordinate coordinate) {
        this.coordinate = Objects.requireNonNull(coordinate, "coordinate");
    }

    /** The bot of {@code coordinate}, for the host. */
    public static CalledBot of(Coordinate coordinate) {
        return new CalledBot(coordinate);
    }

    /**
     * The bot whose coordinate is {@code groupIdColonArtifactId}, as {@code com.github.BotMakerDev:botmaker-google-sign-in}.
     * For the host's {@code Bots.java}; a bot's own code names that file's constants.
     *
     * @throws IllegalArgumentException unless the text is a {@link Coordinate#parse coordinate}
     */
    public static CalledBot from(String groupIdColonArtifactId) {
        return new CalledBot(Coordinate.parse(groupIdColonArtifactId));
    }

    /** The linked bot's coordinate, what the pom's link and the host's lookup name. */
    public Coordinate coordinate() {
        return coordinate;
    }

    /** The linked bot's groupId, for the host's lookup. */
    public String groupId() {
        return coordinate.groupId();
    }

    /** The linked bot's artifactId, for the host's lookup. */
    public String artifactId() {
        return coordinate.artifactId();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CalledBot bot && bot.coordinate.equals(coordinate);
    }

    @Override
    public int hashCode() {
        return coordinate.hashCode();
    }

    @Override
    public String toString() {
        return coordinate.toString();
    }
}
