// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.params.Params;
import com.botmaker.bot.params.ParamsMemory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A call of a linked bot, built by {@link Calls#bot} and then run. The called bot takes each parameter it marks
 * {@code @Param.FromCaller} from this bot's parameter of the same type; {@link #with} says which one when this bot has
 * several of that type (2026-12-03).
 */
public final class Call {

    private final CalledBot bot;
    private final List<Method> withs;
    private final Map<String, Object> sets;

    Call(CalledBot bot) {
        this(bot, List.of(), Map.of());
    }

    private Call(CalledBot bot, List<Method> withs, Map<String, Object> sets) {
        this.bot = bot;
        this.withs = withs;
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
        return new Call(bot, withs, Collections.unmodifiableMap(all));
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
     * This call with {@code mine} as the value handed for its type, for a bot that has several parameters of one type
     * ({@code Calls.bot(Bots.SIGN_IN).with(Google::work).run()}). A new call; this one is unchanged.
     *
     * @throws IllegalArgumentException for a lambda, a method that is no parameter, or a second parameter of a type
     *                                  this call already names
     */
    public <G, T> Call with(Params.Of<G, T> mine) {
        Method method = ParamsMemory.parameterOf(mine);
        for (Method named : withs) {
            if (named.getGenericReturnType().equals(method.getGenericReturnType())) {
                throw new IllegalArgumentException("A call takes one parameter per type: " + name(named) + " and "
                        + name(method) + " are both " + method.getGenericReturnType().getTypeName() + ".");
            }
        }
        List<Method> all = new ArrayList<>(withs);
        all.add(method);
        return new Call(bot, List.copyOf(all), sets);
    }

    /** The parameters {@link #with} named, in order: how the host knows which value to hand. */
    public List<Method> withs() {
        return withs;
    }

    /**
     * Runs the called bot and waits for its end. The host runs it in a process of its own, with this caller's values
     * of what it takes and this run's claims (its place, its account) lent to it until it ends.
     */
    public CallResult run() {
        return Calls.current().run(bot, withs, sets);
    }

    private static String name(Method method) {
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }
}
