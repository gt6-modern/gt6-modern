// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.attachment.ConveyorCoverProfile;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.CatalogHopperRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class ConveyorCoverHostContractTest {
    @Test void everyLocalStorageAndSafeDefinitionHasFiniteHostQualification() {
        // Independent literal registration ranges, not class-name or production-profile inference.
        var expected = expectedLocalHosts();
        var counts = new java.util.HashMap<String, Integer>();
        for (var fixture : expected.entrySet()) {
            var id = ResourceLocation.parse("gt6modern:machine/storage_item/" + fixture.getKey());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            var host = new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState(),
                org.gt6modern.core.registry.NamespacedId.parse(id.toString()));
            assertTrue(ConveyorCoverHosts.supports(host), id.toString());
            assertTrue(switch (fixture.getValue()) {
                case "bookshelf" -> host.bookshelf() != null;
                case "drawer" -> host.drawer() != null;
                case "locker" -> host.locker() != null;
                case "hopper" -> host.hopper() != null;
                case "mass" -> host.massStorage() != null;
                case "mechanical" -> host.mechanicalSafe() != null;
                case "keyed" -> host.keyLockedSafe() != null;
                default -> false;
            }, id.toString());
            counts.merge(fixture.getValue(), 1, Integer::sum);
            if (fixture.getValue().equals("mechanical") || fixture.getValue().equals("keyed")) {
                for (Direction face : Direction.values()) {
                    assertNull(ConveyorCoverHosts.destination(host, face));
                    assertNull(ConveyorCoverHosts.source(host, face));
                }
            }
        }
        assertEquals(java.util.Map.of("bookshelf", 83, "drawer", 60, "locker", 60,
            "hopper", 120, "mass", 78, "mechanical", 60, "keyed", 60), counts);
        assertEquals(521, expected.size());
        // The collapsed foreign plank-index200 row is not an owned native bookshelf.
        for (String tail : java.util.List.of("7800228", "0177", "8600189")) {
            var id = ResourceLocation.parse("gt6modern:machine/storage_item/" + tail);
            var block = Gt6Blocks.machineBlocks().get(id).get();
            var host = new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState(),
                org.gt6modern.core.registry.NamespacedId.parse(id.toString()));
            assertFalse(ConveyorCoverHosts.supports(host), id.toString());
        }
    }

    private static java.util.Map<String, String> expectedLocalHosts() {
        var expected = new java.util.LinkedHashMap<String, String>();
        for (String tail : java.util.List.of("7000226", "7001", "7002", "7003", "7004", "7005",
                "7006", "7007", "7037", "7038", "7039", "7097", "7098", "7099", "7054",
                "7055", "7062", "7063", "7900227", "7901", "7902", "7903", "7839")) {
            assertNull(expected.put(tail, "bookshelf"));
        }
        sourceRange(expected, "bookshelf", 7100, "7100188");
        sourceRange(expected, "locker", 7300, "7300183");
        sourceRange(expected, "drawer", 4000, "4000185");
        sourceRange(expected, "mass", 6000, "6000186");
        sourceRange(expected, "hopper", 8000, "8000190");
        sourceRange(expected, "hopper", 8200, "8200191");
        sourceRange(expected, "mechanical", 2000, "2000179");
        sourceRange(expected, "keyed", 3000, "3000180");
        for (String tail : java.util.List.of("6200187", "6998", "6992", "6991", "6990", "6999",
                "6983", "6989", "6988", "6987", "6986", "6997", "6985", "6984",
                "6996", "6995", "6994", "6993")) assertNull(expected.put(tail, "mass"));
        return java.util.Map.copyOf(expected);
    }

    private static void sourceRange(java.util.Map<String, String> expected, String family,
            int base, String historicalLeadId) {
        for (int i = 0; i < 60; i++) {
            assertNull(expected.put(i == 0 ? historicalLeadId : Integer.toString(base + i), family));
        }
    }

    @Test void all126CatalogItemPipeDefinitionsAcceptOnlyTheirRealItemLane() {
        int pipes = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var host = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            boolean item = entry.kind() == TransportKind.ITEM_PIPE;
            assertEquals(item, ConveyorCoverHosts.supports(host), entry.id().toString());
            assertEquals(item, ConveyorCoverHosts.isItemPipe(host));
            if (item) pipes++;
        }
        assertEquals(126, pipes);
    }

    @Test void pipePartialExtractionRestoresItsOccupiedSlotAndPreservesOrigin() {
        var definition = CompleteTransportCatalog.loadDefault().byLegacyId(25002).orElseThrow();
        var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(definition.id().toString())).get();
        var pipe = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        var input = pipe.itemHandler(Direction.WEST);
        var stack = new ItemStack(Items.DIAMOND, 64);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("pipe component"));
        assertTrue(input.insertItem(0, stack, false).isEmpty());
        assertEquals(1, input.insertItem(0, stack.copyWithCount(1), false).getCount());
        var target = ConveyorCoverRuntimeTest.shortTarget(3);
        assertEquals(3, ConveyorCoverRuntime.move(pipe.conveyorSource(Direction.EAST), target));
        assertEquals(61, pipe.itemHandler(Direction.EAST).getStackInSlot(0).getCount());
        assertEquals(stack.get(DataComponents.CUSTOM_NAME), pipe.itemHandler(Direction.EAST).getStackInSlot(0).get(DataComponents.CUSTOM_NAME));
        assertEquals(1, input.insertItem(0, stack.copyWithCount(1), false).getCount());
    }

    @Test void queueMappedOutputRestoresOnlyToTheActualLastSlot() {
        var queue = new CatalogHopperRuntime(true, 5, () -> {}, player -> true, () -> Direction.NORTH, () -> true);
        queue.setItem(4, new ItemStack(Items.STONE, 12));
        var sided = queue.itemHandler(Direction.UP);
        assertEquals(2, sided.getSlots());
        assertEquals(12, sided.getStackInSlot(1).getCount());
        assertEquals(1, sided.insertItem(1, new ItemStack(Items.STONE), false).getCount());
        var source = ConveyorCoverHosts.ownedSource(sided,
            (slot, stack) -> queue.internalItemHandler().insertItem(queue.policy().globalSlot(slot), stack, false));
        assertEquals(3, ConveyorCoverRuntime.move(source, ConveyorCoverRuntimeTest.shortTarget(3)));
        assertEquals(9, queue.getItem(4).getCount());
        assertTrue(queue.getItem(0).isEmpty());
    }

    @Test void everyTierDirectionToolsAndVisualPersistenceKeepPipeImportLocked() {
        for (var profile : ConveyorCoverProfile.all()) {
            var dirty = new AtomicInteger();
            var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, dirty::incrementAndGet);
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(profile.id());
            component.install(AttachmentSide.EAST, behavior.defaultAttachment());
            assertTrue(component.configureConveyor(AttachmentSide.EAST, false));
            assertFalse(behavior.outward(component.attachment(AttachmentSide.EAST).orElseThrow()));
            assertTrue(component.configureConveyor(AttachmentSide.EAST, false));
            assertTrue(behavior.outward(component.attachment(AttachmentSide.EAST).orElseThrow()));
            assertTrue(component.configureConveyor(AttachmentSide.EAST, true));
            assertTrue(component.configureConveyor(AttachmentSide.EAST, true));
            assertFalse(behavior.outward(component.attachment(AttachmentSide.EAST).orElseThrow()));
            var restored = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            restored.loadPersistent(component.savePersistent());
            assertEquals(component.attachment(AttachmentSide.EAST), restored.attachment(AttachmentSide.EAST));
            var client = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            assertTrue(client.applyVisualUpdateTag(component.createVisualUpdateTag()));
            assertEquals("0", client.visibleVisuals(true).get(AttachmentSide.EAST).fields().require("outward"));
            assertEquals(profile.id(), restored.remove(AttachmentSide.EAST).orElseThrow().id());
            assertTrue(restored.remove(AttachmentSide.EAST).isEmpty());
        }
    }
}
