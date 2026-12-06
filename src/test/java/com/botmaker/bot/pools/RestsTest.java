// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.pools;

import com.botmaker.bot.params.Params;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestsTest {

    /** A group whose method a rest names. */
    public static final class Farm {
        public String account() {
            return "main";
        }
    }

    @Test
    void withNoAgentNothingRests() {
        assertFalse(Rests.rest(String.class, Duration.ofHours(1), "locked"));
    }

    @Test
    void aRestSaysWhyAndLastsAWhile() {
        assertThrows(IllegalArgumentException.class, () -> Rests.rest(String.class, Duration.ZERO, "locked"));
        assertThrows(IllegalArgumentException.class, () -> Rests.rest(String.class, Duration.ofMinutes(-1), "x"));
        assertThrows(IllegalArgumentException.class, () -> Rests.rest(String.class, Duration.ofHours(1), " "));
    }

    @Test
    void aParameterIsNamedAsTheHostNamesItsHold() {
        Params.Of<Farm, String> lambda = farm -> farm.account();
        assertThrows(IllegalArgumentException.class, () -> Rests.methodOf(lambda), "a lambda names no parameter");
        Params.Of<Farm, String> reference = Farm::account;
        assertEquals(Farm.class.getName() + "#account", Rests.keyOf(Rests.methodOf(reference)));
    }

    @Test
    void theRunsIdentityRestsOnlyThroughAHost() {
        assertFalse(Rests.restIdentity(Duration.ofHours(1), "locked"), "no agent");
        assertThrows(IllegalArgumentException.class, () -> Rests.restIdentity(Duration.ZERO, "locked"));
        assertThrows(IllegalArgumentException.class, () -> Rests.restIdentity(Duration.ofHours(1), ""));
    }

    /** The agent's service gets the type's binary name; a second service is refused. In a loader of its own. */
    @Test
    void aServedServiceIsAskedAndASecondIsRefused() throws Exception {
        URL classes = Rests.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader loader = new URLClassLoader(new URL[]{classes}, ClassLoader.getPlatformClassLoader())) {
            Class<?> rests = loader.loadClass(Rests.class.getName());
            Class<?> service = loader.loadClass(Rests.Service.class.getName());
            List<Object> asked = new ArrayList<>();
            Object served = Proxy.newProxyInstance(loader, new Class<?>[]{service}, (proxy, method, args) -> {
                asked.addAll(List.of(args));
                if (method.getName().equals("restIdentity")) return Optional.empty();
                return "java.lang.String".equals(args[1]) ? Optional.empty() : Optional.of("holds none");
            });
            Method serve = rests.getMethod("serve", service);
            Method rest = rests.getMethod("rest", Class.class, Duration.class, String.class);

            serve.invoke(null, served);
            assertTrue((Boolean) rest.invoke(null, String.class, Duration.ofHours(3), " locked "));
            assertEquals(List.of(Optional.empty(), "java.lang.String", Duration.ofHours(3), "locked"), asked);
            assertFalse((Boolean) rest.invoke(null, Integer.class, Duration.ofHours(3), "locked"));
            asked.clear();
            Method identity = rests.getMethod("restIdentity", Duration.class, String.class);
            assertTrue((Boolean) identity.invoke(null, Duration.ofHours(3), "locked "));
            assertEquals(List.of(Duration.ofHours(3), "locked"), asked);

            InvocationTargetException again = assertThrows(InvocationTargetException.class,
                    () -> serve.invoke(null, served));
            assertInstanceOf(IllegalStateException.class, again.getCause());
        }
    }
}
