// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialHopperPhysicalContractTest {
    @Test void all120SourceStrengthSlotsStackSixFacingFireAndNonEmittingGlow() {
        assertEquals(120,MaterialHopperVariant.all().size());
        for(var v:MaterialHopperVariant.all()) {
            var block=(CatalogHopperBlock)Gt6Blocks.machineBlocks().get(ResourceLocation.parse(v.entry().id().toString())).get();var state=block.defaultBlockState();var host=(MachineBlockEntity)block.newBlockEntity(BlockPos.ZERO,state);
            assertNotNull(host);assertEquals(v.entry(),host.entry());assertEquals(v.slots(),host.hopper().getContainerSize());assertEquals(v.queue(),host.hopper().policy().queue());
            assertEquals(Float.parseFloat(v.entry().hardness()),state.getDestroySpeed(EmptyBlockGetter.INSTANCE,BlockPos.ZERO));assertEquals(Float.parseFloat(v.entry().resistance()),block.getExplosionResistance());
            assertEquals(SoundType.METAL,state.getSoundType());assertTrue(state.requiresCorrectToolForDrops());assertEquals(v.maxItemStack(),new ItemStack(block).getMaxStackSize());assertEquals(0,state.getLightEmission());assertEquals(3,block.getLightBlock(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO));
            assertEquals(Direction.DOWN,host.facing());assertEquals(6,CatalogHopperBlock.FACING.getPossibleValues().size());
            for(var side:Direction.values()){assertEquals(0,block.getFlammability(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO,side));assertEquals(0,block.getFireSpreadSpeed(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO,side));assertEquals(side==Direction.UP,host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side)));}
        }
    }
    @Test void all120HarvestUsesSourceQualityZeroAndActualWrenchCost() {
        for(var v:MaterialHopperVariant.all()) {
            float hardness=Float.parseFloat(v.entry().hardness());assertNull(MechanicalSafeHarvest.tool(ItemStack.EMPTY,hardness));assertNull(MechanicalSafeHarvest.tool(new ItemStack(Items.NETHERITE_PICKAXE),hardness));
            var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
            ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("lead"),MaterialId.gt6Modern("spruce"),1_000_000,0,0,0,0,"default"));
            var tool=MechanicalSafeHarvest.tool(stack,hardness);assertNotNull(tool);assertTrue(tool.quality()>=0);assertEquals((long)Math.ceil(50D*hardness),tool.wear());
            MechanicalSafeHarvest.pay(stack,tool,net.minecraft.util.RandomSource.create(145146));assertEquals(tool.wear(),ToolItemStateAdapter.read(stack).orElseThrow().damage());
        }
    }
    @Test void all120ItemTooltipsReadOnlyTheExistingSettingsSchema() {
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for(var v:MaterialHopperVariant.all()) {
            var block=(CatalogHopperBlock)Gt6Blocks.machineBlocks().get(ResourceLocation.parse(v.entry().id().toString())).get();var stack=new ItemStack(block);var plain=tooltip(stack);
            assertArrayEquals(new Object[]{v.slots()},plain.get("tooltip.gt6modern.hopper.slots"));
            assertEquals(v.queue(),plain.containsKey("tooltip.gt6modern.hopper.batch"));if(v.queue())assertArrayEquals(new Object[]{64},plain.get("tooltip.gt6modern.hopper.batch"));
            assertFalse(plain.containsKey("tooltip.gt6modern.hopper.exact"));assertEquals(v.ordinary(),plain.containsKey("tooltip.gt6modern.hopper.monkey_wrench"));
            for(String action:new String[]{"wrench","screwdriver","soft_hammer","magnifier"})assertTrue(plain.containsKey("tooltip.gt6modern.hopper."+action));
            var host=(MachineBlockEntity)block.newBlockEntity(BlockPos.ZERO,block.defaultBlockState());host.hopper().setMode(7);if(v.ordinary())host.hopper().toggleExactMode();host.writeHopperSettingsToItem(stack,registries);
            var saved=tooltip(stack);assertArrayEquals(new Object[]{7},saved.get("tooltip.gt6modern.hopper.batch"));assertEquals(v.ordinary(),saved.containsKey("tooltip.gt6modern.hopper.exact"));assertArrayEquals(new Object[]{v.slots()},saved.get("tooltip.gt6modern.hopper.slots"));
        }
    }
    private static java.util.Map<String,Object[]> tooltip(ItemStack stack) {
        var lines=new ArrayList<Component>();((MachineBlockItem)stack.getItem()).appendHoverText(stack,net.minecraft.world.item.Item.TooltipContext.EMPTY,lines,net.minecraft.world.item.TooltipFlag.NORMAL);var result=new HashMap<String,Object[]>();
        for(var line:lines)if(line.getContents() instanceof TranslatableContents text)assertNull(result.put(text.getKey(),text.getArgs()),"duplicate tooltip key");return result;
    }
}
