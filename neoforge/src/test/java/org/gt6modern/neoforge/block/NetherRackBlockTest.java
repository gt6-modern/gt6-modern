// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class NetherRackBlockTest {
    private static final List<Block> ACCEPTED_SUPPORTS = List.of(
        Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.GRAVEL, Blocks.NETHER_BRICKS,
        Blocks.NETHERRACK, Blocks.BEDROCK, Blocks.BASALT,
        Blocks.POLISHED_BASALT, Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE,
        Blocks.MAGMA_BLOCK, Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE,
        Blocks.ANCIENT_DEBRIS, Blocks.CRIMSON_NYLIUM, Blocks.WARPED_NYLIUM
    );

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

    @Test
    void productionUseWithoutItemRemovesOnceAndTransfersExactlyOnePayload() {
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        for (NetherRackVariant variant : NetherRackVariant.values()) {
            BlockState state = block.stateForVariant(variant);
            ItemStack expected = NetherRackDrops.single(variant);

            FakePickupAccess accepted = new FakePickupAccess(false, true, true);
            assertSame(InteractionResult.CONSUME,
                block.useWithoutItem(state, accepted), variant.name());
            assertEquals(1, accepted.removeCalls, variant.name());
            assertExactlyOneTransfer(expected, accepted.accepted, accepted.popped);

            FakePickupAccess inventoryFull = new FakePickupAccess(false, true, false);
            assertSame(InteractionResult.CONSUME,
                block.useWithoutItem(state, inventoryFull), variant.name());
            assertEquals(1, inventoryFull.removeCalls, variant.name());
            assertExactlyOneTransfer(expected, inventoryFull.accepted, inventoryFull.popped);

            FakePickupAccess client = new FakePickupAccess(true, true, true);
            assertSame(InteractionResult.SUCCESS,
                block.useWithoutItem(state, client), variant.name());
            assertEquals(0, client.removeCalls, variant.name());
            assertEquals(0, client.giveCalls, variant.name());
            assertTrue(client.popped.isEmpty(), variant.name());

            FakePickupAccess removalFailed = new FakePickupAccess(false, false, true);
            assertSame(InteractionResult.FAIL,
                block.useWithoutItem(state, removalFailed), variant.name());
            assertEquals(1, removalFailed.removeCalls, variant.name());
            assertEquals(0, removalFailed.giveCalls, variant.name());
            assertTrue(removalFailed.popped.isEmpty(), variant.name());
        }
    }

    @Test
    void productionUpdateShapeAcceptsEveryHostAndEmitsOnceOnSupportOrLiquidLoss() {
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        BlockState representative = block.stateForVariant(NetherRackVariant.GLOWSTONE_GEM);
        for (Block support : ACCEPTED_SUPPORTS) {
            FakeRemovalAccess stable = new FakeRemovalAccess(true);
            assertSame(representative, block.updateShape(
                representative, support.defaultBlockState(), false, stable
            ), support.toString());
            assertTrue(stable.popped.isEmpty(), support.toString());
        }

        for (NetherRackVariant variant : NetherRackVariant.values()) {
            BlockState state = block.stateForVariant(variant);
            ItemStack expected = NetherRackDrops.single(variant);

            FakeRemovalAccess supportLoss = new FakeRemovalAccess(true);
            assertTrue(block.updateShape(
                state, Blocks.AIR.defaultBlockState(), false, supportLoss
            ).isAir(), variant.name());
            assertRemovalPayload(expected, supportLoss.popped);

            FakeRemovalAccess liquidNeighbor = new FakeRemovalAccess(true);
            assertTrue(block.updateShape(
                state, Blocks.NETHERRACK.defaultBlockState(), true, liquidNeighbor
            ).isAir(), variant.name());
            assertRemovalPayload(expected, liquidNeighbor.popped);

            FakeRemovalAccess client = new FakeRemovalAccess(false);
            assertTrue(block.updateShape(
                state, Blocks.AIR.defaultBlockState(), false, client
            ).isAir(), variant.name());
            assertTrue(client.popped.isEmpty(), variant.name());
        }
    }

    @Test
    void productionBlockGetDropsReturnsOnePayloadAndFortuneChangesOnlyCount() {
        NetherRackBlock block = Gt6Blocks.NETHER_ROCK_INDICATOR.get();
        for (NetherRackVariant variant : NetherRackVariant.values()) {
            BlockState state = block.stateForVariant(variant);
            ItemStack expected = NetherRackDrops.single(variant);
            List<ItemStack> drops = block.getDrops(state, 0, RandomSource.create(0L));
            if (expected.isEmpty()) {
                assertTrue(drops.isEmpty(), variant.name());
            } else {
                assertEquals(1, drops.size(), variant.name());
                assertPayload(expected, drops.getFirst());
                assertEquals(1, drops.getFirst().getCount(), variant.name());
            }
        }

        BlockState raw = block.stateForVariant(NetherRackVariant.ANCIENT_DEBRIS_RAW_ORE);
        ItemStack base = block.getDrops(raw, 0, RandomSource.create(0L)).getFirst();
        ItemStack fortune = null;
        for (long seed = 0; seed < 100; seed++) {
            ItemStack candidate = block.getDrops(raw, 3, RandomSource.create(seed)).getFirst();
            if (candidate.getCount() > 1) {
                fortune = candidate;
                break;
            }
        }
        assertTrue(fortune != null, "Fortune path never increased the count");
        assertSame(base.getItem(), fortune.getItem());
        assertEquals(materialId(base), materialId(fortune));
        assertTrue(fortune.getCount() <= 4);
    }

    private static void assertExactlyOneTransfer(
        ItemStack expected,
        List<ItemStack> accepted,
        List<ItemStack> popped
    ) {
        if (expected.isEmpty()) {
            assertTrue(accepted.isEmpty());
            assertTrue(popped.isEmpty());
            return;
        }
        assertEquals(1, accepted.size() + popped.size());
        assertPayload(expected, accepted.isEmpty() ? popped.getFirst() : accepted.getFirst());
    }

    private static void assertRemovalPayload(ItemStack expected, List<ItemStack> popped) {
        if (expected.isEmpty()) {
            assertTrue(popped.isEmpty());
            return;
        }
        assertEquals(1, popped.size());
        assertPayload(expected, popped.getFirst());
    }

    private static void assertPayload(ItemStack expected, ItemStack actual) {
        assertSame(expected.getItem(), actual.getItem());
        assertEquals(materialId(expected), materialId(actual));
        assertEquals(expected.getCount(), actual.getCount());
    }

    private static String materialId(ItemStack stack) {
        return stack.get(
            org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get()
        );
    }

    private static final class FakeRemovalAccess
            implements NetherRackBlock.AutomaticRemovalAccess {
        private final boolean serverSide;
        private final List<ItemStack> popped = new ArrayList<>();

        private FakeRemovalAccess(boolean serverSide) {
            this.serverSide = serverSide;
        }

        @Override
        public boolean serverSide() {
            return serverSide;
        }

        @Override
        public void pop(ItemStack payload) {
            popped.add(payload.copy());
        }
    }

    private static final class FakePickupAccess implements NetherRackBlock.PickupAccess {
        private final boolean clientSide;
        private final boolean removeResult;
        private final boolean giveResult;
        private final List<ItemStack> accepted = new ArrayList<>();
        private final List<ItemStack> popped = new ArrayList<>();
        private int removeCalls;
        private int giveCalls;

        private FakePickupAccess(
            boolean clientSide,
            boolean removeResult,
            boolean giveResult
        ) {
            this.clientSide = clientSide;
            this.removeResult = removeResult;
            this.giveResult = giveResult;
        }

        @Override
        public boolean clientSide() {
            return clientSide;
        }

        @Override
        public boolean removeBlock() {
            removeCalls++;
            return removeResult;
        }

        @Override
        public boolean give(ItemStack payload) {
            giveCalls++;
            if (giveResult) {
                accepted.add(payload.copy());
            }
            return giveResult;
        }

        @Override
        public void pop(ItemStack payload) {
            popped.add(payload.copy());
        }
    }
}
