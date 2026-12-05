// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A bot's or a plugin's Maven identity, {@code groupId:artifactId}: whose a parameter is, which bot a call runs. The one
 * place a coordinate is checked: each part is a Maven coordinate's ({@code [A-Za-z0-9_.-]+}, never starting or
 * ending with a dot), so a host may make it a folder name. Equal by both parts.
 */
public final class Coordinate implements Comparable<Coordinate> {

    private static final Pattern PART = Pattern.compile("[A-Za-z0-9_.-]+");

    private final String groupId;
    private final String artifactId;

    private Coordinate(String groupId, String artifactId) {
        this.groupId = groupId;
        this.artifactId = artifactId;
    }

    /**
     * The coordinate {@code groupId:artifactId}.
     *
     * @throws IllegalArgumentException when a part is not a Maven coordinate's
     */
    public static Coordinate of(String groupId, String artifactId) {
        return new Coordinate(part(groupId, "groupId"), part(artifactId, "artifactId"));
    }

    /**
     * The coordinate a pom, a system property or a generated {@code Bots.java} spells {@code groupId:artifactId}.
     *
     * @throws IllegalArgumentException unless it is two valid parts around exactly one {@code :}
     */
    public static Coordinate parse(String text) {
        Objects.requireNonNull(text, "coordinate");
        int colon = text.indexOf(':');
        if (colon < 0 || text.indexOf(':', colon + 1) >= 0) {
            throw new IllegalArgumentException("A coordinate is groupId:artifactId, not " + text);
        }
        return of(text.substring(0, colon), text.substring(colon + 1));
    }

    private static String part(String part, String what) {
        // A leading or trailing dot is no Maven coordinate's, and as a folder it is hidden (.git), the parent (..), or,
        // on Windows, another folder than the one named (a.).
        if (part == null || !PART.matcher(part).matches() || part.startsWith(".") || part.endsWith(".")) {
            throw new IllegalArgumentException("Not a Maven " + what + ": " + part);
        }
        return part;
    }

    /** The groupId, a folder of the host's for it. */
    public String groupId() {
        return groupId;
    }

    /** The artifactId, what a person reads the bot or plugin as. */
    public String artifactId() {
        return artifactId;
    }

    @Override
    public int compareTo(Coordinate other) {
        int group = groupId.compareTo(other.groupId);
        return group != 0 ? group : artifactId.compareTo(other.artifactId);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Coordinate that && that.groupId.equals(groupId) && that.artifactId.equals(artifactId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupId, artifactId);
    }

    /** {@code groupId:artifactId}, as a pom and a person write it. */
    @Override
    public String toString() {
        return groupId + ":" + artifactId;
    }
}
