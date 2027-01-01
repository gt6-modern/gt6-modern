// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Physically earn and place ordinary nickel-cadmium batteries with supplied filled component cells. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03NickelCadmiumBatteryEarnedPlacementGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_NICKEL_CADMIUM_BATTERY_EARNED";
    private static final B03AcquisitionWorkbenchTestSupport BENCH =
        new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final String[] PATTERNS = {
        "Wx B  P  ", " WxPBP B ", "WxWBCBPBP", "WxWBCBBPB", "WPWBCBBBB"
    };
    private static final int[] CABLES = {28116, 28066, 28366, 28716, 29016};
    private static final long[] VOLTAGES = {8, 32, 128, 512, 2048};
    private static final int WIRECUTTER_WEAR = 400;
    private static final int FIRST_BATTERY_ID = 14020;
    private static final int FILLED_CELL_ID = 20005;
    private static final int CIRCUIT_COMPONENT_BASE = 30300;
    private static final int ANNEALED_COPPER_CABLE = 28416;
    private static final int MV_TIER = 2;
    private static final long CAPACITY_MULTIPLIER = 4000;

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14020EarnedPlacement(GameTestHelper helper) { earned(helper, 0, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14021EarnedPlacement(GameTestHelper helper) { earned(helper, 1, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14022EarnedPlacement(GameTestHelper helper) { earned(helper, MV_TIER, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14023EarnedPlacement(GameTestHelper helper) { earned(helper, 3, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14024EarnedPlacement(GameTestHelper helper) { earned(helper, 4, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void nickelCadmium14022BothAnnealedHigherCircuit(GameTestHelper helper) { earned(helper, MV_TIER, true); }

    private static void earned(GameTestHelper helper, int tier, boolean bothAnnealed) {
        int id = FIRST_BATTERY_ID + tier;
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 1, 1)));
        try {
            var menu = BENCH.open(helper, actor);
            String pattern = PATTERNS[tier];
            var grid = new ArrayList<ItemStack>(9);
            for (char symbol : pattern.toCharArray()) {
                grid.add(switch (symbol) {
                    case 'W' -> BENCH.item("transport/electric_cable/" + (bothAnnealed ? ANNEALED_COPPER_CABLE : CABLES[tier]));
                    case 'P' -> BENCH.typed("battery_alloy", "plate");
                    case 'B' -> BENCH.item("standalone_multi_item_technological_" + FILLED_CELL_ID);
                    case 'C' -> BENCH.item("standalone_multi_item_technological_" + (CIRCUIT_COMPONENT_BASE + tier + (bothAnnealed ? 1 : 0)));
                    case 'x' -> tool(actor, "iron_wirecutter");
                    default -> ItemStack.EMPTY;
                });
            }
            var before = BENCH.transfer(actor, menu, grid);
            var expected = BENCH.item("machine/battery_box/" + id);
            BENCH.fixture(BENCH.matchesResult(menu, expected), "exact paid battery preview " + id);
            int cutter = pattern.indexOf('x');
            int solids = (int) pattern.chars().filter(symbol -> symbol != ' ' && symbol != 'x').count();
            var paid = BENCH.actualPay(actor, menu, before, expected,
                cutter < 0 ? Map.of() : Map.of(cutter, WIRECUTTER_WEAR), solids);
            actor.closeContainer();

            var pos = helper.absolutePos(new BlockPos(3, 2, 3));
            var level = helper.getLevel();
            BENCH.fixture(level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir(),
                "clear actual placement");
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(1, 0, 0));
            actor.setItemInHand(InteractionHand.MAIN_HAND, paid);
            var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
            BENCH.fixture(paid.getItem() instanceof BlockItem item
                && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
                && paid.isEmpty() && actor.getMainHandItem().isEmpty(), "actual earned stack spent on placement");
            var state = level.getBlockState(pos);
            BENCH.fixture(state.getBlock() instanceof PassiveBatteryBlock
                && BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(
                    ResourceLocation.parse("gt6modern:machine/battery_box/" + id))
                && state.getValue(BlockStateProperties.FACING) == Direction.DOWN,
                "exact passive battery physical identity/orientation");
            var placed = level.getBlockEntity(pos);
            BENCH.fixture(placed instanceof PassiveBatteryBlockEntity, "actual placed passive battery BE");
            var battery = (PassiveBatteryBlockEntity) placed;
            BENCH.fixture(battery.energyStored() == 0 && battery.capacity() == VOLTAGES[tier] * CAPACITY_MULTIPLIER,
                "actual newly earned cell empty and source capacity");
            System.out.println(MARKER + "_SUMMARY id=" + id + " actualPaid=1 solids=" + solids
                + " wirecutterWear=" + (cutter < 0 ? 0 : WIRECUTTER_WEAR) + " bothAnnealed=" + bothAnnealed
                + " placedSpent=1 capacity=" + battery.capacity() + " energy=0 repeat=0 result=PASS");
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }
}
