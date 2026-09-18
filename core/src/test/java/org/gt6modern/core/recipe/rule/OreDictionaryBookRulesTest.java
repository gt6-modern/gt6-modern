// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class OreDictionaryBookRulesTest {
    @Test
    void newRecordRegistrationCarriesExactBookTierSideEffect() {
        var registry = new OreDictionaryRuleRegistry();
        var registrations = new ArrayList<OreDictionaryBookRules.Registration>();
        OreDictionaryBookRules.install(registry, ignored -> false, registrations::add);
        var record = stack("minecraft:music_disc_13");
        registry.register("record/13", "record", record);

        assertEquals(1, registrations.size());
        var registration = registrations.getFirst();
        assertEquals(168, registration.sourceLine());
        assertEquals("record/13", registration.eventId());
        assertEquals(record, registration.stack());
        assertEquals(30, registration.tier());
    }

    @Test
    void existingBookRegistrationIsNotOverwritten() {
        var registry = new OreDictionaryRuleRegistry();
        var registrations = new ArrayList<OreDictionaryBookRules.Registration>();
        OreDictionaryBookRules.install(registry,
            stack -> stack.itemId().equals(NamespacedId.parse("example:known_record")),
            registrations::add);
        registry.register("known", "record", stack("example:known_record"));
        assertTrue(registrations.isEmpty());
    }

    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
