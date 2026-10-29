// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class BasicProcessingMenuTest {
    @Test void catalogMachineExposesItsExistingRuntimeThroughMenuProvider() throws Exception {
        var entry=MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
        assertNotNull(host.basicProcessing());
        var method=MachineBlockEntity.class.getMethod("basicProcessingMenuProvider");
        assertInstanceOf(net.minecraft.world.MenuProvider.class,method.invoke(host));
    }

    @Test void everyCatalogRuntimeSharesItsOwnStorageAndRejectsOutputInsertion() {
        var entries=MachineCatalog.loadDefault().ofFamily(org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING);
        assertEquals(247,entries.size());
        for(var entry:entries){
            var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
            var first=new BasicProcessingMenu(1,new net.minecraft.world.entity.player.Inventory(null),host);
            var second=new BasicProcessingMenu(2,new net.minecraft.world.entity.player.Inventory(null),host);
            var input=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT,32);
            host.basicProcessing().inventory().setStackInSlot(0,input);
            assertEquals(32,first.getSlot(0).getItem().getCount());
            assertEquals(32,second.getSlot(0).getItem().getCount());
            assertEquals(entry.energyAccepted(),first.energySymbol());
            assertEquals(75,first.slots.size());
            for(int i=12;i<24;i++)assertFalse(first.getSlot(i).mayPlace(input));
            assertEquals(64,first.getSlot(0).getMaxStackSize(input));
            first.setData(13,123);assertEquals(0,host.basicProcessing().recipeSelector());
        }
    }
    @Test void signedWireWordsReconstructWideProgressEnergyAndSelectorWithoutTruncation() {
        var menu=new BasicProcessingMenu(1,new net.minecraft.world.entity.player.Inventory(null));
        long[] values={0x1234_ffff_8000L,0x2345_ffff_ffffL,Long.MAX_VALUE};
        for(int group=0;group<3;group++)for(int word=0;word<4;word++)
            menu.setData(group*4+word,(short)BasicProcessingMenu.word(values[group],word));
        assertEquals(values[0],menu.progressTicks());assertEquals(values[1],menu.durationTicks());
        assertEquals(values[2],menu.storedEnergy());assertTrue(menu.scaledProgress(76)>0);
        menu.setData(13,(short)0xffff);menu.setData(14,(short)0x8000);
        assertEquals(0x8000ffff,menu.recipeSelector());
        menu.setData(12,org.gt6modern.core.machine.ProcessingPhase.OUTPUT_BLOCKED.ordinal());
        assertEquals(org.gt6modern.core.machine.ProcessingPhase.OUTPUT_BLOCKED,menu.phase());
        menu.setData(12,-1);assertEquals(org.gt6modern.core.machine.ProcessingPhase.IDLE,menu.phase());
        for(int i=4;i<8;i++)menu.setData(i,0);assertEquals(0,menu.scaledProgress(76));
        menu.setData(4,1);assertEquals(76,menu.scaledProgress(76));
    }
    @Test void componentBearingFluidDisplayIsReadOnlyAndNeverPartOfPersistentInventory() {
        var entry=MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
        var fluid=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        fluid.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("fixture water"));
        assertEquals(1000,host.basicProcessing().fluids().inputView().fill(fluid,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
        var menu=new BasicProcessingMenu(1,new net.minecraft.world.entity.player.Inventory(null),host);
        menu.broadcastChanges();
        assertEquals(1000,menu.displayedFluid(0).getAmount());
        assertEquals(fluid.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),menu.displayedFluid(0).get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        var copy=menu.displayedFluid(0);copy.setAmount(1);
        assertEquals(1000,menu.displayedFluid(0).getAmount());
        for(int slot=24;slot<39;slot++){
            assertTrue(BasicProcessingMenu.displaySlot(slot));assertFalse(menu.getSlot(slot).mayPickup(null));
            assertFalse(menu.getSlot(slot).mayPlace(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET)));
            for(var click:net.minecraft.world.inventory.ClickType.values())menu.clicked(slot,0,click,null);
            assertTrue(menu.quickMoveStack(null,slot).isEmpty());
        }
        assertEquals(24,host.basicProcessing().inventory().getSlots());
        assertEquals(1000,host.basicProcessing().fluids().inputView().getFluidInTank(0).getAmount());
        assertFalse(BasicProcessingMenu.displaySlot(-999));assertFalse(BasicProcessingMenu.displaySlot(39));
    }
    @Test void nativeMenuSynchronizerCarriesFluidComponentsAndUpdatesToClientView(){
        var entry=MachineCatalog.loadDefault().getByLegacyId(20161).getFirst();
        var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
        var server=new BasicProcessingMenu(1,new net.minecraft.world.entity.player.Inventory(null),host);
        var client=new BasicProcessingMenu(1,new net.minecraft.world.entity.player.Inventory(null));
        server.setSynchronizer(new net.minecraft.world.inventory.ContainerSynchronizer(){
            @Override public void sendInitialData(net.minecraft.world.inventory.AbstractContainerMenu menu,net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items,net.minecraft.world.item.ItemStack carried,int[] data){
                client.initializeContents(0,items.stream().map(net.minecraft.world.item.ItemStack::copy).toList(),carried.copy());
                for(int i=0;i<data.length;i++)client.setData(i,(short)data[i]);
            }
            @Override public void sendSlotChange(net.minecraft.world.inventory.AbstractContainerMenu menu,int slot,net.minecraft.world.item.ItemStack stack){client.setItem(slot,0,stack.copy());}
            @Override public void sendCarriedChange(net.minecraft.world.inventory.AbstractContainerMenu menu,net.minecraft.world.item.ItemStack stack){client.setCarried(stack.copy());}
            @Override public void sendDataChange(net.minecraft.world.inventory.AbstractContainerMenu menu,int index,int value){client.setData(index,(short)value);}
        });
        var fluid=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000);
        fluid.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("synchronized water"));
        host.basicProcessing().fluids().inputView().fill(fluid,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        host.basicProcessing().setRecipeSelector(9);server.broadcastChanges();
        assertEquals(1000,client.displayedFluid(0).getAmount());
        assertEquals(fluid.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),client.displayedFluid(0).get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        assertEquals(9,client.recipeSelector());assertEquals("EU",client.energySymbol());
        assertTrue(client.stillValid(null));
    }
    @Test void menuTitleUsesExistingCatalogItemTranslation(){
        for(var entry:MachineCatalog.loadDefault().ofFamily(org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING)){
            assertTrue(org.gt6modern.neoforge.data.StarterTranslations.hasMachineVariantKey(entry));
            var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
            assertEquals(net.minecraft.network.chat.Component.translatable(org.gt6modern.neoforge.data.StarterTranslations.machineVariantTranslationKey(entry)),host.basicProcessingMenuProvider().getDisplayName());
        }
    }
}
