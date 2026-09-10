// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodItemTagBindingsTest {
    private static NamespacedId vanilla(String path) {
        return NamespacedId.parse("minecraft:" + path);
    }

    private static NamespacedId oredict(String name) {
        return NamespacedId.parse("gt6modern:legacy_oredict/" + name);
    }

    private static Map<NamespacedId, Set<NamespacedId>> tagsByItem() {
        return FoodItemTagBindings.all().stream().collect(Collectors.groupingBy(
            FoodItemTagBindings.Binding::item,
            Collectors.mapping(FoodItemTagBindings.Binding::tag, Collectors.toSet())));
    }

    @Test
    void vanillaRawMeatsBindTheirIndividualRawTagAndTheAggregateMeatTag() {
        // LoaderItemData.java:494-502 binds the individual types; LoaderOreDictReRegistrations.java:743-751
        // re-registers listAllbeefraw/listAllporkraw/listAllchickenraw into listAllmeatraw.
        var tags = tagsByItem();
        assertTrue(tags.getOrDefault(vanilla("beef"), Set.of())
            .containsAll(Set.of(oredict("list_allbeefraw"), oredict("list_allmeatraw"))));
        assertTrue(tags.getOrDefault(vanilla("porkchop"), Set.of())
            .containsAll(Set.of(oredict("list_allporkraw"), oredict("list_allmeatraw"))));
        assertTrue(tags.getOrDefault(vanilla("chicken"), Set.of())
            .containsAll(Set.of(oredict("list_allchickenraw"), oredict("list_allmeatraw"))));
    }

    @Test
    void allFourVanillaRawFishBindTheRawFishTag() {
        // LoaderItemData.java:501 loops Items.fish metadata 0..3: cod, salmon, tropical_fish, pufferfish.
        var tags = tagsByItem();
        for (String fish : List.of("cod", "salmon", "tropical_fish", "pufferfish")) {
            assertTrue(tags.getOrDefault(vanilla(fish), Set.of()).contains(oredict("list_allfishraw")), fish);
        }
    }

    @Test
    void rawFishAlsoJoinTheAggregateMeatTagViaLegacyReRegistration() {
        // LoaderOreDictReRegistrations.java:747 re-registers listAllfishraw into listAllmeatraw.
        var tags = tagsByItem();
        for (String fish : List.of("cod", "salmon", "tropical_fish", "pufferfish")) {
            assertTrue(tags.getOrDefault(vanilla(fish), Set.of()).contains(oredict("list_allmeatraw")), fish);
        }
    }

    @Test
    void otherOwnedFoodBindingsRemainIntact() {
        var tags = tagsByItem();
        assertTrue(tags.getOrDefault(NamespacedId.parse("gt6modern:standalone_multi_item_food_12004"),
            Set.of()).contains(oredict("crop_rye")));
        assertTrue(tags.getOrDefault(vanilla("apple"), Set.of()).contains(oredict("crop_apple_red")));
        assertTrue(tags.getOrDefault(vanilla("egg"), Set.of()).contains(oredict("item_egg")));
    }
}
