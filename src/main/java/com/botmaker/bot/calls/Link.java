// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.params.Params;
import com.botmaker.bot.params.ParamsMemory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Called bots' parameters that take one of this bot's own parameter's value (2026-11-30): its user sets one Google
 * account, and every bot it calls signs in with it. The host writes each one into the bot's {@code calls/Links.java},
 * never by hand, and reads that file as source:
 *
 * <pre>{@code
 * public static final Link<GoogleAccount> ACCOUNT = Link.of(Google::account)
 *         .into(com.mybot.params.com_github_someone.signin.Google::account);
 * }</pre>
 *
 * <p>A call of the bot a linked parameter belongs to hands it this bot's value at the call's start; what the called
 * bot writes never comes back.
 *
 * @param <T> the type both parameters hold
 */
public final class Link<T> {

    private final Params.Of<?, T> mine;
    private final List<Params.Of<?, T>> theirs;

    private Link(Params.Of<?, T> mine, List<Params.Of<?, T>> theirs) {
        this.mine = mine;
        this.theirs = theirs;
    }

    /**
     * This bot's parameter {@code mine}, linked to nothing yet.
     *
     * @throws IllegalArgumentException for a lambda, or a method that is no parameter
     */
    public static <G, T> Link<T> of(Params.Of<G, T> mine) {
        ParamsMemory.parameterOf(mine);
        return new Link<>(mine, List.of());
    }

    /**
     * This link with {@code theirs}, a called bot's parameter of the same type, taking the value too.
     *
     * @throws IllegalArgumentException for a lambda, or a method that is no parameter
     */
    public <G> Link<T> into(Params.Of<G, T> theirs) {
        ParamsMemory.parameterOf(theirs);
        List<Params.Of<?, T>> all = new ArrayList<>(this.theirs);
        all.add(theirs);
        return new Link<>(mine, List.copyOf(all));
    }

    /** This bot's parameter, whose value the others take. */
    public Method mine() {
        return ParamsMemory.parameterOf(mine);
    }

    /** The called bots' parameters that take it, in the order linked. */
    public List<Method> theirs() {
        return theirs.stream().map(ParamsMemory::parameterOf).toList();
    }
}
