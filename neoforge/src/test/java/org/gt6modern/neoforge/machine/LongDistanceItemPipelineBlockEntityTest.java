// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class LongDistanceItemPipelineBlockEntityTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void registeredHostHasSixDirectionsStableFacadesAndNoLocalInventory() {
        var host = host();
        assertEquals(Direction.UP, host.getBlockState().getValue(BlockStateProperties.FACING));
        assertEquals(6, BlockStateProperties.FACING.getPossibleValues().size());
        assertTrue(host.supportsAttachment(AttachmentHostRequirement.ITEM));
        assertTrue(host.supportsAttachment(AttachmentHostRequirement.RUNNING_STATE));
        assertTrue(host.supportsMachineControl());
        assertFalse(host.supportsAttachment(AttachmentHostRequirement.FLUID));
        for (Direction side : Direction.values()) {
            var held = host.itemHandler(side);
            assertSame(held, host.itemHandler(side));
            assertEquals(0, held.getSlots()); assertEquals(0, held.getSlotLimit(0));
            assertTrue(held.getStackInSlot(0).isEmpty());
            assertFalse(held.isItemValid(0, new ItemStack(Items.STONE)));
            assertEquals(3, held.insertItem(0, new ItemStack(Items.STONE, 3), false).getCount());
            assertTrue(held.extractItem(0, 64, false).isEmpty());
            host.attachments().install(AttachmentSide.valueOf(side.name()), Gt6Attachments.SHUTTER.defaultAttachment());
            assertSame(held, host.itemHandler(side));
        }
        assertTrue(host.itemHandler(null).extractItem(0, 64, true).isEmpty());
    }
    @Test void worldRoundTripAndVisualUpdateKeepCoverDataSeparate() {
        var host = host(); host.setStopped(true); host.setTargetHint(new BlockPos(15, 3, 9));
        host.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
        var restored = host(); restored.loadWithComponents(saved, REGISTRIES);
        assertTrue(restored.stopped()); assertEquals(host.targetHint(), restored.targetHint());
        assertEquals(host.attachments().savePersistent(), restored.attachments().savePersistent());
        CompoundTag visual = host.getUpdateTag(REGISTRIES);
        assertFalse(visual.contains(ItemPipelineState.WORLD_KEY));
        assertEquals(java.util.Set.of("gt6modern_cover_visuals"), visual.getAllKeys());
        var client = host();
        var authoritativeBefore = client.saveWithoutMetadata(REGISTRIES);
        client.onDataPacket(null, packet(host, visual), REGISTRIES);
        assertEquals(host.attachments().currentVisuals(), client.attachments().visibleVisuals(true));
        assertFalse(client.attachments().visibleVisuals(true).isEmpty(), "install packet must make the cover visible");
        host.attachments().remove(AttachmentSide.UP);
        client.onDataPacket(null, packet(host, host.getUpdateTag(REGISTRIES)), REGISTRIES);
        assertEquals(host.attachments().currentVisuals(), client.attachments().visibleVisuals(true));
        assertTrue(client.attachments().visibleVisuals(true).isEmpty(), "removal packet must clear the cover visual");
        assertEquals(authoritativeBefore, client.saveWithoutMetadata(REGISTRIES), "visual packets must not load world state");
    }
    @Test void invalidWorldPayloadDoesNotPartiallyApplyStopHintOrCovers() {
        var host = host(); host.setStopped(true); host.setTargetHint(new BlockPos(4, 5, 6));
        host.attachments().install(AttachmentSide.UP, Gt6Attachments.SHUTTER.defaultAttachment());
        CompoundTag original = host.saveWithoutMetadata(REGISTRIES);
        CompoundTag bad = original.copy();
        CompoundTag data = bad.getCompound(ItemPipelineState.WORLD_KEY);
        data.putBoolean("stopped", false); data.putInt("target_x", 99);
        data.getCompound("covers").putString("sides", "invalid");
        host.loadWithComponents(bad, REGISTRIES);
        assertEquals(original, host.saveWithoutMetadata(REGISTRIES));
        host.setBlockState(host.getBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        assertTrue(host.targetHint().isEmpty()); assertTrue(host.stopped());
    }
    @Test void actualOldGenericBlockEntityIdLoadsDedicated10060AndRetainsBothCoverFormats() {
        for (int schema : new int[] {1, 2}) {
            var old = new CompoundTag(); old.putString("id", "gt6modern:machine_storage_item");
            var machine = new CompoundTag(); machine.putInt("schema_version", schema);
            machine.putString("machine_id", ItemPipelineState.MACHINE_ID);
            var donor = host(); donor.attachments().install(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            machine.put("covers", donor.attachments().savePersistent()); old.put("gt6modern_machine", machine);
            var state = donor.getBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
            BlockEntity migrated = BlockEntity.loadStatic(BlockPos.ZERO, state, old, REGISTRIES);
            var endpoint = assertInstanceOf(LongDistanceItemPipelineBlockEntity.class, migrated);
            assertEquals(donor.attachments().savePersistent(), endpoint.attachments().savePersistent());
            assertEquals(Direction.WEST, endpoint.getBlockState().getValue(BlockStateProperties.FACING));
            ListTag list = new ListTag(); CompoundTag cover = new CompoundTag();
            cover.putString("side", "south"); cover.putString("id", Gt6Attachments.SHUTTER.id().toString()); list.add(cover);
            machine.put("covers", list);
            endpoint = assertInstanceOf(LongDistanceItemPipelineBlockEntity.class, BlockEntity.loadStatic(BlockPos.ZERO, state, old, REGISTRIES));
            assertEquals(Gt6Attachments.SHUTTER.defaultAttachment(), endpoint.attachments().attachment(AttachmentSide.SOUTH).orElseThrow());
            assertTrue(endpoint.attachments().attachment(AttachmentSide.NORTH).isEmpty());
        }
    }
    // No Level is constructed in unit tests. Use the real packet wire codec, as existing compact-packet tests do.
    private static ClientboundBlockEntityDataPacket packet(LongDistanceItemPipelineBlockEntity host, CompoundTag tag) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        try {
            BlockPos.STREAM_CODEC.encode(buffer, host.getBlockPos());
            ByteBufCodecs.registry(Registries.BLOCK_ENTITY_TYPE).encode(buffer, host.getType());
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.encode(buffer, tag);
            var packet = ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer);
            assertEquals(host.getBlockPos(), packet.getPos());
            assertEquals(host.getType(), packet.getType());
            return packet;
        } finally { buffer.release(); }
    }
    private static LongDistanceItemPipelineBlockEntity host() {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(ItemPipelineState.MACHINE_ID)).get();
        return new LongDistanceItemPipelineBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
