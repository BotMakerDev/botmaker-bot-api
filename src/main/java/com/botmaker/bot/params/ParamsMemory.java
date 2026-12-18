// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.params;

import com.botmaker.bot.Doors;

import java.io.Serializable;
import java.lang.invoke.MethodType;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongSupplier;

/**
 * This run's memory of its parameters, behind {@link Params} (2026-11-04 in the SDK's {@code RunParams}, here since
 * 2026-11-29): what the run set, held so it sees it at once, with the time each was kept, and what it forgot. Nothing
 * here outlives the run (2026-12-04: the next run's values are the core's, told each change through {@link Kept});
 * whether a fact is stale asks the {@link Refresh}.
 *
 * <p>For a bot's runtime, which names parameters by method and moves the memory to reloaded classes; a bot uses
 * {@link Params}. Reflection and the JDK only.
 */
public final class ParamsMemory {

    private static final Map<Class<?>, Method> REFERENCES = new ConcurrentHashMap<>();
    /** The parts found, by their reference's class: {@code Login::email}. */
    private static final Map<Class<?>, Part> PARTS = new ConcurrentHashMap<>();
    private static volatile List<Class<?>> groups = List.of();
    private static final Map<Method, Held> SET = new HashMap<>();
    /** What this run forgot, with when: what it was compiled with no longer counts, nor a reading heard older. */
    private static final Map<Method, Long> FORGOTTEN = new HashMap<>();
    /** The loader of the bot's classes now, once a generation loaded them again; null for the first. */
    private static ClassLoader generation;
    private static LongSupplier clock = System::currentTimeMillis;

    /** A value this run set, and when it was last read or set. */
    private record Held(Object value, long at) {}

    /**
     * A part of a record parameter (2026-11-17): {@code Login::email} names the email of the bot's one parameter of
     * type {@code Login}, its own groups' before any other's.
     *
     * @param parameter the one parameter of the record's type, {@code SignInParams.login}
     * @param accessor  the record's accessor, {@code Login.email}
     */
    public record Part(Method parameter, Method accessor) {}

    private ParamsMemory() {}

    /** Sets the parameter {@code reference} names; see {@link Params#set}. */
    public static void set(Serializable reference, Object value) {
        setParameter(parameterOf(reference), value);
    }

    /** Sets {@code parameter}, a method of a {@code @Param} class: what a read of the game keeps, too. */
    public static void setParameter(Method parameter, Object value) {
        requireDuringRun(parameter, "set");
        // The generics let a String through to any parameter (T widens to Object); the writer would spell some such
        // text as Java, and the next read of the value would not be of the parameter's type.
        if (!holds(parameter, value)) {
            Class<?> type = MethodType.methodType(parameter.getReturnType()).wrap().returnType();
            throw new IllegalArgumentException(name(parameter) + " holds a " + type.getSimpleName() + ", not "
                    + (value == null ? "null" : "a " + value.getClass().getSimpleName()) + ".");
        }
        synchronized (ParamsMemory.class) {
            long at = clock.getAsLong();
            SET.put(parameter, new Held(value, at));
            FORGOTTEN.remove(parameter);
            // Told under the lock: two threads' changes reach the host in the order this memory took them.
            kept.set(parameter, value, at);
        }
    }

    /**
     * Hears {@code value} of {@code parameter}, a reading another run kept at {@code atMillis} (2026-12-05, spec
     * {@code 2026-12-04-params-variants-design.md} § Live runs): held only when newer than what this run holds, and
     * never told to the host, whose store it came from. False when ignored: older, or not of the parameter's type.
     */
    public static synchronized boolean heard(Method parameter, Object value, long atMillis) {
        if (!holds(parameter, value)) return false;
        // A method of classes a later generation replaced: held under it, no read would find it.
        if (generation != null && parameter.getDeclaringClass().getClassLoader() != generation) return false;
        OptionalLong holds = keptAt(parameter);
        if (holds.isPresent() && holds.getAsLong() >= atMillis) return false;
        Long forgot = FORGOTTEN.get(parameter);
        if (forgot != null && forgot >= atMillis) return false;
        SET.put(parameter, new Held(value, atMillis));
        FORGOTTEN.remove(parameter);
        return true;
    }

