// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class NetherRackBlockTest {
    @Test
    void tenPersistedVariantsStayInOneToOnePayloadLockstep() {
        assertEquals(NetherRackPayload.values().length, NetherRackVariant.values().length);
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        for (NetherRackPayload payload : NetherRackPayload.values()) {
            NetherRackVariant variant = NetherRackVariant.fromPayload(payload);
            assertSame(payload, variant.payload());
            assertEquals(payload.serializedName(), variant.getSerializedName());
            assertSame(variant, NetherRackBlock.variant(block.stateForVariant(variant)));
        }
    }

    @Test
    void rackHasNoCollisionBlockItemOrStaticSelfDropLane() {
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        var state = block.defaultBlockState();
        assertFalse(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertTrue(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertTrue(state.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
        assertSame(Items.AIR, block.asItem());
        assertSame(
            Items.AIR,
            BuiltInRegistries.ITEM.get(Gt6Blocks.NETHER_ROCK_INDICATOR_ID)
        );
        assertFalse(Gt6Blocks.selfDroppingBlockIds().contains(
            Gt6Blocks.NETHER_ROCK_INDICATOR_ID
        ));
    }

    @Test
    void pickupAndAutomaticRemovalReturnOnePayloadWithoutClientDuplication() {
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        var state = block.stateForVariant(NetherRackVariant.ANCIENT_DEBRIS_ROCK);
        var pickup = NetherRackBlock.pickupPayload(state);
        var serverRemoval = NetherRackBlock.automaticRemovalPayload(state, false);
        assertEquals(1, pickup.getCount());
        assertEquals(1, serverRemoval.getCount());
        assertSame(pickup.getItem(), serverRemoval.getItem());
        assertEquals(
            pickup.get(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get()),
            serverRemoval.get(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get())
        );
        assertTrue(NetherRackBlock.automaticRemovalPayload(state, true).isEmpty());
        var empty = block.stateForVariant(NetherRackVariant.EMPTY);
        assertTrue(NetherRackBlock.pickupPayload(empty).isEmpty());
        assertTrue(NetherRackBlock.automaticRemovalPayload(empty, false).isEmpty());
    }
}
