// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.Optional;
import java.util.ServiceLoader;

/**
 * Writes what a run keeps into the bot's {@code params/} folder, for the next run: the door {@link Params#set} and
 * {@link Params#forget} reach once the value is in memory. Implemented by the bot's runtime only, found by
 * {@link ServiceLoader} (the SDK's, 2026-11-29); with none, a kept value is held in memory for this run, with one
 * warning.
 *
 * <p>Called with the value already checked and held: a write that fails changes nothing the run reads, so an
 * implementation says why itself and never throws.
 */
public interface ParamsWriter {

    /** Writes {@code value} as {@code parameter}'s value, kept at {@code at} ({@code @Param.Kept}). */
    void keep(Method parameter, Object value, Instant at);

    /** Writes {@code parameter} back to its starting value, without a time. */
    void forget(Method parameter);

    /**
     * {@code value} as a Java expression with every class fully qualified, which a call carries to set the called
     * bot's parameter to a plugin's type; empty when no plugin of this bot can write it.
     */
    default Optional<String> java(Object value) {
        return Optional.empty();
    }

    /**
     * The value {@code java} writes, as a {@code type}: what a called run reads a call's value with. Empty when no
     * plugin of this bot reads it as one.
     */
    default Optional<Object> read(Type type, String java) {
        return Optional.empty();
    }
}