    /** Whether {@code parameter} can hold {@code value}: of its type, and null only for an object. */
    private static boolean holds(Method parameter, Object value) {
        Class<?> type = MethodType.methodType(parameter.getReturnType()).wrap().returnType();
        return value == null ? !parameter.getReturnType().isPrimitive() : type.isInstance(value);
    }

    /** What this run set for {@code parameter}, or empty. */
    public static synchronized Optional<Object> setValue(Method parameter) {
        return Optional.ofNullable(SET.get(parameter)).map(Held::value);
    }

    /** What this run set for the parameter {@code reference} names, else what {@code method} answers on its group. */
    public static <G, T> T get(Serializable reference, Function<G, T> method) {
        Optional<Part> part = partOf(reference);
        if (part.isPresent()) {
            Object whole = whole(part.get().parameter());
            @SuppressWarnings("unchecked")
            Function<Object, T> accessor = (Function<Object, T>) (Function<?, T>) method;
            return whole == null ? null : accessor.apply(whole);
        }
        Method parameter = parameterOf(reference);
        synchronized (ParamsMemory.class) {
            Held held = SET.get(parameter);
            if (held != null) {
                @SuppressWarnings("unchecked")
                T value = (T) held.value();
                return value;
            }
        }
        try {
            Constructor<?> made = parameter.getDeclaringClass().getDeclaredConstructor();
            made.setAccessible(true);
            @SuppressWarnings("unchecked")
            G group = (G) made.newInstance();
            return method.apply(group);
        } catch (ReflectiveOperationException unmade) {
            throw new IllegalStateException(name(parameter) + " cannot be read: " + unmade.getMessage(), unmade);
        }
    }

    /** The value of the parameter {@code reference} names, if it is known; see {@link Params#known}. */
    public static <G, T> Optional<T> known(Serializable reference, Function<G, T> method) {
        if (partOf(reference).isPresent()) return Optional.ofNullable(get(reference, method));
        Method parameter = parameterOf(reference);
        if (!parameter.getDeclaringClass().isAnnotationPresent(Facts.class)) return Optional.ofNullable(get(reference, method));
        OptionalLong at = keptAt(parameter);
        boolean answers = at.isPresent() && !stale(parameter, at.getAsLong());
        return answers ? Optional.ofNullable(get(reference, method)) : Optional.empty();
    }

    /** Reads the parameter {@code reference} names again where the game shows it; see {@link Params#refresh}. */
    public static <G, T> Optional<T> refresh(Serializable reference, Function<G, T> method) {
        return Found.REFRESH.refresh(parameterOf(reference)) ? known(reference, method) : Optional.empty();
    }

    /**
     * When {@code parameter}'s value was kept: by this run, else as compiled ({@code @Param.Kept}); empty when never,
     * forgotten, or the compiled time does not read.
     */
    public static synchronized OptionalLong keptAt(Method parameter) {
        Held held = SET.get(parameter);
        if (held != null) return OptionalLong.of(held.at());
        Param.Kept kept = parameter.getAnnotation(Param.Kept.class);
        if (kept == null || FORGOTTEN.containsKey(parameter)) return OptionalLong.empty();
        try {
            return OptionalLong.of(Instant.parse(kept.at()).toEpochMilli());
        } catch (DateTimeParseException unreadable) {
            return OptionalLong.empty();
        }
    }

    /**
     * Whether a value kept at {@code at} is past what holds for {@code parameter} ({@link Refresh#holdsMs}). A fact
     * nothing reads never goes stale.
     */
    public static boolean stale(Method parameter, long at) {
        // The door is found, and asked, outside the memory's lock: its runtime may read the memory as it loads.
        OptionalLong holds = Found.REFRESH.holdsMs(parameter);
        return holds.isPresent() && now() - at > holds.getAsLong();
    }

    private static synchronized long now() {
        return clock.getAsLong();
    }

