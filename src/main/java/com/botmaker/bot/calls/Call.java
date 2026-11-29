// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

/**
 * A call of a linked bot, built by {@link Calls#bot} and then run. Room is left here for what a call may later say
 * (an entry of a bot with several), so a call is built before it runs.
 */
public final class Call {

    private final CalledBot bot;

    Call(CalledBot bot) {
        this.bot = bot;
    }

    /** The bot this call runs. */
    public CalledBot bot() {
        return bot;
    }

    /**
     * Runs the called bot and waits for its end. The host runs it in a process of its own, with this caller's values
     * of its parameters and this run's claims (its place, its account) lent to it until it ends.
     */
    public CallResult run() {
        return Calls.current().run(bot);
    }
}
