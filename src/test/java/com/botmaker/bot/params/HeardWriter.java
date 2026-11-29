// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The test runtime's writer, found by {@code ServiceLoader}: it records what it hears. */
public final class HeardWriter implements ParamsWriter {

    static final List<String> HEARD = new CopyOnWriteArrayList<>();

    @Override
    public void keep(Method parameter, Object value, Instant at) {
        HEARD.add("keep " + parameter.getName() + " " + value);
    }

    @Override
    public void forget(Method parameter) {
        HEARD.add("forget " + parameter.getName());
    }
}
