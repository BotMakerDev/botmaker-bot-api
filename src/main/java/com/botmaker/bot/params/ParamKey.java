// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import java.lang.reflect.Method;

/**
 * A parameter's identity in a run's {@link RunValues}: its group class and method name, made from the {@link Method}
 * itself so no caller types it by hand. {@link #text()} is for files and the wire only.
 *
 * @param owner  the parameter group's binary class name
 * @param method the parameter's method name
 */
public record ParamKey(String owner, String method) {

    /** The key of {@code parameter}. */
    public static ParamKey of(Method parameter) {
        return new ParamKey(parameter.getDeclaringClass().getName(), parameter.getName());
    }

    /** {@code owner#method}, how a file or a call carries the key. */
    public String text() {
        return owner + "#" + method;
    }

    /**
     * The key {@code text} spells.
     *
     * @throws IllegalArgumentException when it is not {@code owner#method}
     */
    public static ParamKey parse(String text) {
        int hash = text.indexOf('#');
        if (hash <= 0 || hash == text.length() - 1) {
            throw new IllegalArgumentException("Not a parameter key: " + text);
        }
        return new ParamKey(text.substring(0, hash), text.substring(hash + 1));
    }
}
