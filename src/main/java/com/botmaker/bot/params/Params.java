// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.io.Serializable;
import java.util.Iterator;
import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.function.Function;

/**
 * What a run does with a parameter of the bot, named by its method (2026-11-04; in bot-api since 2026-11-29).
 *
 * <pre>{@code
 * Params.set(Progress::level, 5);                                 // kept in params/, seen at once
 * int level = Params.get(Progress::level);                        // what this run wrote, else the method's value
 * Optional<Integer> known = Params.known(Progress::level);        // a game fact: empty while unknown or stale
 * }</pre>
 *
 * <p>Only a parameter marked {@code @Param.Shown(changes = Param.Changes.DURING_RUN)} can be set or forgotten. Calling
 * the method directly reads the value this run was compiled with, so a run reads what it may have set through
 * {@link #get} or {@link #known}. A condition on a parameter is its plugin's: the SDK's {@code Need.when}.
 *
 * <p>Each call is answered by the {@link Service} the bot's runtime provides ({@link ServiceLoader}, the SDK's); with
 * none, each call is refused.
 */
public final class Params {

    private Params() {}

    /** A parameter, written as its method reference: {@code Progress::level}. A lambda is refused. */
    @FunctionalInterface
    public interface Of<G, T> extends Function<G, T>, Serializable {}

    /**
     * Answers each call of {@link Params}: implemented by the bot's runtime only, found by {@link ServiceLoader}, so a
     * member added later is abstract. Each method is the one of {@link Params} of the same name.
     */
    public interface Service {

        /** See {@link Params#set}. */
        <G, T> void set(Of<G, T> parameter, T value);

        /** See {@link Params#get}. */
        <G, T> T get(Of<G, T> parameter);

        /** See {@link Params#known}. */
        <G, T> Optional<T> known(Of<G, T> parameter);

        /** See {@link Params#forget}. */
        <G, T> void forget(Of<G, T> parameter);

        /** See {@link Params#refresh}. */
        <G, T> Optional<T> refresh(Of<G, T> parameter);
    }

    /**
     * Makes {@code value} the parameter's value: this run sees it at once, and it is written into the bot's
     * {@code params/} folder for the next run, with the time. A value that cannot be written (no source beside the
     * run, a type the plugins cannot spell) stays in memory for this run, with one warning.
     *
     * @throws IllegalArgumentException for a parameter that changes outside a run, or a lambda
     */
    public static <G, T> void set(Of<G, T> parameter, T value) {
        service().set(parameter, value);
    }

    /** The parameter's value: what this run set, else what its method returns. Unknown or stale reads the same. */
    public static <G, T> T get(Of<G, T> parameter) {
        return service().get(parameter);
    }

    /**
     * The parameter's value if it is known. A game fact is unknown until a run writes it, and again once its reading
     * is past what the readout feeding it holds; any other parameter answers its value.
     */
    public static <G, T> Optional<T> known(Of<G, T> parameter) {
        return service().known(parameter);
    }

    /**
     * Sets the parameter back to its starting value, without a time. A game fact is unknown again for the rest of this
     * run; {@link #get} answers the value the run was compiled with until the next run.
     *
     * @throws IllegalArgumentException for a parameter that changes outside a run, or a lambda
     */
    public static <G, T> void forget(Of<G, T> parameter) {
        service().forget(parameter);
    }

    /**
     * Goes to the screen whose readout feeds the fact and answers it there, read unless it was known and young enough;
     * empty when the way or the read fails. Coming back is the caller's. A parameter no readout feeds goes nowhere and
     * answers {@link #known}.
     */
    public static <G, T> Optional<T> refresh(Of<G, T> parameter) {
        return service().refresh(parameter);
    }

    private static Service service() {
        return Found.SERVICE;
    }

    /** The runtime's service, looked up once, on the first call. */
    private static final class Found {

        static final Service SERVICE = find();

        /**
         * Looks beside this class first, where a bot's runtime sits on its own classpath, then on the thread's
         * context loader: this class may come parent-first from a host while the runtime is a plugin's.
         */
        private static Service find() {
            ClassLoader own = Params.class.getClassLoader();
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            for (ClassLoader loader : new ClassLoader[] {own, context}) {
                if (loader == null) continue;
                try {
                    Iterator<Service> found = ServiceLoader.load(Service.class, loader).iterator();
                    if (found.hasNext()) return found.next();
                } catch (ServiceConfigurationError broken) {
                    // a provider named but not loadable: the next loader, else none
                }
            }
            return None.NONE;
        }
    }

    /** No runtime on the classpath (a plain {@code java}, a test of bot-api alone): every call is refused. */
    private enum None implements Service {
        NONE;

        @Override
        public <G, T> void set(Of<G, T> parameter, T value) {
            throw new IllegalStateException("A parameter is set only in a BotMaker run");
        }

        @Override
        public <G, T> T get(Of<G, T> parameter) {
            throw new IllegalStateException("A parameter is read only in a BotMaker run");
        }

        @Override
        public <G, T> Optional<T> known(Of<G, T> parameter) {
            return Optional.ofNullable(get(parameter));
        }

        @Override
        public <G, T> void forget(Of<G, T> parameter) {
            throw new IllegalStateException("A parameter is forgotten only in a BotMaker run");
        }

        @Override
        public <G, T> Optional<T> refresh(Of<G, T> parameter) {
            return known(parameter);
        }
    }
}
