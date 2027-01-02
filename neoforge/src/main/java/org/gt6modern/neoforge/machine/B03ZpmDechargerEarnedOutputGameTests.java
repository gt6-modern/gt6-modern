// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Actual paid decharger placement to independent calibrated receiver; ZPM charge is supplied. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ZpmDechargerEarnedOutputGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_ZPM_DECHARGER_EARNED_OUTPUT";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final long RATED = 131_072;
    private static final long ZPM_CAPACITY = 2_000_000_000_000L;
    private static final Direction SOURCE_FRONT = Direction.EAST;
    private static final Direction RECEIVER_INPUT = Direction.WEST;

    private record Receiver(Gt6EnergyHandler port, BasicProcessingMachineRuntime processing,
                            EnergyConverterBlockEntity transformer) {
        long stored() {
            return processing != null ? processing.energyBuffer().storedUnits() : transformer.storageEnergy();
        }

        long capacity() {
            return processing != null ? processing.energyBuffer().capacity() : transformer.storageCapacity();
        }

        long emitted() {
            return transformer != null ? transformer.totalEmittedUnits() : 0;
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public void earnedQuantumDechargerToActualMatterFabricator(GameTestHelper h) {
        observe(h, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public void earnedElectricDechargerToActualTransformer(GameTestHelper h) {
        observe(h, false);
    }

    private static void observe(GameTestHelper h, boolean quantum) {
        int id = quantum ? 11170 : 11171;
        var type = quantum ? StarterEnergyTypes.QUANTUM : StarterEnergyTypes.ELECTRICITY;
        var wrong = quantum ? StarterEnergyTypes.ELECTRICITY : StarterEnergyTypes.QUANTUM;
        var actor = B04FilterTestSupport.player(h, at(h, 1, 1, 1));
        var sourcePos = at(h, 4, 3, 3);
        var targetPos = sourcePos.east();
        var calibrationPos = at(h, 4, 3, 1);
        try {
            var earned = acquire(h, actor, id);
            actor.closeContainer();
            var calibration = receiver(h, actor, calibrationPos, quantum);
            var target = receiver(h, actor, targetPos, quantum);
            clear(h, sourcePos);
            place(h, actor, sourcePos, earned, targetPos, Direction.WEST, 90);
            var actual = h.getLevel().getBlockEntity(sourcePos);
            require(actual instanceof BatteryBoxBlockEntity, "actual earned source storage host");
            var source = (BatteryBoxBlockEntity) actual;
            require(source.getBlockState().getValue(BlockStateProperties.FACING) == SOURCE_FRONT
                && source.inputPerPacket() == RATED && source.outputPerPacket() == RATED
                && source.energyStored() == 0 && source.totalEmittedUnits() == 0, "earned facing and rated source");
            var inventory = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.UP);
            require(inventory != null && inventory.getSlots() == 1, "actual ZPM-only inventory");
            var supplied = WORKBENCH.item("machine/battery_box/14999");
            supplied.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(RATED, ZPM_CAPACITY));
            var cell = PortableBatteryItem.of(supplied);
            require(cell != null && cell.storedFor(supplied) == RATED
                && cell.canExtract(supplied, StarterEnergyTypes.QUANTUM, RATED), "supplied charged ZPM");
            var offer = packet(type);
            long[] expected = {0};
            long[] started = {0};
            h.startSequence().thenIdle(3).thenExecute(() -> {
                require(calibration.stored() == 0 && target.stored() == 0
                    && calibration.capacity() == target.capacity(), "independent empty receiver controls");
                require(calibration.port().acceptsEnergyType(type) && target.port().acceptsEnergyType(type)
                    && !calibration.port().acceptsEnergyType(wrong), "actual receiver energy type");
                long simulated = calibration.port().receive(offer, true).acceptedPackets();
                require(simulated > 0 && calibration.stored() == 0, "independent receiver simulation no debit");
                require(target.port().receive(offer, true).acceptedPackets() == simulated
                    && target.stored() == 0, "target receiver matching independent simulation");
                long paid = calibration.port().receive(offer, false).acceptedPackets();
                expected[0] = Math.multiplyExact(paid, offer.absoluteSize());
                require(simulated == paid && expected[0] <= RATED && calibration.stored() == expected[0]
                    && target.stored() == 0, "actual independent paid receiver credit");
                System.out.println(MARKER + "_CALIBRATION id=" + id + " acceptedPackets=" + paid
                    + " credited=" + expected[0] + " receiverCapacity=" + calibration.capacity());
                require(inventory.insertItem(0, supplied.copy(), true).isEmpty()
                    && inventory.getStackInSlot(0).isEmpty(), "actual item admission simulation");
                require(inventory.insertItem(0, supplied, false).isEmpty()
                    && storedItem(inventory.getStackInSlot(0)) == RATED, "actual supplied charge moved to earned source");
                started[0] = h.getLevel().getGameTime();
            }).thenWaitUntil(() -> {
                long remaining = storedItem(inventory.getStackInSlot(0));
                long credited = target.stored();
                require(remaining + source.energyStored() + credited == RATED
                    && source.totalEmittedUnits() == credited && target.emitted() == 0,
                    "actual source/item/receiver conservation");
                require(remaining == 0 && credited == expected[0], "awaiting actual calibrated physical output");
            }).thenIdle(25).thenExecute(() -> {
                try {
                    require(calibration.stored() == expected[0] && calibration.emitted() == 0,
                        "independent paid calibration retained, no hidden sink");
                    require(source.energyStored() + target.stored() == RATED
                        && target.stored() == expected[0] && source.totalEmittedUnits() == expected[0]
                        && target.emitted() == 0, "no repeat or unpaid credit");
                    var spent = inventory.extractItem(0, 1, false);
                    require(storedItem(spent) == 0 && inventory.extractItem(0, 1, false).isEmpty(),
                        "actual depleted supplied item returned");
                    System.out.println(MARKER + "_SUMMARY id=" + id + " sourcePaid=9 suppliedCharge=" + RATED
                        + " itemDebit=" + RATED + " sourceBuffer=" + source.energyStored()
                        + " emitted=" + source.totalEmittedUnits() + " credited=" + target.stored()
                        + " calibrationCredit=" + expected[0] + " ticks=" + (h.getLevel().getGameTime() - started[0])
                        + " noRepeat=true result=PASS");
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static long storedItem(ItemStack stack) {
        var cell = PortableBatteryItem.of(stack);
        require(cell != null, "actual ZPM item retained");
        return cell.storedFor(stack);
    }

    private static ItemStack acquire(GameTestHelper h, ServerPlayer actor, int id) {
        int processor = id == 11170 ? 30502 : 30504;
        var menu = WORKBENCH.open(h, actor);
        var expected = WORKBENCH.item("machine/crystal_charger/" + id);
        var grid = List.of(component(processor), component(30306), component(processor), component(30306),
            WORKBENCH.typed("osmiridium", "casing_machine_dense"), component(30306),
            component(12106), component(30306), component(12106));
        var before = WORKBENCH.transfer(actor, menu, grid);
        require(WORKBENCH.matchesResult(menu, expected), "actual canonical paid source preview");
        return WORKBENCH.actualPay(actor, menu, before, expected, Map.of(), 9);
    }

    private static ItemStack component(int id) {
        return WORKBENCH.item("standalone_multi_item_technological_" + id);
    }

    private static Receiver receiver(GameTestHelper h, ServerPlayer actor, BlockPos pos, boolean quantum) {
        for (var side : Direction.values()) clear(h, pos.relative(side));
        clear(h, pos);
        if (quantum) {
            h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            place(h, actor, pos, WORKBENCH.item("machine/basic_processing/20415"), pos.below(), Direction.UP, 90);
        } else {
            h.getLevel().setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
            place(h, actor, pos, WORKBENCH.item("machine/energy_converter/10046"), pos.west(), Direction.EAST, 90);
            clear(h, pos.west());
        }
        var actual = h.getLevel().getBlockEntity(pos);
        var port = h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, RECEIVER_INPUT);
        require(port != null, "actual physical receiver intake");
        if (quantum) {
            require(actual instanceof MachineBlockEntity, "actual Matter Fabricator host");
            var machine = (MachineBlockEntity) actual;
            require(machine.basicProcessing() != null
                && machine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST,
                "actual Matter Fabricator rear inlet");
            return new Receiver(port, machine.basicProcessing(), null);
        }
        require(actual instanceof EnergyConverterBlockEntity, "actual ordinary Transformer host");
        var transformer = (EnergyConverterBlockEntity) actual;
        require(transformer.isElectricTransformer() && transformer.inputRecommended() == RATED
            && transformer.transformerAcceptsFrom(RECEIVER_INPUT), "actual rated transformer front intake");
        return new Receiver(port, null, transformer);
    }

    private static EnergyPacket packet(EnergyTypeId type) {
        return type.equals(StarterEnergyTypes.QUANTUM) ? new EnergyPacket(type, 1, RATED)
            : new EnergyPacket(type, RATED, 1);
    }

    private static void place(GameTestHelper h, ServerPlayer actor, BlockPos pos, ItemStack stack,
                              BlockPos support, Direction clicked, float yaw) {
        require(stack.getItem() instanceof BlockItem && stack.getCount() == 1, "one actual block item");
        var block = ((BlockItem) stack.getItem()).getBlock();
        actor.setPos(pos.getCenter().add(0, 0, 2));
        actor.setYRot(yaw);
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var center = Vec3.atCenterOf(support).add(clicked.getStepX() * .5,
            clicked.getStepY() * .5, clicked.getStepZ() * .5);
        require(((BlockItem) stack.getItem()).place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND,
            stack, new BlockHitResult(center, clicked, support, false))).consumesAction()
            && actor.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos).is(block),
            "actual survival placement");
    }

    private static BlockPos at(GameTestHelper h, int x, int y, int z) {
        return h.absolutePos(new BlockPos(x, y, z));
    }

    private static void clear(GameTestHelper h, BlockPos pos) {
        require(h.getLevel().hasChunkAt(pos), "fixture chunk loaded");
        h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new GameTestAssertException(detail);
    }
}
