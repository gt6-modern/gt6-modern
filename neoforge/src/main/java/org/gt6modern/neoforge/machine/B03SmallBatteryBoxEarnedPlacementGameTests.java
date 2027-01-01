// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Physically acquire and place the exact four- and sixteen-slot Battery Boxes; no operating claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_SMALL_BATTERY_BOX_EARNED_PLACEMENT";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH=new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final String[] CASINGS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRES={28050,28350,28700,29000,29250}, CABLES={28066,28366,28716,29016,29266};
    private static final String LARGE_MARKER = "B03_LARGE_BATTERY_BOX_EARNED_PLACEMENT";
    private static final B03AcquisitionWorkbenchTestSupport LARGE_WORKBENCH =
        new B03AcquisitionWorkbenchTestSupport(LARGE_MARKER);
    private static final int[] QUAD_WIRES = {28053,28353,28703,29003,29253};
    private static final int[] QUAD_CABLES = {28069,28369,28719,29019,29269};
    private static final int[] VOLTAGES = {32,128,512,2048,8192};
    private static final int LARGE_INVENTORY_SIZE = 16;
    private static final int TRANSFORMER_GRID_SLOT = 7;
    private static final int WIRECUTTER_WEAR = 400;
    private static final String RUNTIME_MARKER = "B03_BATTERY_BOX_NATURAL_RUNTIME";
    private static final int INITIAL_CELL_PACKETS = 8;
    private static final int SCAN_WINDOW_TICKS = 21;


    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10081EarnedPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10082EarnedPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10083EarnedPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10084EarnedPlacement(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10085EarnedPlacement(GameTestHelper h){earned(h,4);}

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10091EarnedPlacement(GameTestHelper h) { earnedLarge(h,0); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10092EarnedPlacement(GameTestHelper h) { earnedLarge(h,1); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10093EarnedPlacement(GameTestHelper h) { earnedLarge(h,2); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10094EarnedPlacement(GameTestHelper h) { earnedLarge(h,3); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10095EarnedPlacement(GameTestHelper h) { earnedLarge(h,4); }

    private static ItemStack earnTransformer(ServerPlayer actor, net.minecraft.world.inventory.CraftingMenu menu,
                                            int tier) {
        int id = 10041 + tier;
        int singleId = tier < 2 ? 28350 : 28400;
        int quadId = tier < 2 ? 28353 : 28403;
        var wire = LARGE_WORKBENCH.item("transport/electric_wire/" + singleId);
        var quad = LARGE_WORKBENCH.item("transport/electric_wire/" + quadId);
        var plate = LARGE_WORKBENCH.typed("iron","plate_double");
        var casing = LARGE_WORKBENCH.typed(CASINGS[tier],"casing_machine");
        var tool = B03SolidMetalBurningBoxAcquisitionGameTests.tool(actor,"iron_wirecutter");
        var grid = List.of(wire.copy(),plate.copy(),wire.copy(),quad,casing,tool,
            wire.copy(),plate.copy(),wire.copy());
        var expected = LARGE_WORKBENCH.item("machine/energy_converter/" + id);
        var before = LARGE_WORKBENCH.transfer(actor,menu,grid);
        LARGE_WORKBENCH.fixture(LARGE_WORKBENCH.matchesResult(menu,expected),"actual transformer preview " + id);
        var paid = LARGE_WORKBENCH.actualPay(actor,menu,before,expected,Map.of(5,WIRECUTTER_WEAR),8);
        System.out.println(LARGE_MARKER + "_TRANSFORMER id=" + id
            + " actualTake=1 consumedSolids=8 wirecutterWear=400 repeatTake=0 result=PASS");
        return paid;
    }

    private static void earnedLarge(GameTestHelper h,int tier) {
        earnLargeHost(h,tier);
        h.succeed();
    }

    private static BatteryBoxBlockEntity earnLargeHost(GameTestHelper h,int tier) {
        int id = 10091 + tier;
        var actor = B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu = LARGE_WORKBENCH.open(h,actor);
            var transformer = earnTransformer(actor,menu,tier);
            var wire = LARGE_WORKBENCH.item("transport/electric_wire/" + QUAD_WIRES[tier]);
            var cable = LARGE_WORKBENCH.item("transport/electric_cable/" + QUAD_CABLES[tier]);
            var circuit = LARGE_WORKBENCH.item("standalone_multi_item_technological_" + (30301+tier));
            var grid = List.of(wire.copy(),cable.copy(),wire.copy(),wire.copy(),cable.copy(),wire.copy(),
                circuit.copy(),ItemStack.EMPTY,circuit.copy());
            var before = new ArrayList<>(LARGE_WORKBENCH.transfer(actor,menu,grid));
            int menuSlot = TRANSFORMER_GRID_SLOT + 1;
            // Transfer the paid physical transformer, not a separately supplied duplicate.
            LARGE_WORKBENCH.fixture(menu.getCarried().isEmpty() && menu.getSlot(menuSlot).getItem().isEmpty(),
                "empty actual transformer destination");
            var transformerWitness = transformer.copy();
            menu.setCarried(transformer);
            menu.clicked(menuSlot,0,ClickType.PICKUP,actor);
            LARGE_WORKBENCH.fixture(menu.getCarried().isEmpty()
                && ItemStack.matches(transformerWitness,menu.getSlot(menuSlot).getItem()),
                "earned transformer physically transferred");
            before.set(TRANSFORMER_GRID_SLOT,transformerWitness);
            var expected = LARGE_WORKBENCH.item("machine/battery_box/" + id);
            LARGE_WORKBENCH.fixture(LARGE_WORKBENCH.matchesResult(menu,expected),"actual large box preview " + id);
            var actual = LARGE_WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9);
            actor.closeContainer();
            var host = placeEarned(h,actor,id,actual,"MultiTileEntityBatteryBoxLarge",LARGE_WORKBENCH);
            var inventory = host.itemHandler(Direction.UP);
            LARGE_WORKBENCH.fixture(inventory != null && inventory.getSlots() == LARGE_INVENTORY_SIZE
                && host.inputPerPacket() == VOLTAGES[tier] && host.outputPerPacket() == VOLTAGES[tier]
                && host.bufferMax() == VOLTAGES[tier] * 320L * LARGE_INVENTORY_SIZE,
                "earned large box has source 16-slot and voltage identity");
            System.out.println(LARGE_MARKER + " id=" + id + " actualTake=1 consumedSolids=9"
                + " earnedTransformer=" + (10041+tier) + " transformerDebit=1 repeatTake=0 placedSpent=1"
                + " slots=" + inventory.getSlots() + " noRuntimeClaim=true result=PASS");
            return host;
        } finally { B04FilterTestSupport.closePlayer(actor); }
    }

    private static void earned(GameTestHelper h,int tier) {
        earnOrdinaryHost(h,tier);
        h.succeed();
    }

    private static BatteryBoxBlockEntity earnOrdinaryHost(GameTestHelper h,int tier) {
        int id=10081+tier;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=WORKBENCH.open(h,actor);
            var wire=WORKBENCH.item("transport/electric_wire/"+WIRES[tier]);
            var cable=WORKBENCH.item("transport/electric_cable/"+CABLES[tier]);
            var circuit=WORKBENCH.item("standalone_multi_item_technological_"+(30301+tier));
            var grid=List.of(wire.copy(),cable.copy(),wire.copy(),wire.copy(),cable.copy(),wire.copy(),
                circuit.copy(),WORKBENCH.typed(CASINGS[tier],"casing_machine"),circuit.copy());
            var expected=WORKBENCH.item("machine/battery_box/"+id);
            var before=WORKBENCH.transfer(actor,menu,grid);
            WORKBENCH.fixture(WORKBENCH.matchesResult(menu,expected),"actual canonical preview "+id);
            var actual=WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9);
            actor.closeContainer();
            var host = placeEarned(h,actor,id,actual,"MultiTileEntityBatteryBox",WORKBENCH);
            System.out.println(MARKER+" id="+id+" actualTake=1 consumedSolids=9 toolRemainder=0 repeatTake=0 placedSpent=1"
                +" suppliedComponents=true noRuntimeClaim=true result=PASS");
            return host;
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void smallBatteryBox10081LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnOrdinaryHost(h,0), 0);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void largeBatteryBox10091LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnLargeHost(h,0), 0);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void largeBatteryBox10092LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnLargeHost(h,1), 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void smallBatteryBox10083LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnOrdinaryHost(h,2), 2);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void smallBatteryBox10084LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnOrdinaryHost(h,3), 3);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void largeBatteryBox10093LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnLargeHost(h,2), 2);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3300)
    public void largeBatteryBox10094LastSlotNaturalRuntime(GameTestHelper h) {
        naturalRuntime(h, earnLargeHost(h,3), 3);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void smallBatteryBox10085ActualIvCompatibility(GameTestHelper h) {
        actualIvCompatibility(h, earnOrdinaryHost(h,4));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10095ActualIvCompatibility(GameTestHelper h) {
        actualIvCompatibility(h, earnLargeHost(h,4));
    }

    private static final String IV_CELL_FULL = "machine/multiblock_processor/14601";
    private static final long IV_CELL_CAPACITY = 1_024_000_000L;

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void smallBatteryBox10085SuppliedIvCellDrain(GameTestHelper h) {
        suppliedIvCellDrain(h, earnOrdinaryHost(h, 4));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10095SuppliedIvCellDrain(GameTestHelper h) {
        suppliedIvCellDrain(h, earnLargeHost(h, 4));
    }

    private static void suppliedIvCellDrain(GameTestHelper h, BatteryBoxBlockEntity box) {
        var level = h.getLevel();
        var pos = box.getBlockPos();
        var port = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        int id = ((BatteryBoxBlock) box.getBlockState().getBlock()).entry().legacyId();
        long voltage = VOLTAGES[4];
        checkRuntime(port != null && box.inputPerPacket() == voltage && box.energyStored() == 0,
            "FIXTURE_BLOCKED", "actual earned empty IV host and registered item port");
        int lastSlot = port.getSlots() - 1;
        var cell = LARGE_WORKBENCH.item(IV_CELL_FULL);
        var adapter = PortableBatteryItem.of(cell);
        // 单独供应已注册的满载电池身份，而非模拟装罐或凭空写入能量组件。
        checkRuntime(adapter != null, "SOURCE_CELL_BOUNDARY", "actual registered IV cell lacks portable capability");
        checkRuntime(adapter.capacity() == IV_CELL_CAPACITY && adapter.storedFor(cell) == IV_CELL_CAPACITY
            && adapter.canExtract(cell, StarterEnergyTypes.ELECTRICITY, voltage)
            && !adapter.canExtract(cell, StarterEnergyTypes.ELECTRICITY, voltage * 2L)
            && !adapter.canInject(cell, StarterEnergyTypes.ELECTRICITY, voltage)
            && !adapter.canExtract(cell, StarterEnergyTypes.LIGHT, voltage),
            "SOURCE_CELL_BOUNDARY", "registered source-cell extraction-only capacity and window");
        checkRuntime(port.insertItem(lastSlot, cell, true).isEmpty()
            && port.getStackInSlot(lastSlot).isEmpty(), "ADMISSION_BOUNDARY", "simulation no debit");
        checkRuntime(port.insertItem(lastSlot, cell, false).isEmpty()
            && adapter.storedFor(port.getStackInSlot(lastSlot)) == IV_CELL_CAPACITY,
            "ADMISSION_BOUNDARY", "actual supplied cell insertion");
        h.startSequence().thenIdle(SCAN_WINDOW_TICKS).thenExecute(() -> {
            long retained = energy(port, lastSlot);
            long hostEnergy = box.energyStored();
            checkRuntime(hostEnergy > 0 && hostEnergy % voltage == 0
                && retained + hostEnergy == IV_CELL_CAPACITY,
                "DISCHARGE_BOUNDARY", "natural IV drain and exact conservation");
            var preview = port.extractItem(lastSlot, 1, true);
            var recovered = port.extractItem(lastSlot, 1, false);
            checkRuntime(ItemStack.matches(preview, recovered) && adapter.storedFor(recovered) == retained
                && port.extractItem(lastSlot, 1, false).isEmpty(), "RECOVERY_BOUNDARY", "exact recovery once");
            System.out.println(RUNTIME_MARKER + "_IV_SUPPLIED_DRAIN id=" + id + " slot=" + lastSlot
                + " initial=" + IV_CELL_CAPACITY + " cell=" + retained + " box=" + hostEnergy
                + " noInjection=true repeat=0 sourceManufacture=NOT_TESTED result=PASS");
        }).thenSucceed();
    }

    private static void actualIvCompatibility(GameTestHelper h, BatteryBoxBlockEntity box) {
        var level = h.getLevel();
        var pos = box.getBlockPos();
        var port = level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.UP);
        var receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.UP);
        int id = ((BatteryBoxBlock) box.getBlockState().getBlock()).entry().legacyId();
        long voltage = box.inputPerPacket();
        checkRuntime(port != null && receiver != null && voltage == VOLTAGES[4] && box.energyStored() == 0,
            "FIXTURE_BLOCKED","earned IV box with actual registered ports");
        int lastSlot = port.getSlots() - 1;
        var evCell = LARGE_WORKBENCH.item("machine/battery_box/14004");
        var luCell = LARGE_WORKBENCH.item("machine/battery_box/14505");
        var legacyAneutronic = LARGE_WORKBENCH.item("machine/multiblock_processor/14601");
        var evAdapter = PortableBatteryItem.of(evCell);
        checkRuntime(evAdapter != null && evAdapter.acceptsFamily(StarterEnergyTypes.ELECTRICITY)
            && !evAdapter.canInject(evCell,StarterEnergyTypes.ELECTRICITY,voltage)
            && !evAdapter.canExtract(evCell,StarterEnergyTypes.ELECTRICITY,voltage),
            "FIXTURE_BLOCKED","genuine lower EV cell is not IV packet compatible");
        checkRuntime(port.insertItem(lastSlot, luCell, false).getCount() == 1,
            "ADMISSION_BOUNDARY","IV LU cell is wrong EU family");
        // 源版氦-3 电池是一次性可提取的 EU 电池，当前现代机型为非便携实体。
        // 这里只记录真实接口缺口，不伪造其充电、提取或存储数据。
        var fusionAdapter = PortableBatteryItem.of(legacyAneutronic);
        boolean specialRejected = port.insertItem(lastSlot,legacyAneutronic,true).getCount() == 1
            && port.insertItem(lastSlot,legacyAneutronic,false).getCount() == 1;
        checkRuntime(port.getStackInSlot(lastSlot).isEmpty() && port.insertItem(lastSlot,evCell,false).isEmpty(),
            "ADMISSION_BOUNDARY","family-only admission accepts EV cell without IV budget");
        h.startSequence().thenIdle(SCAN_WINDOW_TICKS).thenExecute(() -> {
            var packet = new EnergyPacket(StarterEnergyTypes.ELECTRICITY,voltage,1);
            checkRuntime(receiver.receive(packet,true).acceptedPackets() == 0
                && receiver.receive(packet,false).acceptedPackets() == 0
                && box.energyStored() == 0 && energy(port,lastSlot) == 0,
                "RECEIVE_BOUNDARY","incompatible EV cell cannot mint IV reception budget");
            var recovered = port.extractItem(lastSlot,1,false);
            checkRuntime(ItemStack.matches(evCell,recovered) && port.extractItem(lastSlot,1,false).isEmpty(),
                "RECOVERY_BOUNDARY","same-family wrong voltage returns original cell exactly once");
            System.out.println(RUNTIME_MARKER + "_IV_COMPATIBILITY id=" + id + " slot=" + lastSlot
                + " lowerEvAccepted=true ivInput=0 wrongLuRejected=true specialRegistered=true"
                + " specialAdapter=" + (fusionAdapter != null) + " specialRejected=" + specialRejected
                + " IV_RUNTIME_NOT_PROVEN=true result=PASS");
        }).thenSucceed();
    }

    private static final class RuntimeLedger {
        long paid;
        long lastTick = Long.MIN_VALUE;
        long charged;
        PassiveBatteryBlockEntity sink;
        PassiveBatteryBlockEntity lateral;
    }

    private static void naturalRuntime(GameTestHelper h, BatteryBoxBlockEntity box, int tier) {
        var level = h.getLevel();
        var pos = box.getBlockPos();
        var facing = box.getBlockState().getValue(BlockStateProperties.FACING);
        var itemPort = level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.UP);
        var receive = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.UP);
        var front = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,facing);
        var type = StarterEnergyTypes.ELECTRICITY;
        long voltage = VOLTAGES[tier];
        int id = ((BatteryBoxBlock) box.getBlockState().getBlock()).entry().legacyId();
        checkRuntime(itemPort != null && receive != null && front != null && box.energyStored() == 0,
            "FIXTURE_BLOCKED", "fresh physically earned box and registered ports");
        int lastSlot = itemPort.getSlots() - 1;
        var cellBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/battery_box/" + (14001 + tier)));
        checkRuntime(cellBlock instanceof PassiveBatteryBlock,"FIXTURE_BLOCKED","registered same-tier cell");
        var sourcePos = h.absolutePos(new BlockPos(6,1,5));
        var source = placePassive(h,sourcePos,cellBlock);
        var sourcePort = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,sourcePos,Direction.DOWN);
        checkRuntime(source != null && sourcePort != null && source.energyStored() == 0,
            "FIXTURE_BLOCKED","genuine empty passive cell");
        var initialOffer = new EnergyPacket(type,voltage,INITIAL_CELL_PACKETS);
        checkRuntime(sourcePort.receive(initialOffer,true).acceptedPackets() == INITIAL_CELL_PACKETS
            && source.energyStored() == 0,"FIXTURE_BLOCKED","source simulation no debit");
        var paid = sourcePort.receive(initialOffer,false);
        long initialEnergy = voltage * INITIAL_CELL_PACKETS;
        checkRuntime(paid.acceptedPackets() == INITIAL_CELL_PACKETS && source.energyStored() == initialEnergy,
            "FIXTURE_BLOCKED","actual passive cell charge");
        var drops = cellBlock.getDrops(level.getBlockState(sourcePos),level,sourcePos,source);
        checkRuntime(drops.size() == 1,"FIXTURE_BLOCKED","real cell drop");
        var cell = drops.getFirst();
        level.setBlockAndUpdate(sourcePos,Blocks.AIR.defaultBlockState());
        var portable = PortableBatteryItem.of(cell);
        checkRuntime(portable != null && portable.storedFor(cell) == initialEnergy
            && portable.canInject(cell,type,voltage) && portable.canExtract(cell,type,voltage),
            "FIXTURE_BLOCKED","actual paid portable cell retains charge");
        var foreign = LARGE_WORKBENCH.item("machine/battery_box/14500");
        checkRuntime(itemPort.insertItem(lastSlot,foreign,true).getCount() == 1
            && itemPort.insertItem(lastSlot,foreign,false).getCount() == 1
            && itemPort.insertItem(lastSlot+1,cell,false).getCount() == 1
            && itemPort.getStackInSlot(lastSlot).isEmpty(),
            "ADMISSION_BOUNDARY","wrong family and out-of-range rejected");
        checkRuntime(itemPort.insertItem(lastSlot,cell,true).isEmpty()
            && itemPort.getStackInSlot(lastSlot).isEmpty(),"ADMISSION_BOUNDARY","simulation no inventory debit");
        checkRuntime(itemPort.insertItem(lastSlot,cell,false).isEmpty()
            && portable.storedFor(itemPort.getStackInSlot(lastSlot)) == initialEnergy,
            "ADMISSION_BOUNDARY","real last-slot cell insertion");
        for (int i=0;i<lastSlot;i++) checkRuntime(itemPort.getStackInSlot(i).isEmpty(),
            "ADMISSION_BOUNDARY","only the last slot is populated");
        var ledger = new RuntimeLedger();
        ledger.paid = initialEnergy;
        h.startSequence().thenIdle(SCAN_WINDOW_TICKS).thenExecute(() -> {
            long cellEnergy = energy(itemPort,lastSlot);
            checkRuntime(cellEnergy == 0 && box.energyStored() == initialEnergy,
                "DISCHARGE_BOUNDARY","natural low-band scan transferred exact stored cell energy");
            var packet = new EnergyPacket(type,voltage,2);
            checkRuntime(front.receive(packet,false).acceptedPackets() == 0
                && receive.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,voltage,1),false).acceptedPackets() == 0
                && receive.receive(packet,true).acceptedPackets() == 2
                && box.energyStored() == initialEnergy,
                "RECEIVE_BOUNDARY","wrong face/family and simulation no debit");
            System.out.println(RUNTIME_MARKER + "_LOW id=" + id + " slot=" + lastSlot
                + " initialPaid=" + initialEnergy + " cell=" + cellEnergy + " box=" + box.energyStored()
                + " simulationDebit=0 wrongFace=0 wrongFamily=0 result=PASS");
        }).thenWaitUntil(() -> {
            long tick = level.getGameTime();
            if (tick != ledger.lastTick) {
                ledger.lastTick = tick;
                long before = box.energyStored();
                var received = receive.receive(new EnergyPacket(type,voltage,2),false);
                checkRuntime(received.acceptedPackets() == 2 && !received.overcharged()
                    && box.energyStored() - before == voltage*2,
                    "RECEIVE_BOUNDARY","two lawful paid packets per natural tick");
                ledger.paid += voltage * 2;
            }
            ledger.charged = energy(itemPort,lastSlot);
            checkRuntime(box.energyStored() + ledger.charged == ledger.paid,
                "CONSERVATION_BOUNDARY","cell plus buffer equals external paid energy");
            if (ledger.charged == 0) throw new GameTestAssertException("waiting for natural high-band charge");
        }).thenExecute(() -> {
            checkRuntime(ledger.charged > 0 && ledger.charged % voltage == 0,
                "CHARGE_BOUNDARY","actual high-band last-slot charge");
            var frontPos = pos.relative(facing);
            // 顶面点击放置时，电池箱正面朝下；仅移除本测试放置的石头支撑。
            if (facing == Direction.DOWN) {
                checkRuntime(level.getBlockState(frontPos).is(Blocks.STONE),
                    "FIXTURE_BLOCKED","original physical placement support");
                level.setBlockAndUpdate(frontPos,Blocks.AIR.defaultBlockState());
            }
            Direction lateralFace = facing.getAxis().isVertical() ? Direction.EAST : facing.getClockWise();
            ledger.sink = placePassive(h,frontPos,cellBlock);
            ledger.lateral = placePassive(h,pos.relative(lateralFace),cellBlock);
            checkRuntime(ledger.sink.energyStored() == 0 && ledger.lateral.energyStored() == 0,
                "FIXTURE_BLOCKED","empty front and lateral receivers");
            System.out.println(RUNTIME_MARKER + "_HIGH id=" + id + " paid=" + ledger.paid
                + " cell=" + ledger.charged + " box=" + box.energyStored() + " result=PASS");
        }).thenIdle(SCAN_WINDOW_TICKS).thenExecute(() -> {
            long cellEnergy = energy(itemPort,lastSlot);
            long emitted = ledger.sink.energyStored();
            checkRuntime(emitted > 0 && ledger.lateral.energyStored() == 0
                && emitted == box.totalEmittedUnits() && box.energyStored() + cellEnergy + emitted == ledger.paid,
                "EMISSION_BOUNDARY","front-only natural emission and exact paid energy conservation");
            var simulated = itemPort.extractItem(lastSlot,1,true);
            checkRuntime(energy(itemPort,lastSlot) == cellEnergy && !simulated.isEmpty(),
                "RECOVERY_BOUNDARY","simulated extraction no debit");
            var recovered = itemPort.extractItem(lastSlot,1,false);
            checkRuntime(ItemStack.matches(recovered,simulated) && portable.storedFor(recovered) == cellEnergy
                && itemPort.getStackInSlot(lastSlot).isEmpty() && itemPort.extractItem(lastSlot,1,false).isEmpty(),
                "RECOVERY_BOUNDARY","exact cell recovery once");
            System.out.println(RUNTIME_MARKER + "_SUMMARY id=" + id + " slot=" + lastSlot + " paid=" + ledger.paid
                + " recovery=" + cellEnergy + " box=" + box.energyStored() + " front=" + emitted
                + " lateral=0 repeat=0 result=PASS");
        }).thenSucceed();
    }

    private static PassiveBatteryBlockEntity placePassive(GameTestHelper h, BlockPos pos,
                                                            net.minecraft.world.level.block.Block block) {
        var level = h.getLevel();
        checkRuntime(level.getBlockState(pos).isAir(),"FIXTURE_BLOCKED","clear passive cell position");
        level.setBlockAndUpdate(pos,block.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
        checkRuntime(level.getBlockEntity(pos) instanceof PassiveBatteryBlockEntity,
            "FIXTURE_BLOCKED","real passive cell entity");
        return (PassiveBatteryBlockEntity) level.getBlockEntity(pos);
    }

    private static long energy(IItemHandler port,int slot) {
        var cell = port.getStackInSlot(slot);
        var portable = PortableBatteryItem.of(cell);
        checkRuntime(portable != null,"RECOVERY_BOUNDARY","expected genuine cell remains");
        return portable.storedFor(cell);
    }

    private static void checkRuntime(boolean condition,String result,String detail) {
        if (!condition) {
            System.out.println(RUNTIME_MARKER + "_SUMMARY result=" + result + " detail=" + detail);
            throw new GameTestAssertException(result + ": " + detail);
        }
    }

    private static BatteryBoxBlockEntity placeEarned(GameTestHelper h, ServerPlayer actor, int id,
            ItemStack actual, String legacyClass, B03AcquisitionWorkbenchTestSupport bench) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
        bench.fixture(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),
            "clear actual placement support "+id);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,actual);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        bench.fixture(actual.getItem() instanceof BlockItem block&&actual.getCount()==1
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,actual,hit)).consumesAction()
            &&actual.isEmpty()&&actor.getMainHandItem().isEmpty(),"real earned stack placement spent1 to0");
        var state=level.getBlockState(pos);
        bench.fixture(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(
            ResourceLocation.parse("gt6modern:machine/battery_box/"+id))
            &&state.getBlock() instanceof BatteryBoxBlock box&&box.entry().legacyId()==id
            &&box.entry().legacyClass().equals(legacyClass)
            &&level.getBlockEntity(pos) instanceof BatteryBoxBlockEntity,"exact actual registered Battery Box");
        return (BatteryBoxBlockEntity) level.getBlockEntity(pos);
    }
}
