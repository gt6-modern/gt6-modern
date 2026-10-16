// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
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
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class ItemBarrelBoxPhysicalContractTest {
    @Test void all17RegisteredHostsConsumeExistingStrengthCapacityAndFiniteWoodFireProperties() {
        for(var v:ItemBarrelBoxVariant.values()) {
            var block=(MachineBlock)Gt6Blocks.machineBlocks().get(ResourceLocation.parse(v.id().toString())).get();var state=block.defaultBlockState();var host=(MachineBlockEntity)block.newBlockEntity(BlockPos.ZERO,state);
            assertNotNull(host);assertEquals(v.entry(),host.entry());assertEquals(v.capacity(),host.massStorage().capacity());
            assertEquals((float)v.hardness(),state.getDestroySpeed(EmptyBlockGetter.INSTANCE,BlockPos.ZERO));assertEquals((float)v.hardness(),block.getExplosionResistance());
            assertEquals(SoundType.WOOD,state.getSoundType());assertFalse(state.canOcclude());assertFalse(state.requiresCorrectToolForDrops());
            assertEquals(15,block.getLightBlock(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO));assertEquals(64,new ItemStack(block).getMaxStackSize());
            assertTrue(host.facing().getAxis().isHorizontal());for(var side:Direction.values()) {
                assertEquals(v.fire(),block.getFlammability(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO,side));assertEquals(v.fire(),block.getFireSpreadSpeed(state,EmptyBlockGetter.INSTANCE,BlockPos.ZERO,side));
            }
        }
    }
    @Test void all17PayloadsRemainSingleStackAndFourBoxesWarnAboutDestructiveReset() {
        var reg=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for(var v:ItemBarrelBoxVariant.values()) {
            var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse(v.id().toString())).get();var shell=new ItemStack(block);
            var runtime=new CatalogMassStorageRuntime(v.capacity(),()->{},()->true);runtime.insert(new ItemStack(Items.DIAMOND,7),false);runtime.setMode(MassStorageState.MODE_SEALED);
            var filled=MassStoragePortable.decorateDrops(java.util.List.of(shell),shell.getItem(),v.entry(),runtime.previewPortableState(reg,false)).getFirst();
            assertEquals(1,filled.getMaxStackSize());assertEquals(7,MassStoragePortable.read(filled,filled.getItem(),v.entry(),reg).orElseThrow().getInt("whole"));
            var lines=new ArrayList<Component>();((MachineBlockItem)shell.getItem()).appendHoverText(shell,net.minecraft.world.item.Item.TooltipContext.EMPTY,lines,net.minecraft.world.item.TooltipFlag.NORMAL);
            assertEquals(v.box(),lines.stream().anyMatch(c->c.getContents() instanceof TranslatableContents t && t.getKey().equals("tooltip.gt6modern.plastic_box.reset")));
        }
    }
}
