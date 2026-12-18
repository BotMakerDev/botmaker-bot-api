// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot;

import java.util.Iterator;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * Finds the one implementation a bot's runtime gives of a door of bot-api ({@link ServiceLoader}): a job bot-api
 * cannot do with the JDK alone, such as refreshing a fact or asking the person running the bot. Public since
 * 2026-12-18 so each package of bot-api finds its doors the same way; a bot has no use for it.
 */
public final class Doors {
    private Doors() {}

    /**
     * The first {@code door} beside this class, where a bot's runtime sits on its own classpath, else on the thread's
     * context loader (this class may come parent-first from a host while the runtime is a plugin's); {@code none} when
     * neither has one.
     */
    public static <S> S find(Class<S> door, S none) {
        ClassLoader own = Doors.class.getClassLoader();
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        for (ClassLoader loader : new ClassLoader[] {own, context}) {
            if (loader == null) continue;
            try {
                Iterator<S> found = ServiceLoader.load(door, loader).iterator();
                if (found.hasNext()) return found.next();
            } catch (ServiceConfigurationError | LinkageError broken) {
                // A provider named but not loadable: the next loader, else none, said once so a broken runtime is told
                // apart from none.
                System.err.println("[BotMaker] " + door.getSimpleName() + " cannot be loaded here: " + broken);
            }
        }
        return none;
    }
}
