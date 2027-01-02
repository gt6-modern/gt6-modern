// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03BatteryEarnedPlacementTestSupport.TEMPLATE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** 通过真实付费获得的电池，验证自然放电和带电物品的守恒。 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03EarnedBatteryRuntimeGameTests {
    private static final B03BatteryEarnedPlacementTestSupport LEAD_ACID =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.LEAD_ACID);
    private static final B03BatteryEarnedPlacementTestSupport ALKALINE =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.ALKALINE);
    private static final B03BatteryEarnedPlacementTestSupport NICKEL_CADMIUM =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.NICKEL_CADMIUM);
    private static final B03BatteryEarnedPlacementTestSupport LI_CO =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.LITHIUM_COBALT);
    private static final B03BatteryEarnedPlacementTestSupport LI_MN =
        new B03BatteryEarnedPlacementTestSupport(B03BatteryEarnedPlacementTestSupport.Family.LITHIUM_MANGANESE);
    private static final long[] VOLTAGES = {8, 32, 128, 512, 2048};
    private static final int PAID_PACKETS = 8;
    private static final int NATURAL_TICKS = 3;
    private static final int TIMEOUT_TICKS = 300;
    private static final String MARKER = "B03_EARNED_BATTERY_RUNTIME";

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void leadAcid14000EarnedRuntime(GameTestHelper h) { run(h, LEAD_ACID, 0); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void leadAcid14001EarnedRuntime(GameTestHelper h) { run(h, LEAD_ACID, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void leadAcid14002EarnedRuntime(GameTestHelper h) { run(h, LEAD_ACID, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void leadAcid14003EarnedRuntime(GameTestHelper h) { run(h, LEAD_ACID, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void leadAcid14004EarnedRuntime(GameTestHelper h) { run(h, LEAD_ACID, 4); }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void alkaline14010EarnedRuntime(GameTestHelper h) { run(h, ALKALINE, 0); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void alkaline14011EarnedRuntime(GameTestHelper h) { run(h, ALKALINE, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void alkaline14012EarnedRuntime(GameTestHelper h) { run(h, ALKALINE, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void alkaline14013EarnedRuntime(GameTestHelper h) { run(h, ALKALINE, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void alkaline14014EarnedRuntime(GameTestHelper h) { run(h, ALKALINE, 4); }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void nickelCadmium14020EarnedRuntime(GameTestHelper h) { run(h, NICKEL_CADMIUM, 0); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void nickelCadmium14021EarnedRuntime(GameTestHelper h) { run(h, NICKEL_CADMIUM, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void nickelCadmium14022EarnedRuntime(GameTestHelper h) { run(h, NICKEL_CADMIUM, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void nickelCadmium14023EarnedRuntime(GameTestHelper h) { run(h, NICKEL_CADMIUM, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void nickelCadmium14024EarnedRuntime(GameTestHelper h) { run(h, NICKEL_CADMIUM, 4); }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumCobalt14030EarnedRuntime(GameTestHelper h) { run(h, LI_CO, 0); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumCobalt14031EarnedRuntime(GameTestHelper h) { run(h, LI_CO, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumCobalt14032EarnedRuntime(GameTestHelper h) { run(h, LI_CO, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumCobalt14033EarnedRuntime(GameTestHelper h) { run(h, LI_CO, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumCobalt14034EarnedRuntime(GameTestHelper h) { run(h, LI_CO, 4); }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumManganese14040EarnedRuntime(GameTestHelper h) { run(h, LI_MN, 0); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumManganese14041EarnedRuntime(GameTestHelper h) { run(h, LI_MN, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumManganese14042EarnedRuntime(GameTestHelper h) { run(h, LI_MN, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumManganese14043EarnedRuntime(GameTestHelper h) { run(h, LI_MN, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT_TICKS)
    public void lithiumManganese14044EarnedRuntime(GameTestHelper h) { run(h, LI_MN, 4); }

    private static void run(GameTestHelper h, B03BatteryEarnedPlacementTestSupport support, int tier) {
        var source = support.earnPlaced(h, tier);
        var level = h.getLevel();
        var pos = source.getBlockPos();
        var state = level.getBlockState(pos);
        var block = (PassiveBatteryBlock) state.getBlock();
        int id = block.entry().legacyId();
        long voltage = VOLTAGES[tier];
        long paid = voltage * PAID_PACKETS;
        var input = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
        require(input != null && source.energyStored() == 0, "FIXTURE_BLOCKED", "fresh earned real capability");
        require(input.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, voltage, 1), false)
            .acceptedPackets() == 0
            && input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, voltage * 2 + 1, 1), false)
                .acceptedPackets() == 0 && source.energyStored() == 0,
            "INPUT_BOUNDARY", "wrong family/size no debit");
        var offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, voltage, PAID_PACKETS);
        require(input.receive(offer, true).acceptedPackets() == PAID_PACKETS
            && source.energyStored() == 0, "INPUT_BOUNDARY", "simulation no debit");
        require(input.receive(offer, false).acceptedPackets() == PAID_PACKETS
            && source.energyStored() == paid, "INPUT_BOUNDARY", "actual exact packet payment");

        // 支撑石是本测试放置的；接收端是明确供应的同档空电池，不宣称其制造。
        require(state.getValue(BlockStateProperties.FACING) == Direction.DOWN
            && level.getBlockState(pos.below()).is(Blocks.STONE)
            && level.getBlockState(pos.east()).isAir(), "FIXTURE_BLOCKED", "isolated receiver positions");
        var front = emptyReceiver(h, pos.below(), block);
        var lateral = emptyReceiver(h, pos.east(), block);
        System.out.println(MARKER + "_PAID id=" + id + " paid=" + paid + " voltage=" + voltage
            + " packets=" + PAID_PACKETS + " wrongFamily=0 oversize=0 simulatedDebit=0 result=PASS");

        h.startSequence().thenIdle(NATURAL_TICKS).thenExecute(() -> {
            long retained = source.energyStored();
            long emitted = front.energyStored();
            require(retained > 0 && emitted > 0 && emitted % voltage == 0 && lateral.energyStored() == 0
                && retained + emitted == paid, "NATURAL_BOUNDARY", "front-only natural transfer exact conservation");
            var drops = block.getDrops(level.getBlockState(pos), level, pos, source);
            require(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                "PORTABLE_BOUNDARY", "exact actual loot output");
            var drop = drops.getFirst();
            var payload = drop.get(Gt6DataComponents.BATTERY_ENERGY.get());
            var adapter = PortableBatteryItem.of(drop);
            require(payload != null && payload.stored() == retained && payload.capacity() == source.capacity()
                && adapter != null && adapter.storedFor(drop) == retained
                && adapter.canInject(drop, StarterEnergyTypes.ELECTRICITY, voltage)
                && adapter.canExtract(drop, StarterEnergyTypes.ELECTRICITY, voltage)
                && !adapter.canExtract(drop, StarterEnergyTypes.LIGHT, voltage),
                "PORTABLE_BOUNDARY", "preserved real portable charge and family");
            require(level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()) && level.getBlockState(pos).isAir(),
                "FIXTURE_BLOCKED", "remove original after capturing its single real loot output");

            BlockPos newPos = h.absolutePos(new BlockPos(5, 2, 5));
            require(level.getBlockState(newPos).isAir() && level.getBlockState(newPos.below()).isAir(),
                "FIXTURE_BLOCKED", "isolated re-placement");
            level.setBlockAndUpdate(newPos.below(), Blocks.STONE.defaultBlockState());
            var actor = B04FilterTestSupport.player(h, newPos);
            actor.setPos(newPos.getCenter().add(1, 0, 0));
            try {
                actor.setItemInHand(InteractionHand.MAIN_HAND, drop);
                var hit = new BlockHitResult(newPos.below().getCenter().add(0, .5, 0),
                    Direction.UP, newPos.below(), false);
                require(drop.getItem() instanceof BlockItem item
                    && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, drop, hit)).consumesAction()
                    && drop.isEmpty() && actor.getMainHandItem().isEmpty(),
                    "PORTABLE_BOUNDARY", "actual charged drop spent once");
                require(level.getBlockEntity(newPos) instanceof PassiveBatteryBlockEntity restored
                    && level.getBlockState(newPos).is(block) && restored.energyStored() == retained
                    && restored.capacity() == source.capacity() && restored.energyStored() + emitted == paid,
                    "PORTABLE_BOUNDARY", "re-placement exact identity and conserved charge");
            } finally {
                B04FilterTestSupport.closePlayer(actor);
            }
            System.out.println(MARKER + "_SUMMARY id=" + id + " paid=" + paid + " retained=" + retained
                + " front=" + emitted + " lateral=0 recovered=1 rePlacedSpent=1 repeat=0 result=PASS");
        }).thenSucceed();
    }

    private static PassiveBatteryBlockEntity emptyReceiver(GameTestHelper h, BlockPos pos, PassiveBatteryBlock block) {
        var level = h.getLevel();
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        require(level.getBlockEntity(pos) instanceof PassiveBatteryBlockEntity, "FIXTURE_BLOCKED", "registered sink");
        var target = (PassiveBatteryBlockEntity) level.getBlockEntity(pos);
        require(target.energyStored() == 0, "FIXTURE_BLOCKED", "supplied receiver initially empty");
        return target;
    }

    private static void require(boolean condition, String boundary, String detail) {
        if (!condition) {
            System.out.println(MARKER + "_REJECT boundary=" + boundary + " detail=" + detail);
            throw new GameTestAssertException(boundary + ": " + detail);
        }
    }
}
