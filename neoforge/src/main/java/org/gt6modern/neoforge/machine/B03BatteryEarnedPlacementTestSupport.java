// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Shared actual paid workbench-to-placement fixture; family contracts remain explicit. */
final class B03BatteryEarnedPlacementTestSupport {
    static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final int MV_TIER = 2;
    private static final String[] ORDINARY_PATTERNS = {
        "Wx B  P  ", " WxPBP B ", "WxWBCBPBP", "WxWBCBBPB", "WPWBCBBBB"
    };
    private static final String[] ADVANCED_PATTERNS = {
        "Wx BC P  ", "CWxPBP B ", "WxWBCBPBP", "WxWBCBBPB", "WPWBCBBBB"
    };
    private static final int[] CABLES = {28116, 28066, 28366, 28716, 29016};
    private static final long[] VOLTAGES = {8, 32, 128, 512, 2048};
    private static final int WIRECUTTER_WEAR = 400;
    private static final int CIRCUIT_COMPONENT_BASE = 30300;
    private static final int ANNEALED_COPPER_CABLE = 28416;

    enum Family {
        LEAD_ACID("B03_LEAD_ACID_BATTERY_EARNED", 14000, 20001, 2000, false),
        ALKALINE("B03_ALKALINE_BATTERY_EARNED", 14010, 20003, 4000, false),
        NICKEL_CADMIUM("B03_NICKEL_CADMIUM_BATTERY_EARNED", 14020, 20005, 4000, false),
        LITHIUM_COBALT("B03_LITHIUM_COBALT_BATTERY_EARNED", 14030, 20007, 64000, true),
        LITHIUM_MANGANESE("B03_LITHIUM_MANGANESE_BATTERY_EARNED", 14040, 20009, 128000, true);

        private final String marker;
        private final int firstId;
        private final int filledCellId;
        private final long capacityMultiplier;
        private final boolean advanced;

        Family(String marker, int firstId, int filledCellId, long capacityMultiplier, boolean advanced) {
            this.marker = marker;
            this.firstId = firstId;
            this.filledCellId = filledCellId;
            this.capacityMultiplier = capacityMultiplier;
            this.advanced = advanced;
        }
    }

    private final Family family;
    private final B03AcquisitionWorkbenchTestSupport bench;

    B03BatteryEarnedPlacementTestSupport(Family family) {
        this.family = family;
        this.bench = new B03AcquisitionWorkbenchTestSupport(family.marker);
    }

    void earned(GameTestHelper helper, int tier, boolean bothAnnealed) {
        String pattern = (family.advanced ? ADVANCED_PATTERNS : ORDINARY_PATTERNS)[tier];
        earned(helper, tier, bothAnnealed, pattern);
    }

    void earnedShiftedUlv(GameTestHelper helper) {
        if (!family.advanced) {
            throw new IllegalArgumentException("Shifted advanced ULV test requires advanced family");
        }
        earned(helper, 0, false, " Wx BC P ");
    }

    private void earned(GameTestHelper helper, int tier, boolean bothAnnealed, String pattern) {
        earnPlaced(helper, tier, bothAnnealed, pattern);
        helper.succeed();
    }

    PassiveBatteryBlockEntity earnPlaced(GameTestHelper helper, int tier) {
        return earnPlaced(helper, tier, false, (family.advanced ? ADVANCED_PATTERNS : ORDINARY_PATTERNS)[tier]);
    }

    private PassiveBatteryBlockEntity earnPlaced(GameTestHelper helper, int tier, boolean bothAnnealed,
            String pattern) {
        int id = family.firstId + tier;
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 1, 1)));
        try {
            var menu = bench.open(helper, actor);
            var grid = new ArrayList<ItemStack>(9);
            for (char symbol : pattern.toCharArray()) {
                grid.add(switch (symbol) {
                    case 'W' -> bench.item("transport/electric_cable/" + (bothAnnealed ? ANNEALED_COPPER_CABLE : CABLES[tier]));
                    case 'P' -> bench.typed("battery_alloy", "plate");
                    case 'B' -> bench.item("standalone_multi_item_technological_" + family.filledCellId);
                    case 'C' -> bench.item("standalone_multi_item_technological_" + (CIRCUIT_COMPONENT_BASE + tier + (family.advanced ? 2 : 0) + (bothAnnealed ? 1 : 0)));
                    case 'x' -> tool(actor, "iron_wirecutter");
                    default -> ItemStack.EMPTY;
                });
            }
            var before = bench.transfer(actor, menu, grid);
            var expected = bench.item("machine/battery_box/" + id);
            bench.fixture(bench.matchesResult(menu, expected), "exact paid battery preview " + id);
            int cutter = pattern.indexOf('x');
            int solids = (int) pattern.chars().filter(symbol -> symbol != ' ' && symbol != 'x').count();
            var paid = bench.actualPay(actor, menu, before, expected,
                cutter < 0 ? Map.of() : Map.of(cutter, WIRECUTTER_WEAR), solids);
            actor.closeContainer();

            var pos = helper.absolutePos(new BlockPos(3, 2, 3));
            var level = helper.getLevel();
            bench.fixture(level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir(),
                "clear actual placement");
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(1, 0, 0));
            actor.setItemInHand(InteractionHand.MAIN_HAND, paid);
            var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
            bench.fixture(paid.getItem() instanceof BlockItem item
                && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
                && paid.isEmpty() && actor.getMainHandItem().isEmpty(), "actual earned stack spent on placement");
            var state = level.getBlockState(pos);
            bench.fixture(state.getBlock() instanceof PassiveBatteryBlock
                && BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(
                    ResourceLocation.parse("gt6modern:machine/battery_box/" + id))
                && state.getValue(BlockStateProperties.FACING) == Direction.DOWN,
                "exact passive battery physical identity/orientation");
            var placed = level.getBlockEntity(pos);
            bench.fixture(placed instanceof PassiveBatteryBlockEntity, "actual placed passive battery BE");
            var battery = (PassiveBatteryBlockEntity) placed;
            bench.fixture(battery.energyStored() == 0 && battery.capacity() == VOLTAGES[tier] * family.capacityMultiplier,
                "actual newly earned cell empty and source capacity");
            System.out.println(family.marker + "_SUMMARY id=" + id + " actualPaid=1 solids=" + solids
                + " wirecutterWear=" + (cutter < 0 ? 0 : WIRECUTTER_WEAR) + " bothAnnealed=" + bothAnnealed
                + " placedSpent=1 capacity=" + battery.capacity() + " energy=0 repeat=0 result=PASS");
            return battery;
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }
}
