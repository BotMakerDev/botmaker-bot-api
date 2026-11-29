// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import java.util.Objects;

/**
 * How a called bot's run ended, for its caller to go on by. A wait on the user is not an end: the call goes on, shown
 * on the caller's card, so there is no result for it.
 */
public sealed interface CallResult permits CallResult.Done, CallResult.Failed, CallResult.Stopped {

    /** The result in a few words, for the caller's log and status. */
    String words();

    /** The called bot's {@code main} returned: it did what it is for. */
    record Done() implements CallResult {
        @Override
        public String words() {
            return "done";
        }
    }

    /**
     * The called bot ended without doing it: {@link Ending#fail}, an exception out of its {@code main}, or a bot that
     * could not start (it does not compile, nobody serves it).
     *
     * @param why what it said, never blank
     */
    record Failed(String why) implements CallResult {
        public Failed {
            Objects.requireNonNull(why, "why");
            if (why.isBlank()) why = "it failed";
        }

        @Override
        public String words() {
            return "failed: " + why;
        }
    }

    /** Its user, or its caller's stop, stopped it. */
    record Stopped() implements CallResult {
        @Override
        public String words() {
            return "stopped";
        }
    }
}
