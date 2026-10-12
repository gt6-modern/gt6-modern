// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlock;
import org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity;
import org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockItem;
import org.gt6modern.neoforge.machine.LongDistanceItemPipelineSegmentBlock;
import org.junit.jupiter.api.Test;

class ItemPipelineRegistrationTest {
    private static final ResourceLocation ENDPOINT = ResourceLocation.parse("gt6modern:machine/storage_item/10060");
    @Test void catalog10060UsesDedicatedSixDirectionBlockEntityAndStack16Item() {
        var block = Gt6Blocks.machineBlocks().get(ENDPOINT).get();
        assertInstanceOf(LongDistanceItemPipelineBlock.class, block);
        assertEquals(Direction.UP, block.defaultBlockState().getValue(BlockStateProperties.FACING));
        assertEquals(6, block.getStateDefinition().getPossibleStates().size());
        var entity = ((LongDistanceItemPipelineBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertInstanceOf(LongDistanceItemPipelineBlockEntity.class, entity);
        assertSame(Gt6BlockEntities.LONG_DISTANCE_ITEM_PIPELINE.get(), entity.getType());
        assertTrue(entity.getType().isValid(block.defaultBlockState()));
        var item = Gt6Items.catalogMachineBlockItems().get(ENDPOINT).get();
        assertInstanceOf(LongDistanceItemPipelineBlockItem.class, item);
        assertEquals(16, item.getDefaultInstance().getMaxStackSize());
    }
    @Test void existingStandaloneIdentityBecomesTheOnlyItemSegmentAndFluidIdentitiesStaySeparate() {
        var segment = Gt6Blocks.catalogStandaloneBlocks().get(ResourceLocation.parse("gt6modern:longdistpipe_01")).get();
        assertInstanceOf(LongDistanceItemPipelineSegmentBlock.class, segment);
        assertEquals(1, blockCount());
        assertEquals(4, Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS.size());
        assertTrue(Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS.values().stream().noneMatch(s -> s.get() instanceof LongDistanceItemPipelineSegmentBlock));
    }
    private static long blockCount() {
        return Gt6Blocks.catalogStandaloneBlocks().values().stream().filter(s -> s.get() instanceof LongDistanceItemPipelineSegmentBlock).count();
    }
    @Test void genericFamilyNoLongerOwnsNew10060Entities() {
        assertFalse(Gt6Blocks.machineBlockIdsByFamily().get(MachineFamily.STORAGE_ITEM).contains(ENDPOINT));
    }
}
