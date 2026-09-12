// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.gt6modern.core.form.MaterialFormVariant;
import org.junit.jupiter.api.Test;

class MaterialFormTagResolverTest {
    @Test
    void catalogUsesStableCommonTagsWithoutCollisions() {
        assertEquals(1535 + 11 * 7 + 8 /* P12-F03: sluice_sand + stone dust-form variants (dust, small_dust, tiny_dust, block_dust each) */ + 10 * 4 /* P12-F03 salt-family dust variants */, StarterMaterialFormTags.entries().size());
        assertEquals(
            1535 + 11 * 7 + 8 /* P12-F03: sluice_sand + stone dust-form variants (dust, small_dust, tiny_dust, block_dust each) */ + 10 * 4 /* P12-F03 salt-family dust variants */,
            new HashSet<>(StarterMaterialFormTags.entries().stream()
                .map(MaterialFormItemTag::tag)
                .toList()).size()
        );
        assertTrue(hasTag("c:ores/iron"));
        assertTrue(hasTag("c:dusts/bronze"));
        assertTrue(hasTag("c:dusts_1_72/gold"));
        assertTrue(hasTag("c:small_dusts/copper"));
        assertTrue(hasTag("c:nuggets/tin"));
        assertTrue(hasTag("c:gems/cinnabar"));
        assertTrue(hasTag("c:ingots/tungsten"));
        // T127F batch D2 processed-ore tag families.
        assertTrue(hasTag("c:purified_ores/iron"));
        assertTrue(hasTag("c:refined_ores/bauxite"));
        assertTrue(hasTag("c:tiny_refined_ores/rutile"));
        // T127G coal-family extension (D087): the crushed_tiny family and coal materials.
        assertTrue(hasTag("c:tiny_crushed_ores/iron"));
        assertTrue(hasTag("c:crushed_ores/coal"));
        assertTrue(hasTag("c:tiny_dusts/asphalt"));
        assertTrue(hasTag("c:ores/potassium_nitrate"));
        assertTrue(hasTag("c:dusts/potassium_nitrate"));
        assertTrue(hasTag("c:ores/red_jasper"));
        assertTrue(hasTag("c:dusts/ocean_jasper"));
        assertTrue(hasTag("c:tiny_dusts/rainforest_jasper"));
        assertTrue(hasTag("c:ores/hawk_s_eye"));
        assertTrue(hasTag("c:dusts/black_eye"));
        assertTrue(hasTag("c:tiny_crushed_ores/tiger_iron"));
        assertTrue(hasTag("c:ores/bromargyrite"));
        assertTrue(hasTag("c:dusts/dioptase"));
        assertTrue(hasTag("c:tiny_dusts/alexandrite"));
    }

    @Test
    void currentMembershipResolvesToCoreIdentityAndUnrelatedItemsDoNotMatch() {
        MaterialFormItemTag ironDust = requireTag("c:dusts/iron");

        assertEquals(
            ironDust.registration().variant(),
            MaterialFormTagResolver.resolve(tag -> tag.equals(ironDust.tag())).orElseThrow()
        );
        assertTrue(MaterialFormTagResolver.resolve(tag -> false).isEmpty());
    }

    @Test
    void membershipIsReevaluatedAfterReloadAndAmbiguityFailsClosed() {
        MaterialFormItemTag ironDust = requireTag("c:dusts/iron");
        MaterialFormItemTag copperDust = requireTag("c:dusts/copper");
        Set<TagKey<Item>> currentTags = new HashSet<>();
        currentTags.add(ironDust.tag());

        MaterialFormVariant before = MaterialFormTagResolver.resolve(currentTags::contains)
            .orElseThrow();
        currentTags.clear();
        currentTags.add(copperDust.tag());
        MaterialFormVariant after = MaterialFormTagResolver.resolve(currentTags::contains)
            .orElseThrow();

        assertEquals(ironDust.registration().variant(), before);
        assertEquals(copperDust.registration().variant(), after);
        currentTags.add(ironDust.tag());
        assertThrows(
            IllegalArgumentException.class,
            () -> MaterialFormTagResolver.resolve(currentTags::contains)
        );
    }

    private static boolean hasTag(String id) {
        return StarterMaterialFormTags.entries().stream()
            .anyMatch(entry -> entry.tag().location().toString().equals(id));
    }

    private static MaterialFormItemTag requireTag(String id) {
        return StarterMaterialFormTags.entries().stream()
            .filter(entry -> entry.tag().location().toString().equals(id))
            .findFirst()
            .orElseThrow();
    }
}
