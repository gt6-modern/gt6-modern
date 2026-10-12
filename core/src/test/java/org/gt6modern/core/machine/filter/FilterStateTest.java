// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.gt6modern.core.machine.filter.FilterState.Mode;
import org.gt6modern.core.machine.filter.FilterState.Rule;
import org.junit.jupiter.api.Test;

class FilterStateTest {
    private static final ItemIdentity COPPER = new ItemIdentity("legacy:ingot", "copper", Map.of());
    private static final ItemIdentity TIN = new ItemIdentity("legacy:ingot", "tin", Map.of());
    private static final ItemIdentity NAMED_COPPER = new ItemIdentity("legacy:ingot", "copper", Map.of("name", "sample"));

    @Test
    void defaultsAreEmptyWhitelistsAndInversionNeverEnablesAnUnsupportedMedium() {
        for (FilterProfile profile : FilterProfile.values()) {
            FilterState state = new FilterState(profile);
            assertFalse(state.inverted());
            assertEquals("", state.prefix());
            assertEquals(54, state.rules().size());
            assertEquals(0, state.firstEmpty());
            assertTrue(state.rules().stream().allMatch(rule -> rule.mode() == Mode.EMPTY));
            assertFalse(state.allowsItem(COPPER, List.of("ingot")));
            assertEquals(profile.prefix(), state.allowsFluid("minecraft:water"));
            assertTrue(state.toggleInverted());
            assertEquals(profile.inventory() && !profile.prefix(), state.allowsItem(COPPER, List.of("ingot")));
            assertEquals(profile.fluid(), state.allowsFluid("minecraft:water"));
            assertFalse(state.allowsItem(null, List.of()));
            assertFalse(state.allowsFluid(null));
            assertFalse(state.allowsFluid(""));
            assertFalse(state.setInverted(true));
        }
    }

    @Test
    void exactThenRelaxedThenWildcardSeparatesOptionalDataMetadataAndCarrier() {
        Rule exact = Rule.item(NAMED_COPPER);
        assertEquals(Mode.EXACT, exact.mode());
        assertTrue(exact.matches(NAMED_COPPER));
        assertFalse(exact.matches(COPPER));
        assertFalse(exact.matches(new ItemIdentity("legacy:ingot", "copper", Map.of("name", "other"))));
        assertFalse(exact.matches(TIN));
        Rule relaxed = exact.relaxed();
        assertEquals(Mode.RELAXED, relaxed.mode());
        assertTrue(relaxed.matches(COPPER));
        assertTrue(relaxed.matches(new ItemIdentity("legacy:ingot", "copper", Map.of("extra", "data"))));
        assertFalse(relaxed.matches(TIN));
        Rule wildcard = relaxed.relaxed();
        assertEquals(Mode.WILDCARD, wildcard.mode());
        assertTrue(wildcard.matches(TIN));
        assertTrue(wildcard.matches(new ItemIdentity("legacy:ingot", "tin", Map.of("extra", "data"))));
        assertFalse(wildcard.matches(new ItemIdentity("legacy:plate", "copper", Map.of())));
        assertFalse(wildcard.matches(null));
        assertSame(wildcard, wildcard.relaxed());
        assertEquals(Mode.EXACT, exact.mode(), "relaxing a rule cannot mutate the old immutable rule");
    }

    @Test
    void anUnadornedSampleStartsRelaxedAndMatchesOptionalCandidateData() {
        Rule rule = Rule.item(COPPER);
        assertEquals(Mode.RELAXED, rule.mode());
        assertTrue(rule.matches(NAMED_COPPER));
        assertFalse(rule.matches(TIN));
        assertEquals(Mode.WILDCARD, rule.relaxed().mode());
        assertSame(Rule.empty().mode(), Rule.empty().relaxed().mode());
        Rule fluid = Rule.fluid("minecraft:water");
        assertSame(fluid, fluid.relaxed());
        assertFalse(fluid.matches(COPPER));
    }

    @Test
    void listWhitelistAndBlacklistApplyToItemAndFluidRulesIndependently() {
        FilterState state = new FilterState(FilterProfile.BOTH);
        assertTrue(state.setRule(0, Rule.item(COPPER)));
        assertFalse(state.setRule(0, Rule.item(COPPER)));
        assertTrue(state.setRule(53, Rule.fluid("minecraft:water")));
        assertTrue(state.allowsItem(COPPER, List.of()));
        assertFalse(state.allowsItem(TIN, List.of()));
        assertTrue(state.allowsFluid("minecraft:water"));
        assertFalse(state.allowsFluid("minecraft:lava"));
        assertEquals(1, state.firstEmpty());
        state.toggleInverted();
        assertFalse(state.allowsItem(COPPER, List.of()));
        assertTrue(state.allowsItem(TIN, List.of()));
        assertFalse(state.allowsFluid("minecraft:water"));
        assertTrue(state.allowsFluid("minecraft:lava"));
        assertTrue(state.matchesAny(COPPER), "duplicate checks are independent of inversion");
        assertTrue(state.matchesFluid("minecraft:water"));
    }

    @Test
    void prefixUnsetRejectsItemsEvenWhenInvertedAndNeverFiltersFluidIdentity() {
        FilterState state = new FilterState(FilterProfile.PREFIX);
        for (boolean inverted : new boolean[] {false, true}) {
            state.setInverted(inverted);
            assertFalse(state.allowsItem(COPPER, List.of("ingot")));
            assertTrue(state.allowsFluid("minecraft:water"));
            assertTrue(state.allowsFluid("minecraft:lava"));
        }
        assertTrue(state.setPrefix("ingot"));
        assertFalse(state.setPrefix("ingot"));
        for (boolean inverted : new boolean[] {false, true}) {
            state.setInverted(inverted);
            assertEquals(!inverted, state.allowsItem(COPPER, List.of("ingot", "plate")));
            assertEquals(inverted, state.allowsItem(COPPER, List.of("plate")));
            assertEquals(inverted, state.allowsItem(COPPER, List.of()));
            assertTrue(state.allowsFluid("minecraft:water"));
        }
        state.setPrefix("");
        assertFalse(state.allowsItem(COPPER, List.of("ingot")));
    }

