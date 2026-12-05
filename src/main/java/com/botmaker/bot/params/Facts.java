// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.keys.Key;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A {@code @Param} group of what the bot learned while running (2026-12-05): each method a fact, its type the fact's,
 * written during a run and unknown until then. A fact is the bot's knowledge, whatever its plugins: a bot with none
 * keeps facts too. Its method's body before any write is only there to compile.
 *
 * <pre>{@code
 * @Param
 * @Facts(scope = Server.class)
 * public class Market {
 *     @Param.Shown(changes = Param.Changes.DURING_RUN)
 *     public int price() { return 0; }
 * }
 * }</pre>
 *
 * <p>A fact or a parameter: does the user set it? Then it is a parameter, even one a run may change
 * ({@code DURING_RUN}), kept once per bot on this PC. Does only the game say it? Then it is a fact, kept per scope.
 *
 * <p>Only a run writes the values: a host locks the group's code whole, so nobody types a value the run will
 * overwrite, and shows the values read-only.
 *
 * <p>A fact outlives its run: the host keeps it on this PC, with the time it was read ({@link Param.Kept}), filed by
 * its scope: the run's own scope (what its plugins dealt it, such as a game world) and the run's value of each
 * {@link Key} type {@link #scope} names. By default that is the run's identity ({@link Key.Identity}), so a run on one
 * account never sees another's facts; a group of a server's facts names the bot's {@code Server} key and is seen by
 * every run on that server; {@code scope = {}} files it by the run's own scope alone. Facts whose scope holds a lock the
 * run holds alone are that run's; others are shared, the newest reading winning.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Facts {

    /** The key types, beside the run's own scope, the group's facts are filed by. */
    Class<? extends Key>[] scope() default Key.Identity.class;
}
