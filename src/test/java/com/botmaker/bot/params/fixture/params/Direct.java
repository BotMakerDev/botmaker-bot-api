// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params.fixture.params;

import com.botmaker.bot.params.Param;
import com.botmaker.bot.params.fixture.Login;

/** An own group directly in {@code params}, outside {@code params.bot}. */
@Param
public class Direct {

    public Login login() {
        return new Login("direct");
    }
}
