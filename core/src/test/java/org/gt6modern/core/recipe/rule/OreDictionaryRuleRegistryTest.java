// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryRuleRegistryTest {
    @Test
    void nameLocalOrderFirstRegistrationAndDeliveryIdentitySurviveLateReplay() {
        var registry = new OreDictionaryRuleRegistry();
        var apple = item("apple");
        var potato = item("potato");
        registry.register("z-first", "cropFruit", apple);
        registry.register("a-second", "cropFruit", potato);
        registry.register("z-first", "cropFruit", apple);
        assertEquals(List.of(apple, potato), registry.entries("cropFruit"));
        assertEquals(apple, registry.first("cropFruit").orElseThrow());
        var callbacks = new ArrayList<String>();
        registry.listen("late", List.of("cropFruit"), event -> callbacks.add(event.eventId() + ":" + event.firstForName()));
        // D135 only stabilizes the undefined global HashMap replay; it does not sort the name-local list.
        assertEquals(List.of("a-second:false", "z-first:true"), callbacks);
        assertThrows(IllegalArgumentException.class, () -> registry.register("z-first", "cropFruit", potato));
    }

    @Test
    void twoNameLateListenerPreservesSourceCallbacksAndFutureCartesianOrder() {
        var registry = new OreDictionaryRuleRegistry();
        var apple = item("apple");
        var potato = item("potato");
        var carrot = item("carrot");
        registry.register("one", "A", apple);
        registry.register("two", "B", potato);
        var pairs = new ArrayList<List<RecipeItemStack>>();
        registry.listenTwo("pair", "A", "B", (a, b) -> pairs.add(List.of(a, b)));
        assertEquals(List.of(List.of(apple, potato), List.of(apple, potato)), pairs,
            "Legacy late replay calls the pair once from each old registration, not a deduplicated callback");
        registry.register("three", "A", carrot);
        assertEquals(List.of(apple, carrot), registry.entries("A"));
        assertEquals(List.of(carrot, potato), pairs.getLast());
    }

    @Test
    void threeNamesUseEventPositionAndRetainListenerOrderWithinOneName() {
        var registry = new OreDictionaryRuleRegistry();
        var events = new ArrayList<String>();
        registry.listen("first", List.of("C"), ignored -> events.add("first"));
        registry.listenThree("triple", "A", "B", "C", (a,b,c) -> events.add(a.itemId() + "/" + b.itemId() + "/" + c.itemId()));
        registry.listen("last", List.of("C"), ignored -> events.add("last"));
        registry.register("one", "A", item("apple"));
        registry.register("two", "B", item("potato"));
        registry.register("three", "C", item("carrot"));
        assertEquals(List.of("first", "minecraft:apple/minecraft:potato/minecraft:carrot", "last"), events);
    }

    private static RecipeItemStack item(String path) {
        return new RecipeItemStack(NamespacedId.parse("minecraft:" + path), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    @Test
    void duplicateNamesRetainSourceSubscriptionMultiplicityAndFirstBranchPriority() {
        var registry = new OreDictionaryRuleRegistry();
        var pairs = new ArrayList<List<RecipeItemStack>>();
        registry.listenTwo("same-name", "A", "A", (a, b) -> pairs.add(List.of(a, b)));
        registry.register("one", "A", item("apple"));
        registry.register("two", "A", item("carrot"));
        assertEquals(List.of(
            List.of(item("apple"), item("apple")), List.of(item("apple"), item("apple")),
            List.of(item("carrot"), item("apple")), List.of(item("carrot"), item("carrot")),
            List.of(item("carrot"), item("apple")), List.of(item("carrot"), item("carrot"))), pairs);
    }

    @Test
    void threeNameReplayAndEveryFutureEventPositionKeepSourceNestedLoopOrder() {
        var registry = new OreDictionaryRuleRegistry();
        registry.register("3", "A", item("apple"));
        registry.register("1", "B", item("potato"));
        registry.register("2", "C", item("carrot"));
        var triples = new ArrayList<String>();
        registry.listenThree("triple", "A", "B", "C", (a, b, c) ->
            triples.add(a.itemId().path() + "/" + b.itemId().path() + "/" + c.itemId().path()));
        assertEquals(List.of("apple/potato/carrot", "apple/potato/carrot", "apple/potato/carrot"), triples);
        triples.clear();
        registry.register("4", "A", item("melon"));
        registry.register("5", "B", item("beetroot"));
        registry.register("6", "C", item("pumpkin"));
        assertEquals(List.of("melon/potato/carrot", "apple/beetroot/carrot", "melon/beetroot/carrot",
            "apple/potato/pumpkin", "apple/beetroot/pumpkin", "melon/potato/pumpkin", "melon/beetroot/pumpkin"), triples);
    }

    @Test
    void duplicateDeliveryDoesNotRepeatCallbacksButDistinctEventsWithSameStackRemain() {
        var registry = new OreDictionaryRuleRegistry();
        var callbacks = new ArrayList<String>();
        registry.listen("fruit", List.of("A"), event -> callbacks.add(event.eventId()));
        registry.register("one", "A", item("apple"));
        registry.register("one", "A", item("apple"));
        registry.register("two", "A", item("apple"));
        registry.register("unrelated", "B", item("potato"));
        assertEquals(List.of("one", "two"), callbacks);
        assertEquals(List.of(item("apple"), item("apple")), registry.entries("A"));
        assertEquals(Optional.empty(), registry.first("missing"));
        assertThrows(IllegalArgumentException.class, () -> registry.register("one", "B", item("apple")));
        assertEquals(List.of(item("potato")), registry.entries("B"));
    }

    @Test
    void duplicateListenerIdentityRejectsWithoutInstallingOrReplayingAnything() {
        var registry = new OreDictionaryRuleRegistry();
        var callbacks = new ArrayList<String>();
        registry.listen("same", List.of("A"), event -> callbacks.add("original"));
        registry.register("one", "A", item("apple"));
        assertThrows(IllegalArgumentException.class,
            () -> registry.listen("same", List.of("A"), event -> callbacks.add("duplicate")));
        assertThrows(IllegalArgumentException.class,
            () -> registry.listenTwo("same", "A", "A", (a, b) -> callbacks.add("pair")));
        registry.register("two", "A", item("carrot"));
        assertEquals(List.of("original", "original"), callbacks);
    }

    @Test
    void nestedListenerInstallationReplaysCompletedHistoryButNotTheInFlightEvent() {
        var registry = new OreDictionaryRuleRegistry();
        var callbacks = new ArrayList<String>();
        registry.register("0-old", "A", item("apple"));
        boolean[] installed = {false};
        registry.listen("original", List.of("A"), event -> {
            callbacks.add("original:" + event.eventId());
            if (event.eventId().equals("1-inflight") && !installed[0]) {
                installed[0] = true;
                // Duplicate delivery remains idempotent even before this event enters replay history.
                registry.register("1-inflight", "A", item("potato"));
                assertThrows(IllegalArgumentException.class,
                    () -> registry.register("1-inflight", "A", item("carrot")));
                registry.listen("nested", List.of("A"), replay -> callbacks.add("nested:" + replay.eventId()));
            }
        });
        registry.register("1-inflight", "A", item("potato"));
        // OreDictManager 459 dispatches before 464 records; addListener 134 sees only prior history.
        assertEquals(List.of("original:0-old", "original:1-inflight", "nested:0-old"), callbacks);
        registry.register("2-next", "A", item("carrot"));
        assertEquals(List.of("original:0-old", "original:1-inflight", "nested:0-old",
            "original:2-next", "nested:2-next"), callbacks);
        var completedReplay = new ArrayList<String>();
        registry.listen("after", List.of("A"), event -> completedReplay.add(event.eventId()));
        assertEquals(List.of("0-old", "1-inflight", "2-next"), completedReplay);
        assertEquals(List.of(item("apple"), item("potato"), item("carrot")), registry.entries("A"));
    }
}
