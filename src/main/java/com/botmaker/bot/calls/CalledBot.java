// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.Coordinate;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One copy of a bot this bot's pom links to call: its Maven {@link Coordinate} and the version the pom pins for that
 * copy (spec {@code 2026-12-09-called-bot-copies-design.md}), no folder (the host finds it). A pom may link several
 * copies of one bot (its folder in development, a release); each is its own run. The host writes one constant per
 * linked copy into the bot's {@code calls/Bots.java}; a call names that constant, so unlinking a copy fails every call
 * of it at compile time. Equal by coordinate and version.
 */
public final class CalledBot {

    private final Coordinate coordinate;
    private final String version;

    private CalledBot(Coordinate coordinate, String version) {
        this.coordinate = Objects.requireNonNull(coordinate, "coordinate");
        this.version = Objects.requireNonNull(version, "version");
        // A host makes the version part of a file name and a string literal of Bots.java.
        if (!VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("not a version: '" + version + "'");
        }
    }

    private static final Pattern VERSION = Pattern.compile("[A-Za-z0-9_+-]+(\\.[A-Za-z0-9_+-]+)*");

    /**
     * The copy of the bot of {@code coordinate} at {@code version}, for the host.
     *
     * @throws IllegalArgumentException when the version is blank or holds a colon
     */
    public static CalledBot of(Coordinate coordinate, String version) {
        return new CalledBot(coordinate, version);
    }

    /**
     * The copy {@code groupId:artifactId:version}, as {@code com.github.BotMakerDev:botmaker-google-sign-in:0.1.0}. For
     * the host's {@code Bots.java}; a bot's own code names that file's constants.
     *
     * @throws IllegalArgumentException unless the text is a {@link Coordinate#parse coordinate}, a colon and a version
     */
    public static CalledBot from(String groupIdArtifactIdVersion) {
        Objects.requireNonNull(groupIdArtifactIdVersion, "copy");
        int last = groupIdArtifactIdVersion.lastIndexOf(':');
        if (last < 0) {
            throw new IllegalArgumentException("not groupId:artifactId:version: '" + groupIdArtifactIdVersion + "'");
        }
        return new CalledBot(Coordinate.parse(groupIdArtifactIdVersion.substring(0, last)),
                groupIdArtifactIdVersion.substring(last + 1));
    }

    /** The linked bot's coordinate, what the host keeps the bot's values by, shared by its copies. */
    public Coordinate coordinate() {
        return coordinate;
    }

    /**
     * The version the caller's pom pins for this copy, which the host finds and starts: the pom's text as written, so
     * {@code 1.0} and {@code 1.0.0} are two copies.
     */
    public String version() {
        return version;
    }

    /** The linked bot's groupId, for the host's lookup. */
    public String groupId() {
        return coordinate.groupId();
    }

    /** The linked bot's artifactId, for the host's lookup and what a run's words name it by. */
    public String artifactId() {
        return coordinate.artifactId();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CalledBot bot && bot.coordinate.equals(coordinate) && bot.version.equals(version);
    }

    @Override
    public int hashCode() {
        return Objects.hash(coordinate, version);
    }

    /** {@code groupId:artifactId:version}, what {@link #from} reads. */
    @Override
    public String toString() {
        return coordinate + ":" + version;
    }
}
