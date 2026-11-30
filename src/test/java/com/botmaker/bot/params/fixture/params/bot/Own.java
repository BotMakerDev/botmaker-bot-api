// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params.fixture.params.bot;

import com.botmaker.bot.params.Param;
import com.botmaker.bot.params.fixture.Login;

/** The fixture bot's own group. */
@Param
public class Own {

    public Login login() {
        return new Login("own");
    }
}
