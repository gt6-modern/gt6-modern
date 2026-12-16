// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.*;
import org.gt6modern.neoforge.recipe.*;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BasicProcessingMenuGameTests {
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500)
    public void playerMenuPaysCannerRecipeAndConservesPartialAndFullTransfers(GameTestHelper helper){
        new Job(helper,"canner",0,List.of(new ItemStack(Items.ROTTEN_FLESH),item("standalone_multi_item_random_tools_998")),List.of(),false,true).start();
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500)
    public void fluidMenuRoundtripResumesPaidRecipeAndUnblocksExactlyOnce(GameTestHelper helper){
        new Job(helper,"canner",0,List.of(item("standalone_multi_item_technological_11000")),List.of(B02AdvancedManufacturingGameTests.fluid("heliumneon",1000)),true,false).start();
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500)
    public void menuPreservesNonconsumingLensAndPublishedSelector(GameTestHelper helper){
        new Job(helper,"laser_engraver",0,List.of(material(helper,"platinum","foil",4),material(helper,"ruby","lens",1)),List.of(),false,false).start();
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=4500)
    public void physicalSelectorNinePaysRealWelderTitaniumBlock(GameTestHelper helper) {
        new Job(helper,"welder",9,List.of(material(helper,"titanium","ingot",9)),List.of(),false,false)
            .startWithPhysicalSelector(10);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500)
    public void physicalSelectorTenPaysRealWelderDenseTitaniumWall(GameTestHelper helper) {
        new Job(helper,"welder",10,List.of(material(helper,"titanium","plate_dense",4)),List.of(),false,false)
            .startWithPhysicalSelector(9);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=650)
    public void partialOutputTransferSurvivesPhysicalChunkReload(GameTestHelper helper){
        persistenceTransfer(helper,true,new BlockPos(48704,200,48704));
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=650)
    public void existingInputMergeSurvivesPhysicalChunkReload(GameTestHelper helper){
        persistenceTransfer(helper,false,new BlockPos(48736,200,48736));
    }


    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks=1500)
    public void craftPlaceAndRunLvCanner(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter(), Direction.UP, table, false));
        check(player.containerMenu instanceof net.minecraft.world.inventory.CraftingMenu,
            "could not open the actual crafting table");
        var menu = (net.minecraft.world.inventory.CraftingMenu) player.containerMenu;
        var wrench = toolFixture(helper, "iron_wrench");
        var hammer = toolFixture(helper, "iron_hardhammer");
        // Vanilla may shrink the original ItemStack instances on the paid take.
        long beforeWrench = toolWear(wrench, "initial wrench");
        long beforeHammer = toolWear(hammer, "initial hardhammer");
        var pipe = item("transport/fluid_pipe/26160");
        var pump = item("standalone_multi_item_technological_12021");
        var grid = List.of(wrench, pipe, hammer, pump,
            material(helper, "steel_galvanized", "casing_machine", 1), pump.copy(),
            item("standalone_multi_item_technological_30306"), pipe.copy(), item("transport/electric_wire/28050"));
        for (int i = 0; i < grid.size(); i++) menu.getSlot(i + 1).set(grid.get(i));
        check(menu.getSlot(0).getItem().isEmpty(), "bare tin wire was accepted as insulated cable");
        menu.getSlot(9).set(item("transport/electric_cable/28066"));
        var machine = item("machine/basic_processing/20161");
        check(!machine.isEmpty() && ItemStack.matches(menu.getSlot(0).getItem(), machine),
            "source inputs did not preview the exact LV canner");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var paid = menu.getCarried();
        check(ItemStack.matches(paid, machine), "paid menu take did not produce one LV canner");
        menu.setCarried(ItemStack.EMPTY);
        check(toolWear(menu.getSlot(1).getItem(), "wrench remainder") > beforeWrench,
            "wrench did not pay wear");
        check(toolWear(menu.getSlot(3).getItem(), "hardhammer remainder") > beforeHammer,
            "hardhammer did not pay wear");
        for (int i : new int[] {2, 4, 5, 6, 7, 8, 9}) {
            check(menu.getSlot(i).getItem().isEmpty(), "assembly did not consume input slot " + i);
        }
        player.closeContainer();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        check(paid.getItem() instanceof net.minecraft.world.item.BlockItem block
            && block.place(new net.minecraft.world.item.context.BlockPlaceContext(
                player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "could not place and spend the crafted machine");
        new Job(helper, "canner", 0, List.of(item("standalone_multi_item_technological_11000")),
            List.of(B02AdvancedManufacturingGameTests.fluid("heliumneon", 1000)), false, false, pos, true, player).start();
    }

    private static ItemStack toolFixture(GameTestHelper helper, String recipe) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + recipe))
            .orElseThrow(() -> new GameTestAssertException("missing source tool recipe " + recipe))
            .value().getResultItem(level.registryAccess()).copy();
    }

    private static long toolWear(ItemStack tool, String role) {
        return org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(tool)
            .orElseThrow(() -> new GameTestAssertException("missing tool state: " + role)).damage();
    }
    private static final BlockPos RESTART_CANNER = new BlockPos(163, -57, 3);
    private static final ResourceLocation RESTART_CHECKPOINT =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "b02_canner_restart_test");
    private static final String RESTART_PROCESS = java.util.UUID.randomUUID().toString();

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500,manualOnly=true)
    public void preparePaidCannerForServerRestart(GameTestHelper helper) {
        var level = helper.getLevel();
        var storage = level.getServer().getCommandStorage();
        check(storage.get(RESTART_CHECKPOINT).isEmpty(), "use a fresh test world for canner prepare");
        var chunk = new net.minecraft.world.level.ChunkPos(RESTART_CANNER);
        level.setChunkForced(chunk.x, chunk.z, true);
        check(level.isEmptyBlock(RESTART_CANNER), "canner restart fixture position is occupied");
        var job = restartCanner(helper, false);
        helper.startSequence().thenIdle(2).thenExecute(job::open).thenWaitUntil(() -> {
            // A just-forced chunk may load its block entity before the machine gets a server tick.
            check(job.menu.getSlot(0).mayPlace(job.inputs.getFirst()), "waiting for canner input admission");
        }).thenExecute(() -> {
            job.supply();
            long rate = job.match.recipe().energy().unitsPerTick();
            check(rate > 0 && job.match.recipe().durationTicks() > 1, "requires a multi-tick paid recipe");
            check(job.offer(rate) == rate, "failed to supply only the first paid tick");
        }).thenWaitUntil(() -> {
            var runtime = job.host.basicProcessing();
            var state = runtime.state();
            check(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() == 1
                && runtime.energyBuffer().storedUnits() == 0, "waiting for exactly one paid tick");
            var marker = new net.minecraft.nbt.CompoundTag();
            marker.putString("phase", "prepared");
            marker.putString("process", RESTART_PROCESS);
            marker.putString("run", java.util.UUID.randomUUID().toString());
            marker.putString("recipe", state.selectedRecipeId().orElseThrow(
                () -> new GameTestAssertException("missing admitted recipe")).toString());
            marker.putLong("paid", job.match.recipe().energy().unitsPerTick());
            storage.set(RESTART_CHECKPOINT, marker);
            job.player.closeContainer();
            com.mojang.logging.LogUtils.getLogger().info("B02_CANNER_RESTART_PREPARED run={} process={}",
                marker.getString("run"), RESTART_PROCESS);
        }).thenSucceed();
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1500,manualOnly=true)
    public void resumePaidCannerAfterServerRestart(GameTestHelper helper) {
        var level = helper.getLevel();
        var storage = level.getServer().getCommandStorage();
        var marker = storage.get(RESTART_CHECKPOINT);
        check("prepared".equals(marker.getString("phase")) && !marker.getString("run").isEmpty()
            && !marker.getString("process").isEmpty() && !RESTART_PROCESS.equals(marker.getString("process")),
            "requires a prepared checkpoint from an independent server");
        // The vanilla GameTest runner unforces every chunk at the end of the prepare batch.
        var chunk = new net.minecraft.world.level.ChunkPos(RESTART_CANNER);
        level.setChunkForced(chunk.x, chunk.z, true);
        var job = restartCanner(helper, true);
        var runtime = job.host.basicProcessing();
        var state = runtime.state();
        long rate = job.match.recipe().energy().unitsPerTick();
        long total = rate * job.match.recipe().durationTicks();
        check(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() == 1
            && state.selectedRecipeId().map(id -> id.toString().equals(marker.getString("recipe"))).orElse(false)
            && runtime.energyBuffer().storedUnits() == 0 && marker.getLong("paid") == rate,
            "saved job, recipe, or completed payment was not restored");
        job.open();
        for (int slot = 12; slot < 24; slot++) {
            check(job.menu.getSlot(slot).getItem().isEmpty(), "saved world already contains output");
            runtime.inventory().setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
        }
        check(job.offer(total - rate) == total - rate, "remaining payment rejected");
        helper.startSequence().thenWaitUntil(() -> {
            check(runtime.state().phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting for blocked completion");
        }).thenExecute(() -> {
            for (int slot = 12; slot < 24; slot++) {
                check(job.menu.getSlot(slot).getItem().is(Items.DIRT), "output overwrote a blocker");
                check(!job.menu.quickMoveStack(job.player, slot).isEmpty()
                    && job.menu.getSlot(slot).getItem().isEmpty(), "failed to remove output blocker");
            }
            job.player.getInventory().clearContent();
        }).thenWaitUntil(() -> {
            check(ItemStack.matches(job.expected, job.menu.getSlot(12).getItem()), "waiting for exact paid output");
        }).thenExecute(() -> {
            check(runtime.energyBuffer().storedUnits() == 0
                && runtime.inventory().getStackInSlot(0).isEmpty(), "energy or input conservation failed");
            for (int tank = 0; tank < 6; tank++) {
                check(runtime.fluids().inputView().getFluidInTank(tank).isEmpty(), "fluid payment not consumed");
            }
            check(!job.menu.quickMoveStack(job.player, 12).isEmpty(), "could not take paid output");
        }).thenIdle(5).thenExecute(() -> {
            check(job.player.getInventory().countItem(job.expected.getItem()) == job.expected.getCount()
                && job.menu.getSlot(12).getItem().isEmpty()
                && job.menu.quickMoveStack(job.player, 12).isEmpty(), "paid job produced duplicate output");
            job.player.closeContainer();
            marker.putString("phase", "verified");
            marker.putString("verify_process", RESTART_PROCESS);
            storage.set(RESTART_CHECKPOINT, marker);
            com.mojang.logging.LogUtils.getLogger().info("B02_CANNER_RESTART_VERIFIED run={} prepare={} verify={}",
                marker.getString("run"), marker.getString("process"), RESTART_PROCESS);
            level.removeBlock(RESTART_CANNER, false);
            level.setChunkForced(chunk.x, chunk.z, false);
        }).thenSucceed();
    }

    private static Job restartCanner(GameTestHelper helper, boolean restore) {
        return new Job(helper, "canner", 0, List.of(item("standalone_multi_item_technological_11000")),
            List.of(B02AdvancedManufacturingGameTests.fluid("heliumneon", 1000)), false, false,
            RESTART_CANNER, restore);
    }
    private static void persistenceTransfer(GameTestHelper helper,boolean output,BlockPos pos){
        var level=helper.getLevel();var cache=level.getChunkSource();
        var chunkPos=new net.minecraft.world.level.ChunkPos(pos);
        check(!level.getForcedChunks().contains(chunkPos.toLong()),"persistence fixture already forced");
        var chunk=cache.getChunk(chunkPos.x,chunkPos.z,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,true);
        check(level.isEmptyBlock(pos),"persistence fixture occupied");
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        var cleaned=new java.util.concurrent.atomic.AtomicBoolean();
        helper.testInfo.addListener(new GameTestListener(){
            private void cleanup(){
                if(!cleaned.compareAndSet(false,true))return;
                player.closeContainer();player.setPos(Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)));
                cache.getChunk(chunkPos.x,chunkPos.z,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,true);
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                level.setChunkForced(chunkPos.x,chunkPos.z,false);
            }
            @Override public void testStructureLoaded(GameTestInfo info){}
            @Override public void testPassed(GameTestInfo info,GameTestRunner runner){cleanup();}
            @Override public void testFailed(GameTestInfo info,GameTestRunner runner){cleanup();}
            @Override public void testAddedForRerun(GameTestInfo oldInfo,GameTestInfo newInfo,GameTestRunner runner){cleanup();}
        });
        var entry=MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream()
            .filter(row->BasicProcessingConfig.fromCatalog(row).recipeMapId().equals(RecipeMapId.gt6Modern("canner"))).findFirst().orElseThrow();
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState());
        var old=(MachineBlockEntity)level.getBlockEntity(pos);
        old.basicProcessing().tick(UniversalProcessingRecipeManager.instance().index(level.registryAccess()),level.registryAccess());
        player.setGameMode(GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(pos).add(2,0,0));
        player.openMenu(old.basicProcessingMenuProvider());
        var menu=(BasicProcessingMenu)player.containerMenu;
        // Explicit transfer-only fixtures; paid recipe manufacturing is covered by the three tests above.
        int slot=output?12:0;
        old.basicProcessing().inventory().setStackInSlot(slot,new ItemStack(Items.ROTTEN_FLESH,output?2:63));
        if(output){
            for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
            player.getInventory().setItem(9,new ItemStack(Items.ROTTEN_FLESH,63));
        }else player.getInventory().setItem(9,new ItemStack(Items.ROTTEN_FLESH));
        cache.save(true);chunk.setUnsaved(false);
        check(!chunk.isUnsaved(),"saved idle fixture was dirty before transfer");
        check(!menu.quickMoveStack(player,output?12:39).isEmpty(),"transfer did not execute");
        int remaining=output?1:64,held=output?64:0;
        check(menu.getSlot(slot).getItem().getCount()==remaining&&player.getInventory().countItem(Items.ROTTEN_FLESH)==held,"transfer count conservation");
        check(chunk.isUnsaved(),output?"partial output extraction did not dirty saved chunk":"input stack merge did not dirty saved chunk");
        player.closeContainer();player.setPos(Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)));
        helper.startSequence().thenWaitUntil(()->{
            check(cache.getChunkNow(chunkPos.x,chunkPos.z)==null&&old.isRemoved(),"waiting for physical chunk eviction");
        }).thenIdle(25).thenExecute(()->{
            cache.getChunk(chunkPos.x,chunkPos.z,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,true);
            check(level.getBlockEntity(pos) instanceof MachineBlockEntity fresh&&fresh!=old,"physical reload reused old host");
            var fresh=(MachineBlockEntity)level.getBlockEntity(pos);
            check(fresh.basicProcessing().inventory().getStackInSlot(slot).getCount()==remaining,"physical chunk reload restored pre-transfer count");
            check(player.getInventory().countItem(Items.ROTTEN_FLESH)==held,"player count changed across chunk cycle");
            check(remaining+held==(output?65:64),"chunk cycle duplicated or lost transferred items");
        }).thenSucceed();
    }
    private static ItemStack material(GameTestHelper helper,String material,String form,int count){
        var stack=org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(org.gt6modern.core.material.MaterialId.gt6Modern(material),form,count).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(stack,helper.getLevel().registryAccess());
    }
    private static ItemStack item(String path){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern",path)));}
    private static void check(boolean ok,String message){if(!ok)throw new GameTestAssertException(message);}
    private static final class Job {
        final GameTestHelper helper;
        final List<ItemStack> inputs;
        final List<FluidVolume> fluids;
        final boolean roundtrip,transfers;
        final UniversalRecipeMatch match;
        final BlockPos pos;
        final ServerPlayer player;
        final ItemStack expected;
        MachineBlockEntity host;
        BasicProcessingMenu menu;
        long offered;
        boolean reloaded,unblocked;
        private ItemStack physicalSelector = ItemStack.EMPTY;
        private static final int SELECTOR_TEST_SLOT = 5;
        Job(GameTestHelper helper,String map,int selector,List<ItemStack> inputs,List<FluidVolume> fluids,boolean roundtrip,boolean transfers){
            this(helper,map,selector,inputs,fluids,roundtrip,transfers,helper.absolutePos(new BlockPos(3,1,3)),false);
        }
        private Job(GameTestHelper helper,String map,int selector,List<ItemStack> inputs,List<FluidVolume> fluids,boolean roundtrip,boolean transfers,BlockPos pos,boolean restore){
            this(helper,map,selector,inputs,fluids,roundtrip,transfers,pos,restore,B02CraftingResultSelectionGameTests.realPlayer(helper));
        }
        private Job(GameTestHelper helper,String map,int selector,List<ItemStack> inputs,List<FluidVolume> fluids,boolean roundtrip,boolean transfers,BlockPos pos,boolean restore,ServerPlayer player){
            this.helper=helper;this.inputs=inputs;this.fluids=fluids;this.roundtrip=roundtrip;this.transfers=transfers;
            var adapter=new ItemStackRecipeAdapter();
            var nativeInputs=inputs.stream().map(s->adapter.toRecipeInput(s,helper.getLevel().registryAccess()).orElseThrow()).toList();
            match=UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess()).findMachineDriven(RecipeMapId.gt6Modern(map),selector,nativeInputs,fluids,Long.MAX_VALUE).orElseThrow();
            expected=adapter.toMinecraftOutput(match.recipe().itemOutputs().getFirst(),helper.getLevel().registryAccess());
            var entry=MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream().filter(row->{
                var c=BasicProcessingConfig.fromCatalog(row);long rate=match.recipe().energy().unitsPerTick();
                return c.recipeMapId().equals(match.recipe().recipeMapId())&&c.efficiencyBasisPoints()==10000&&(rate==0||c.minimumInputUnits()<=rate&&c.maximumInputUnits()>=rate);
            }).findFirst().orElseThrow();
            this.pos=pos;
            var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            if(!restore)helper.getLevel().setBlockAndUpdate(pos,block.defaultBlockState());
            check(helper.getLevel().getBlockState(pos).is(block)
                && helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"expected catalog machine at fixture position");
            host=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
            this.player=player;player.setGameMode(GameType.SURVIVAL);player.setPos(pos.getX()+2,pos.getY(),pos.getZ());
        }
        void open(){
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            player.gameMode.useItemOn(player,helper.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos).add(0,.5,0),Direction.UP,pos,false));
            check(player.containerMenu instanceof BasicProcessingMenu,"actual empty-hand player click did not open catalog menu");
            menu=(BasicProcessingMenu)player.containerMenu;check(menu.stillValid(player),"opened menu invalid");
        }
        void start(){helper.runAfterDelay(2,()->{
            open();
            if(transfers)transferChecks();
            supply();
            poll();
        });}
        void supply(){
            host.basicProcessing().setRecipeSelector(match.recipe().selector());
            supplyInputs();
        }
        void startWithPhysicalSelector(int wrong) {
            helper.runAfterDelay(2, () -> {
                open();
                supplyInputs();
                offered = offer(match.recipe().energy().unitsPerTick());
                check(offered > 0, "Welder did not accept proof energy");
                helper.runAfterDelay(3, () -> {
                    checkUnpaidWelder(0);
                    ItemStack wrongTag = configuredTag(wrong);
                    insertTestSelector(wrongTag);
                    helper.runAfterDelay(3, () -> {
                        checkUnpaidWelder(wrong);
                        menu.clicked(SELECTOR_TEST_SLOT,0,ClickType.PICKUP,player);
                        check(ItemStack.matches(menu.getCarried(),wrongTag), "wrong physical tag was not recoverable");
                        menu.setCarried(ItemStack.EMPTY);
                        physicalSelector = configuredTag(match.recipe().selector());
                        insertTestSelector(physicalSelector);
                        poll();
                    });
                });
            });
        }
        private void checkUnpaidWelder(int shownSelector) {
            var runtime = host.basicProcessing();
            menu.broadcastChanges();
            check(menu.recipeSelector() == shownSelector && runtime.state().phase() == ProcessingPhase.IDLE,
                "wrong or missing tag unexpectedly selected a recipe");
            check(runtime.energyBuffer().storedUnits() == offered && menu.getSlot(12).getItem().isEmpty(),
                "wrong or missing tag paid energy or produced output");
            for (int index = 0; index < inputs.size(); index++) {
                check(ItemStack.matches(inputs.get(index), menu.getSlot(index).getItem()),
                    "wrong or missing tag spent material");
            }
        }
        private static ItemStack configuredTag(int selector) {
            var stack = item("selector_tag");
            stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.SELECTOR_CONFIGURATION.get(),selector);
            return stack;
        }
        private void insertTestSelector(ItemStack stack) {
            menu.setCarried(stack.copy());
            menu.clicked(SELECTOR_TEST_SLOT,0,ClickType.PICKUP,player);
            check(menu.getCarried().isEmpty() && ItemStack.matches(stack,menu.getSlot(SELECTOR_TEST_SLOT).getItem()),
                "player menu rejected a configured Selector Tag");
        }
        private void supplyInputs(){
            for(int i=0;i<inputs.size();i++){
                menu.setCarried(inputs.get(i).copy());menu.clicked(i,0,ClickType.PICKUP,player);
                check(menu.getCarried().isEmpty(),"player input insertion rejected");
            }
            menu.setCarried(new ItemStack(Items.DIRT));menu.clicked(12,0,ClickType.PICKUP,player);
            check(menu.getCarried().is(Items.DIRT)&&menu.getSlot(12).getItem().isEmpty(),"output accepted player insertion");menu.setCarried(ItemStack.EMPTY);
            for(var volume:fluids){var tank=helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
                check(tank!=null&&tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(volume.fluidId().toString())),Math.toIntExact(volume.amountMb())),IFluidHandler.FluidAction.EXECUTE)==volume.amountMb(),"fluid capability rejected supply");}
            menu.broadcastChanges();
            if(!fluids.isEmpty()){
                check(menu.displayedFluid(0).getAmount()==fluids.getFirst().amountMb(),"fluid display amount");
                for(var type:ClickType.values())menu.clicked(24,0,type,player);
                check(menu.quickMoveStack(player,24).isEmpty()&&menu.getCarried().isEmpty(),"ghost fluid extracted");
                check(host.basicProcessing().fluids().inputView().getFluidInTank(0).getAmount()==fluids.getFirst().amountMb(),"ghost clicks changed tank");
            }
        }
        void transferChecks(){
            // Declared inventory-capacity fixtures; these are inputs/blockers, never recipe outputs.
            menu.setCarried(new ItemStack(Items.ROTTEN_FLESH,64));menu.clicked(0,0,ClickType.PICKUP,player);
            check(menu.getCarried().isEmpty()&&menu.getSlot(0).getItem().getCount()==64,"input stack limit");
            for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
            check(menu.quickMoveStack(player,0).isEmpty()&&menu.getSlot(0).getItem().getCount()==64,"full inventory transfer lost input");
            player.getInventory().setItem(9,new ItemStack(Items.ROTTEN_FLESH,63));
            check(!menu.quickMoveStack(player,0).isEmpty()&&menu.getSlot(0).getItem().getCount()==63&&player.getInventory().getItem(9).getCount()==64,"partial transfer conservation");
            player.getInventory().clearContent();menu.clicked(0,0,ClickType.PICKUP,player);
            check(menu.getCarried().getCount()==63,"remaining transfer input");menu.setCarried(ItemStack.EMPTY);
            player.getInventory().setItem(9,new ItemStack(Items.ROTTEN_FLESH));
            check(!menu.quickMoveStack(player,39).isEmpty()&&player.getInventory().getItem(9).isEmpty()&&menu.getSlot(0).getItem().getCount()==1,"player shift-click input routing");
            menu.clicked(0,0,ClickType.PICKUP,player);check(menu.getCarried().getCount()==1,"retrieve fixture");menu.setCarried(ItemStack.EMPTY);
            player.setPos(pos.getX()+20,pos.getY(),pos.getZ());
            menu.setCarried(new ItemStack(Items.ROTTEN_FLESH));menu.clicked(0,0,ClickType.PICKUP,player);
            check(!menu.stillValid(player)&&menu.getCarried().getCount()==1&&menu.getSlot(0).getItem().isEmpty(),"distant stale menu consumed item");menu.setCarried(ItemStack.EMPTY);
            player.setPos(pos.getX()+2,pos.getY(),pos.getZ());
            player.setGameMode(GameType.SPECTATOR);check(!menu.stillValid(player),"spectator menu valid");player.setGameMode(GameType.SURVIVAL);
        }
        long offer(long units){
            var runtime=host.basicProcessing();
            for(var side:Direction.values()){
                var energy=helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
                if(energy==null)continue;
                long size=runtime.energyBuffer().family().sizeIrrelevant()?1:match.recipe().energy().unitsPerTick();
                var result=energy.receive(new EnergyPacket(energy.energyType(),size,units/size),false);
                check(!result.overcharged(),"source-sized energy overcharge");
                return result.acceptedPackets()*size;
            }
            return 0;
        }
        void poll(){
            var runtime=host.basicProcessing();
            long total=match.recipe().durationTicks()*match.recipe().energy().unitsPerTick();
            if(offered<total)offered+=offer(total-offered);
            menu.broadcastChanges();
            check(menu.progressTicks()==runtime.state().progressTicks()&&menu.durationTicks()==runtime.state().durationTicks()&&menu.storedEnergy()==runtime.energyBuffer().storedUnits()&&menu.phase()==runtime.state().phase()&&menu.recipeSelector()==runtime.recipeSelector(),"menu runtime sync");
            if(roundtrip&&!reloaded&&runtime.state().progressTicks()>0){
                check(runtime.state().phase()==ProcessingPhase.PROCESSING,"roundtrip not in progress");
                var saved=host.saveWithFullMetadata(helper.getLevel().registryAccess());player.closeContainer();
                helper.getLevel().removeBlockEntity(pos);host=(MachineBlockEntity)((net.minecraft.world.level.block.EntityBlock)helper.getLevel().getBlockState(pos).getBlock()).newBlockEntity(pos,helper.getLevel().getBlockState(pos));
                host.loadWithComponents(saved,helper.getLevel().registryAccess());helper.getLevel().setBlockEntity(host);
                check(saved.equals(host.saveWithFullMetadata(helper.getLevel().registryAccess())),"NBT processing roundtrip changed state");
                open();runtime=host.basicProcessing();reloaded=true;
                for(int i=12;i<24;i++)runtime.inventory().setStackInSlot(i,new ItemStack(Items.DIRT,64));
            }
            if(roundtrip&&runtime.state().phase()==ProcessingPhase.OUTPUT_BLOCKED){
                check(reloaded&&!unblocked,"unexpected repeated blocked output");
                for(int i=12;i<24;i++){menu.quickMoveStack(player,i);check(menu.getSlot(i).getItem().isEmpty(),"player could not remove blocker");}
                player.getInventory().clearContent();unblocked=true;
            }
            if(!menu.getSlot(12).getItem().isEmpty()&&ItemStack.isSameItemSameComponents(menu.getSlot(12).getItem(),expected)){
                check(!roundtrip||reloaded&&unblocked,"roundtrip/blocked phases not observed");
                check(ItemStack.matches(expected,menu.getSlot(12).getItem()),"published output count");
                check(offered==total&&runtime.energyBuffer().storedUnits()==0,"energy conservation");
                for(int i=0;i<inputs.size();i++){int slot=i;long used=match.itemAllocations().stream().filter(a->a.slotIndex()==slot).mapToLong(a->a.consumedCount()).sum();
                    check(runtime.inventory().getStackInSlot(i).getCount()==inputs.get(i).getCount()-used,"input/template conservation");}
                for(int i=0;i<6;i++)check(runtime.fluids().inputView().getFluidInTank(i).isEmpty(),"fluid conservation");
                check(!menu.quickMoveStack(player,12).isEmpty()&&menu.getSlot(12).getItem().isEmpty(),"actual output extraction");
                check(menu.quickMoveStack(player,12).isEmpty(),"replayed output duplicated");
                int count=player.getInventory().items.stream().filter(s->ItemStack.isSameItemSameComponents(s,expected)).mapToInt(ItemStack::getCount).sum();
                check(count==expected.getCount(),"player paid output count");
                if (!physicalSelector.isEmpty()) {
                    check(menu.recipeSelector()==match.recipe().selector()
                        && ItemStack.matches(physicalSelector,menu.getSlot(SELECTOR_TEST_SLOT).getItem()),
                        "chosen physical tag or its displayed mode changed during payment");
                    menu.clicked(SELECTOR_TEST_SLOT,0,ClickType.PICKUP,player);
                    check(ItemStack.matches(physicalSelector,menu.getCarried()),"player could not retrieve paid-recipe tag");
                    menu.broadcastChanges();
                    check(menu.recipeSelector()==0,"physical tag removal did not restore default mode");
                }
                player.closeContainer();helper.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                check(!menu.stillValid(player),"removed host remains valid");
                helper.succeed();return;
            }
            helper.runAfterDelay(1,this::poll);
        }
    }
}