    @Test
    void rejectsUnsupportedMediaAndIllegalConfigurationWithoutReplacingRules() {
        FilterState items = new FilterState(FilterProfile.ITEMS);
        FilterState fluids = new FilterState(FilterProfile.FLUIDS);
        FilterState prefix = new FilterState(FilterProfile.PREFIX);
        assertThrows(IllegalArgumentException.class, () -> items.setRule(0, Rule.fluid("minecraft:water")));
        assertThrows(IllegalArgumentException.class, () -> fluids.setRule(0, Rule.item(COPPER)));
        assertThrows(IllegalStateException.class, () -> prefix.setRule(0, Rule.empty()));
        assertThrows(IllegalStateException.class, () -> items.setPrefix("ingot"));
        assertThrows(IndexOutOfBoundsException.class, () -> items.setRule(-1, Rule.empty()));
        assertThrows(IndexOutOfBoundsException.class, () -> items.setRule(54, Rule.empty()));
        assertThrows(IllegalArgumentException.class, () -> prefix.setPrefix("INVALID PREFIX"));
        assertEquals(0, items.firstEmpty());
        assertEquals(0, fluids.firstEmpty());
        assertEquals("", prefix.prefix());
    }

    @Test
    void replaceValidatesEverySlotBeforeCommittingAndTakesAnImmutableSnapshot() {
        FilterState state = new FilterState(FilterProfile.ITEMS);
        state.setInverted(true);
        state.setRule(3, Rule.item(COPPER));
        List<Rule> original = state.rules();
        List<Rule> replacement = emptyRules();
        replacement.set(0, Rule.item(TIN));
        replacement.set(53, Rule.fluid("minecraft:water"));
        assertThrows(IllegalArgumentException.class, () -> state.replace(false, "", replacement));
        assertSame(original, state.rules());
        assertTrue(state.inverted());
        assertThrows(IllegalArgumentException.class, () -> state.replace(false, "", List.of()));
        assertThrows(IllegalArgumentException.class, () -> state.replace(false, "ingot", emptyRules()));
        assertEquals(original, state.rules());
        assertTrue(state.inverted());
        replacement.set(53, Rule.empty());
        state.replace(false, "", replacement);
        replacement.set(0, Rule.empty());
        assertEquals(Rule.item(TIN), state.rule(0));
        assertFalse(state.inverted());
        assertThrows(UnsupportedOperationException.class, () -> state.rules().set(0, Rule.empty()));
    }

    @Test
    void prefixReplacementRejectsSlotRulesAtomicallyAndClearRestoresSourceDefaults() {
        FilterState state = new FilterState(FilterProfile.PREFIX);
        state.setPrefix("ingot");
        state.setInverted(true);
        List<Rule> invalid = emptyRules();
        invalid.set(53, Rule.item(COPPER));
        assertThrows(IllegalArgumentException.class, () -> state.replace(false, "plate", invalid));
        assertEquals("ingot", state.prefix());
        assertTrue(state.inverted());
        assertTrue(state.clear());
        assertFalse(state.clear());
        assertEquals("", state.prefix());
        assertFalse(state.inverted());
        assertFalse(state.allowsItem(COPPER, List.of("ingot")));
        assertTrue(state.allowsFluid("minecraft:water"));
        FilterState slots = new FilterState(FilterProfile.BOTH);
        for (int slot = 0; slot < FilterState.SLOT_COUNT; slot++) slots.setRule(slot, Rule.item(COPPER));
        assertEquals(-1, slots.firstEmpty());
        slots.setInverted(true);
        assertTrue(slots.clear());
        assertEquals(0, slots.firstEmpty());
        assertFalse(slots.inverted());
        assertTrue(slots.rules().stream().allMatch(rule -> rule.mode() == Mode.EMPTY));
        assertFalse(slots.clear());
    }

    @Test
    void itemIdentityCopiesOptionalDataAndRejectsMalformedRuleShapes() {
        Map<String, String> input = new HashMap<>(Map.of("name", "before"));
        ItemIdentity identity = new ItemIdentity("legacy:ingot", "copper", input);
        input.put("name", "after");
        assertEquals(Map.of("name", "before"), identity.optionalData());
        assertThrows(UnsupportedOperationException.class, () -> identity.optionalData().put("name", "changed"));
        assertThrows(IllegalArgumentException.class, () -> new ItemIdentity("", "copper", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new ItemIdentity("legacy:ingot", "", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Rule(Mode.EMPTY, COPPER, ""));
        assertThrows(IllegalArgumentException.class, () -> new Rule(Mode.FLUID, COPPER, "minecraft:water"));
        assertThrows(IllegalArgumentException.class, () -> new Rule(Mode.RELAXED, COPPER, "minecraft:water"));
        assertThrows(IllegalArgumentException.class, () -> Rule.fluid("water"));
        assertThrows(IllegalArgumentException.class, () -> Rule.fluid("minecraft:Water"));
    }

    private static List<Rule> emptyRules() {
        return new ArrayList<>(Collections.nCopies(FilterState.SLOT_COUNT, Rule.empty()));
    }
}
