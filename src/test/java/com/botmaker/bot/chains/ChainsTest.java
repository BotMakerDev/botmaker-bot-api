// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.chains;

import com.botmaker.bot.chains.HandWoven.Cond;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The spike's eight cases (2026-12-11), over a type that records its calls by hand as woven code will. */
class ChainsTest {

    private static HandWoven read() {
        return HandWoven.press("linkGoogle").serves("GOOGLE_LINKED").then("CHOOSE").until(new Cond("Progress::linked"));
    }

    private static List<String> names(List<Call> calls) {
        return calls.stream().map(call -> switch (call) {
            case Call.Invoked invoked -> invoked.method().getName()
                    + (invoked.args().isEmpty() ? "" : invoked.args().getFirst());
            case Call.Opaque opaque -> "?" + opaque.name();
        }).toList();
    }

    private static List<String> names(HandWoven value) {
        return names(Chains.compact(Chains.of(value).orElseThrow()));
    }

    @Test
    void readValueHoldsItsCalls() {
        List<String> names = names(Chains.of(read()).orElseThrow());
        assertEquals(List.of("presslinkGoogle", "thenCHOOSE", "untilCond[text=Progress::linked]"),
                List.of(names.get(0), names.get(2), names.get(3)));
    }

    @Test
    void appends() {
        assertEquals(5, names(read().free()).size());
        assertEquals("free", names(read().free()).getLast());
    }

    @Test
    void replacesInPlace() {
        List<String> kept = names(read().then("OTHER"));
        assertEquals("thenOTHER", kept.get(2));
        assertEquals(4, kept.size());
    }

    @Test
    void replacesStandIn() {
        List<String> kept = names(read().until(new Cond("Progress::bound")));
        assertEquals("untilCond[text=Progress::bound]", kept.getLast());
        assertEquals(4, kept.size());
    }

    @Test
    void varargsAdds() {
        assertEquals(5, names(read().serves("EXTRA")).size());
    }

    @Test
    void outerLinkKept() {
        List<Call> calls = Chains.of(read().free()).orElseThrow();
        assertEquals("free", ((Call.Invoked) calls.getLast()).method().getName());
        assertFalse(calls.stream().anyMatch(c -> c instanceof Call.Invoked i && i.method().getName().equals("with")));
    }

    @Test
    void twiceInOneEdit() {
        List<String> kept = names(read().then("ONE").then("TWO"));
        assertEquals(List.of("presslinkGoogle", "thenTWO"), List.of(kept.get(0), kept.get(2)));
        assertEquals(4, kept.size());
    }

    @Test
    void wholeNewChain() {
        HandWoven first = HandWoven.pressFirst("TAP_YES", "listTapYes").or("SMS", "listSms").or("BACKUP", "listBackup");
        assertEquals(3, names(first).size());
        assertEquals(first, Chains.replay(Chains.of(first).orElseThrow()).orElseThrow());
    }

    @Test
    void newHasNoChain() {
        HandWoven built = new HandWoven("x", List.of(), null, false, null, List.of());
        assertTrue(Chains.of(built).isEmpty());
    }

    @Test
    void chainlessReceiverRecordsNothing() {
        HandWoven built = new HandWoven("x", List.of(), null, false, null, List.of());
        assertTrue(Chains.of(built.then("B")).isEmpty());
    }

    @Test
    void withoutDropsCall() {
        HandWoven dropped = Chains.without(read(), 2);
        assertEquals(null, dropped.then());
        assertEquals(3, Chains.of(dropped).orElseThrow().size());
        assertThrows(IllegalArgumentException.class, () -> Chains.without(read(), 0));
    }

    @Test
    void withArgsReplaces() {
        HandWoven changed = Chains.withArgs(read(), 2, List.of("OTHER"));
        assertEquals("OTHER", changed.then());
        assertEquals(4, Chains.of(changed).orElseThrow().size());
    }

    @Test
    void opaqueSkippedByReplayAndKept() {
        HandWoven value = read();
        Chains.splice(value, 2, new Call.Opaque("check", "check(Facts::x)"));
        List<Call> calls = Chains.of(value).orElseThrow();
        assertInstanceOf(Call.Opaque.class, calls.get(2));
        assertEquals(value, Chains.replay(calls).orElseThrow());
        assertEquals(5, Chains.compact(calls).size());
        HandWoven changed = Chains.withArgs(value, 4, List.of(new Cond("Progress::bound")));
        assertInstanceOf(Call.Opaque.class, Chains.of(changed).orElseThrow().get(2));
        assertThrows(IllegalArgumentException.class, () -> Chains.withArgs(value, 2, List.of("A")));
        HandWoven unchecked = Chains.without(value, 2);
        assertTrue(Chains.of(unchecked).orElseThrow().stream().noneMatch(Call.Opaque.class::isInstance),
                "an opaque call is removed like any other");
        assertEquals(4, Chains.of(unchecked).orElseThrow().size());
    }

