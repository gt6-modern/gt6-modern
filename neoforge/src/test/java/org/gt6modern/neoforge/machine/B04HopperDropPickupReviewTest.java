// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import org.gt6modern.core.attachment.*;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EntityType;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import org.junit.jupiter.api.Test;

import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Focused tests for CatalogHopperBlock.postProcessHopperDrops and
 * HopperWorldRuntime.acceptLooseStack acceptance behavior.
 */
class B04HopperDropPickupReviewTest {

    private static final ResourceLocation NORMAL_ID = ResourceLocation.parse("gt6modern:machine/storage_item/8000190");
    private static final ResourceLocation QUEUE_ID = ResourceLocation.parse("gt6modern:machine/storage_item/8200191");


    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static CatalogHopperBlock block(ResourceLocation id) {
        Block b = Gt6Blocks.machineBlocks().get(id).get();
        return (CatalogHopperBlock) b;
    }

    private static MachineBlockEntity newHost(CatalogHopperBlock block) {
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static CatalogHopperRuntime runtime(boolean queue) {
        CatalogHopperRuntime rt = new CatalogHopperRuntime(queue, 3, () -> {
        }, player -> true, () -> Direction.NORTH, () -> true);
        rt.setMode(1);
        return rt;
    }


@Test
void lootPostProcessing() {
    for (ResourceLocation id : org.gt6modern.core.machine.MaterialHopperVariant.all().stream()
        .map(v -> ResourceLocation.parse(v.entry().id().toString())).toList()) {
        CatalogHopperBlock block = block(id);
        MachineBlockEntity host = newHost(block);
        host.hopper().setMode(3);
        if (!host.hopper().policy().queue()) host.hopper().toggleExactMode();

        host.hopper().setItem(0, new ItemStack(Items.DIAMOND, 4));
        assertTrue(block.postProcessHopperDrops(List.of(), host, registries()).isEmpty());

        ItemStack stick = new ItemStack(Items.STICK, 4);
        stick.set(DataComponents.CUSTOM_NAME, Component.literal("stick4"));

        ItemStack selfA = new ItemStack(block, 2);
        selfA.set(DataComponents.CUSTOM_NAME, Component.literal("retained"));

        ItemStack selfB = new ItemStack(block, 3);
        selfB.set(DataComponents.CUSTOM_NAME, Component.literal("retained"));

        List<ItemStack> list = List.of(stick, selfA, selfB);
        List<ItemStack> result = block.postProcessHopperDrops(list, host, registries());

        assertSame(list, result);
        assertEquals(3, result.size());
        assertSame(stick, result.get(0));
        assertSame(selfA, result.get(1));
        assertSame(selfB, result.get(2));
        assertEquals(4, result.get(0).getCount());
        assertEquals(2, result.get(1).getCount());
        assertEquals(3, result.get(2).getCount());
        assertFalse(stick.has(DataComponents.BLOCK_ENTITY_DATA));

        for (ItemStack self : List.of(selfA, selfB)) {
            assertEquals(Component.literal("retained"), self.get(DataComponents.CUSTOM_NAME));
            var data = self.get(DataComponents.BLOCK_ENTITY_DATA);
            assertNotNull(data);

            MachineBlockEntity restored = newHost(block);
            restored.loadAdditional(data.copyTag(), registries());

            assertEquals(host.hopper().policy().mode(), restored.hopper().policy().mode());
            assertEquals(host.hopper().policy().exactMode(), restored.hopper().policy().exactMode());
            assertTrue(restored.hopper().isEmpty());
        }
    }
}

    @Test
    void filterPickup() {
        AttachmentRegistry registry = new AttachmentRegistry();
        ItemFilterCoverBehavior filter = new ItemFilterCoverBehavior();
        registry.register(filter);
        SideAttachmentComponent c = new SideAttachmentComponent(registry, () -> {});
        c.install(AttachmentSide.UP, filter.defaultAttachment()
                .withConfiguration(AttachmentFields.of("filter", "minecraft:iron_ingot")));
        Predicate<ItemStack> allow = s ->
                c.accessPolicy(AttachmentSide.UP).allowsItemInsert()
                        && c.allowsItemInsert(AttachmentSide.UP, s);

        for (boolean queue : new boolean[]{false, true}) {
            CatalogHopperRuntime rt = runtime(queue);

            ItemStack diamond = new ItemStack(Items.DIAMOND, 64);
            diamond.set(DataComponents.CUSTOM_NAME, Component.literal("rejected"));
            ItemStack diamondBefore = diamond.copy();
            assertEquals(0, HopperWorldRuntime.acceptLooseStack(rt, diamond, allow));
            assertTrue(rt.isEmpty());
            assertEquals(64, diamond.getCount());
            assertEquals(diamondBefore.getComponents(), diamond.getComponents());

            ItemStack iron = new ItemStack(Items.IRON_INGOT, 64);
            iron.set(DataComponents.CUSTOM_NAME, Component.literal("accepted"));
            ItemStack ironBefore = iron.copy();
            assertEquals(64, HopperWorldRuntime.acceptLooseStack(rt, iron, allow));
            assertEquals(64, rt.getItem(2).getCount());
            assertEquals(ironBefore.getComponents(), rt.getItem(2).getComponents());
            assertTrue(rt.getItem(0).isEmpty());
            assertTrue(rt.getItem(1).isEmpty());
            assertEquals(64, iron.getCount());
            assertEquals(ironBefore.getComponents(), iron.getComponents());
        }
    }

@Test
void shutterPickupAndSlotBoundaries() {
    for (boolean queue : new boolean[]{false, true}) {
        AttachmentRegistry registry = new AttachmentRegistry();
        ShutterCoverBehavior behavior = new ShutterCoverBehavior();
        registry.register(behavior);
        SideAttachmentComponent component = new SideAttachmentComponent(registry, () -> {});
        component.install(AttachmentSide.UP, behavior.defaultAttachment());

        Predicate<ItemStack> accept = s ->
                component.accessPolicy(AttachmentSide.UP).allowsItemInsert()
                        && component.allowsItemInsert(AttachmentSide.UP, s);

        component.interact(AttachmentSide.UP, AttachmentInteraction.use(0, 0, false));
        ItemStack offer = new ItemStack(Items.STONE, 80).copy();
        offer.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));

        CatalogHopperRuntime rt = runtime(queue);

        assertEquals(0, HopperWorldRuntime.acceptLooseStack(rt, offer, accept));
        assertTrue(rt.isEmpty());
        assertEquals(80, offer.getCount());
        assertTrue(offer.has(DataComponents.CUSTOM_NAME));

        component.interact(AttachmentSide.UP, AttachmentInteraction.use(0, 0, false));

        assertEquals(64, HopperWorldRuntime.acceptLooseStack(rt, offer, accept));
        assertEquals(64, rt.getItem(2).getCount());
        assertEquals(Items.STONE, rt.getItem(2).getItem());
        assertTrue(rt.getItem(2).has(DataComponents.CUSTOM_NAME));
        assertTrue(ItemStack.isSameItemSameComponents(offer, rt.getItem(2)));
        assertEquals(16, offer.getCount() - rt.getItem(2).getCount());
        assertEquals(80, offer.getCount());
        assertTrue(rt.getItem(0).isEmpty());
        assertTrue(rt.getItem(1).isEmpty());

        int accepted2 = HopperWorldRuntime.acceptLooseStack(rt, new ItemStack(Items.IRON_INGOT, 3), accept);
        assertEquals(queue ? 0 : 3, accepted2);
        assertTrue(rt.getItem(0).isEmpty());
        if (queue) {
            assertTrue(rt.getItem(1).isEmpty());
        } else {
            assertEquals(Items.IRON_INGOT, rt.getItem(1).getItem());
            assertEquals(3, rt.getItem(1).getCount());
        }

        rt.setItem(0, new ItemStack(Items.STONE, 64));
        rt.setItem(1, new ItemStack(Items.STONE, 64));
        rt.setItem(2, new ItemStack(Items.STONE, 64));

        assertEquals(0, HopperWorldRuntime.acceptLooseStack(rt, new ItemStack(Items.STONE, 1), accept));
        assertEquals(192, rt.getItem(0).getCount()
                + rt.getItem(1).getCount()
                + rt.getItem(2).getCount());
    }
}
    @Test
    void pickupEntitiesMutatesOnlyFirstAllowedAndConservesTotals() {
        for (boolean queue : List.of(false, true)) {
            CatalogHopperRuntime runtime = runtime(queue);

            AttachmentRegistry registry = new AttachmentRegistry();
            ItemFilterCoverBehavior filter = new ItemFilterCoverBehavior();
            registry.register(filter);
            SideAttachmentComponent component = new SideAttachmentComponent(registry, () -> {});
            component.install(AttachmentSide.UP,
                    filter.defaultAttachment().withConfiguration(
                            AttachmentFields.of("filter", "minecraft:iron_ingot")));
            Predicate<ItemStack> policy = s ->
                    component.accessPolicy(AttachmentSide.UP).allowsItemInsert()
                            && component.allowsItemInsert(AttachmentSide.UP, s);

            ItemEntity first = new ItemEntity(EntityType.ITEM, null);
            first.setItem(new ItemStack(Items.DIAMOND, 64));
            first.getItem().set(DataComponents.CUSTOM_NAME, Component.literal("first"));
            ItemEntity second = new ItemEntity(EntityType.ITEM, null);
            second.setItem(new ItemStack(Items.IRON_INGOT, 80));
            second.getItem().set(DataComponents.CUSTOM_NAME, Component.literal("second"));
            ItemEntity third = new ItemEntity(EntityType.ITEM, null);
            third.setItem(new ItemStack(Items.IRON_INGOT, 5));

            int moved = HopperWorldRuntime.pickupEntities(List.of(first, second, third), runtime, policy);

            assertEquals(64, moved);
            assertTrue(first.isAlive());
            assertEquals(64, first.getItem().getCount());
            assertEquals(Component.literal("first"), first.getItem().get(DataComponents.CUSTOM_NAME));
            assertTrue(second.isAlive());
            assertEquals(16, second.getItem().getCount());
            assertEquals(Component.literal("second"), second.getItem().get(DataComponents.CUSTOM_NAME));
            assertTrue(third.isAlive());
            assertEquals(5, third.getItem().getCount());

            assertTrue(ItemStack.isSameItemSameComponents(second.getItem(), runtime.getItem(2)));
            assertEquals(64, runtime.getItem(2).getCount());
            assertTrue(runtime.getItem(0).isEmpty());
            assertTrue(runtime.getItem(1).isEmpty());
            assertEquals(149, first.getItem().getCount() + second.getItem().getCount() + third.getItem().getCount()
                    + runtime.getItem(0).getCount() + runtime.getItem(1).getCount() + runtime.getItem(2).getCount());
        }
    }

    @Test
    void pickupEntitiesSkipsDeniedEntitiesAndAcceptsAllowedAlone() {
        for (boolean queue : List.of(false, true)) {
            CatalogHopperRuntime runtime = runtime(queue);

            AttachmentRegistry registry = new AttachmentRegistry();
            ItemFilterCoverBehavior filter = new ItemFilterCoverBehavior();
            registry.register(filter);
            SideAttachmentComponent component = new SideAttachmentComponent(registry, () -> {});
            component.install(AttachmentSide.UP,
                    filter.defaultAttachment().withConfiguration(
                            AttachmentFields.of("filter", "minecraft:iron_ingot")));
            Predicate<ItemStack> policy = s ->
                    component.accessPolicy(AttachmentSide.UP).allowsItemInsert()
                            && component.allowsItemInsert(AttachmentSide.UP, s);

            ItemEntity diamond = new ItemEntity(EntityType.ITEM, null);
            diamond.setItem(new ItemStack(Items.DIAMOND, 4));
            ItemEntity gold = new ItemEntity(EntityType.ITEM, null);
            gold.setItem(new ItemStack(Items.GOLD_INGOT, 7));
            ItemStack diamondBefore = diamond.getItem().copy();
            ItemStack goldBefore = gold.getItem().copy();

            int moved = HopperWorldRuntime.pickupEntities(List.of(diamond, gold), runtime, policy);

            assertEquals(0, moved);
            assertTrue(ItemStack.isSameItemSameComponents(diamondBefore, diamond.getItem()));
            assertTrue(ItemStack.isSameItemSameComponents(goldBefore, gold.getItem()));
            assertTrue(diamond.isAlive());
            assertEquals(4, diamond.getItem().getCount());
            assertSame(Items.DIAMOND, diamond.getItem().getItem());
            assertTrue(gold.isAlive());
            assertEquals(7, gold.getItem().getCount());
            assertSame(Items.GOLD_INGOT, gold.getItem().getItem());
            assertTrue(runtime.getItem(0).isEmpty());
            assertTrue(runtime.getItem(1).isEmpty());
            assertTrue(runtime.getItem(2).isEmpty());

            ItemEntity iron = new ItemEntity(EntityType.ITEM, null);
            iron.setItem(new ItemStack(Items.IRON_INGOT, 3));
            int accepted = HopperWorldRuntime.pickupEntities(List.of(iron), runtime, policy);
            assertEquals(3, accepted);
            assertTrue(iron.isRemoved());
        }
    }

}
