// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Source-paid survival workbench acquisition and real processing of the obtained machines. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02PressMvCannerWelderAcquisitionGameTests {
    private record Shape(int lower, String grid) {}
    private record Payment(String status, ItemStack machine) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20231, "RS PM Pw "), new Shape(20161, "wPhXMXCPW"), new Shape(20331, "TLTGPGCMC"));

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void paidPressMvCannerWelderSourceWorkbench(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        var absent = new ArrayList<String>();
        for (var shape : SHAPES) {
            require(probe(helper, player, menu, shape, false).status().equals("PASS"), "paid lower control failed " + shape.lower());
            rejectPart(helper, player, menu, shape, 'M');
            if (shape.lower() == 20161) {
                rejectPart(helper, player, menu, shape, 'P');
                rejectPart(helper, player, menu, shape, 'X');
                rejectPart(helper, player, menu, shape, 'W');
            }
            if (shape.lower() == 20331) rejectPart(helper, player, menu, shape, 'C');
            String actual = probe(helper, player, menu, shape, true).status();
            if (!actual.equals("PASS")) absent.add((shape.lower() + 1) + ":" + actual);
        }
        player.closeContainer();
        require(absent.isEmpty(), "legal source workbench acquisition absent/conflicting with paid controls: " + absent);
        helper.succeed();
    }

    private static Payment probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, boolean upper) {
        int id = shape.lower() + (upper ? 1 : 0);
        var before = fill(helper, menu, shape, upper, -1, ItemStack.EMPTY);
        var expected = item("machine/basic_processing/" + id);
        require(!expected.isEmpty(), "unregistered fixture " + id);
        var preview = menu.getSlot(0).getItem();
        unchanged(menu, before, "preview debited input " + id);
        String status;
        ItemStack acquired = ItemStack.EMPTY;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview produced item " + id);
            unchanged(menu, before, "absent preview debited input " + id);
            status = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected.getItem())) {
            status = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(ItemStack.matches(expected, menu.getCarried()), "wrong paid result " + id);
            acquired = menu.getCarried().copy();
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < 9; i++) {
                char c = shape.grid().charAt(i);
                var remain = menu.getSlot(i + 1).getItem();
                if (c == 'w' || c == 'h') {
                    var old = ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(i).getItem()) && remain.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()),
                        "wrong actual tool wear " + id + " slot " + i);
                } else require(remain.isEmpty(), "unpaid component " + id + " slot " + i);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced another machine " + id);
            status = "PASS";
        }
        clear(menu);
        System.out.println("B02_PRESS_CANNER_WELDER_ACQUISITION id=" + id + " result=" + status);
        return new Payment(status, acquired);
    }

    private static void rejectPart(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, char symbol) {
        int changed = shape.grid().indexOf(symbol);
        require(changed >= 0, "unknown wrong fixture symbol " + symbol);
        var before = fill(helper, menu, shape, true, changed, component(helper, shape, symbol, false));
        require(menu.getSlot(0).getItem().isEmpty(), "mixed incorrect component preview " + shape.lower() + " " + symbol);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "mixed fixture produced unpaid item");
        unchanged(menu, before, "mixed fixture debited input");
        clear(menu);
        System.out.println("B02_PRESS_CANNER_WELDER_REJECT id=" + (shape.lower() + 1) + " symbol=" + symbol + " noPreviewNoDebit=true");
    }

    private static List<ItemStack> fill(GameTestHelper helper, CraftingMenu menu, Shape shape, boolean upper,
            int changed, ItemStack replacement) {
        require(shape.grid().length() == 9, "incorrect source grid length");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            char c = shape.grid().charAt(i);
            var stack = i == changed ? replacement.copy() : component(helper, shape, c, upper);
            require(c == ' ' || !stack.isEmpty(), "unavailable source-shaped fixture " + shape.lower() + ":" + i);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        return before;
    }

    private static void unchanged(CraftingMenu menu, List<ItemStack> before, String message) {
        for (int i = 0; i < 9; i++)
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), message + " slot " + i);
    }

    private static void clear(CraftingMenu menu) {
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char c, boolean upper) {
        String material = shape.lower() == 20231 ? (upper ? "steel" : "bronze")
            : (upper ? "aluminium" : "steel_galvanized");
        return switch (c) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper, "iron_wrench");
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'R' -> form(material, "stick");
            case 'S' -> form(material, "spring");
            case 'M' -> form(material, "casing_machine");
            case 'P' -> switch (shape.lower()) {
                case 20231 -> form(material, "plate_double");
                case 20161 -> item("transport/fluid_pipe/" + (upper ? 26161 : 26160));
                case 20331 -> new ItemStack(Items.YELLOW_TERRACOTTA);
                default -> throw new IllegalArgumentException("unknown P");
            };
            case 'X' -> item("standalone_multi_item_technological_" + (upper ? 12022 : 12021));
            case 'C' -> item("standalone_multi_item_technological_" + (upper ? 30302 : 30301));
            case 'W' -> item("transport/electric_cable/" + (upper ? 28366 : 28066));
            case 'T' -> form(material, "screw");
            case 'G' -> form(material, "gear_gt_small");
            case 'L' -> form("yellow_sapphire", "lens");
            default -> throw new IllegalArgumentException("unknown source component " + c);
        };
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1200)
    public void acquiredSteelPressPaysActualSubstrate(GameTestHelper helper) {
        processObtained(helper,20232,"press",List.of(form("plastic","plate",1),form("quartzite","dust",1)),
            List.of(),item("standalone_multi_item_technological_30000"),StarterEnergyTypes.KINETIC_PUSH,false);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1200)
    public void acquiredMvCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        processObtained(helper,20162,"canner",List.of(item("standalone_multi_item_technological_11000")),
            List.of(B02AdvancedManufacturingGameTests.fluid("heliumneon",1000)),
            item("standalone_multi_item_technological_11006"),StarterEnergyTypes.ELECTRICITY,true);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1600)
    public void acquiredT2WelderPaysActualBronzeCasing(GameTestHelper helper) {
        processObtained(helper,20332,"welder",List.of(form("bronze","plate",6),form("bronze","stick_long",2)),
            List.of(),form("bronze","casing_machine",1),StarterEnergyTypes.LIGHT,false);
    }

    private static void processObtained(GameTestHelper helper,int id,String map,List<ItemStack> inputs,List<FluidVolume> fluids,
            ItemStack expected,EnergyTypeId type,boolean backside) {
        var level=helper.getLevel();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table=helper.absolutePos(new BlockPos(1,1,1));
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1,0,0));
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(player.containerMenu instanceof CraftingMenu,"actual survival workbench did not open");
        var shape=SHAPES.stream().filter(s->s.lower()+1==id).findFirst().orElseThrow();
        var payment=probe(helper,player,(CraftingMenu)player.containerMenu,shape,true);
        require(payment.status().equals("PASS")&&!payment.machine().isEmpty(),"missing paid upper acquisition "+id);
        player.closeContainer();
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2,0,0));
        player.setItemInHand(InteractionHand.MAIN_HAND,payment.machine());
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(payment.machine().getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,payment.machine(),hit)).consumesAction()
            && player.getMainHandItem().isEmpty(),"placement did not spend exact acquired machine "+id);
        var expectedBlock=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id)).get();
        require(level.getBlockState(pos).is(expectedBlock)&&level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "missing actual obtained placed host "+id);
        verifyPlaced(helper,(MachineBlockEntity)level.getBlockEntity(pos),player,id,map,inputs,fluids,expected,type,backside,128,0);
    }

    public static void verifyPlacedHigherPress(GameTestHelper helper,int id,int nominal,int parallel,ServerPlayer actor,BlockPos relative) {
        var host=MachineBlockEntities.machine(helper,relative);
        verifyPlaced(helper,host,actor,id,"press",List.of(form("plastic","plate",1),form("quartzite","dust",1)),
            List.of(),item("standalone_multi_item_technological_30000"),StarterEnergyTypes.KINETIC_PUSH,false,nominal,parallel);
    }

    private static void verifyPlaced(GameTestHelper helper,MachineBlockEntity host,ServerPlayer player,int id,String map,
            List<ItemStack> inputs,List<FluidVolume> fluids,ItemStack expected,EnergyTypeId type,boolean backside,int nominal,int parallel) {
        var reg=helper.getLevel().registryAccess();
        require(host.entry().legacyId()==id&&!player.getAbilities().instabuild,"actual placed source host mismatch "+id);
        var adapter=new ItemStackRecipeAdapter();
        var matched=UniversalProcessingRecipeManager.instance().index(reg).findMachineDriven(
            RecipeMapId.gt6Modern(map),0,inputs.stream().map(s->adapter.toRecipeInput(s,reg).orElseThrow()).toList(),
            fluids,nominal*2L).orElseThrow(()->new GameTestAssertException("actual source recipe missing "+id+" "+map)).recipe();
        long duration=matched.durationTicks(),rate=matched.energy().unitsPerTick(),total=Math.multiplyExact(duration,rate);
        require(duration>0&&rate>0&&ItemStack.matches(expected,adapter.toMinecraftOutput(matched.itemOutputs().getFirst(),reg)),
            "actual recipe output or energy mismatch "+id);
        if(parallel>0)require(matched.id().value().path().contains("source_0551/")&&duration==64&&rate==16,
            "actual source Press substrate plan changed");
        helper.startSequence().thenWaitUntil(()->require(host.observedServerTicks()>0,"waiting for real host binding"))
            .thenExecute(()->start(helper,host,player,id,inputs,fluids,expected,type,backside,matched.id(),duration,rate,total,nominal,parallel));
    }

    private static void start(GameTestHelper helper,MachineBlockEntity host,ServerPlayer player,int id,
            List<ItemStack> inputs,List<FluidVolume> fluids,ItemStack expected,EnergyTypeId type,boolean backside,
            org.gt6modern.core.recipe.RecipeId recipe,long duration,long rate,long total,int nominal,int parallel) {
        var level=helper.getLevel();var pos=host.getBlockPos();var runtime=host.basicProcessing();
        require(runtime!=null&&runtime.config().minimumInputUnits()==nominal/2&&runtime.config().recommendedInputUnits()==nominal
            &&runtime.config().maximumInputUnits()==nominal*2,"wrong actual source tier "+id);
        var side=backside?host.facing().getOpposite():Direction.UP;
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
        require(port!=null&&port.energyType().equals(type)
            &&level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side.getOpposite())==null,
            "incorrect real energy capability side "+id);
        if(parallel>0) {
            require(runtime.config().parallelLimit()==parallel&&runtime.config().parallelDuration(),"source Press parallel contract "+id);
            for(var direction:Direction.values())if(direction!=side)
                require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,direction)==null,"wrong Press KU face "+direction);
            require(port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,nominal,1),false).acceptedPackets()==0
                &&port.receive(new EnergyPacket(type,1,1),false).acceptedPackets()==0&&runtime.energyBuffer().storedUnits()==0,
                "wrong Press energy configuration debited");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.setPos(pos.getCenter().add(2,0,0));
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
        require(player.containerMenu instanceof BasicProcessingMenu,"real machine menu not open "+id);
        var menu=(BasicProcessingMenu)player.containerMenu;
        for(int slot=0;slot<inputs.size();slot++) {
            var input=inputs.get(slot);
            menu.setCarried(input.copy());menu.clicked(slot,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(input,menu.getSlot(slot).getItem()),
                "source material input refused "+id+" "+slot);
        }
        for(var volume:fluids) {
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
            var supplied=new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(volume.fluidId().toString())),
                Math.toIntExact(volume.amountMb()+1));
            require(tank!=null&&tank.fill(supplied,FluidAction.EXECUTE)==volume.amountMb()+1,
                "real source fluid inlet refused "+id);
        }
        boolean irrelevant=runtime.energyBuffer().family().sizeIrrelevant();
        long packetSize=irrelevant?1:nominal,packetCount=irrelevant?nominal:1;
        long[] paid={0},startTick={0},lastTick={0},lastProgress={0};
        helper.startSequence().thenWaitUntil(()->{
            var state=runtime.state();
            require(state.phase()==ProcessingPhase.PROCESSING,"no actual recipe plan "+id);
            require(state.batchCount()==1&&state.durationTicks()==duration&&state.energyUnitsPerTick()==rate
                &&state.selectedRecipeId().orElseThrow().equals(recipe),"wrong actual source plan "+state);
            startTick[0]=host.observedServerTicks();lastTick[0]=startTick[0];
        }).thenWaitUntil(()->{
            if(ItemStack.matches(expected,menu.getSlot(12).getItem()))return;
            var active=runtime.state();long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural ticks "+id);
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<total&&runtime.energyBuffer().storedUnits()<rate) {
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(type,packetSize,packetCount),false);
                long actual=runtime.energyBuffer().storedUnits()-before;
                require(receipt.acceptedPackets()>0&&!receipt.overcharged()&&actual==receipt.acceptedPackets()*packetSize,"legal source packet rejected "+id);
                paid[0]+=actual;
            }
            require(false,"waiting for actual obtained host output "+id);
        }).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE,"actual processing did not settle");
            for(int slot=0;slot<inputs.size();slot++)require(menu.getSlot(slot).getItem().isEmpty(),"unpaid material "+id);
            long retained=runtime.energyBuffer().storedUnits(),elapsed=host.observedServerTicks()-startTick[0];
            require(paid[0]-retained==total&&elapsed>=duration,"actual paid energy or natural ticks changed "+id);
            if(parallel>0)require(paid[0]==((total+nominal-1)/nominal)*nominal,"actual rated Press packet payment changed");
            if(!fluids.isEmpty()) {
                var tank=runtime.fluids().inputView();int remaining=0;
                for(int i=0;i<tank.getTanks();i++)remaining+=tank.getFluidInTank(i).getAmount();
                require(remaining==1,"real fluid debit incorrect "+id+" remain="+remaining);
            }
            menu.clicked(12,0,ClickType.PICKUP,player);
            var result=menu.getCarried().copy();
            require(ItemStack.matches(result,expected)&&menu.getSlot(12).getItem().isEmpty(),"wrong paid output "+id);
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(12,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"repeat payout "+id);
            for(int slot=13;slot<24;slot++)require(menu.getSlot(slot).getItem().isEmpty(),"unplanned secondary output "+id);
            System.out.println("B02_TIER2_ACQUIRED_RUNTIME id="+id+" placement=PAID_WORKBENCH recipe="+recipe
                +" side="+side+" ticks="+duration+" naturalTicks="+elapsed+" rate="+rate+" paid="+paid[0]+" retained="+retained+" used="+total
                +" packetSize="+packetSize+" packetCount="+packetCount+" fluidDebit="+(fluids.isEmpty()?0:fluids.getFirst().amountMb())
                +" output="+result+" result=PASS");
            player.closeContainer();
        }).thenSucceed();
    }

    private static ItemStack form(String material,String form,int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
