// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A call of a linked bot, built by {@link Calls#bot} and then run. The called bot runs on its own starting values;
 * the caller reaches a parameter of it only by {@link #set}, which the host writes as a setter of the called bot's
 * builder in {@code calls/Bots.java} (2026-12-03, spec {@code 2026-12-03-called-bot-takes-design.md}).
 */
public final class Call {

    private final CalledBot bot;
    private final Map<String, Object> sets;

    Call(CalledBot bot) {
        this(bot, Map.of());
    }

    private Call(CalledBot bot, Map<String, Object> sets) {
        this.bot = bot;
        this.sets = sets;
    }

    /**
     * This call with the called bot's parameter {@code key} ({@code pkg.Group#method}) set to {@code value} for this
     * run of it. A new call; this one is unchanged. The host checks the key and the value's type when it runs the
     * call: a parameter the bot has not, a type it does not take or a value that cannot be written ends the call
     * {@link CallResult.Failed}, never a silent fallback to the bot's starting value.
     *
     * @throws IllegalArgumentException for a key that is not {@code pkg.Group#method}, a null value, or a key already set
     */
    public Call set(String key, Object value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        int hash = key.indexOf('#');
        if (hash <= 0 || hash == key.length() - 1) {
            throw new IllegalArgumentException("A parameter's key is pkg.Group#method, not " + key);
        }
        if (sets.containsKey(key)) throw new IllegalArgumentException(key + " is already set in this call");
        Map<String, Object> all = new LinkedHashMap<>(sets);
        all.put(key, value);
        return new Call(bot, Collections.unmodifiableMap(all));
    }

    /** The values {@link #set} gave, by parameter key, in order. */
    public Map<String, Object> sets() {
        return sets;
    }

    /** The bot this call runs. */
    public CalledBot bot() {
        return bot;
    }

    /**
     * Runs the called bot and waits for its end. The host runs it in a process of its own, with what this call
     * {@linkplain #set set} and this run's claims (its place, its account) lent to it until it ends.
     */
    public CallResult run() {
        return Calls.current().run(bot, sets);
    }
}
