// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

class B02LvAutocrafterBlueprintAdmissionTest {
    private static final String PAPER_KEY="autocrafter_paper_blueprint";

    @Test void dedicatedProviderAloneAddsOneSpecialSlotAndKeepsAllOtherMenusAndPorts(){
        int dedicated=0;
        for(var entry:MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING)){
            var host=new MachineBlockEntity(BlockEntityType.FURNACE,BlockPos.ZERO,Blocks.FURNACE.defaultBlockState(),entry);
            var inventory=new Inventory(null);
            var menu=(BasicProcessingMenu)host.basicProcessingMenuProvider().createMenu(1,inventory,null);
            boolean dedicatedOwner=entry.legacyId()>=20341&&entry.legacyId()<=20345;
            assertEquals(dedicatedOwner,host.basicProcessing().hasLvAutocrafterPaperSlot(),entry.id().toString());
            assertEquals(dedicatedOwner,host.basicProcessing().supportsAutocrafterPaperProcessing(),entry.id().toString());
            assertEquals(entry.legacyId()==20341,host.basicProcessing().supportsLvAutocrafterPaperProcessing(),
                entry.id().toString());
            assertSame(dedicatedOwner?Gt6Menus.LV_AUTOCRAFTER.get():Gt6Menus.BASIC_PROCESSING.get(),menu.getType());
            assertEquals(dedicatedOwner?76:75,menu.slots.size());
            assertEquals(dedicatedOwner?40:39,menu.playerStart());
            assertEquals(dedicatedOwner?39:-1,menu.blueprintSlotIndex());
            assertEquals(17,BasicProcessingMenu.DATA_COUNT);
            assertEquals(BasicProcessingInventory.SLOT_COUNT,host.basicProcessing().inventory().getSlots());
            for(int slot=24;slot<39;slot++)assertTrue(BasicProcessingMenu.displaySlot(slot));
            if(dedicatedOwner){
                dedicated++;
                assertEquals(1,menu.getSlot(39).getMaxStackSize());
                assertFalse(BasicProcessingMenu.displaySlot(39));
                assertEquals(135,menu.getSlot(39).x);
                assertEquals(34,menu.getSlot(39).y);
                assertTrue(menu.getSlot(39).mayPlace(paper(7011)));
                assertFalse(menu.getSlot(39).mayPlace(paper(7010)));
                assertEquals(75,new BasicProcessingMenu(1,inventory,host).slots.size());
                assertSame(Gt6Menus.BASIC_PROCESSING.get(),new BasicProcessingMenu(1,inventory,host).getType());
            }
        }
        assertEquals(5,dedicated);
    }

    @Test void usedIdentityIsPhysicalOneSlotAndOpaqueMalformedFixtureCanBeRecovered(){
        var runtime=runtime();
        var slot=runtime.lvAutocrafterPaperSlot();
        // Deliberately malformed unit-only used paper: this admission stage interprets no recipe data.
        var used=malformedPaperFixture();
        var blank=paper(7010);
        var wrong=new ItemStack(Items.OAK_LOG);
        assertTrue(slot.isItemValid(0,used));
        assertFalse(slot.isItemValid(0,blank));
        assertFalse(slot.isItemValid(0,wrong));
        assertTrue(ItemStack.matches(blank,slot.insertItem(0,blank,false)));
        assertTrue(ItemStack.matches(wrong,slot.insertItem(0,wrong,false)));
        assertTrue(slot.getStackInSlot(0).isEmpty());
        assertTrue(slot.insertItem(0,used.copy(),true).isEmpty());
        assertTrue(slot.getStackInSlot(0).isEmpty());
        assertTrue(slot.insertItem(0,used.copy(),false).isEmpty());
        assertTrue(ItemStack.matches(used,slot.getStackInSlot(0)));
        assertTrue(ItemStack.matches(used,slot.insertItem(0,used.copy(),false)));
        assertEquals(1,slot.getStackInSlot(0).getCount());
        assertTrue(ItemStack.matches(used,slot.extractItem(0,1,true)));
        assertTrue(ItemStack.matches(used,slot.getStackInSlot(0)));
        assertTrue(ItemStack.matches(used,runtime.takeLvAutocrafterPaperForRemoval()));
        assertTrue(runtime.takeLvAutocrafterPaperForRemoval().isEmpty());
        assertTrue(slot.getStackInSlot(0).isEmpty());
    }

    @Test void optionalPaperPersistenceRetainsOpaqueIdentityAndOldSchemaLoadsEmpty(){
        var runtime=runtime();
        var registry=registries();
        runtime.inventory().setStackInSlot(0,new ItemStack(Items.OAK_LOG,2));
        runtime.setRecipeSelector(2);
        var old=runtime.save(registry);
        assertFalse(old.contains(PAPER_KEY));
        var used=malformedPaperFixture();
        runtime.lvAutocrafterPaperSlot().setStackInSlot(0,used.copy());
        var captured=runtime.save(registry);
        assertEquals(old.getInt("schema_version"),captured.getInt("schema_version"));
        assertTrue(captured.contains(PAPER_KEY,net.minecraft.nbt.Tag.TAG_COMPOUND));
        var restored=runtime();
        restored.load(captured,registry);
        assertTrue(ItemStack.matches(used,restored.lvAutocrafterPaperSlot().getStackInSlot(0)));
        assertEquals(captured,restored.save(registry));
        for(int schema:new int[]{1,2,3,4}){
            var legacy=old.copy();legacy.putInt("schema_version",schema);
            restored.load(legacy,registry);
            assertTrue(restored.lvAutocrafterPaperSlot().getStackInSlot(0).isEmpty());
            assertTrue(ItemStack.matches(new ItemStack(Items.OAK_LOG,2),restored.inventory().getStackInSlot(0)));
            assertFalse(restored.save(registry).contains(PAPER_KEY));
        }
        restored.load(captured,registry);
        var wrongType=captured.copy();wrongType.putInt(PAPER_KEY,1);
        var wrongIdentity=captured.copy();wrongIdentity.put(PAPER_KEY,paper(7010).save(registry));
        var wrongCount=captured.copy();wrongCount.getCompound(PAPER_KEY).putInt("count",2);
        for(var bad:new CompoundTag[]{wrongType,wrongIdentity,wrongCount}){
            assertThrows(IllegalArgumentException.class,()->restored.load(bad,registry));
            assertEquals(captured,restored.save(registry));
        }
        for(int id=20342;id<=20345;id++){
            var higher=new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(id).getFirst(),()->{});
            assertTrue(higher.hasLvAutocrafterPaperSlot());
            assertFalse(higher.supportsLvAutocrafterPaperProcessing());
            assertFalse(higher.save(registry).contains(PAPER_KEY));
            assertTrue(higher.lvAutocrafterPaperSlot().insertItem(0,used.copy(),false).isEmpty());
            var saved=higher.save(registry);
            var reopened=new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(id).getFirst(),()->{});
            reopened.load(saved,registry);
            assertTrue(ItemStack.matches(used,reopened.lvAutocrafterPaperSlot().getStackInSlot(0)));
            assertEquals(saved,reopened.save(registry));
            assertTrue(ItemStack.matches(used,reopened.takeLvAutocrafterPaperForRemoval()));
            assertTrue(reopened.takeLvAutocrafterPaperForRemoval().isEmpty());
        }
        var other=new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(20351).getFirst(),()->{});
        assertFalse(other.hasLvAutocrafterPaperSlot());
        assertFalse(other.save(registry).contains(PAPER_KEY));
    }

    @Test void higherOrdinaryAndBoundedPaperExternalAdmissionRemainSeparate() {
        for (int id = 20342; id <= 20345; id++) {
            var runtime = new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(id).getFirst(),
                () -> {});
            var inventory = runtime.inventory();
            var oak = new ItemStack(Items.OAK_LOG);
            var birch = new ItemStack(Items.BIRCH_LOG);
            var registry = registries();
            runtime.tick(new UniversalRecipeIndex(List.of()), registry);
            inventory.bindUniversalAdmission(stack -> stack.is(Items.IRON_INGOT));
            for (int slot = 0; slot < 9; slot++) {
                assertTrue(inventory.isItemValid(slot, oak));
                assertFalse(inventory.isItemValid(slot, paper(7011)));
                assertFalse(inventory.isItemValid(slot, paper(7010)));
                assertFalse(inventory.inputView().isItemValid(slot, oak));
                assertTrue(ItemStack.matches(oak, inventory.inputView().insertItem(slot, oak.copy(), false)));
                assertTrue(inventory.getStackInSlot(slot).isEmpty());
                assertTrue(inventory.inputView().isItemValid(slot, new ItemStack(Items.IRON_INGOT)));
            }
            var used = typedPaper(registry, oak);
            runtime.lvAutocrafterPaperSlot().setStackInSlot(0, used.copy());
            for (int slot = 0; slot < 9; slot++) {
                assertTrue(inventory.inputView().isItemValid(slot, oak));
                assertTrue(inventory.inputView().insertItem(slot, oak.copy(), true).isEmpty());
                assertTrue(inventory.getStackInSlot(slot).isEmpty());
                assertFalse(inventory.inputView().isItemValid(slot, birch));
                assertTrue(ItemStack.matches(birch, inventory.inputView().insertItem(slot, birch.copy(), false)));
                assertTrue(inventory.inputView().insertItem(slot, oak.copy(), false).isEmpty());
                assertTrue(ItemStack.matches(oak, inventory.getStackInSlot(slot)));
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                assertTrue(ItemStack.matches(used, runtime.lvAutocrafterPaperSlot().getStackInSlot(0)));
            }
            assertFalse(inventory.inputView().isItemValid(9, oak));
            var multi = typedPaper(registry, oak, birch, oak.copy());
            runtime.lvAutocrafterPaperSlot().setStackInSlot(0, multi);
            var unrelated = new ItemStack(Items.SAND);
            for (int slot = 0; slot < 9; slot++) {
                for (var offered : List.of(oak, birch)) {
                    assertTrue(inventory.inputView().isItemValid(slot, offered));
                    assertTrue(inventory.inputView().insertItem(slot, offered.copy(), true).isEmpty());
                    assertTrue(inventory.getStackInSlot(slot).isEmpty());
                    assertTrue(inventory.inputView().insertItem(slot, offered.copy(), false).isEmpty());
                    assertTrue(ItemStack.matches(offered, inventory.getStackInSlot(slot)));
                    inventory.setStackInSlot(slot, ItemStack.EMPTY);
                }
                assertFalse(inventory.inputView().isItemValid(slot, unrelated));
                assertTrue(ItemStack.matches(unrelated, inventory.inputView().insertItem(slot, unrelated.copy(), false)));
            }
            assertTrue(ItemStack.matches(multi, runtime.lvAutocrafterPaperSlot().getStackInSlot(0)));
            var nine = typedPaper(registry, oak, oak, oak, oak, oak, oak, oak, oak, birch);
            runtime.lvAutocrafterPaperSlot().setStackInSlot(0, nine);
            assertTrue(inventory.inputView().isItemValid(8, birch));
            assertFalse(inventory.inputView().isItemValid(9, birch));
            for (var invalid : List.of(typedPaper(registry, new ItemStack(Items.OAK_LOG, 2)),
                    typedPaper(registry, oak, oak, oak, oak, oak, oak, oak, oak, birch, birch), malformedPaperFixture())) {
                runtime.lvAutocrafterPaperSlot().setStackInSlot(0, invalid);
                assertFalse(inventory.inputView().isItemValid(0, oak));
                assertTrue(ItemStack.matches(oak, inventory.inputView().insertItem(0, oak.copy(), false)));
            }
            runtime.lvAutocrafterPaperSlot().setStackInSlot(0, ItemStack.EMPTY);
            assertFalse(inventory.inputView().isItemValid(0, oak));
            assertFalse(inventory.isItemValid(9, oak));
            assertFalse(runtime.supportsLvAutocrafterPaperProcessing());
            assertTrue(runtime.supportsAutocrafterPaperProcessing());
        }
    }

    private static BasicProcessingMachineRuntime runtime(){
        return new BasicProcessingMachineRuntime(MachineCatalog.loadDefault().getByLegacyId(20341).getFirst(),()->{});
    }
    private static ItemStack paper(int legacy){
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_"+legacy)));
    }
    private static ItemStack typedPaper(RegistryAccess registries, ItemStack... template) {
        var paper = paper(7011);
        var root = new CompoundTag();
        var data = new CompoundTag();
        data.putInt("version", 1);
        for (int slot = 0; slot < template.length; slot++) {
            data.put("slot_" + slot, template[slot].save(registries));
        }
        root.put("gt6modern_crafting_blueprint", data);
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return paper;
    }

    private static ItemStack malformedPaperFixture(){
        var stack=paper(7011);
        var opaque=new CompoundTag();
        var bad=new CompoundTag();bad.putInt("version",99);
        opaque.put("gt6modern_crafting_blueprint",bad);
        opaque.putString("unit_only","opaque fixture");
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(opaque));
        return stack;
    }
    private static RegistryAccess registries(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
}
