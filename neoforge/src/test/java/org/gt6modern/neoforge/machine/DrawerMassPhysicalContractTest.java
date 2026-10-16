// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class DrawerMassPhysicalContractTest {
    @Test void all120UseSourcePhysicalPropertiesAndExistingInventoryImplementations() {
        var variants = MaterialDrawerMassVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var entry = variant.entry();
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var state = block.defaultBlockState();
            var host = (MachineBlockEntity) ((BaseEntityBlock) block).newBlockEntity(BlockPos.ZERO, state);
            String context = entry.id().toString();
            assertNotNull(host, context);
            assertEquals(entry, host.entry(), context);
            assertEquals(Float.parseFloat(entry.hardness()), state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), context);
            assertEquals(Float.parseFloat(entry.resistance()), block.getExplosionResistance(), context);
            assertEquals(SoundType.METAL, state.getSoundType(), context);
            assertTrue(state.requiresCorrectToolForDrops(), context);
            assertEquals(variant.maxItemStack(), new ItemStack(block).getMaxStackSize(), context);
            assertEquals(0, state.getLightEmission(), context + " GLOWING is colored-layer light, not emitted light");
            for (Direction face : Direction.values()) {
                assertEquals(0, block.getFlammability(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, face), context);
                assertEquals(0, block.getFireSpreadSpeed(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, face), context);
                assertEquals(!variant.drawer() || face != Direction.UP,
                    host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(face)), context);
            }
            if (variant.drawer()) {
                assertInstanceOf(CatalogDrawerBlock.class, block, context);
                assertEquals(Direction.UP, host.facing(), context);
                assertEquals(6, CatalogDrawerBlock.FACING.getPossibleValues().size());
                assertEquals(144, host.drawer().getContainerSize(), context);
                assertNull(host.massStorage(), context);
            } else {
                assertInstanceOf(MachineBlock.class, block, context);
                assertEquals(4, HorizontalDirectionalBlock.FACING.getPossibleValues().size());
                assertFalse(state.hasProperty(CatalogDrawerBlock.FACING), context);
                assertNull(host.drawer(), context);
                assertEquals(1_000_000, host.massStorage().capacity(), context);
                assertEquals(2, host.massStorage().itemHandler(null).getSlots(), context);
            }
        }
    }

    @Test void allMaterialsUseClampedSourceQualityAndWrenchFeesWithoutVanillaPickaxeFallback() {
        for (var variant : MaterialDrawerMassVariant.all()) {
            var entry = variant.entry();
            float hardness = Float.parseFloat(entry.hardness());
            assertFalse(MechanicalSafeHarvest.canHarvest(entry, ItemStack.EMPTY, hardness), entry.id().toString());
            assertFalse(MechanicalSafeHarvest.canHarvest(entry, new ItemStack(Items.NETHERITE_PICKAXE), hardness));
            int required = Math.clamp(RuleMaterialProfiles.require(variant.materialId()).toolQuality(), 0, 15);
            for (String material : new String[]{"lead", "steel", "infinity"}) {
                ItemStack wrench = wrench(material);
                assertEquals(RuleMaterialProfiles.require(MaterialId.gt6Modern(material)).toolQuality() >= required,
                    MechanicalSafeHarvest.canHarvest(entry, wrench, hardness), entry.id() + " / " + material);
                var tool = MechanicalSafeHarvest.tool(wrench, hardness);
                assertNotNull(tool);
                assertEquals((long) Math.ceil(50D * hardness), tool.wear());
                MechanicalSafeHarvest.pay(wrench, tool, net.minecraft.util.RandomSource.create(140141));
                assertEquals(tool.wear(), ToolItemStateAdapter.read(wrench).orElseThrow().damage());
            }
        }
    }

    private static ItemStack wrench(String material) {
        var result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
        ToolItemStateAdapter.write(result, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            1_000_000, 0, 0, 0, 0, "default"));
        return result;
    }
}
