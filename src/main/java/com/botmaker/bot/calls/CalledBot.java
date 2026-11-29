// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import java.util.Objects;

/**
 * A bot this bot's pom links to call, named by its Maven coordinate: {@code groupId:artifactId}, no version (the pom
 * pins it) and no folder (the host finds it). The host writes one constant per linked bot into the bot's
 * {@code calls/Bots.java}; a call names that constant, so unlinking a bot fails every call of it at compile time.
 * Equal by coordinate.
 */
public final class CalledBot {

    private final String groupId;
    private final String artifactId;

    private CalledBot(String groupId, String artifactId) {
        this.groupId = groupId;
        this.artifactId = artifactId;
    }

    /**
     * The bot whose coordinate is {@code groupIdColonArtifactId}, as {@code com.github.BotMakerDev:botmaker-google-sign-in}.
     * For the host's {@code Bots.java}; a bot's own code names that file's constants.
     *
     * @throws IllegalArgumentException unless the text is two non-blank parts around exactly one {@code :}
     */
    public static CalledBot from(String groupIdColonArtifactId) {
        Objects.requireNonNull(groupIdColonArtifactId, "coordinate");
        String[] parts = groupIdColonArtifactId.split(":", -1);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new IllegalArgumentException("A called bot is groupId:artifactId, not " + groupIdColonArtifactId);
        }
        return new CalledBot(parts[0], parts[1]);
    }

    /** The linked bot's groupId, for the host's lookup. */
    public String groupId() {
        return groupId;
    }

    /** The linked bot's artifactId, for the host's lookup. */
    public String artifactId() {
        return artifactId;
    }

    /** {@code groupId:artifactId}, what the pom's link and the host's lookup name. */
    public String coordinate() {
        return groupId + ":" + artifactId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CalledBot bot && bot.groupId.equals(groupId) && bot.artifactId.equals(artifactId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, artifactId);
    }

    @Override
    public String toString() {
        return coordinate();
    }
}
