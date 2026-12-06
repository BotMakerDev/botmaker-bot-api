// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.pools;

import com.botmaker.bot.params.Params;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Rests what a pool dealt this run, so no run of any bot on this computer is dealt it for a while (2026-12-06, spec
 * {@code docs/superpowers/specs/2026-12-06-tool-walks-and-rests-design.md} § Rests): an account the game locked for
 * hours, a device that must cool down.
 *
 * <pre>{@code
 * if (lockedOut) {
 *     Rests.rest(Farm::account, Duration.ofHours(3), "Google locked its phone prompt");
 *     return;
 * }
 * }</pre>
 *
 * <p>A rest names a candidate this run holds: the one dealt for a parameter, or by the pool of a type. Every starter
 * leaves it out until its time, and says why fewer runs fit; the user lists and clears rests through the host.
 *
 * <p><b>Served by the run's agent.</b> Before the bot's {@code main}, the agent of a run the host started
 * {@linkplain #serve installs} the service that keeps this computer's rests. A run with none (a test, a bot started by
 * a plain {@code java}) was dealt nothing, so it rests nothing and says so on its error stream.
 */
public final class Rests {

    /**
     * What keeps the rests: the host's, installed by the run's agent. Implemented by the host only, so a member added
     * later is abstract and a host that forgets one does not compile.
     */
    public interface Service {

        /**
         * Rests what this run was dealt for {@code parameter}, else by the pool of {@code type}, until {@code time}
         * from now.
         *
         * @param parameter the parameter as {@code <group's binary name>#<method>}; empty to rest by type alone
         * @param type      the binary name of the parameter's type, or of the type a pool deals
         * @return empty when rested, else why not, in words
         */
        Optional<String> rest(Optional<String> parameter, String type, Duration time, String why);

        /**
         * Rests what this run was dealt for its identity, the bot's first parameter of a {@code Key.Identity} type in
         * the order the host declares them, until {@code time} from now.
         *
         * @return empty when rested, else why not, in words
         */
        Optional<String> restIdentity(Duration time, String why);
    }

    /** A run with no agent: dealt nothing, so nothing to rest. */
    private static final Service NONE = new Service() {
        private static final String WHY = "this run was started by no BotMaker host, so no pool dealt it anything";

        @Override
        public Optional<String> rest(Optional<String> parameter, String type, Duration time, String why) {
            return Optional.of(WHY);
        }

        @Override
        public Optional<String> restIdentity(Duration time, String why) {
            return Optional.of(WHY);
        }
    };

    private static volatile Service service;

    private Rests() {}

    /**
     * Rests what this run was dealt for {@code parameter}, or, when no pool of the bot fills that parameter, what the
     * pool of its type dealt it, for {@code time}.
     *
     * @param why the words every starter shows while it rests: why it may not be dealt
     * @return {@code false} when nothing was rested, its reason on the error stream
     * @throws IllegalArgumentException for a lambda in place of a method reference, a time not positive or blank words
     */
    public static <G, T> boolean rest(Params.Of<G, T> parameter, Duration time, String why) {
        Method method = methodOf(parameter);
        return rested(Optional.of(keyOf(method)), method.getReturnType(), time, why);
    }

    /**
     * Rests what this run was dealt for its identity, the bot's first parameter of a {@code keys.Key.Identity} type, as
     * the host names it, for {@code time}: what a plugin's runtime rests when it knows no parameter of the bot (the
     * SDK's end screen, an account Google locked).
     *
     * @param why the words every starter shows while it rests: why it may not be dealt
     * @return {@code false} when nothing was rested, its reason on the error stream
     * @throws IllegalArgumentException for a time not positive or blank words
     */
    public static boolean restIdentity(Duration time, String why) {
        String words = checked(time, why);
        Service served = service;
        return said((served == null ? NONE : served).restIdentity(time, words));
    }

    /** How the host names a parameter in a pool's hold: {@code <group's binary name>#<method>}. */
    static String keyOf(Method parameter) {
        return parameter.getDeclaringClass().getName() + "#" + parameter.getName();
    }

    /**
     * Rests what the pool of {@code type} dealt this run, for {@code time}.
     *
     * @param why the words every starter shows while it rests: why it may not be dealt
     * @return {@code false} when nothing was rested, its reason on the error stream
     * @throws IllegalArgumentException for a time not positive or blank words
     */
    public static <T> boolean rest(Class<T> type, Duration time, String why) {
        return rested(Optional.empty(), Objects.requireNonNull(type, "type"), time, why);
    }

    /**
     * Installs the service that keeps this run's rests. For the run's agent, before the bot's {@code main}: the first
     * service installed stays for the whole run.
     *
     * @throws IllegalStateException when a service is already installed
     */
    public static synchronized void serve(Service served) {
        Objects.requireNonNull(served, "service");
        if (service != null) throw new IllegalStateException("This run's rests are already served");
        service = served;
    }

    private static boolean rested(Optional<String> parameter, Class<?> type, Duration time, String why) {
        String words = checked(time, why);
        Service served = service;
        return said((served == null ? NONE : served).rest(parameter, type.getName(), time, words));
    }

    /** {@code why} stripped, once {@code time} and it are checked. */
    private static String checked(Duration time, String why) {
        Objects.requireNonNull(time, "time");
        if (time.isNegative() || time.isZero()) throw new IllegalArgumentException("A rest of " + time + " is no rest");
        if (why == null || why.isBlank()) throw new IllegalArgumentException("A rest says why");
        return why.strip();
    }

    /** Whether nothing was refused; a refusal goes to the error stream. */
    private static boolean said(Optional<String> refused) {
        refused.ifPresent(words -> System.err.println("[BotMaker] nothing rested: " + words));
        return refused.isEmpty();
    }

    /** The method a method reference names, read from its serialized form. */
    static Method methodOf(Serializable reference) {
        if (reference == null) throw new IllegalArgumentException("No method reference given");
        try {
            Method replace = reference.getClass().getDeclaredMethod("writeReplace");
            replace.setAccessible(true);
            SerializedLambda form = (SerializedLambda) replace.invoke(reference);
            if (form.getImplMethodName().startsWith("lambda$")) {
                throw new IllegalArgumentException("Name a parameter by its method reference, Farm::account");
            }
            Class<?> group = Class.forName(form.getImplClass().replace('/', '.'), false,
                    reference.getClass().getClassLoader());
            return group.getDeclaredMethod(form.getImplMethodName());
        } catch (ReflectiveOperationException | ClassCastException notAReference) {
            throw new IllegalArgumentException("Name a parameter by its method reference, Farm::account",
                    notAReference);
        }
    }
}
