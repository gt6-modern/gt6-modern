// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Pure-core lifecycle for source-defined ore-name recipe listeners. */
public final class OreDictionaryRuleRegistry {
    public record Registration(String eventId, String name, RecipeItemStack stack, boolean firstForName) {}
    public interface TwoNames { void accept(RecipeItemStack first, RecipeItemStack second); }
    public interface ThreeNames { void accept(RecipeItemStack first, RecipeItemStack second, RecipeItemStack third); }

    private final Map<String, List<RecipeItemStack>> entriesByName = new HashMap<>();
    private final Map<String, Registration> deliveredEventsById = new HashMap<>();
    // D135: stabilize only formerly unspecified global replay, never the name-local ore list.
    private final Map<String, Registration> registrationsById = new TreeMap<>();
    private final Map<String, List<Consumer<Registration>>> listenersByName = new HashMap<>();
    private final Set<String> listenerIds = new HashSet<>();

    public void register(String eventId, String name, RecipeItemStack stack) {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(stack, "stack");
        Registration previous = deliveredEventsById.get(eventId);
        if (previous != null) {
            if (!previous.name().equals(name) || !previous.stack().equals(stack)) {
                throw new IllegalArgumentException("Conflicting ore registration event: " + eventId);
            }
            return;
        }
        List<RecipeItemStack> entries = entriesByName.computeIfAbsent(name, ignored -> new ArrayList<>());
        Registration registration = new Registration(eventId, name, stack, entries.isEmpty());
        entries.add(stack);
        // Reserve delivery identity during callbacks without exposing an unfinished event to replay.
        deliveredEventsById.put(eventId, registration);
        for (Consumer<Registration> listener : List.copyOf(listenersByName.getOrDefault(name, List.of()))) {
            listener.accept(registration);
        }
        // OreDictManager records global history only after dispatch, including nested dispatch.
        registrationsById.put(eventId, registration);
    }

    public void listen(String listenerId, List<String> names, Consumer<Registration> listener) {
        Objects.requireNonNull(listenerId, "listenerId");
        Objects.requireNonNull(listener, "listener");
        List<String> subscriptions = List.copyOf(names);
        if (!listenerIds.add(listenerId)) {
            throw new IllegalArgumentException("Duplicate ore listener identity: " + listenerId);
        }
        for (String name : subscriptions) {
            listenersByName.computeIfAbsent(name, ignored -> new ArrayList<>()).add(listener);
        }
        for (Registration registration : List.copyOf(registrationsById.values())) {
            // Names.addListener appends even repeated names: this is intentionally not a set.
            for (String name : subscriptions) {
                if (name.equals(registration.name())) listener.accept(registration);
            }
        }
    }

    public void listenTwo(String listenerId, String first, String second, TwoNames listener) {
        Objects.requireNonNull(listener, "listener");
        listen(listenerId, List.of(first, second), event -> {
            if (first.equals(event.name())) {
                for (RecipeItemStack other : entries(second)) listener.accept(event.stack(), other);
            } else {
                for (RecipeItemStack other : entries(first)) listener.accept(other, event.stack());
            }
        });
    }

    public void listenThree(String listenerId, String first, String second, String third, ThreeNames listener) {
        Objects.requireNonNull(listener, "listener");
        listen(listenerId, List.of(first, second, third), event -> {
            if (first.equals(event.name())) {
                for (RecipeItemStack secondStack : entries(second)) {
                    for (RecipeItemStack thirdStack : entries(third)) {
                        listener.accept(event.stack(), secondStack, thirdStack);
                    }
                }
            } else if (second.equals(event.name())) {
                for (RecipeItemStack firstStack : entries(first)) {
                    for (RecipeItemStack thirdStack : entries(third)) {
                        listener.accept(firstStack, event.stack(), thirdStack);
                    }
                }
            } else {
                for (RecipeItemStack firstStack : entries(first)) {
                    for (RecipeItemStack secondStack : entries(second)) {
                        listener.accept(firstStack, secondStack, event.stack());
                    }
                }
            }
        });
    }

    /** Immutable ore entries in original name-local registration order. */
    public List<RecipeItemStack> entries(String name) {
        return List.copyOf(entriesByName.getOrDefault(name, List.of()));
    }

    /** The raw first registration, before any platform-owned unification override. */
    public Optional<RecipeItemStack> first(String name) {
        List<RecipeItemStack> entries = entriesByName.get(name);
        return entries == null ? Optional.empty() : Optional.of(entries.getFirst());
    }
}
