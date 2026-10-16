// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.client.MassStorageDisplayFormat;

/** Existing17 identities, actual placed consumers. ServerPlayer is not an independent TCP client. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemBarrelBoxGameTests {
    private B04ItemBarrelBoxGameTests() { }
    static List<ItemBarrelBoxVariant> capacityVariants() { return List.of(ItemBarrelBoxVariant.LEAD,ItemBarrelBoxVariant.TREATED,
        ItemBarrelBoxVariant.BOX_128,ItemBarrelBoxVariant.BOX_256,ItemBarrelBoxVariant.BOX_512,ItemBarrelBoxVariant.BOX_1024); }
    @GameTest(template=TEMPLATE, timeoutTicks=200, batch="b04_item_barrel_box")
    public static void b04ItemBarrelBoxAll17PhysicalCapabilitiesAndRotation(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        try { for(var v:ItemBarrelBoxVariant.values()) {
            var host=place(level,pos,v.entry(),Direction.NORTH);var state=host.getBlockState();String id=v.id().toString();
            require(state.getSoundType()==SoundType.WOOD && state.getLightBlock(level,pos)==15,"aUtilWood/Base07 sound/opacity "+id);
            require(!state.canOcclude() && !state.requiresCorrectToolForDrops(),"utility shell and redstoneLight harvest contract "+id);
            require(state.getDestroySpeed(level,pos)==v.hardness() && state.getBlock().getExplosionResistance()==v.hardness(),"source H/R "+id);
            require(item(id).getMaxStackSize()==64 && host.massStorage().capacity()==v.capacity(),"historical stack/cap "+id);
            actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);require(state.canHarvestBlock(level,pos,actor),"hand harvest must not become wrench-only "+id);
            require(state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE),"source axe effectiveness "+id);
            require(new ItemStack(Items.WOODEN_AXE).getDestroySpeed(state)>1,"actual axe consumer "+id);
            for(Direction side:Direction.values()) {
                require(state.getFlammability(level,pos,side)==v.fire() && state.getFireSpreadSpeed(level,pos,side)==v.fire(),"declared fire "+id);
                var cap=level.getCapability(Capabilities.ItemHandler.BLOCK,pos,side);require(cap!=null && cap.getSlots()==2,"six-side capability "+id);
                var offered=named(Items.DIAMOND,3,id);require(cap.insertItem(0,offered,false).isEmpty(),"side deposit "+side);
                require(ItemStack.matches(offered,cap.extractItem(1,64,false)),"component conservation "+id);
                actor.setItemInHand(InteractionHand.MAIN_HAND,tool("wrench"));var before=actor.getMainHandItem().copy();var old=host.facing();click(actor,pos,side);
                require(host.facing()==(side.getAxis().isHorizontal()?side:old),"horizontal wrench facing "+id);
                if(side.getAxis().isHorizontal() && old!=side)assertWork(before,actor.getMainHandItem(),"wrench",10000);
            }
            clear(level,pos);
        }}finally{close(actor);clear(level,pos);}passed(B04ItemBarrelBoxGameTests.class,"b04ItemBarrelBoxAll17PhysicalCapabilitiesAndRotation");helper.succeed();
    }
    @GameTest(template=TEMPLATE, timeoutTicks=200, batch="b04_item_barrel_box")
    public static void b04ItemBarrelBoxSixCapacitiesFilterOverflowAndSealedConservation(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        try{for(var v:capacityVariants()) {
            var host=place(level,pos,v.entry(),Direction.NORTH);var runtime=host.massStorage();var cap=host.itemHandler(Direction.UP);
            var offered=named(Items.STONE,v.capacity()+9,"cap-"+v.legacyId());var saved=runtime.save(level.registryAccess());
            require(cap.insertItem(0,offered,true).getCount()==9 && saved.equals(runtime.save(level.registryAccess())),"simulate capacity");
            require(cap.insertItem(0,offered,false).getCount()==9 && runtime.wholeCount()==v.capacity(),"real cap");
            runtime.setMode(MassStorageState.MODE_OVERFLOW);require(cap.insertItem(0,offered.copyWithCount(300),false).getCount()==44 && runtime.wholeCount()==v.capacity()+256,"overflow256");
            require(cap.insertItem(0,new ItemStack(Items.STONE),false).getCount()==1,"component-exact filter");
            runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);require(host.itemHandler(Direction.DOWN).insertItem(0,offered.copyWithCount(1),false).getCount()==1,"auto bottom rejects");
            runtime.setMode(MassStorageState.MODE_SEALED);saved=runtime.save(level.registryAccess());
            require(cap.insertItem(0,offered.copyWithCount(1),false).getCount()==1 && cap.extractItem(1,64,false).isEmpty() && saved.equals(runtime.save(level.registryAccess())),"sealed transfer");
            actor.setItemInHand(InteractionHand.MAIN_HAND,tool("knife"));var knife=actor.getMainHandItem().copy();click(actor,pos,Direction.NORTH);assertWork(knife,actor.getMainHandItem(),"knife",1000);
            require((runtime.mode()&MassStorageState.MODE_SEALED)==0,"unseal consumer");
            int[] invalidations={0};var nativeCache=net.neoforged.neoforge.capabilities.BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK,level,pos,Direction.UP,()->!host.isRemoved(),()->invalidations[0]++);
            require(nativeCache.getCapability()!=null,"open native cached capability");var beforeCover=runtime.save(level.registryAccess());
            host.attachments().install(AttachmentSide.UP,closedShutter());
            require(invalidations[0]==1 && nativeCache.getCapability()==null && level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.UP)==null,"native cover invalidation/requery gate");
            require(beforeCover.equals(runtime.save(level.registryAccess())),"cover rejection changed contents");host.attachments().remove(AttachmentSide.UP);
            require(nativeCache.getCapability()!=null,"native cache did not reopen after cover removal");
            while(runtime.wholeCount()>0)runtime.extract(64,false);
            require(!runtime.filterStack().isEmpty(),"retained zero filter");runtime.discardForExplosion();runtime.setMode(0);
            require(runtime.insert(form("nugget",1),false).isEmpty() && runtime.insert(form("chunk_gt",1),false).isEmpty(),"partial inputs");
            require(runtime.wholeCount()==3 && runtime.partialUnits()==org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE/36,"shared partial arithmetic");
            clear(level,pos);
        }}finally{close(actor);clear(level,pos);}passed(B04ItemBarrelBoxGameTests.class,"b04ItemBarrelBoxSixCapacitiesFilterOverflowAndSealedConservation");helper.succeed();
    }
    @GameTest(template=TEMPLATE, timeoutTicks=200, batch="b04_item_barrel_box")
    public static void b04ItemBarrelBoxAll17DisplaySyncAndCoveredFront(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        try{for(var v:ItemBarrelBoxVariant.values()) {
            var host=place(level,pos,v.entry(),Direction.NORTH);var runtime=host.massStorage();
            for(int count:new int[]{v.capacity()-1,v.capacity()}) {
                runtime.discardForExplosion();runtime.setMode(0);runtime.insert(new ItemStack(Items.STONE,count),false);
                var mirror=(MachineBlockEntity)((EntityBlock)host.getBlockState().getBlock()).newBlockEntity(pos,host.getBlockState());
                mirror.handleUpdateTag(host.getUpdateTag(level.registryAccess()),level.registryAccess());
                require(mirror.massStorageDisplay().whole()==count && mirror.massStorage().wholeCount()==0,"display-only native packet");
                var display=MassStorageDisplayFormat.format(v.entry(),count,v.capacity());require(display.columns()==4 && display.cells().length()==4,"four cells");
                require(display.rgb()==(count==v.capacity()?0xFF0000:v.box()?0xFFFFFF:0x202020),"source display color");
                if(count==v.capacity())require(v.box()?display.cells().trim().equals(""+count):display.cells().equals("100%"),"box numeric / barrel full marker");
            }
            var saved=runtime.save(level.registryAccess());host.attachments().install(AttachmentSide.NORTH,closedShutter());
            actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STONE));click(actor,pos,Direction.NORTH);
            require(saved.equals(runtime.save(level.registryAccess())) && actor.getMainHandItem().getCount()==1,"covered front accepts deposit");
            host.attachments().remove(AttachmentSide.NORTH);runtime.setMode(MassStorageState.MODE_SEALED);
            var mirror=(MachineBlockEntity)((EntityBlock)host.getBlockState().getBlock()).newBlockEntity(pos,host.getBlockState());mirror.handleUpdateTag(host.getUpdateTag(level.registryAccess()),level.registryAccess());
            require(mirror.massStorageDisplay().sealed(),"sealed display packet");clear(level,pos);
        }}finally{close(actor);clear(level,pos);}passed(B04ItemBarrelBoxGameTests.class,"b04ItemBarrelBoxAll17DisplaySyncAndCoveredFront");helper.succeed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=1400, batch="b04_item_barrel_box")
    public static void b04ItemBarrelBoxNativePipeTapeAndDownwardOutput(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        var positions=List.of(pos,pos.west(),pos.west(2),pos.below());
        cleanupWhenFinished(helper,()->{close(actor);positions.forEach(p->clear(level,p));});
        var sequence=helper.startSequence();
        for(var variant:capacityVariants()) {
            sequence.thenExecute(()->{
                actor.getInventory().clearContent();place(level,pos,variant.entry(),Direction.NORTH);
                level.setBlockAndUpdate(pos.west(),org.gt6modern.neoforge.registration.Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                level.setBlockAndUpdate(pos.west(2),Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING,Direction.EAST));
                ((net.minecraft.world.Container)level.getBlockEntity(pos.west(2))).setItem(0,named(Items.STONE,9,"native-"+variant.legacyId()));
            }).thenWaitUntil(()->require(((MachineBlockEntity)level.getBlockEntity(pos)).massStorage().wholeCount()==9,"waiting real hopper→pipe→Barrel/Box"))
            .thenExecute(()->{
                var host=(MachineBlockEntity)level.getBlockEntity(pos);var runtime=host.massStorage();require(count(level,pos.west())==0 && count(level,pos.west(2))==0,"input conservation");
                var tape=item("gt6modern:standalone_multi_item_random_tools_12000");tape.set(org.gt6modern.neoforge.registration.Gt6DataComponents.TAPE_REMAINING.get(),10000);actor.setItemInHand(InteractionHand.MAIN_HAND,tape);click(actor,pos,Direction.NORTH);
                require((runtime.mode()&MassStorageState.MODE_SEALED)!=0 && actor.getMainHandItem().get(org.gt6modern.neoforge.registration.Gt6DataComponents.TAPE_REMAINING.get())==9900,"real tape seals and charges minimum100");
                actor.setItemInHand(InteractionHand.MAIN_HAND,tool("knife"));var before=actor.getMainHandItem().copy();click(actor,pos,Direction.NORTH);assertWork(before,actor.getMainHandItem(),"knife",1000);
                require((runtime.mode()&MassStorageState.MODE_SEALED)==0,"real knife unseal");
                host.attachments().install(AttachmentSide.DOWN,closedShutter());level.setBlockAndUpdate(pos.below(),Blocks.CHEST.defaultBlockState());runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);
            }).thenExecuteFor(10,()->require(((MachineBlockEntity)level.getBlockEntity(pos)).massStorage().wholeCount()==9 && count(level,pos.below())==0,"downward cover refusal conserves"))
            .thenExecute(()->((MachineBlockEntity)level.getBlockEntity(pos)).attachments().remove(AttachmentSide.DOWN))
            .thenWaitUntil(()->require(count(level,pos.below())==9 && ((MachineBlockEntity)level.getBlockEntity(pos)).massStorage().wholeCount()==0,"waiting actual downward consumer"))
            .thenExecute(()->{var output=(net.minecraft.world.Container)level.getBlockEntity(pos.below());int found=0;for(int i=0;i<output.getContainerSize();i++)if(ItemStack.isSameItemSameComponents(output.getItem(i),named(Items.STONE,1,"native-"+variant.legacyId())))found+=output.getItem(i).getCount();require(found==9,"real output components");positions.forEach(p->clear(level,p));});
        }
        sequence.thenExecute(()->{passed(B04ItemBarrelBoxGameTests.class,"b04ItemBarrelBoxNativePipeTapeAndDownwardOutput");}).thenSucceed();
    }
}