    /**
     * Sets the parameter {@code reference} names back to its starting value, without a time; see {@link Params#forget}.
     * The source a run was compiled from cannot change under it: within this run the fact stays unknown, while
     * {@link #get} answers the compiled body until the next run.
     */
    public static void forget(Serializable reference) {
        Method parameter = parameterOf(reference);
        requireDuringRun(parameter, "forget");
        synchronized (ParamsMemory.class) {
            SET.remove(parameter);
            FORGOTTEN.put(parameter, clock.getAsLong());
            kept.forgot(parameter);
        }
    }

    /**
     * What keeps a run's change of a parameter for the next runs: the host's, installed by the run's agent before the
     * bot's {@code main} ({@link #keepWith}). A fact is told too: the host files it by its group's scope, with the
     * time it was read.
     */
    public interface Kept {

        /** {@code parameter} was set to {@code value} during the run, at {@code atMillis} (epoch milliseconds). */
        void set(Method parameter, Object value, long atMillis);

        /** {@code parameter} was set back to its starting value during the run: a fact, unknown again. */
        void forgot(Method parameter);
    }

    private static final Kept NO_HOST = new Kept() {
        @Override
        public void set(Method parameter, Object value, long atMillis) {
            // No host: a value set lasts the run.
        }

        @Override
        public void forgot(Method parameter) {
            // No host: nothing to forget beyond the run.
        }
    };
    private static volatile Kept kept = NO_HOST;

    /** Installs the host's {@link Kept}, which hears each later set and forget of a parameter, a fact's too. */
    public static void keepWith(Kept to) {
        kept = Objects.requireNonNull(to, "kept");
    }

    private static void requireDuringRun(Method parameter, String doing) {
        Param.Shown shown = parameter.getAnnotation(Param.Shown.class);
        if (shown == null || shown.changes() != Param.Changes.DURING_RUN) {
            throw new IllegalArgumentException(name(parameter) + " changes outside a run, so a run cannot " + doing
                    + " it: mark it @Param.Shown(changes = Param.Changes.DURING_RUN).");
        }
    }

    /** The method {@code reference} names, which must be a parameter of a {@code @Param} class. */
    public static Method parameterOf(Serializable reference) {
        Objects.requireNonNull(reference, "parameter");
        return REFERENCES.computeIfAbsent(reference.getClass(), type -> resolve(reference));
    }

    private static Method resolve(Serializable reference) {
        Method method = named(reference);
        Class<?> group = method.getDeclaringClass();
        if (isPart(method) && group.isRecord()) {
            throw new IllegalArgumentException(group.getSimpleName() + "::" + method.getName() + " is a part of a "
                    + group.getSimpleName() + " parameter: set or forget the whole parameter.");
        }
        if (!group.isAnnotationPresent(Param.class)) {
            throw new IllegalArgumentException(group.getName() + "." + method.getName() + " is not a parameter: "
                    + group.getName() + " is not marked @Param. Name a parameter by its method reference"
                    + (isPart(method) ? ", or set or forget the whole " + group.getSimpleName() + " parameter." : "."));
        }
        return method;
    }

    /** The method {@code reference} is written as, a method reference. */
    private static Method named(Serializable reference) {
        try {
            Method replace = reference.getClass().getDeclaredMethod("writeReplace");
            replace.setAccessible(true);
            SerializedLambda form = (SerializedLambda) replace.invoke(reference);
            String owner = form.getImplClass().replace('/', '.');
            Class<?> group = Class.forName(owner, false, reference.getClass().getClassLoader());
            return group.getDeclaredMethod(form.getImplMethodName());
        } catch (ReflectiveOperationException | ClassCastException notAReference) {
            throw new IllegalArgumentException("Name a parameter by its method reference, Progress::level.",
                    notAReference);
        }
    }

