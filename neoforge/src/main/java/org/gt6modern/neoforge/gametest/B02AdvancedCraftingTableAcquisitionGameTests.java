// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02AdvancedCraftingTableAcquisitionGameTests {
    private static final String TABLE="gt6modern:machine/tool_machine/5000181";
    private static final String TEMPLATE=B02ToolManufacturingGameTests.TEMPLATE;

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void tenLeadIngotsMakePaidTableAndItsPersistentWorkingInventory(GameTestHelper helper) {
        var b=bench(helper);var lead=part("ingot",10);var plates=new ArrayList<ItemStack>();
        // Declared fixtures: eight stone anvils32025, iron hammer/file/saw/screwdriver
        // at source starting durability25600, vanilla workbench and chest. No supplied Pb parts.
        var hammer=tool(helper,"iron_hardhammer");var file=tool(helper,"iron_file");
        var saw=tool(helper,"iron_saw");var driver=tool(helper,"iron_screwdriver");
        var anvils=item("gt6modern:machine/tool_machine/32025");anvils.setCount(8);
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        for(int i=0;i<4;i++) {
            ItemStack doubled=ItemStack.EMPTY;
            for(int step=0;step<2;step++) {
                place(b,anvils.split(1),pos);
                if(step==0){insert(b,pos,lead.split(1),.25);insert(b,pos,lead.split(1),.75);}
                else insert(b,pos,doubled,.25);
                b.player.setItemInHand(InteractionHand.MAIN_HAND,hammer);use(b,pos,Direction.UP,.5);
                hammer=b.player.getMainHandItem();b.player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                require(damage(hammer)==(i*2+step+1)*100L,"anvil hammer debit");
                require(helper.getLevel().getBlockState(pos).isAir(),"stone anvil not exhausted");
                var output=removePart(b.player,step==0?"ingot_double":"plate");
                if(step==0)doubled=output;else plates.add(output);
            }
        }
        require(anvils.isEmpty()&&lead.getCount()==2,"anvil/plate input budget");
        int drops=helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(3)).stream()
            .map(net.minecraft.world.entity.item.ItemEntity::getItem).filter(s->s.is(item("gt6modern:form_scrap_gt").getItem())&&"gt6modern:stone".equals(s.get(Gt6DataComponents.MATERIAL_ID.get()))).mapToInt(ItemStack::getCount).sum();
        require(drops>=384&&drops<=504,"eight exhausted anvils lost scrap drops");
        int leadScraps=0;for(var s:b.player.getInventory().items)if(s.is(item("gt6modern:form_scrap_gt").getItem())&&"gt6modern:lead".equals(s.get(Gt6DataComponents.MATERIAL_ID.get())))leadScraps+=s.getCount();
        require(leadScraps>=0&&leadScraps<=36,"four plates exceeded source per-item90% scrap bound");
        System.out.println("B02 Pb acquisition: actual plate scraps="+leadScraps+", stone anvil scraps="+drops);
        var screws=new ArrayList<ItemStack>();
        for(int i=0;i<2;i++) {
            var g=grid();g.set(0,lead.split(1));g.set(4,file);var rod=take(b,"lead_stick",g);file=g.get(4);
            g=grid();g.set(0,saw);g.set(4,rod);var bolts=take(b,"lead_bolt",g);saw=g.get(0);
            require(bolts.getCount()==2,"rod must make two bolts");g=grid();g.set(0,file);g.set(1,bolts.split(1));g.set(3,bolts.split(1));
            screws.add(take(b,"lead_screw",g));file=g.get(0);require(bolts.isEmpty(),"bolt budget");
        }
        require(lead.isEmpty()&&damage(file)==1600&&damage(saw)==200,"ten-ingot chain/tool debit");
        var g=grid();for(int i=0;i<4;i++)g.set(new int[]{0,2,6,8}[i],plates.get(i));
        g.set(1,driver);g.set(3,screws.get(0));g.set(5,screws.get(1));g.set(4,new ItemStack(Items.CRAFTING_TABLE));g.set(7,new ItemStack(Items.CHEST));
        var acquired=take(b,"lead_advanced_crafting_table",g);driver=g.get(1);
        require(acquired.is(item(TABLE).getItem())&&acquired.getMaxStackSize()==64&&damage(driver)==400,"table identity/compatibility/payment");
        for(var t:List.of(hammer,file,saw,driver))require(b.player.getInventory().add(t),"paid tool retention");
        place(b,acquired,pos);require(acquired.isEmpty(),"placement did not consume acquired table");
        use(b,pos,Direction.UP,.5);require(b.player.containerMenu instanceof ToolCraftingTableMenu,"top did not open table");
        var menu=(ToolCraftingTableMenu)b.player.containerMenu;require(!menu.storageView(),"top opened storage");
        var table=(ToolCraftingTableBlockEntity)helper.getLevel().getBlockEntity(pos);
        // Subsequent supplied input is one oak log; output is actually paid via the acquired table.
        table.inventory().setStackInSlot(21,new ItemStack(Items.OAK_LOG));menu.broadcastChanges();
        menu.clickMenuButton(b.player,menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        require(menu.getCarried().is(Items.OAK_PLANKS)&&menu.getCarried().getCount()==2&&table.inventory().getStackInSlot(21).isEmpty(),"acquired table failed paid log crafting");
        var planks=menu.getCarried();menu.setCarried(ItemStack.EMPTY);table.inventory().setStackInSlot(35,planks);
        menu.clickMenuButton(b.player,menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));require(menu.getCarried().isEmpty(),"table replay duplicated planks");
        // Separate declared existing-inventory compatibility fixture, not an acquisition output.
        var oldStack=item(TABLE);oldStack.setCount(64);table.inventory().setStackInSlot(36,oldStack);
        var saved=table.saveWithFullMetadata(helper.getLevel().registryAccess());
        table.inventory().setStackInSlot(35,ItemStack.EMPTY);table.inventory().setStackInSlot(36,ItemStack.EMPTY);
        table.loadWithComponents(saved,helper.getLevel().registryAccess());
        require(table.inventory().getStackInSlot(35).getCount()==2&&table.inventory().getStackInSlot(36).getCount()==64,"inventory roundtrip truncated paid/existing inventory");
        require(saved.equals(table.saveWithFullMetadata(helper.getLevel().registryAccess())),"inventory NBT roundtrip changed state");
        b.player.closeContainer();var facing=helper.getLevel().getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING);
        use(b,pos,facing,.5);require(b.player.containerMenu instanceof ToolCraftingTableMenu storage&&storage.storageView(),"axial face did not open storage");
        b.player.closeContainer();var previous=b.player.containerMenu;use(b,pos,facing.getClockWise(),.5);
        require(previous==b.player.containerMenu,"lateral face unexpectedly opened menu");
        int retainedScraps=0;for(var s:b.player.getInventory().items)if(s.is(item("gt6modern:form_scrap_gt").getItem())&&"gt6modern:lead".equals(s.get(Gt6DataComponents.MATERIAL_ID.get())))retainedScraps+=s.getCount();
        require(retainedScraps==leadScraps,"actual chance outputs were lost during manufacture");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE)
    public static void wrongLeadPartsAndUnpaidToolsNeverConsumeAndTrappedChestWorks(GameTestHelper helper) {
        var b=bench(helper);var valid=tableGrid(helper);
        var variants=new ArrayList<List<ItemStack>>();
        for(int missing=0;missing<9;missing++){var g=copy(valid);g.set(missing,ItemStack.EMPTY);variants.add(g);}
        for(var wrong:List.of(MaterialFormStacks.create(MaterialId.gt6Modern("iron"),"plate",1),part("ingot",1),item("gt6modern:form_plate"))) {var g=copy(valid);g.set(0,wrong);variants.add(g);}
        var broken=tool(helper,"iron_screwdriver");var state=ToolItemStateAdapter.read(broken).orElseThrow();ToolItemStateAdapter.write(broken,state.use(state.maximumDurability(),true).orElseThrow());
        var electric=tool(helper,"iron_screwdriver");ToolItemStateAdapter.write(electric,new ToolItemState(1,state.primaryMaterialId(),state.secondaryMaterialId(),state.maximumDurability(),0,1000,1000,32,"screwdriver"));
        for(var wrong:List.of(broken,electric,item("gt6modern:standalone_tool_screwdriver"),new ItemStack(Items.IRON_SHOVEL))){var g=copy(valid);g.set(1,wrong);variants.add(g);}
        var barrel=copy(valid);barrel.set(7,new ItemStack(Items.BARREL));variants.add(barrel);
        for(var g:variants) {
            for(int i=0;i<9;i++)b.menu.getSlot(i+1).set(g.get(i).copy());
            require(b.menu.getSlot(0).getItem().isEmpty(),"invalid table grid preview");b.menu.clicked(0,0,ClickType.PICKUP,b.player);
            require(b.menu.getCarried().isEmpty(),"invalid table grid payment");
            for(int i=0;i<9;i++){require(ItemStack.matches(g.get(i),b.menu.getSlot(i+1).getItem()),"invalid input consumed");b.menu.getSlot(i+1).set(ItemStack.EMPTY);}
        }
        // This positive alternative fixture supplies parts; only the separate ten-ingot scenario proves acquisition.
        valid.set(7,new ItemStack(Items.TRAPPED_CHEST));var made=take(b,"lead_advanced_crafting_table",valid);
        require(made.is(item(TABLE).getItem())&&damage(valid.get(1))==400,"source trapped-chest/payment alternative");helper.succeed();
    }

    private record Bench(GameTestHelper helper,ServerPlayer player,CraftingMenu menu){}
    private static Bench bench(GameTestHelper h){var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().selected=8;
        var pos=h.absolutePos(new BlockPos(1,1,1));h.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);p.setPos(pos.getCenter());
        var m=new CraftingMenu(0,p.getInventory(),ContainerLevelAccess.create(h.getLevel(),pos));p.containerMenu=m;return new Bench(h,p,m);}
    /** Replaces each input with its actual paid remainder; rejects blocked-cursor and replay mutations. */
    private static ItemStack take(Bench b,String name,List<ItemStack> g){
        for(int i=0;i<9;i++){require(b.menu.getSlot(i+1).getItem().isEmpty(),"overwriting input");b.menu.getSlot(i+1).set(g.get(i));}
        var recipe=B02ToolManufacturingGameTests.recipe(b.helper,name);var input=net.minecraft.world.item.crafting.CraftingInput.of(3,3,g);
        require(recipe.matches(input,b.helper.getLevel()),"named recipe rejected "+name);var expected=recipe.assemble(input,b.helper.getLevel().registryAccess());
        require(ItemStack.matches(expected,b.menu.getSlot(0).getItem()),"unexpected preview "+name);
        var before=copy(g);b.menu.setCarried(new ItemStack(Items.BARRIER));b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),b.menu.getSlot(i+1).getItem()),"blocked cursor spent input");
        require(b.menu.getCarried().is(Items.BARRIER),"blocked cursor changed");b.menu.setCarried(ItemStack.EMPTY);b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        var result=b.menu.getCarried();b.menu.setCarried(ItemStack.EMPTY);require(ItemStack.matches(expected,result),"paid pickup failed");
        for(int i=0;i<9;i++){g.set(i,b.menu.getSlot(i+1).getItem());require(g.get(i).isEmpty()||ToolItemStateAdapter.read(g.get(i)).isPresent(),"material not consumed");b.menu.getSlot(i+1).set(ItemStack.EMPTY);}
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"empty replay duplicated output");return result;}
    private static void place(Bench b,ItemStack s,BlockPos pos){b.helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());b.player.setPos(pos.getCenter().add(2,1,0));b.player.setYRot(0);b.player.setItemInHand(InteractionHand.MAIN_HAND,s);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);require(((BlockItem)s.getItem()).place(new BlockPlaceContext(b.player,InteractionHand.MAIN_HAND,s,hit)).consumesAction(),"placement failed");require(b.player.getMainHandItem().isEmpty(),"placement not paid");}
    private static void use(Bench b,BlockPos pos,Direction side,double x){b.player.setPos(pos.getCenter().add(2,1,0));b.player.gameMode.useItemOn(b.player,b.helper.getLevel(),b.player.getMainHandItem(),InteractionHand.MAIN_HAND,new BlockHitResult(new Vec3(pos.getX()+x,pos.getY()+.375,pos.getZ()+.5),side,pos,false));}
    private static void insert(Bench b,BlockPos pos,ItemStack s,double x){b.player.setItemInHand(InteractionHand.MAIN_HAND,s);use(b,pos,Direction.UP,x);require(b.player.getMainHandItem().isEmpty(),"anvil insertion rejected");}
    private static ItemStack removePart(ServerPlayer p,String form){for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(s.is(item("gt6modern:form_"+form).getItem())&&"gt6modern:lead".equals(s.get(Gt6DataComponents.MATERIAL_ID.get()))){require(s.getCount()==1,"anvil output count");p.getInventory().setItem(i,ItemStack.EMPTY);return s;}}throw new GameTestAssertException("no actual Pb "+form);}
    private static List<ItemStack> tableGrid(GameTestHelper h){var g=grid();for(int i:new int[]{0,2,6,8})g.set(i,part("plate",1));for(int i:new int[]{3,5})g.set(i,part("screw",1));g.set(1,tool(h,"iron_screwdriver"));g.set(4,new ItemStack(Items.CRAFTING_TABLE));g.set(7,new ItemStack(Items.CHEST));return g;}
    private static ItemStack tool(GameTestHelper h,String recipe){return B02ToolManufacturingGameTests.recipe(h,recipe).getResultItem(h.getLevel().registryAccess()).copy();}
    private static long damage(ItemStack s){return ToolItemStateAdapter.read(s).orElseThrow().damage();}
    private static ItemStack part(String form,int n){return MaterialFormStacks.create(MaterialId.gt6Modern("lead"),form,n);}
    private static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
    private static List<ItemStack> grid(){return new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));}
    private static List<ItemStack> copy(List<ItemStack> g){return new ArrayList<>(g.stream().map(ItemStack::copy).toList());}
    private static void require(boolean ok,String why){if(!ok)throw new GameTestAssertException(why);}
}
