// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.params.Params;
import com.botmaker.bot.params.ParamsMemory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * A call of a linked bot, built by {@link Calls#bot} and then run. The called bot takes each parameter it marks
 * {@code @Param.FromCaller} from this bot's parameter of the same type; {@link #with} says which one when this bot has
 * several of that type (2026-12-03).
 */
public final class Call {

    private final CalledBot bot;
    private final List<Method> withs;

    Call(CalledBot bot) {
        this(bot, List.of());
    }

    private Call(CalledBot bot, List<Method> withs) {
        this.bot = bot;
        this.withs = withs;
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
        return new Call(bot, List.copyOf(all));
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
        return Calls.current().run(bot, withs);
    }

    private static String name(Method method) {
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }
}
