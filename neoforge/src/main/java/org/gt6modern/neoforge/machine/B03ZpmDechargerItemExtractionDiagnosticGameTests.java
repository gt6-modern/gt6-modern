// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Pinned ZPM item charge is a supplied fixture; only actual decharger extraction and no-sink storage are measured. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ZpmDechargerItemExtractionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_ZPM_DECHARGER_ITEM_EXTRACTION";
    private static final long CAPACITY = 2_000_000_000_000L;
    private static final long RATED = 131_072;
    private static final long INITIAL = 4 * RATED;

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void zpmQuantumDechargerActualItemExtraction(GameTestHelper helper) { observe(helper, 11170); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void zpmElectricDechargerActualItemExtraction(GameTestHelper helper) { observe(helper, 11171); }

    private static void observe(GameTestHelper helper, int id) {
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1,1,1)));
        try {
            var controlPos = helper.absolutePos(new BlockPos(1,2,1));
            var sourcePos = helper.absolutePos(new BlockPos(4,2,1));
            place(helper, actor, controlPos, "machine/crystal_charger/10136");
            place(helper, actor, sourcePos, "machine/crystal_charger/" + id);
            var known = helper.getLevel().getBlockEntity(controlPos);
            var actual = helper.getLevel().getBlockEntity(sourcePos);
            require(known instanceof BatteryBoxBlockEntity, "existing real charger positive route");
            var control = (BatteryBoxBlockEntity) known;
            require(control.itemHandler(Direction.EAST).getSlots() == 4, "existing charger slot control");
            require(actual != null, "physical source host exists");
            if (!(actual instanceof BatteryBoxBlockEntity box)) {
                helper.startSequence().thenIdle(2).thenExecute(() -> {
                    System.out.println(MARKER + "_SUMMARY id=" + id + " actualBE=" + actual.getClass().getSimpleName()
                        + " dedicatedRoute=false itemExtractionTested=false result=HOST_ROUTE_RED");
                    B04FilterTestSupport.closePlayer(actor);
                    helper.fail("actual ZPM decharger missing dedicated storage route");
                }).thenSucceed();
                return;
            }
            var stack = item("machine/battery_box/14999");
            stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(INITIAL, CAPACITY));
            var item = PortableBatteryItem.of(stack);
            require(item != null && item.acceptsFamily(StarterEnergyTypes.QUANTUM)
                && item.storedFor(stack) == INITIAL && !item.canInject(stack, StarterEnergyTypes.QUANTUM, RATED)
                && item.canExtract(stack, StarterEnergyTypes.QUANTUM, RATED), "supplied exact ZPM item state");
            var initial = stack.copy();
            var inventory = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.EAST);
            var input = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, sourcePos, Direction.EAST);
            require(inventory != null && inventory.getSlots() == 1 && box.inputPerPacket() == RATED
                && box.outputPerPacket() == RATED && box.energyStored() == 0, "one exact source slot and empty buffer");
            require(input != null && input.acceptsEnergyType(StarterEnergyTypes.QUANTUM), "actual QU host input identity");
            require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, sourcePos.below(), Direction.UP) == null,
                "physical no-output-sink");
            var pulse = new EnergyPacket(StarterEnergyTypes.QUANTUM, 1, 16);
            long[] starting = {0};
            helper.startSequence().thenIdle(2).thenExecute(() -> {
                require(inventory.insertItem(0, initial.copy(), true).isEmpty()
                    && inventory.getStackInSlot(0).isEmpty(), "actual simulation unchanged");
                for (var unrelated : List.of(item("machine/battery_box/14021"), item("machine/battery_box/14501"))) {
                    require(!inventory.insertItem(0, unrelated, false).isEmpty()
                        && inventory.getStackInSlot(0).isEmpty(), "only ZPM admitted");
                }
                require(inventory.insertItem(0, stack, false).isEmpty()
                    && PortableBatteryItem.of(inventory.getStackInSlot(0)).storedFor(inventory.getStackInSlot(0)) == INITIAL,
                    "actual charged supplied item moved to slot");
                starting[0] = helper.getLevel().getGameTime();
            }).thenWaitUntil(() -> {
                long remaining = PortableBatteryItem.of(inventory.getStackInSlot(0)).storedFor(inventory.getStackInSlot(0));
                require(remaining + box.energyStored() == INITIAL && box.totalEmittedUnits() == 0,
                    "actual item plus local no-sink buffer conservation");
                require(remaining == 0 && box.energyStored() == INITIAL, "awaiting actual natural ZPM extraction");
            }).thenIdle(2).thenExecute(() -> {
                try {
                    var before = box.energyStored();
                    require(input.receive(pulse, true).acceptedPackets() == 0
                        && input.receive(pulse, false).acceptedPackets() == 0
                        && box.energyStored() == before, "ZPM cannot grant charging budget");
                    var actualItem = inventory.extractItem(0,1,false);
                    require(PortableBatteryItem.of(actualItem).storedFor(actualItem) == 0
                        && inventory.extractItem(0,1,false).isEmpty() && before == INITIAL
                        && box.totalEmittedUnits() == 0, "actual spent ZPM returned, energy conserved and no free payout");
                    System.out.println(MARKER + "_SUMMARY id=" + id + " actualItemDebit=" + INITIAL
                        + " actualBuffer=" + before + " naturalTicks=" + (helper.getLevel().getGameTime() - starting[0])
                        + " externalQUDebit=0 outputEmitted=0 suppliedChargedZpm=true result=PASS");
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static ItemStack item(String path) {
        var key = ResourceLocation.parse("gt6modern:" + path);
        return new ItemStack(BuiltInRegistries.ITEM.get(key));
    }

    private static void place(GameTestHelper helper, ServerPlayer actor, BlockPos pos, String path) {
        var actual = item(path);
        require(actual.getItem() instanceof BlockItem && !actual.isEmpty(), "exact supplied item " + path);
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, actual);
        var hit = new BlockHitResult(pos.below().getCenter().add(0,.5,0), Direction.UP, pos.below(), false);
        require(((BlockItem) actual.getItem()).place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,actual,hit)).consumesAction()
            && actor.getMainHandItem().isEmpty(), "actual survival source placement");
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new GameTestAssertException(detail);
    }
}
