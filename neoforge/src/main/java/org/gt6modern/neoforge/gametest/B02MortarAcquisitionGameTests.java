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
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Raw-material fixture; vanilla menus/world-tick furnaces, no supplied GT tools or acquired outputs. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MortarAcquisitionGameTests {
    private static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    private static final String RAW = "gt6modern:standalone_multi_item_random_tools_995";
    private static final String BOWL = "gt6modern:machine/tool_machine/32706";
    private static final String MORTAR = "gt6modern:machine/tool_machine/32735";

    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void rawPartsPayVanillaMenusReloadFurnaceAndUseAcquiredMortar(GameTestHelper helper) {
        var bench = new Workbench(helper);
        // Supplied raw budget:12 stone rocks,4 sticks,28 stone,5 iron ingots,
        // 3 gold ingots,1 flint,10 clay balls,2 coal and1 gravel. Vanilla bench/furnaces are fixtures.
        var rocks = part("rock_gt", "stone", 12); var sticks = new ItemStack(Items.STICK,4);
        var stone = new ItemStack(Items.STONE,28); var iron = new ItemStack(Items.IRON_INGOT,5);
        var gold = new ItemStack(Items.GOLD_INGOT,3); var clay = new ItemStack(Items.CLAY_BALL,10);
        var plates = new ArrayList<ItemStack>();
        for (int plate = 0; plate < 2; plate++) {
            var grid = grid(); for (int slot : new int[]{0,1,3,4,6,7}) grid.set(slot,rocks.split(1));
            grid.set(5,sticks.split(1)); var hammer=bench.craft("stone_hardhammer",grid).output();
            ItemStack doubled=ItemStack.EMPTY;
            for (int step=0; step<2; step++) {
                grid=grid(); for(int slot:new int[]{0,1,2,4,6,7,8})grid.set(slot,stone.split(1)); grid.set(3,hammer);
                var made=bench.craft("stone_anvil",grid); hammer=made.remaining().get(3);
                require(damage(hammer)==step*500+400,"anvil craft did not debit400 hammer wear");
                var pos=helper.absolutePos(new BlockPos(3,1,3)); bench.place(made.output(),pos);
                if(step==0) { insert(bench,pos,iron.split(1),.25);insert(bench,pos,iron.split(1),.75); }
                else insert(bench,pos,doubled,.25);
                bench.player.setItemInHand(InteractionHand.MAIN_HAND,hammer);
                use(bench,pos,Direction.UP,.5,.5);
                hammer=bench.player.getMainHandItem(); bench.player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                require(damage(hammer)==(step+1)*500,"real anvil strike did not debit100 hammer wear");
                require(helper.getLevel().getBlockState(pos).isAir(),"stone anvil was not exhausted by actual operation");
                var output=takeInventory(bench.player,step==0?"ingot_double":"plate","iron");
                if(step==0)doubled=output;else plates.add(output);
            }
            // Retain each actually paid hammer; do not lose it while obtaining the next one.
            retain(bench.player,hammer);
        }
        int scraps=helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(3,1,3))).inflate(3)).stream()
            .map(net.minecraft.world.entity.item.ItemEntity::getItem)
            .filter(stack->stack.is(item("gt6modern:form_scrap_gt").getItem())&&"gt6modern:stone".equals(stack.get(Gt6DataComponents.MATERIAL_ID.get())))
            .mapToInt(ItemStack::getCount).sum();
        require(scraps>=192&&scraps<=252,"four spent anvils lost their actual48..63 scrap drops");
        require(rocks.isEmpty() && stone.isEmpty() && iron.getCount()==1,"raw plate/anvil budget changed");
        var grid=grid();grid.set(0,sticks.split(1));grid.set(1,new ItemStack(Items.FLINT));
        var knife=bench.craft("flint_knife",grid).output();
        grid=grid();grid.set(1,plates.get(0));grid.set(4,plates.get(1));grid.set(5,knife);
        var head=bench.craft("iron_file_head",grid);knife=head.remaining().get(5);
        require(damage(knife)==100,"file head did not pay knife");
        grid=grid();grid.set(0,head.output());grid.set(8,sticks.split(1));
        var file=bench.craft("iron_file",grid).output(); require(sticks.isEmpty(),"handle budget changed");
        var rods=new ArrayList<ItemStack>();
        for(int i=0;i<2;i++) {grid=grid();grid.set(0,gold.split(1));grid.set(4,file);
            var made=bench.craft("gold_stick",grid);file=made.remaining().get(4);rods.add(made.output());}
        grid=grid();grid.set(2,rods.get(0));grid.set(4,gold.split(1));grid.set(6,rods.get(1));grid.set(8,file);
        var madePin=bench.craft("gold_rolling_pin",grid);file=madePin.remaining().get(8);
        require(gold.isEmpty() && damage(file)==1200,"gold pin/file budget changed");
        retain(bench.player,file);
        var pin=madePin.output();var bowls=new ArrayList<ItemStack>();
        for(int i=0;i<3;i++) {
            grid=grid();grid.set(0,knife);grid.set(2,pin);
            for(int slot:new int[]{3,5,6,7,8})grid.set(slot,clay.split(1));
            var made=bench.craft("clay_bowl",grid);knife=made.remaining().get(0);pin=made.remaining().get(2);
            require(damage(pin)==50L*(i+1) && damage(knife)==100L*(i+2),"clay shaping wear changed");
            if(i==0) {grid=grid();grid.set(4,made.output());var recovered=bench.craft("clay_bowl_reclaim",grid).output();
                require(recovered.is(Items.CLAY_BALL)&&recovered.getCount()==5,"raw bowl reclaim changed");clay.grow(recovered.getCount());recovered.setCount(0);}
            else bowls.add(made.output());
        }
        require(clay.isEmpty(),"clay reclaim/shaping conservation");
        var pinSaved=pin.save(helper.getLevel().registryAccess());
        var restoredPin=ItemStack.parseOptional(helper.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)pinSaved);
        require(ItemStack.matches(pin,restoredPin),"paid pin state lost during native stack reload");
        retain(bench.player,restoredPin); retain(bench.player,knife);
        var normal=new BlockPos(1,1,5);var blast=new BlockPos(3,1,5);
        helper.setBlock(normal,Blocks.FURNACE);helper.setBlock(blast,Blocks.BLAST_FURNACE);
        for(int i=0;i<2;i++) {var furnace=(AbstractFurnaceBlockEntity)helper.getBlockEntity(i==0?normal:blast);
            furnace.setItem(0,bowls.get(i));furnace.setItem(1,new ItemStack(Items.COAL));furnace.setChanged();}
        long started=helper.getLevel().getGameTime();boolean[] reloaded={false};
        helper.runAfterDelay(40,()->{
            var furnace=(AbstractFurnaceBlockEntity)helper.getBlockEntity(normal);
            var saved=furnace.saveWithFullMetadata(helper.getLevel().registryAccess());
            require(furnace.getItem(2).isEmpty() && saved.getInt("CookTime")>0,"reload must observe actual unfinished cooking");
            furnace.loadWithComponents(saved,helper.getLevel().registryAccess());furnace.setChanged();
            require(saved.equals(furnace.saveWithFullMetadata(helper.getLevel().registryAccess())),"furnace reload changed native state");reloaded[0]=true;
        });
        helper.startSequence().thenWaitUntil(()->{
            for(var pos:List.of(normal,blast)) {var furnace=(AbstractFurnaceBlockEntity)helper.getBlockEntity(pos);
                require(furnace.getItem(0).isEmpty()&&furnace.getItem(2).is(item(BOWL).getItem())&&furnace.getItem(2).getCount()==1,"waiting for actual world-tick bowl firing");}
        }).thenExecute(()->{
            require(reloaded[0] && helper.getLevel().getGameTime()-started>=199,"smelting bypassed ordinary ticks/reload");
            var furnace=(AbstractFurnaceBlockEntity)helper.getBlockEntity(normal);
            var actualBowl=furnace.removeItemNoUpdate(2);furnace.setChanged();
            var mortarGrid=grid();mortarGrid.set(0,iron.split(1));mortarGrid.set(3,actualBowl);
            var mortar=bench.craft("mortar",mortarGrid).output();require(iron.isEmpty(),"mortar iron not paid");
            var pos=helper.absolutePos(new BlockPos(5,1,3));bench.place(mortar,pos);
            bench.player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GRAVEL));
            use(bench,pos,Direction.NORTH,.5,.5);
            require(bench.player.getInventory().countItem(Items.GRAVEL)==0&&bench.player.getInventory().countItem(Items.FLINT)==1,"acquired Mortar did not consume gravel into actual flint");
            require(furnace.getItem(2).isEmpty(),"paid furnace output duplicated");helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void mortarIronFamilyAndShapingRejectWrongMaterialsWithoutPayment(GameTestHelper helper) {
        var bench=new Workbench(helper);var mortar=bench.recipe("mortar");
        for(String material:List.of("iron","wrought_iron","cast_iron","iron_compressed","pig_iron","meteoric_iron","meteorite","steel","knightmetal","meteoric_steel")) {
            var grid=grid();grid.set(0,material.equals("iron")?new ItemStack(Items.IRON_INGOT):part("ingot",material,1));grid.set(3,item(BOWL));
            require(mortar.matches(CraftingInput.of(3,3,grid),helper.getLevel()),"source ANY.Iron member rejected: "+material);
        }
        var wrong=grid();wrong.set(0,new ItemStack(Items.GOLD_INGOT));wrong.set(3,item(BOWL));bench.reject(wrong);
        wrong=grid();wrong.set(0,new ItemStack(Items.IRON_INGOT));wrong.set(3,item(RAW));bench.reject(wrong);
        // Supplied valid tool states here are rejection fixtures, not the acquisition chain above.
        var pinGrid=grid();pinGrid.set(2,part("stick","gold",1));pinGrid.set(4,new ItemStack(Items.GOLD_INGOT));
        pinGrid.set(6,part("stick","gold",1));pinGrid.set(8,bench.recipe("iron_file").getResultItem(helper.getLevel().registryAccess()).copy());
        var pinRecipe=bench.recipe("gold_rolling_pin");
        require(pinRecipe.matches(CraftingInput.of(3,3,pinGrid),helper.getLevel()),"exact source gold pin rejected");
        var mirrored=grid();for(int row=0;row<3;row++)for(int col=0;col<3;col++)mirrored.set(row*3+col,pinGrid.get(row*3+2-col));
        require(pinRecipe.matches(CraftingInput.of(3,3,mirrored),helper.getLevel()),"source DEF_MIR rolling pin rejected");
        var wrongPin=new ArrayList<>(pinGrid);wrongPin.set(2,part("stick","iron",1));bench.reject(wrongPin);
        wrongPin=new ArrayList<>(pinGrid);wrongPin.set(4,new ItemStack(Items.COPPER_INGOT));bench.reject(wrongPin);
        var clayGrid=grid();clayGrid.set(0,item("gt6modern:standalone_tool_knife"));clayGrid.set(2,item("gt6modern:standalone_tool_rolling_pin"));
        for(int slot:new int[]{3,5,6,7,8})clayGrid.set(slot,new ItemStack(Items.CLAY_BALL));bench.reject(clayGrid);
        require(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMOKING,new SingleRecipeInput(item(RAW)),helper.getLevel()).isEmpty(),"source-forbidden smoker route exists");
        helper.succeed();
    }

    private static void insert(Workbench bench,BlockPos pos,ItemStack input,double x) {
        bench.player.setItemInHand(InteractionHand.MAIN_HAND,input);use(bench,pos,Direction.UP,x,.5);
        require(bench.player.getMainHandItem().isEmpty(),"actual acquired anvil rejected input");
    }
    private static void use(Workbench bench,BlockPos pos,Direction side,double x,double z) {
        bench.player.setPos(pos.getCenter().add(2,1,0));
        bench.player.gameMode.useItemOn(bench.player,bench.helper.getLevel(),bench.player.getMainHandItem(),InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX()+x,pos.getY()+.375,pos.getZ()+z),side,pos,false));
    }
    private static ItemStack takeInventory(ServerPlayer player,String form,String material) {
        for(int i=0;i<player.getInventory().getContainerSize();i++) {
            var stack=player.getInventory().getItem(i);
            if(stack.is(item("gt6modern:form_"+form).getItem())&&("gt6modern:"+material).equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()))) {
                require(stack.getCount()==1,"unexpected anvil output count");player.getInventory().setItem(i,ItemStack.EMPTY);return stack;
            }
        }
        throw new GameTestAssertException("No actual anvil output "+form);
    }
    private static void retain(ServerPlayer player,ItemStack stack) {
        for(int slot=9;slot<36;slot++)if(player.getInventory().getItem(slot).isEmpty()) {
            player.getInventory().setItem(slot,stack);return;
        }
        throw new GameTestAssertException("No space to retain paid tool");
    }
    private static long damage(ItemStack stack){return ToolItemStateAdapter.read(stack).orElseThrow().damage();}
    private static ItemStack part(String form,String material,int count){return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);}
    private static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
    private static List<ItemStack> grid(){return new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));}
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
    private record Paid(ItemStack output,List<ItemStack> remaining){}

    /** This fixture uses only vanilla CraftingMenu; it cannot select GT-table-only results. */
    private static final class Workbench {
        final GameTestHelper helper;final ServerPlayer player;final CraftingMenu menu;
        Workbench(GameTestHelper helper) {
            this.helper=helper;player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();
            var pos=helper.absolutePos(new BlockPos(1,1,1));helper.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);
            player.setPos(pos.getCenter());menu=new CraftingMenu(0,player.getInventory(),ContainerLevelAccess.create(helper.getLevel(),pos));player.containerMenu=menu;
        }
        CraftingRecipe recipe(String id){return (CraftingRecipe)helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+id)).orElseThrow().value();}
        Paid craft(String id,List<ItemStack> inputs) {
            for(int i=0;i<9;i++){require(menu.getSlot(i+1).getItem().isEmpty(),"would overwrite input/remainder");menu.getSlot(i+1).set(inputs.get(i));}
            var recipe=recipe(id);var input=CraftingInput.of(3,3,inputs);
            require(recipe.matches(input,helper.getLevel()),"source pattern rejected: "+id);
            var expected=recipe.assemble(input,helper.getLevel().registryAccess());
            require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"vanilla result selected different output: "+id);
            var snapshot=inputs.stream().map(ItemStack::copy).toList();
            menu.setCarried(new ItemStack(Items.BARRIER));menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().is(Items.BARRIER),"blocked cursor changed");
            for(int i=0;i<9;i++)require(ItemStack.matches(snapshot.get(i),menu.getSlot(i+1).getItem()),"blocked cursor spent inputs");
            menu.setCarried(ItemStack.EMPTY);menu.clicked(0,0,ClickType.PICKUP,player);
            var output=menu.getCarried();menu.setCarried(ItemStack.EMPTY);require(ItemStack.matches(output,expected),"actual result TAKE failed: "+id);
            var remaining=grid();for(int i=0;i<9;i++){remaining.set(i,menu.getSlot(i+1).getItem());menu.getSlot(i+1).set(ItemStack.EMPTY);}
            for(var remainder:remaining)require(remainder.isEmpty()||ToolItemStateAdapter.read(remainder).isPresent(),"unexpected unconsumed material/remainder");
            menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"empty result replay duplicated output");
            return new Paid(output,remaining);
        }
        void reject(List<ItemStack> inputs) {
            for(int i=0;i<9;i++)menu.getSlot(i+1).set(inputs.get(i).copy());
            require(menu.getSlot(0).getItem().isEmpty(),"wrong input produced preview");menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"wrong input paid output");
            for(int i=0;i<9;i++){require(ItemStack.matches(inputs.get(i),menu.getSlot(i+1).getItem()),"invalid grid consumed input");menu.getSlot(i+1).set(ItemStack.EMPTY);}
        }
        void place(ItemStack output,BlockPos pos) {
            helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());player.setPos(pos.getCenter().add(2,1,0));player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND,output);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(((BlockItem)output.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,output,hit)).consumesAction(),"paid block placement failed");
            require(player.getMainHandItem().isEmpty(),"Survival placement did not consume output");
        }
    }
}
