// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.chains;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The calls each plugin value was built by (spec {@code 2026-12-11-recorded-chains-design.md}). A plugin's build
 * weaves every public method answering its own type so it reports here; the host reads a value off the bot's Java by
 * calling those methods, and writes one back by editing the old calls into the recorded ones. The plugin's author
 * writes nothing for it.
 *
 * <p>A woven class keeps its calls in a field of its own ({@link Recorded}), so recording costs a run next to nothing;
 * any other value is held weakly and by identity. Either way two equal values keep their own calls, and a value nobody
 * holds any more is forgotten with them.
 */
public final class Chains {

    private static final Calls CALLS = new Calls();

    private static final ClassValue<Map<String, Method>> METHODS = new ClassValue<>() {
        @Override
        protected Map<String, Method> computeValue(Class<?> owner) {
            Map<String, Method> byKey = new HashMap<>();
            for (Method method : owner.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())) continue;
                method.trySetAccessible();
                byKey.put(key(method.getName(), descriptor(method)), method);
            }
            return byKey;
        }
    };

    private Chains() {}

    /**
     * {@link #record(Object, Object, Method, Object[])} for code the build did not weave (a test's hand-written
     * value): the method is found by its owner, name and descriptor.
     */
    public static Object record(Object receiver, Object result, Class<?> owner, String name, String descriptor,
                                Object[] args) {
        Method method = METHODS.get(owner).get(key(name, descriptor));
        if (method == null) throw new IllegalStateException("no public " + owner.getName() + "." + name + descriptor);
        return record(receiver, result, method, args);
    }

    /**
     * What a woven method calls after its body ran: {@code result} was built by {@code method} on {@code receiver}
     * (null for a static factory, which starts a chain), from {@code args}, an array the caller gives up. A receiver
     * with no calls records none, so a value built by a constructor inside its own class, and all built from it, stays
     * without. Answers {@code result}.
     */
    public static Object record(Object receiver, Object result, Method method, Object[] args) {
        if (result == null || result == receiver) return result;   // a link that changed nothing adds no call
        List<Call> before;
        if (receiver == null) {
            before = List.of();
        } else {
            before = CALLS.get(receiver);
            if (before == null) return result;
        }
        // A result that has calls already is either the work of a link this one is made of (free() over with(…):
        // the outer call replaces the inner one) or a shared value a factory hands out again, whose calls stay.
        List<Call> had = CALLS.get(result);
        if (had != null && !oneMore(had, before)) return result;
        Call[] after = before.toArray(new Call[before.size() + 1]);
        after[before.size()] = new Call.Invoked(method, Arrays.asList(args));
        CALLS.put(result, List.of(after));
        return result;
    }

    /**
     * What a woven {@code new Owner(…)} calls once the value is built: {@code value} starts a chain at
     * {@code constructor}, from {@code args}, an array the caller gives up. The weaver records only constructions
     * outside the owner's own classes, so a link that builds its result by {@code new} records itself instead. A value
     * of a subclass records nothing: its constructor is not the one the bot would write.
     */
    public static void built(Object value, Constructor<?> constructor, Object[] args) {
        if (value == null || value.getClass() != constructor.getDeclaringClass()) return;
        CALLS.put(value, List.of(new Call.Invoked(constructor, Arrays.asList(args))));
    }

    /** Whether {@code had} is {@code before}, the same calls, and one more. */
    private static boolean oneMore(List<Call> had, List<Call> before) {
        if (had.size() != before.size() + 1) return false;
        for (int i = 0; i < before.size(); i++) {
            if (had.get(i) != before.get(i) && !had.get(i).equals(before.get(i))) return false;
        }
        return true;
    }

    /**
     * The bootstrap of a woven call site's method: the wrapper loads {@code owner}'s public {@code methodName} of
     * {@code type} once, as a dynamic constant, so recording looks nothing up.
     */
    public static Method method(MethodHandles.Lookup lookup, String constantName, Class<?> constantType,
                                Class<?> owner, String methodName, MethodType type) throws NoSuchMethodException {
        Method method = owner.getDeclaredMethod(methodName, type.parameterArray());
        method.trySetAccessible();
        return method;
    }

    /**
     * The bootstrap of a woven {@code new Owner(…)}: the call site loads {@code owner}'s public constructor of
     * {@code type}'s parameters once, as a dynamic constant.
     */
    public static Constructor<?> constructor(MethodHandles.Lookup lookup, String constantName, Class<?> constantType,
                                             Class<?> owner, MethodType type) throws NoSuchMethodException {
        Constructor<?> constructor = owner.getConstructor(type.parameterArray());
        constructor.trySetAccessible();
        return constructor;
    }

    /** The calls {@code value} was built by, first the factory; empty for a value built otherwise. */
    public static Optional<List<Call>> of(Object value) {
        return value == null ? Optional.empty() : Optional.ofNullable(CALLS.get(value));
    }

    /**
     * Puts {@code call} at {@code index} of {@code value}'s calls: the host's reader keeps a call it could not run, so
     * the value's Java is written back whole.
     */
    public static void splice(Object value, int index, Call.Opaque call) {
        List<Call> calls = new ArrayList<>(of(value).orElseThrow(() -> new IllegalArgumentException("no calls")));
        if (index < 0 || index > calls.size()) throw new IllegalArgumentException("no place " + index);
        calls.add(index, call);
        CALLS.put(value, List.copyOf(calls));
    }

    /**
     * The value {@code calls} build, run again from the factory, opaque calls skipped; empty when one of them throws.
     * The host compares replays to know which call a later one overrides.
     */
    public static Optional<Object> replay(List<Call> calls) {
        try {
            return Optional.ofNullable(run(calls));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** {@link #replay}, a refusal thrown with the failing call's own message. */
    private static Object run(List<Call> calls) {
        Object value = null;
        for (Call call : calls) {
            if (!(call instanceof Call.Invoked invoked)) continue;
            try {
                if (invoked.method() instanceof Constructor<?> constructor) {
                    // Built here, not at a woven site: recorded by hand.
                    Object[] args = invoked.args().toArray();
                    value = constructor.newInstance(args);
                    built(value, constructor, args);
                    continue;
                }
                Method method = (Method) invoked.method();
                boolean isStatic = Modifier.isStatic(method.getModifiers());
                if (!isStatic && value == null) throw new IllegalArgumentException("the chain starts on no value");
                value = method.invoke(isStatic ? null : value, invoked.args().toArray());
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                String message = cause.getMessage();
                throw new IllegalArgumentException(message == null || message.isBlank()
                        ? invoked.method().getName() + " refused it" : message, cause);
            } catch (IllegalAccessException | IllegalArgumentException | InstantiationException e) {
                throw new IllegalArgumentException(invoked.method().getName() + " cannot take these arguments", e);
            }
        }
        return value;
    }

    /**
     * {@code calls} without the ones a later call overrides, so a write edits where the author wrote: a later call of
     * the same method that leaves the value equal in an earlier one's place moves there ({@code .then(A)} edited to
     * {@code .then(B)} keeps its line); then any call whose removal leaves the value equal goes. The factory and the
     * opaque calls stay. A type without {@code equals} compares by identity, so nothing goes.
     */
    public static List<Call> compact(List<Call> calls) {
        Optional<Object> target = replay(calls);
        if (target.isEmpty()) return calls;
        List<Call> kept = new ArrayList<>(calls);
        boolean changed = true;
        while (changed) {
            changed = moved(kept, target.get()) || dropped(kept, target.get());
        }
        return List.copyOf(kept);
    }

    private static boolean moved(List<Call> kept, Object target) {
        for (int i = 1; i < kept.size(); i++) {
            if (!(kept.get(i) instanceof Call.Invoked earlier)) continue;
            for (int j = kept.size() - 1; j > i; j--) {
                if (!(kept.get(j) instanceof Call.Invoked later) || !later.method().equals(earlier.method())) continue;
                List<Call> trial = new ArrayList<>(kept);
                trial.set(i, later);
                trial.remove(j);
                if (target.equals(replay(trial).orElse(null))) {
                    kept.clear();
                    kept.addAll(trial);
                    return true;
                }
                break;
            }
        }
        return false;
    }

    private static boolean dropped(List<Call> kept, Object target) {
        for (int i = 1; i < kept.size(); i++) {
            if (!(kept.get(i) instanceof Call.Invoked)) continue;
            List<Call> trial = new ArrayList<>(kept);
            trial.remove(i);
            if (target.equals(replay(trial).orElse(null))) {
                kept.remove(i);
                return true;
            }
        }
        return false;
    }

    /**
     * {@code value} without its call at {@code index}: what an editor's "remove" does, since no plugin method undoes a
     * link. An opaque call is removed like any other; the factory is refused. A refusal carries the failing link's own
     * message.
     */
    public static <T> T without(T value, int index) {
        return rebuilt(value, index, null);
    }

    /**
     * {@code value} with its call at {@code index} given {@code args} instead: an editor's change of one call. One
     * element per parameter, a varargs array as one element. Refused for an opaque call; a refusal carries the failing
     * link's own message.
     */
    public static <T> T withArgs(T value, int index, List<?> args) {
        return rebuilt(value, index, args.toArray());
    }

    @SuppressWarnings("unchecked")
    private static <T> T rebuilt(T value, int index, Object[] args) {
        List<Call> calls = of(value).orElseThrow(() -> new IllegalArgumentException("the value has no calls"));
        if (index < 0 || index >= calls.size()) throw new IllegalArgumentException("no call " + index);
        if (args == null && index == 0) throw new IllegalArgumentException("the factory cannot be removed");
        List<Call> edited = new ArrayList<>(calls);
        if (args == null) {
            edited.remove(index);
        } else if (calls.get(index) instanceof Call.Invoked invoked) {
            edited.set(index, new Call.Invoked(invoked.method(), Arrays.asList(args)));
        } else {
            throw new IllegalArgumentException("call " + index + " is held as its text only");
        }
        T rebuilt = (T) run(edited);
        if (rebuilt == null) throw new IllegalArgumentException("the edited calls build nothing");
        for (int i = 0; i < edited.size(); i++) {
            if (edited.get(i) instanceof Call.Opaque opaque) splice(rebuilt, i, opaque);
        }
        return rebuilt;
    }

    /**
     * The bot's constant {@code name} as a value of {@code type}: what the host reads {@code Goals.GOOGLE_LINKED}
     * as, through the {@code $named} factory the weaver gives each type. It is written back as {@code name}; a run
     * never builds one.
     */
    public static <T> T named(Class<T> type, String name) {
        Method factory = namedFactory(type)
                .orElseThrow(() -> new IllegalArgumentException(type.getName() + " cannot hold a constant's name"));
        try {
            return type.cast(factory.invoke(null, name));
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(type.getName() + ".$named", e);
        }
    }

    /** Whether {@code type} was woven with a {@code $named} factory, so a constant of it can be read. */
    public static boolean woven(Class<?> type) {
        return namedFactory(type).isPresent();
    }

    private static Optional<Method> namedFactory(Class<?> type) {
        return Optional.ofNullable(METHODS.get(type).get(key("$named",
                "(Ljava/lang/String;)" + type.descriptorString())));
    }

    static int size() {
        return CALLS.size();
    }

    private static String key(String name, String descriptor) {
        return name + descriptor;
    }

    private static String descriptor(Method method) {
        return MethodType.methodType(method.getReturnType(), method.getParameterTypes()).toMethodDescriptorString();
    }

    /**
     * What a link does, in the words Studio's value editor shows under its call and in "+ add a call". Without it the
     * editor shows the first sentence of the link's javadoc, read from the plugin's sources jar; a link that needs
     * other words there, or whose plugin ships no sources, says them here.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface Says {

        /** The words, one short sentence. */
        String value();
    }

    /**
     * A value that keeps its own calls: the weaver makes every class of a plugin that a woven method may answer
     * implement it, through a private synthetic field, so recording costs no lookup. A plugin's author never
     * implements it; a value that does not (a lambda a factory answers) is kept in a weak map instead.
     */
    public interface Recorded {

        /** The calls this value was built by, null when none. */
        List<Call> $calls();

        /** Sets the calls this value was built by. */
        void $calls(List<Call> calls);
    }

    /** A map from values the weaver did not give a field, held weakly and compared by identity, to their calls. */
    private static final class Calls {

        private final Map<Key, List<Call>> map = new HashMap<>();
        private final ReferenceQueue<Object> cleared = new ReferenceQueue<>();

        List<Call> get(Object value) {
            if (value instanceof Recorded recorded) return recorded.$calls();
            synchronized (this) {
                expunge();
                return map.get(new Key(value, null));
            }
        }

        void put(Object value, List<Call> calls) {
            if (value instanceof Recorded recorded) {
                recorded.$calls(calls);
                return;
            }
            synchronized (this) {
                expunge();
                map.put(new Key(value, cleared), calls);
            }
        }

        synchronized int size() {
            expunge();
            return map.size();
        }

        private void expunge() {
            for (Object gone; (gone = cleared.poll()) != null; ) map.remove(gone);
        }
    }

    private static final class Key extends WeakReference<Object> {

        private final int hash;

        Key(Object value, ReferenceQueue<Object> queue) {
            super(value, queue);
            this.hash = System.identityHashCode(value);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            Object mine = get();
            return mine != null && mine == key.get();
        }
    }
}
