// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.chains;

import java.lang.reflect.Array;
import java.lang.reflect.Executable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One call a value was built by, as {@link Chains} keeps it: what the host writes back as Java and replays to know
 * which calls a later one overrides.
 */
public sealed interface Call permits Call.Invoked, Call.Opaque {

    /**
     * A factory, constructor or link that ran: the member and the arguments it was given, a varargs array as one
     * argument.
     *
     * @param method the public method or constructor the bot's Java names; a constructor starts a chain as a factory
     *               does, written {@code new Owner(…)}
     * @param args   its arguments, in order, nulls kept
     */
    record Invoked(Executable method, List<Object> args) implements Call {

        /** Copies {@code args} and the arrays in them, so a caller's array changed later changes no recorded call. */
        public Invoked {
            Object[] copy = args.toArray();
            for (int i = 0; i < copy.length; i++) copy[i] = copied(copy[i]);
            args = Collections.unmodifiableList(Arrays.asList(copy));
        }

        private static Object copied(Object arg) {
            if (arg == null || !arg.getClass().isArray()) return arg;
            int length = Array.getLength(arg);
            Object copy = Array.newInstance(arg.getClass().getComponentType(), length);
            for (int i = 0; i < length; i++) Array.set(copy, i, copied(Array.get(arg, i)));
            return copy;
        }

        /** Whether {@code other} is the same call with equal arguments, arrays compared by their elements. */
        public boolean same(Call other) {
            return other instanceof Invoked invoked && method.equals(invoked.method)
                    && Arrays.deepEquals(args.toArray(), invoked.args.toArray());
        }
    }

    /**
     * A call the host read but could not run (it used an argument the host only holds as text): kept so the bot's
     * Java is written back as it was, and skipped when the chain is replayed.
     *
     * @param name   the method's name, what an editor labels the call by
     * @param source the call as the bot wrote it, {@code check(Facts::x)}
     */
    record Opaque(String name, String source) implements Call {}
}
