// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.reflect.Method;
import java.util.OptionalLong;
import java.util.ServiceLoader;

/**
 * What only a runtime that reads the game knows of a parameter: which groups are game facts, how long a reading of
 * one holds, and how to read it again (the SDK's screens and readouts, 2026-11-29). Implemented by the bot's runtime
 * only, found by {@link ServiceLoader}; with none, no group is a group of facts and {@link Params#refresh} answers
 * {@link Params#known}.
 */
public interface Refresh {

    /** Whether {@code group} is a group of game facts, unknown until a run writes them. */
    boolean isFacts(Class<?> group);

    /** How long a reading of {@code parameter} holds; empty when nothing reads it, so it never goes stale. */
    OptionalLong holdsMs(Method parameter);

    /**
     * Goes where {@code parameter} is read and reads it unless it is known and young enough: whether it may be
     * answered as known now. A parameter nothing reads goes nowhere and answers {@code true}.
     */
    boolean refresh(Method parameter);
}