    @Test
    void refusedEditSaysWhy() {
        HandWoven value = read();
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> Chains.withArgs(value, 1, List.of((Object) new String[]{""})));
        assertEquals("empty", refused.getMessage(), "the link's own message");
    }

    @Test
    void replayOfThrowingCallIsEmpty() throws NoSuchMethodException {
        List<Call> calls = new ArrayList<>(Chains.of(HandWoven.press("x")).orElseThrow());
        calls.add(new Call.Invoked(HandWoven.class.getMethod("check", Cond.class), List.of(new Cond(""))));
        assertTrue(Chains.replay(calls).isEmpty());
    }

    @Test
    void linkAnsweringItsReceiverLeavesItsCalls() {
        HandWoven pressed = HandWoven.press("x");
        HandWoven checked = pressed.check(new Cond("ok"));
        assertEquals(1, Chains.of(pressed).orElseThrow().size());
        assertTrue(checked == pressed);
    }

    @Test
    void sharedValueKeepsItsCalls() {
        HandWoven shared = HandWoven.press("x").then("A");
        Chains.record(HandWoven.press("y"), shared, HandWoven.class, "then", "(Ljava/lang/String;)"
                + HandWoven.class.descriptorString(), new Object[]{"A"});
        assertEquals("presslinkx", "presslink" + ((Call.Invoked) Chains.of(shared).orElseThrow().getFirst()).args()
                .getFirst());
    }

    @Test
    void varargsArrayCopied() {
        String[] goals = {"A"};
        HandWoven value = HandWoven.press("x").serves(goals);
        goals[0] = "B";
        assertEquals(value, Chains.replay(Chains.of(value).orElseThrow()).orElseThrow());
    }

    @Test
    void badIndexRefused() {
        assertThrows(IllegalArgumentException.class, () -> Chains.withArgs(read(), 9, List.of("A")));
        assertThrows(IllegalArgumentException.class, () -> Chains.without(read(), -1));
        assertThrows(IllegalArgumentException.class, () -> Chains.splice(read(), 9, new Call.Opaque("a", "a()")));
    }

    @Test
    void withArgsTakesVarargsArrayAsOne() {
        HandWoven changed = Chains.withArgs(read(), 1, List.of((Object) new String[]{"A", "B"}));
        assertEquals(List.of("A", "B"), changed.serves());
    }

    @Test
    void namedReference() {
        assertTrue(Chains.woven(HandWoven.class));
        assertFalse(Chains.woven(String.class));
        HandWoven named = Chains.named(HandWoven.class, "Goals.X");
        assertEquals("$named", ((Call.Invoked) Chains.of(named).orElseThrow().getFirst()).method().getName());
    }

    @Test
    void entryGoneAfterGc() throws InterruptedException {
        int before = settledSize();
        for (int i = 0; i < 1000; i++) HandWoven.press("x" + i).then("y");
        for (int i = 0; i < 50 && Chains.size() > before + 10; i++) {
            System.gc();
            Thread.sleep(20);
        }
        assertTrue(Chains.size() <= before + 10, "entries left: " + (Chains.size() - before));
    }

    @Test
    void recordedValueKeepsItsCallsItself() {
        int before = Chains.size();
        Kept kept = Kept.make();
        assertEquals(List.of("make"), names(Chains.of(kept).orElseThrow()));
        assertEquals(kept.calls, Chains.of(kept).orElseThrow());
        assertEquals(before, Chains.size());
    }

    @Test
    void constructorStartsAChainAndReplays() throws Exception {
        Constructor<HandWoven> constructor = HandWoven.class.getConstructor(String.class, List.class, String.class,
                boolean.class, Cond.class, List.class);
        Object[] args = {"x", List.of(), null, false, null, List.of()};
        HandWoven built = new HandWoven("x", List.of(), null, false, null, List.of());
        Chains.built(built, constructor, args);
        HandWoven linked = built.then("B");

        List<Call> calls = Chains.of(linked).orElseThrow();
        assertEquals(constructor, ((Call.Invoked) calls.getFirst()).method());
        assertEquals("thenB", names(calls).getLast());
        HandWoven again = (HandWoven) Chains.replay(calls).orElseThrow();
        assertEquals(linked, again);
        assertEquals(2, Chains.of(again).orElseThrow().size());
        assertEquals(linked, Chains.without(linked, 1).then("B"));
    }

    @Test
    void constructorOfASupertypeRecordsNothingOnASubclass() throws Exception {
        Sub sub = new Sub();
        Chains.built(sub, Base.class.getConstructor(), new Object[0]);
        assertTrue(Chains.of(sub).isEmpty());
    }

    public static class Base {
        public Base() {}
    }

    public static final class Sub extends Base {}

    /** A class as the weaver leaves it: its calls in a field of its own. */
    public static final class Kept implements Chains.Recorded {

        private List<Call> calls;

        public static Kept make() {
            return (Kept) Chains.record(null, new Kept(), Kept.class, "make",
                    "()Lcom/botmaker/bot/chains/ChainsTest$Kept;", new Object[0]);
        }

        @Override
        public List<Call> $calls() {
            return calls;
        }

        @Override
        public void $calls(List<Call> calls) {
            this.calls = calls;
        }
    }

    private static int settledSize() throws InterruptedException {
        for (int i = 0; i < 5; i++) {
            System.gc();
            Thread.sleep(20);
        }
        return Chains.size();
    }
}