    /**
     * Whether {@code method} reads a part of a value, not a method of a {@code @Param} group: a record's component, or a
     * public getter of a value class with no {@code @Param} (the SDK's {@code Account::login}, 2026-11-28).
     */
    private static boolean isPart(Method method) {
        Class<?> owner = method.getDeclaringClass();
        if (owner.isAnnotationPresent(Param.class)) return false;
        if (owner.isRecord()) {
            return Arrays.stream(owner.getRecordComponents()).anyMatch(part -> part.getName().equals(method.getName()));
        }
        int modifiers = method.getModifiers();
        return Modifier.isPublic(modifiers) && !Modifier.isStatic(modifiers) && method.getParameterCount() == 0
                && method.getReturnType() != void.class;
    }

    /**
     * Whether {@code parameter} is of one of the bot's own groups: its package is {@code params}, or under
     * {@code params.bot}. A group under any other folder of {@code params} is a plugin's, or a called bot's copy.
     */
    private static boolean isOwn(Method parameter) {
        List<String> names = List.of(parameter.getDeclaringClass().getPackageName().split("\\."));
        int params = names.lastIndexOf("params");
        return params >= 0 && (params == names.size() - 1 || names.get(params + 1).equals("bot"));
    }

    /**
     * The part {@code reference} names, when it names a part of a value; empty for a parameter. The bot's own groups
     * answer first (2026-11-30): the copy of a called bot's group, or a plugin's, counts only when no own group holds
     * the value's type.
     *
     * @throws IllegalArgumentException when no group holds a parameter of the value's type, or several that count
     */
    public static Optional<Part> partOf(Serializable reference) {
        Objects.requireNonNull(reference, "parameter");
        Part known = PARTS.get(reference.getClass());
        if (known != null) return Optional.of(known);
        if (REFERENCES.containsKey(reference.getClass())) return Optional.empty();
        Method method = named(reference);
        if (!isPart(method)) return Optional.empty();
        Class<?> record = method.getDeclaringClass();
        List<Method> all = groups.stream()
                .filter(group -> group.isAnnotationPresent(Param.class))
                .flatMap(group -> Arrays.stream(group.getDeclaredMethods()))
                .filter(each -> each.getReturnType() == record && each.getParameterCount() == 0
                        && !Modifier.isStatic(each.getModifiers()) && !each.isSynthetic())
                .toList();
        List<Method> own = all.stream().filter(ParamsMemory::isOwn).toList();
        List<Method> holding = own.isEmpty() ? all : own;
        String said = record.getSimpleName() + "::" + method.getName() + " names a part of a " + record.getSimpleName();
        if (holding.isEmpty()) {
            throw new IllegalArgumentException(said + ", and the bot has no parameter of that type: give a @Param"
                    + " group one, " + record.getSimpleName() + " " + lowerFirst(record.getSimpleName()) + "().");
        }
        if (holding.size() > 1) {
            throw new IllegalArgumentException(said + ", and the bot has " + holding.size() + " parameters of that"
                    + " type (" + String.join(", ", holding.stream().map(ParamsMemory::name).toList())
                    + "): a part names its value's one parameter.");
        }
        Part part = new Part(holding.getFirst(), method);
        PARTS.put(reference.getClass(), part);
        return Optional.of(part);
    }

    /**
     * The parameter groups a part is looked for in: the bot's, which its runtime gives as it starts, or a test's.
     * Forgets the parts found among the last ones.
     */
    public static void groups(List<Class<?>> all) {
        groups = List.copyOf(all);
        PARTS.clear();
    }

