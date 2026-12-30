// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.take;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Independently earned source outputs placed with the actual returned stack; no automatic processing claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02AutocrafterEarnedAcquisitionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);
    private static final String MARKER="B02_AUTOCRAFTER_EARNED";

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20341EarnedPhysicalPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20342EarnedPhysicalPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20343EarnedPhysicalPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20344EarnedPhysicalPlacement(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20345EarnedPhysicalPlacement(GameTestHelper h){earned(h,4);}

    private static void earned(GameTestHelper h,int tier) {
        int id=20341+tier,arm=12081+tier;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var menu=bench(h,actor);
            var arms=new ArrayList<ItemStack>();
            for(int i=0;i<3;i++) {
                var earned=earnArm(actor,menu,tier);
                require(ItemStack.matches(earned,tech(arm)),"actual matching earned Robot Arm");
                arms.add(earned);
                System.out.println(MARKER+" id="+id+" armSlot="+i+" actualRobotArm="+arm+" actualTake=1 paidParts=9 duplicate=0");
            }
            require(arms.get(0)!=arms.get(1)&&arms.get(0)!=arms.get(2)&&arms.get(1)!=arms.get(2),"three separately returned cursor stacks");
            var target=takeWithEarnedArms(actor,menu,tier,arms);
            actor.closeContainer();
            var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
            var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
            var block=BuiltInRegistries.BLOCK.get(key);
            require(BuiltInRegistries.BLOCK.getKey(block).equals(key)&&level.getBlockState(pos).isAir()
                &&level.getBlockState(pos.below()).isAir(),"actual registered unobstructed placement");
            // Both support and ordinary player position are inside the existing 7x7x7 air structure.
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,target);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(target.getItem() instanceof BlockItem item&&target.getCount()==1
                &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,target,hit)).consumesAction()
                &&target.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual earned target placement spent returned stack 1→0");
            var state=level.getBlockState(pos);
            require(state.getBlock()==block&&state.hasProperty(HorizontalDirectionalBlock.FACING)
                &&state.getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH,"actual exact registered North placement");
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual registered Autocrafter block entity");
            var machine=(MachineBlockEntity)level.getBlockEntity(pos);
            require(machine.entry().legacyId()==id&&machine.entry().legacyClass().equals("MultiTileEntityBasicMachineElectric"),
                "actual installed source identity");
            System.out.println(MARKER+" PASS id="+id+" actualPaidArms=3x"+arm+" earnedCursorTransfers=3 consumedArms=3"
                +" targetOtherParts=5 totalPaidParts=8 wrenchWear=800 actualTargetTake=1 duplicate=0 placedSpent=1 face=NORTH"
                +" suppliedInitialRawAndTools=true noRuntimeClaim=true");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack earnArm(ServerPlayer actor,CraftingMenu menu,int tier) {
        int cable=CABLES.get(tier);String material=MATERIALS.get(tier);
        // Present existing B04 source exactly. The initial raw/compact/circuit inputs are supplied.
        return take(actor,menu,techPath(12081+tier),List.of(cable(cable),cable(cable),cable(cable),
            tech(12001+tier),form(material,"stick"),tech(12001+tier),
            tech(12061+tier),tech(30301+tier),form(material,"stick")),Map.of());
    }

    private static ItemStack takeWithEarnedArms(ServerPlayer actor,CraftingMenu menu,int tier,List<ItemStack> arms) {
        int cable=CABLES.get(tier),circuit=30301+tier;
        var grid=List.of(cable(cable),arms.get(0),cable(cable),arms.get(1),tool(actor,"iron_wrench"),
            arms.get(2),tech(circuit),form(MATERIALS.get(tier),"casing_machine_double"),tech(circuit));
        // Snapshot only for comparison. Every actual stack is transferred with the live cursor;
        // no registry copies are substituted for the independently returned Robot Arms.
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            require(menu.getCarried().isEmpty()&&menu.getSlot(i+1).getItem().isEmpty()&&grid.get(i).getCount()==1,
                "actual empty target input destination");
            menu.setCarried(grid.get(i));menu.clicked(i+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(snapshots.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor component transfer "+i);
        }
        var expected=registered("machine/basic_processing/"+(20341+tier));
        require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"earned exact target preview");
        for(int i=0;i<9;i++)require(ItemStack.matches(snapshots.get(i),menu.getSlot(i+1).getItem()),"preview debited input "+i);
        var before=ToolItemStateAdapter.read(snapshots.get(4)).orElseThrow();
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        require(ItemStack.matches(paid,expected)&&paid.getCount()==1,"actual earned target take");
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++) {
            var remainder=menu.getSlot(i+1).getItem();
            if(i==4) {
                require(remainder.is(snapshots.get(i).getItem())&&remainder.getCount()==1
                    &&ToolItemStateAdapter.read(remainder).orElseThrow().equals(before.use(800,true).orElseThrow()),"exact surviving paid wrench800");
            } else require(remainder.isEmpty(),"actual component remained unpaid at "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty()&&menu.getSlot(0).getItem().isEmpty(),"repeated free take");
        var paidWrench=menu.getSlot(5).getItem().copy();
        menu.clicked(5,0,ClickType.PICKUP,actor);
        require(ItemStack.matches(paidWrench,menu.getCarried())&&menu.getSlot(5).getItem().isEmpty(),"actual surviving wrench recovery");
        menu.setCarried(ItemStack.EMPTY);
        return paid;
    }
    private static String techPath(int id){return "standalone_multi_item_technological_"+id;}
    private static ItemStack tech(int id){return registered(techPath(id));}
    private static ItemStack cable(int id){return registered("transport/electric_cable/"+id);}
    private static ItemStack registered(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical fixture "+key);
        return new ItemStack(item);
    }
}
