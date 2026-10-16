// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Actual menu/result take; component materials/tools supplied, upstream natural supply not asserted. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemBarrelBoxAcquisitionGameTests {
    private B04ItemBarrelBoxAcquisitionGameTests() { }
    static CraftingMenu open(ServerPlayer actor,BlockPos table) {
        actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        require(click(actor,table,Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu,"actual crafting menu open");return (CraftingMenu)actor.containerMenu;
    }
    static ItemStack take(ServerPlayer actor,CraftingMenu menu,String id,Map<Integer,ItemStack> tools,Map<Integer,Long> wear) {
        require(menu.getSlot(0).getItem().is(item(id).getItem()) && menu.getSlot(0).getItem().getCount()==1,"actual recipe result "+id);
        menu.clicked(0,0,ClickType.PICKUP,actor);var output=menu.getCarried().copy();menu.setCarried(ItemStack.EMPTY);
        require(output.is(item(id).getItem()) && output.getCount()==1,"actual result take "+id);
        for(int slot=1;slot<=9;slot++) {
            var remaining=menu.getSlot(slot).getItem();
            if(tools.containsKey(slot)) {var expected=tools.get(slot).copy();ToolItemStateAdapter.write(expected,ToolItemStateAdapter.read(expected).orElseThrow().use(wear.get(slot),true).orElseThrow());require(ItemStack.matches(expected,remaining),"exact crafting wear "+slot);menu.getSlot(slot).set(ItemStack.EMPTY);}
            else require(remaining.isEmpty(),"input decrement once "+slot);
        }
        actor.closeContainer();return output;
    }
    private static ItemStack craftTwelvePlanks(ServerPlayer actor,BlockPos table) {
        ItemStack planks=ItemStack.EMPTY;
        for(int i=0;i<6;i++) {
            var menu=open(actor,table);menu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
            require(menu.getSlot(0).getItem().is(Items.OAK_PLANKS) && menu.getSlot(0).getItem().getCount()==2,"source native log→two planks");
            menu.clicked(0,0,ClickType.PICKUP,actor);var result=menu.getCarried().copy();menu.setCarried(ItemStack.EMPTY);
            require(result.is(Items.OAK_PLANKS) && result.getCount()==2 && menu.getSlot(1).getItem().isEmpty(),"actual plank result take");
            if(planks.isEmpty())planks=result;else planks.grow(result.getCount());actor.closeContainer();
        }
        require(planks.getCount()==12,"six consumed source logs→twelve planks");return planks;
    }
    static ItemStack component(String form,String material) {return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    static ItemStack input(ItemBarrelBoxVariant v,char c) {return switch(c) {
        case 'r'->tool("softhammer");case 's'->tool("saw");case 'd'->tool("screwdriver");case 'C'->new ItemStack(Items.CHEST);
        case 'P'->v.plankInput().equals("plankAnyWood")?new ItemStack(Items.OAK_PLANKS):component("plate",v.materialId().value().path());
        case 'T'->component("screw","plastic");case 'S'->component("stick_long",v.fasteningMaterial().equals("ANY.Iron")?"iron":v.fasteningMaterial().equals("ANY.MagicIron")?"manasteel":v.fasteningMaterial());default->throw new IllegalStateException();};}
    @GameTest(template=TEMPLATE, timeoutTicks=220, batch="b04_item_barrel_box_acquisition")
    public static void b04ItemBarrelBoxAll15ActualCraftTakeAndPlace(GameTestHelper helper) {
        var level=helper.getLevel();var table=helper.absolutePos(REL);var pos=table.east(2);var actor=player(level,table);int crafted=0;
        try {level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            for(var v:ItemBarrelBoxVariant.values())if(v.nativeRecipe()) {
                actor.getInventory().clearContent();var craftedPlanks=v==ItemBarrelBoxVariant.LEAD?craftTwelvePlanks(actor,table):ItemStack.EMPTY;var menu=open(actor,table);
                for(int slot=1;slot<=9;slot++)if(slot!=5)menu.getSlot(slot).set(v==ItemBarrelBoxVariant.LEAD?craftedPlanks.split(1):new ItemStack(Items.OAK_PLANKS));
                var chest=take(actor,menu,"minecraft:chest",Map.of(),Map.of());menu=open(actor,table);
                var tools=new HashMap<Integer,ItemStack>();var wear=new HashMap<Integer,Long>();int cell=1;
                for(var row:v.pattern())for(char c:row.toCharArray()) {var value=c=='C'?chest:c=='P'&&v==ItemBarrelBoxVariant.LEAD?craftedPlanks.split(1):input(v,c);menu.getSlot(cell).set(value.copy());if(c=='r'||c=='s'||c=='d'){tools.put(cell,value.copy());wear.put(cell,c=='r'?800L:c=='d'?400L:100L);}cell++;}
                var holder=level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/item_barrel_box/"+v.legacyId())).orElseThrow();
                require(holder.value() instanceof SourceCraftingRecipe && ((SourceCraftingRecipe)holder.value()).pattern().equals(v.pattern()) && !((SourceCraftingRecipe)holder.value()).mirrored(),"real source recipe metadata");
                var result=take(actor,menu,v.id().toString(),tools,wear);require(craftedPlanks.isEmpty(),"crafted input plank accounting");actor.setItemInHand(InteractionHand.MAIN_HAND,result);
                require(click(actor,pos.below(),Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(),"crafted placement");
                require(level.getBlockEntity(pos) instanceof MachineBlockEntity && ((MachineBlockEntity)level.getBlockEntity(pos)).massStorage().capacity()==v.capacity(),"crafted runtime capacity");clear(level,pos);crafted++;
            }require(crafted==15,"all15 real products");
        }finally{close(actor);clear(level,pos);clear(level,pos.below());clear(level,table);}passed(B04ItemBarrelBoxAcquisitionGameTests.class,"b04ItemBarrelBoxAll15ActualCraftTakeAndPlace");helper.succeed();
    }
    @GameTest(template=TEMPLATE, timeoutTicks=160, batch="b04_item_barrel_box_acquisition")
    public static void b04ItemBarrelBoxTwoMissingPlankProvidersRejectPlateSubstitutes(GameTestHelper helper) {
        var level=helper.getLevel();var table=helper.absolutePos(REL);var actor=player(level,table);
        try {level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());for(var v:List.of(ItemBarrelBoxVariant.SKYROOT,ItemBarrelBoxVariant.WEEDWOOD)) {
            require(level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/item_barrel_box/"+v.legacyId())).isEmpty(),"invented missing provider recipe");
            var menu=open(actor,table);int slot=1;for(var row:v.pattern())for(char c:row.toCharArray())menu.getSlot(slot++).set(input(v,c));
            require(menu.getSlot(0).getItem().isEmpty(),"plate masquerades as missing species plank");for(int i=1;i<=9;i++)menu.getSlot(i).set(ItemStack.EMPTY);actor.closeContainer();
        }}finally{close(actor);clear(level,table);}passed(B04ItemBarrelBoxAcquisitionGameTests.class,"b04ItemBarrelBoxTwoMissingPlankProvidersRejectPlateSubstitutes");helper.succeed();
    }
    @GameTest(template=TEMPLATE, timeoutTicks=220, batch="b04_item_barrel_box_acquisition")
    public static void b04ItemBarrelBoxAll4ResetFreshIncludingFilledAndPaidCoverState(GameTestHelper helper) {
        var level=helper.getLevel();var table=helper.absolutePos(REL);var pos=table.east(2);var actor=player(level,table);
        try {level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
            for(var v:ItemBarrelBoxVariant.values())if(v.box()) {
                var host=place(level,pos,v.entry(),Direction.NORTH);host.massStorage().insert(named(Items.DIAMOND,7,"reset-loss"),false);host.massStorage().setMode(MassStorageState.MODE_SEALED);
                actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Gt6Items.SHUTTER_COVER.get()));click(actor,pos,Direction.UP);
                require(actor.getMainHandItem().isEmpty() && host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isPresent(),"actual paid cover install");
                var shell=item(v.id().toString());var filled=MassStoragePortable.decorateDrops(List.of(shell),shell.getItem(),v.entry(),host.massStorage().previewPortableState(level.registryAccess(),false)).getFirst();
                require(MassStoragePortable.read(filled,filled.getItem(),v.entry(),level.registryAccess()).orElseThrow().getInt("whole")==7,"valid sealed payload fixture");
                // Normal removal recovers covers separately. This complete-carrier fixture includes the real paid saved BE state.
                filled.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(host.saveWithFullMetadata(level.registryAccess())));
                filled.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Paid box"));
                for(var carrier:List.of(shell,filled)) {
                    var menu=open(actor,table);menu.getSlot(1).set(carrier.copy());menu.getSlot(2).set(new ItemStack(Items.STICK));require(menu.getSlot(0).getItem().isEmpty(),"reset extra input accepted");menu.getSlot(2).set(ItemStack.EMPTY);
                    var output=take(actor,menu,v.resetTarget().id().toString(),Map.of(),Map.of());require(ItemStack.matches(item(v.resetTarget().id().toString()),output) && output.getMaxStackSize()==64,"reset migrated contents/name/paid cover/stack limit");
                }
                require(host.massStorage().wholeCount()==7 && host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isPresent(),"recipe matching mutated source world fixture");clear(level,pos);
            }
        }finally{close(actor);clear(level,pos);clear(level,table);}passed(B04ItemBarrelBoxAcquisitionGameTests.class,"b04ItemBarrelBoxAll4ResetFreshIncludingFilledAndPaidCoverState");helper.succeed();
    }
}
