// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.chains;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A mini {@code Do} whose factories and links call {@link Chains#record} by hand, as the weaver's wrappers will:
 * each public method answering the type records itself after its body ran.
 */
public record HandWoven(String input, List<String> serves, String then, boolean isFree, Cond until, List<String> ways) {

    /** A condition held as its text, as a stand-in is. */
    public record Cond(String text) {}

    private static final String SELF = "Lcom/botmaker/bot/chains/HandWoven;";

    private static HandWoven rec(HandWoven receiver, HandWoven result, String name, String params, Object... args) {
        return (HandWoven) Chains.record(receiver, result, HandWoven.class, name, "(" + params + ")" + SELF, args);
    }

    public static HandWoven press(String input) {
        return rec(null, new HandWoven(input, List.of(), null, false, null, List.of()), "press", "Ljava/lang/String;",
                input);
    }

    public static HandWoven pressFirst(String way, String input) {
        return rec(null, new HandWoven(input, List.of(), null, false, null, List.of(way)), "pressFirst",
                "Ljava/lang/String;Ljava/lang/String;", way, input);
    }

    public static HandWoven $named(String name) {
        return rec(null, new HandWoven(name, List.of(), null, false, null, List.of()), "$named", "Ljava/lang/String;",
                name);
    }

    public HandWoven or(String way, String input) {
        List<String> all = new ArrayList<>(ways);
        all.add(way + "=" + input);
        return rec(this, new HandWoven(this.input, serves, then, isFree, until, all), "or",
                "Ljava/lang/String;Ljava/lang/String;", way, input);
    }

    public HandWoven serves(String... goals) {
        if (Arrays.asList(goals).contains("")) throw new IllegalArgumentException("empty");
        List<String> all = new ArrayList<>(serves);
        all.addAll(Arrays.asList(goals));
        return rec(this, new HandWoven(input, all, then, isFree, until, ways), "serves", "[Ljava/lang/String;",
                (Object) goals);
    }

    public HandWoven then(String bot) {
        return rec(this, new HandWoven(input, serves, bot, isFree, until, ways), "then", "Ljava/lang/String;", bot);
    }

    public HandWoven until(Cond condition) {
        return rec(this, new HandWoven(input, serves, then, isFree, condition, ways), "until",
                "Lcom/botmaker/bot/chains/HandWoven$Cond;", condition);
    }

    public HandWoven check(Cond condition) {
        if (condition.text().isEmpty()) throw new IllegalArgumentException("empty");
        return rec(this, this, "check", "Lcom/botmaker/bot/chains/HandWoven$Cond;", condition);
    }

    /** A link made of another public link: its own call is what the chain keeps. */
    public HandWoven free() {
        return rec(this, with(true), "free", "");
    }

    public HandWoven with(boolean free) {
        return rec(this, new HandWoven(input, serves, then, free, until, ways), "with", "Z", free);
    }
}
