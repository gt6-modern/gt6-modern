// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class NetherRackDropsTest {
    @Test
    void allTenVariantsReturnTheirExactReviewedPayloads() {
        Map<NetherRackVariant, ExpectedForm> forms = Map.of(
            NetherRackVariant.GLOWSTONE_GEM,
                new ExpectedForm("glowstone", "gem"),
            NetherRackVariant.GLOOMSTONE_GEM,
                new ExpectedForm("gloomstone", "gem"),
            NetherRackVariant.OBSIDIAN_ROCK,
                new ExpectedForm("obsidian", "rock_gt"),
            NetherRackVariant.BASALT_ROCK,
                new ExpectedForm("basalt", "rock_gt"),
            NetherRackVariant.BLACKSTONE_ROCK,
                new ExpectedForm("blackstone", "rock_gt"),
            NetherRackVariant.ANCIENT_DEBRIS_ROCK,
                new ExpectedForm("ancient_debris", "rock_gt"),
            NetherRackVariant.ANCIENT_DEBRIS_RAW_ORE,
                new ExpectedForm("ancient_debris", "ore_raw")
        );
        forms.forEach((variant, expected) -> {
            var stack = NetherRackDrops.single(variant);
            assertSame(catalogForm(expected.formPath()), stack.getItem(), variant.name());
            assertEquals(MaterialId.gt6Modern(expected.material()),
                MaterialFormStacks.material(stack), variant.name());
            assertEquals("gt6modern:" + expected.material(),
                stack.get(Gt6DataComponents.MATERIAL_ID.get()), variant.name());
            assertEquals(1, stack.getCount());
        });

        assertSame(
            Items.QUARTZ,
            NetherRackDrops.single(NetherRackVariant.NETHER_QUARTZ_GEM).getItem()
        );
        assertSame(Items.FLINT, NetherRackDrops.single(NetherRackVariant.FLINT).getItem());
        assertTrue(NetherRackDrops.single(NetherRackVariant.EMPTY).isEmpty());
        assertTrue(forms.keySet().stream().map(NetherRackDrops::single).noneMatch(stack ->
            stack.is(Items.OBSIDIAN) || stack.is(Items.BASALT)
                || stack.is(Items.BLACKSTONE) || stack.is(Items.ANCIENT_DEBRIS)
        ));
        assertFalse(org.gt6modern.core.content.CompleteContentCatalog.loadDefault().supports(
            MaterialId.gt6Modern("nether_quartz"), "gem"
        ));
    }

    @Test
    void fortuneChangesOnlyCountAndPreservesMaterialIdentity() {
        var minimum = NetherRackDrops.breakStack(
            NetherRackVariant.ANCIENT_DEBRIS_RAW_ORE, 3, 0
        );
        var maximum = NetherRackDrops.breakStack(
            NetherRackVariant.ANCIENT_DEBRIS_RAW_ORE, 3, 3
        );
        assertEquals(1, minimum.getCount());
        assertEquals(4, maximum.getCount());
        assertSame(minimum.getItem(), maximum.getItem());
        assertEquals(MaterialFormStacks.material(minimum), MaterialFormStacks.material(maximum));
        assertThrows(IllegalArgumentException.class, () ->
            NetherRackDrops.breakStack(NetherRackVariant.FLINT, 3, 4)
        );
        assertThrows(IllegalArgumentException.class, () ->
            NetherRackDrops.stack(NetherRackVariant.FLINT, 0)
        );
    }

    private static Item catalogForm(String formPath) {
        NamespacedId formItem = MaterialFormKeys.formItemId(formPath);
        return Gt6Items.catalogFormItems().get(
            ResourceLocation.fromNamespaceAndPath(formItem.namespace(), formItem.path())
        ).get();
    }

    private record ExpectedForm(String material, String formPath) {
    }
}
