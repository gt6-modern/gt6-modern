// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class SurfaceRockBlockTest {
    @Test
    void persistedVariantsStayInOneToOneLockstepWithCorePayloads() {
        assertEquals(SurfaceRockPayload.values().length, SurfaceRockVariant.values().length);
        for (SurfaceRockPayload payload : SurfaceRockPayload.values()) {
            SurfaceRockVariant variant = SurfaceRockVariant.fromPayload(payload);
            assertSame(payload, variant.payload());
            assertEquals(payload.serializedName(), variant.getSerializedName());
        }
        assertThrows(NullPointerException.class, () -> SurfaceRockVariant.fromPayload(null));
    }

    @Test
    void variantIsStoredInBlockStateWithAStoneDefault() {
        SurfaceRockBlock block = Gt6Blocks.SURFACE_ROCK.get();

        assertSame(
            SurfaceRockVariant.STONE_ROCK,
            SurfaceRockBlock.variant(block.defaultBlockState())
        );
        for (SurfaceRockVariant variant : SurfaceRockVariant.values()) {
            assertSame(variant, SurfaceRockBlock.variant(block.stateForVariant(variant)));
        }
    }

    @Test
    void outlineIsLowWhileCollisionAndOcclusionStayEmpty() {
        SurfaceRockBlock block = Gt6Blocks.SURFACE_ROCK.get();
        var state = block.defaultBlockState();
        var outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);

        assertFalse(outline.isEmpty());
        assertEquals(4.0 / 16.0, outline.bounds().getYsize());
        assertTrue(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertTrue(state.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
    }

    @Test
    void everyVariantCreatesItsReviewedPayload() {
        var stone = SurfaceRockDrops.single(SurfaceRockVariant.STONE_ROCK);
        var flint = SurfaceRockDrops.single(SurfaceRockVariant.FLINT);
        var meteoricRock = SurfaceRockDrops.single(
            SurfaceRockVariant.METEORIC_IRON_ROCK
        );
        var meteoricRawOre = SurfaceRockDrops.single(
            SurfaceRockVariant.METEORIC_IRON_RAW_ORE
        );

        assertSame(Items.FLINT, flint.getItem());
        assertEquals(MaterialId.gt6Modern("stone"), MaterialFormStacks.material(stone));
        assertEquals(
            MaterialId.gt6Modern("meteoric_iron"),
            MaterialFormStacks.material(meteoricRock)
        );
        assertEquals(
            MaterialId.gt6Modern("meteoric_iron"),
            MaterialFormStacks.material(meteoricRawOre)
        );
        assertSame(catalogForm("rock_gt"), stone.getItem());
        assertSame(catalogForm("rock_gt"), meteoricRock.getItem());
        assertSame(catalogForm("ore_raw"), meteoricRawOre.getItem());
        assertEquals("gt6modern:stone", stone.get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(
            "gt6modern:meteoric_iron",
            meteoricRawOre.get(Gt6DataComponents.MATERIAL_ID.get())
        );
    }

    @Test
    void breakCountsPreserveTheLegacyFortuneBoundsAndIgnoreSilkAsAnInput() {
        assertEquals(
            1,
            SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 0, 0).getCount()
        );
        assertEquals(
            1,
            SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 3, 0).getCount()
        );
        assertEquals(
            1,
            SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 1, 0).getCount()
        );
        assertEquals(
            2,
            SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 1, 1).getCount()
        );
        assertEquals(
            4,
            SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 3, 3).getCount()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> SurfaceRockDrops.breakStack(SurfaceRockVariant.FLINT, 3, 4)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> SurfaceRockDrops.stack(SurfaceRockVariant.FLINT, 0)
        );
    }

    private static net.minecraft.world.item.Item catalogForm(String formPath) {
        NamespacedId formItem = MaterialFormKeys.formItemId(formPath);
        return Gt6Items.catalogFormItems().get(
            ResourceLocation.fromNamespaceAndPath(formItem.namespace(), formItem.path())
        ).get();
    }
}
