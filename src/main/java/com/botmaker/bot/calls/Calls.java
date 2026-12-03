// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Calls another bot from this bot's run: {@code Calls.bot(Bots.GOOGLE_CHOOSE_ACCOUNT).run()}. The bots a run may call
 * are the ones its pom links, each a constant of its {@code calls/Bots.java}.
 *
 * <p><b>Served by the run's agent.</b> Before the bot's {@code main}, the agent of a run the host started
 * {@linkplain #serve installs} the service that runs calls through the host. A run with none (a test, a bot started by
 * a plain {@code java}) has no host to run one: every call answers {@link CallResult.Failed}.
 */
public final class Calls {

    /** What runs the calls: the host's, installed by the run's agent. Implemented by the host only. */
    public interface Service {

        /**
         * Runs {@code bot} as this run's call and waits for its end, {@code with} the caller's parameters a call
         * named ({@link Call#with}), in order, and the called bot's parameters the call {@code sets}
         * ({@link Call#set}), by {@code pkg.Group#method}.
         */
        CallResult run(CalledBot bot, List<Method> with, Map<String, Object> sets);
    }

    private static final Service NONE = (bot, with, sets) -> new CallResult.Failed(
            "calls are served only in a BotMaker run");

    private static volatile Service service;

    private Calls() {}

    /** A call of {@code bot}, to run. */
    public static Call bot(CalledBot bot) {
        return new Call(Objects.requireNonNull(bot, "bot"));
    }

    /**
     * Runs {@code bot} and waits for its end, going on only when it did what it is for: a call that failed or was
     * stopped fails this run ({@link Ending#fail}), saying which bot and why ({@code "GoogleSignOut failed: no
     * account"}). The editor's built-in <i>Call a Bot</i> block, offered whatever the bot's plugins; {@code
     * bot(…).run()} is the call for code that goes on by its {@link CallResult}.
     */
    public static void call(CalledBot bot) {
        CallResult result = bot(bot).run();
        if (!(result instanceof CallResult.Done)) Ending.fail(bot.artifactId() + " " + result.words());
    }

    /**
     * Installs the service that runs this run's calls. For the run's agent, before the bot's {@code main}: the first
     * service installed stays for the whole run.
     *
     * @throws IllegalStateException when a service is already installed
     */
    public static synchronized void serve(Service served) {
        Objects.requireNonNull(served, "service");
        if (service != null) throw new IllegalStateException("This run's calls are already served");
        service = served;
    }

    static Service current() {
        Service served = service;
        return served == null ? NONE : served;
    }
}
