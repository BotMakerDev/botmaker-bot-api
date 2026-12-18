// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Where one list parameter's entries are picked from: a fact the bot learned, a list of the same entries (2026-12-18):
 * a method of a {@link Choices} class returns one.
 *
 * <pre>{@code
 * Choice.from(Seen::devices).ranks(Account::codeDevices)
 * }</pre>
 *
 * <p>The Parameters window offers the fact's entries, as every account kept them on this PC, for the user to pick and
 * rank in the parameter; a run that reads entries off the app for the parameter adds the new ones to the fact. Both
 * ends are method references, never names. Read by the host as values; built here, a choice only checks what it is
 * given and says it back, for tests and for the run.
 *
 * <p>Immutable: every step returns a new choice. There is no public constructor.
 *
 * @param <T> one entry, of both lists
 */
public final class Choice<T> {

    private final Method fact;
    private final Method ranks;

    private Choice(Method fact, Method ranks) {
        this.fact = fact;
        this.ranks = ranks;
    }

    /**
     * The entries come from this fact: a method of a {@link Facts} group, a list.
     *
     * @throws IllegalArgumentException for a lambda, or a method that is not a fact
     */
    public static <G, T> Choice<T> from(Params.Of<G, ? extends List<T>> fact) {
        Objects.requireNonNull(fact, "fact");
        Method method = ParamsMemory.parameterOf(fact);
        if (!method.getDeclaringClass().isAnnotationPresent(Facts.class) || !List.class.equals(method.getReturnType())) {
            throw new IllegalArgumentException("A choice comes from a fact: a list method of a @Facts group, as"
                    + " Seen::devices; " + named(method) + " is not one.");
        }
        return new Choice<>(method, null);
    }

    /**
     * The parameter whose entries are picked from the fact, its order the user's: a list method of a {@link Param}
     * group that is not a fact. Required: a choice that ranks nothing is refused where the host reads it.
     *
     * @throws IllegalArgumentException for a lambda, a fact, or a method that is not a list parameter
     * @throws IllegalStateException    when this choice already ranks one
     */
    public <H> Choice<T> ranks(Params.Of<H, List<T>> parameter) {
        Objects.requireNonNull(parameter, "parameter");
        if (ranks != null) throw new IllegalStateException("A choice ranks one parameter: it ranks " + named(ranks));
        Method method = ParamsMemory.parameterOf(parameter);
        Class<?> group = method.getDeclaringClass();
        if (Modifier.isStatic(method.getModifiers()) || group.isAnnotationPresent(Facts.class)
                || !List.class.equals(method.getReturnType())) {
            throw new IllegalArgumentException("A choice ranks a list parameter of a @Param group that is not a fact,"
                    + " as Account::codeDevices; " + named(method) + " is not one.");
        }
        return new Choice<>(fact, method);
    }

    /** The fact the entries come from. */
    public Method fact() {
        return fact;
    }

    /** The parameter the entries are ranked in; empty before {@link #ranks}. */
    public Optional<Method> parameter() {
        return Optional.ofNullable(ranks);
    }

    private static String named(Method method) {
        return method.getDeclaringClass().getSimpleName() + "::" + method.getName();
    }

    @Override
    public String toString() {
        return "Choice.from(" + named(fact) + ")" + (ranks == null ? "" : ".ranks(" + named(ranks) + ")");
    }
}
