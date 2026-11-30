// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.calls;

import com.botmaker.bot.params.Param;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkTest {

    @Param
    static class Mine {
        String account() {
            return "me";
        }
    }

    @Param
    static class A {
        String account() {
            return "";
        }
    }

    @Param
    static class B {
        String login() {
            return "";
        }
    }

    @Test
    void intoKeepsOrderAndLeavesTheFirstUnchanged() {
        Link<String> alone = Link.of(Mine::account);

        Link<String> linked = alone.into(A::account).into(B::login);

        assertEquals("account", linked.mine().getName());
        assertEquals(Mine.class, linked.mine().getDeclaringClass());
        assertEquals(List.of(A.class, B.class), linked.theirs().stream().map(Method::getDeclaringClass).toList());
        assertTrue(alone.theirs().isEmpty());
    }
}
