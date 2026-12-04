// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.util.Optional;

/**
 * Spells a value as Java, for a call to carry to the bot it calls (2026-12-04; {@code ParamsWriter} until then, which
 * also wrote a kept value into the bot's {@code params/}). Implemented by the bot's runtime only, found by
 * {@link java.util.ServiceLoader}.
 */
public interface ValueSpeller {

    /**
     * {@code value} as a Java expression with every class fully qualified, which a call carries to set the called
     * bot's parameter to a plugin's type; empty when no plugin of this bot can write it.
     */
    Optional<String> java(Object value);
}
