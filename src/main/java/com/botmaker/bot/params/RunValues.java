// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What one run's parameters are bound to: data, never code (2026-12-04, spec {@code 2026-12-04-per-run-values-design.md}).
 * Immutable, in slices: {@link #BOT} for the bot's own parameters, one per plugin by its coordinate. A value is Java
 * text in the value grammar, decoded once in the run's JVM against the parameter's declared type.
 *
 * <p>{@link #format()} and {@link #parse} are the lines a file or the wire carries: {@code slice, key, time, java},
 * tab separated, with backslash, newline, tab and carriage return escaped.
 */
public final class RunValues {

    /** The slice of the bot's own parameters. */
    public static final String BOT = "bot";

    /** One bound parameter: its Java text, and the time it was last known ({@code 0} when no fact). */
    public record Entry(String java, long atMillis) {}

    private static final RunValues NONE = new RunValues(Map.of());

    private final Map<String, Map<ParamKey, Entry>> slices;

    private RunValues(Map<String, Map<ParamKey, Entry>> slices) {
        this.slices = slices;
    }

    /** No value bound: every parameter answers its declaration. */
    public static RunValues none() {
        return NONE;
    }

    /** These slices, copied. */
    public static RunValues of(Map<String, Map<ParamKey, Entry>> slices) {
        Map<String, Map<ParamKey, Entry>> copy = new LinkedHashMap<>();
        slices.forEach((slice, entries) -> copy.put(slice, Collections.unmodifiableMap(new LinkedHashMap<>(entries))));
        return new RunValues(Collections.unmodifiableMap(copy));
    }

    /** The entry of {@code key} in {@code slice}, empty when unbound. */
    public Optional<Entry> get(String slice, ParamKey key) {
        return Optional.ofNullable(slices.getOrDefault(slice, Map.of()).get(key));
    }

    /** The slice's entries, in the order they were bound. */
    public Map<ParamKey, Entry> slice(String slice) {
        return slices.getOrDefault(slice, Map.of());
    }

    /** The slices' names. */
    public java.util.Set<String> sliceNames() {
        return slices.keySet();
    }

    /** This with {@code later} laid over it: where both bind a key, {@code later} wins. */
    public RunValues over(RunValues later) {
        Map<String, Map<ParamKey, Entry>> merged = new LinkedHashMap<>();
        slices.forEach((slice, entries) -> merged.put(slice, new LinkedHashMap<>(entries)));
        later.slices.forEach((slice, entries) -> merged.computeIfAbsent(slice, s -> new LinkedHashMap<>()).putAll(entries));
        return of(merged);
    }

    /** The lines of every entry, one per line, ending in a newline; empty for none. */
    public String format() {
        StringBuilder out = new StringBuilder();
        slices.forEach((slice, entries) -> entries.forEach((key, entry) -> out
                .append(escape(slice)).append('\t').append(escape(key.text())).append('\t')
                .append(entry.atMillis()).append('\t').append(escape(entry.java())).append('\n')));
        return out.toString();
    }

    /**
     * Reads what {@link #format()} wrote.
     *
     * @throws IllegalArgumentException naming the first torn line
     */
    public static RunValues parse(String text) {
        Map<String, Map<ParamKey, Entry>> read = new LinkedHashMap<>();
        for (String line : lines(text)) {
            Parsed parsed = parseLine(line);
            read.computeIfAbsent(parsed.slice(), s -> new LinkedHashMap<>()).put(parsed.key(), parsed.entry());
        }
        return of(read);
    }

    /** One line read: its slice, key and entry. */
    public record Parsed(String slice, ParamKey key, Entry entry) {}

    /** The line as an entry.
     *
     * @throws IllegalArgumentException when it is torn
     */
    public static Parsed parseLine(String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Torn value line: " + line);
        }
        try {
            return new Parsed(unescape(fields[0]), ParamKey.parse(unescape(fields[1])),
                    new Entry(unescape(fields[3]), Long.parseLong(fields[2])));
        } catch (IllegalArgumentException torn) {
            throw new IllegalArgumentException("Torn value line: " + line, torn);
        }
    }

    /** The non-empty lines of {@code text}. */
    public static List<String> lines(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            if (!line.isEmpty()) {
                lines.add(line);
            }
        }
        return lines;
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "\\r");
    }

    private static String unescape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\') {
                out.append(c);
                continue;
            }
            if (++i == text.length()) {
                throw new IllegalArgumentException("Dangling escape in " + text);
            }
            out.append(switch (text.charAt(i)) {
                case 'n' -> '\n';
                case 't' -> '\t';
                case 'r' -> '\r';
                case '\\' -> '\\';
                default -> throw new IllegalArgumentException("Unknown escape in " + text);
            });
        }
        return out.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RunValues values && slices.equals(values.slices);
    }

    @Override
    public int hashCode() {
        return slices.hashCode();
    }

    @Override
    public String toString() {
        return "RunValues" + slices;
    }
}
