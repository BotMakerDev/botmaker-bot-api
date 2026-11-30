// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params.fixture.params.bot;

import com.botmaker.bot.params.Param;
import com.botmaker.bot.params.fixture.Login;

/** A second own group holding the same type. */
@Param
public class Spare {

    public Login login() {
        return new Login("spare");
    }
}