    /**
     * The parameter of the {@link #groups} whose key is {@code key}, the first one; empty when none is, and while the
     * groups are of classes a generation loaded again, until the runtime gives the new ones.
     */
    public static Optional<Method> parameter(ParamKey key) {
        ClassLoader now;
        synchronized (ParamsMemory.class) {
            now = generation;
        }
        for (Class<?> group : groups) {
            if (now != null && group.getClassLoader() != now) continue;
            for (Method each : group.getDeclaredMethods()) {
                if (ParamKey.of(each).filter(key::equals).isPresent()) return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    /** The whole value of {@code parameter}: what this run set, else what its method answers. */
    private static Object whole(Method parameter) {
        synchronized (ParamsMemory.class) {
            Held held = SET.get(parameter);
            if (held != null) return held.value();
        }
        try {
            Constructor<?> made = parameter.getDeclaringClass().getDeclaredConstructor();
            made.setAccessible(true);
            parameter.setAccessible(true);
            return parameter.invoke(made.newInstance());
        } catch (InvocationTargetException thrown) {
            if (thrown.getCause() instanceof RuntimeException failed) throw failed;
            throw new IllegalStateException(name(parameter) + " cannot be read: " + thrown.getCause(), thrown);
        } catch (ReflectiveOperationException unmade) {
            throw new IllegalStateException(name(parameter) + " cannot be read: " + unmade.getMessage(), unmade);
        }
    }

    private static String lowerFirst(String name) {
        return name.isEmpty() ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    private static String name(Method parameter) {
        return parameter.getDeclaringClass().getSimpleName() + "." + parameter.getName();
    }

    /**
     * Forgets what this run set, forgot and found, and its host's {@link Kept}, and times it by the system clock: a new
     * run, for a test.
     */
    public static synchronized void startOver() {
        clock = System::currentTimeMillis;
        kept = NO_HOST;
        generation = null;
        SET.clear();
        FORGOTTEN.clear();
        REFERENCES.clear();
        PARTS.clear();
    }

    /** Times this run by {@code now}, for a test. */
    public static synchronized void clock(LongSupplier now) {
        clock = now;
    }

    /**
     * The bot's classes are loaded again by {@code loader} (a generation of a run exploring on its own, 2026-11-09):
     * method references resolve afresh, and what this run set or forgot moves to the same parameter of the new
     * classes, by class and method name. A parameter the new classes no longer have is dropped. A value of a type the
     * bot declares is an instance of the old classes: an enum constant moves by its name, any other such value is
     * dropped, and the new classes read their compiled value. Called while nothing of the old classes runs.
     */
    public static synchronized void newGeneration(ClassLoader loader) {
        REFERENCES.clear();
        PARTS.clear();
        Map<Method, Held> set = new HashMap<>();
        SET.forEach((parameter, held) -> again(parameter, loader).ifPresent(now -> movedValue(held, parameter, loader)
                .ifPresent(moved -> set.put(now, moved))));
        SET.clear();
        SET.putAll(set);
        Map<Method, Long> forgotten = new HashMap<>();
        FORGOTTEN.forEach((parameter, at) -> again(parameter, loader).ifPresent(now -> forgotten.put(now, at)));
        FORGOTTEN.clear();
        FORGOTTEN.putAll(forgotten);
        generation = loader;
    }

    /** {@code held} for the reloaded classes: as it is, an enum constant of the bot's by name, or empty. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Optional<Held> movedValue(Held held, Method parameter, ClassLoader loader) {
        Object value = held.value();
        if (value == null || value.getClass().getClassLoader() != parameter.getDeclaringClass().getClassLoader()) {
            return Optional.of(held);
        }
        if (!(value instanceof Enum<?> constant)) return Optional.empty();
        try {
            Class<?> type = Class.forName(constant.getDeclaringClass().getName(), false, loader);
            if (!type.isEnum()) return Optional.empty();
            return Optional.of(new Held(Enum.valueOf((Class) type, constant.name()), held.at()));
        } catch (ReflectiveOperationException | LinkageError | IllegalArgumentException gone) {
            return Optional.empty();
        }
    }

    /** {@code parameter} as {@code loader} loads its class, or empty when that class or method is gone. */
    private static Optional<Method> again(Method parameter, ClassLoader loader) {
        try {
            return Optional.of(Class.forName(parameter.getDeclaringClass().getName(), false, loader)
                    .getDeclaredMethod(parameter.getName()));
        } catch (ReflectiveOperationException | LinkageError gone) {
            return Optional.empty();
        }
    }

    /** The runtime's doors, looked up once, on the first use. */
    private static final class Found {

        static final Refresh REFRESH = Doors.find(Refresh.class, new Refresh() {
            @Override
            public OptionalLong holdsMs(Method parameter) {
                return OptionalLong.empty();
            }

            @Override
            public boolean refresh(Method parameter) {
                return true;
            }
        });
    }
}
