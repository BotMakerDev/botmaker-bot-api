// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

/** A group of a bot's parameters, for the tests. */
@Param
public class Progress {

    @Param.Shown(changes = Param.Changes.DURING_RUN)
    public int level() {
        return 1;
    }

    public int cap() {
        return 10;
    }
}
