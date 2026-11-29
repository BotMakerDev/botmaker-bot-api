// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import java.util.Objects;

/**
 * How a bot ends failed and says why, so whoever called it gets {@link CallResult.Failed} with those words. A bot run
 * alone ends the same way, its words in its log.
 */
public final class Ending {

    private Ending() {}

    /**
     * Ends this bot's run failed, saying {@code why}: throws {@link Failed}, which the run's agent reads as the run's
     * end. Never returns.
     */
    public static Failed fail(String why) {
        throw new Failed(Objects.requireNonNull(why, "why"));
    }

    /** What {@link #fail} throws; the run's agent maps it to the run's end. Not for a bot to catch. */
    public static final class Failed extends RuntimeException {

        private Failed(String why) {
            super(why);
        }

        /** The words the bot ended with. */
        public String why() {
            return getMessage();
        }
    }
}
