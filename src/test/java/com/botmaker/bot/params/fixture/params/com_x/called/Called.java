// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params.fixture.params.com_x.called;

import com.botmaker.bot.params.Param;
import com.botmaker.bot.params.fixture.Login;

/** The fixture bot's copy of a called bot's group, or a plugin's group. */
@Param
public class Called {

    public Login login() {
        return new Login("called");
    }
}
