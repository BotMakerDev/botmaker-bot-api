// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A class of the bot's {@code params} package that holds its <b>choices</b>: where a list parameter's entries are
 * picked from (2026-12-18, spec {@code docs/superpowers/specs/2026-12-12-ask-once-choices-design.md} § Learned list).
 *
 * <pre>{@code
 * @Choices
 * public final class Offered {
 *     public Choice<String> devices() {
 *         return Choice.from(Seen::devices).ranks(Account::codeDevices);
 *     }
 * }
 * }</pre>
 *
 * <p>Each instance method with no parameter returning a {@link Choice} is one: the Parameters window offers the
 * fact's entries for the parameter, and a run that reads such entries off the app adds them to the fact. Like a pool,
 * the class lives in the bot's {@code params/} package, is never a parameter itself, and the host reads it as values.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Choices {
}
