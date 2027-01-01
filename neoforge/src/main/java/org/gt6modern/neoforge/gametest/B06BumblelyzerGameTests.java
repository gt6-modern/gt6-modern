// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.block.BumblelyzerBlock;
import org.gt6modern.neoforge.block.BumblelyzerBlockEntity;
import org.gt6modern.neoforge.block.BumblelyzerMenu;
import org.gt6modern.neoforge.block.BumblelyzerVisualState;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * B06 real-ServerLevel regression for the Bumblelyzer visual state channel (D222).
 * The dedicated {@code b06} template namespace keeps this fixture selectable with
 * {@code -Dneoforge.enabledGameTestNamespaces=b06}; a full GameTest run must pass
 * {@code gt6modern,b06} so this fixture is not filtered out.
 */
@GameTestHolder("b06")
@PrefixGameTestTemplate(false)
public final class B06BumblelyzerGameTests {
    private static final String TEMPLATE = "bumblelyzer_state_arena";
    private static final BlockPos LOCAL_POS = new BlockPos(3, 1, 3);
    private static final EnergyTypeId ELECTRICITY =
        EnergyTypeId.parse("gt6modern:electricity");

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void visualStateSyncsThroughRealServerLevel(GameTestHelper helper) {
        BumblelyzerBlockEntity analyzer = place(helper);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        helper.assertTrue(state(helper, absolute) == BumblelyzerVisualState.IDLE,
            "a newly placed Bumblelyzer must start idle");

        charge(analyzer, 32);
        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.RUNNING,
            "energized idle machine switches to overlay_running through the level");

        fillScanningInputs(analyzer);
        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "a started run switches to overlay_active through the level");

        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "powered progress stays active");
        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "the powered tick that drains the buffer stays active");
        helper.assertTrue(analyzer.energyBuffer().storedUnits() == 0,
            "two tier-1 ticks consume the single packet");
        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.IDLE,
            "an unpowered active run falls back to the static overlay");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void completionAndStandbyUpdateTheBlockStateThroughTheLevel(GameTestHelper helper) {
        BumblelyzerBlockEntity analyzer = place(helper);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        fillScanningInputs(analyzer);
        charge(analyzer, 1024);

        tick(helper, absolute, analyzer); // accept the run
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "accepting a run shows overlay_active");
        for (int tick = 0; tick < 63; tick++) {
            tick(helper, absolute, analyzer);
        }
        helper.assertTrue(analyzer.inventory().getStackInSlot(BumblelyzerMenu.SLOT_OUTPUT)
            .isEmpty(), "the run must not complete before its 64th powered tick");
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "the 63rd powered tick stays active");

        tick(helper, absolute, analyzer); // completing tick
        helper.assertTrue(!analyzer.inventory().getStackInSlot(BumblelyzerMenu.SLOT_OUTPUT)
            .isEmpty(), "the completing tick publishes the scanned bee");
        helper.assertTrue(analyzer.energyBuffer().storedUnits() == 0,
            "the completed run consumed exactly 64 * 16 units");
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.ACTIVE,
            "the completing tick remains overlay_active like legacy doActive");

        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.IDLE,
            "the following empty-buffer idle tick falls back to the static overlay");

        charge(analyzer, 32);
        tick(helper, absolute, analyzer);
        assertVisual(helper, absolute, analyzer, BumblelyzerVisualState.RUNNING,
            "energized standby after completion shows overlay_running");
        helper.succeed();
    }

    private static BumblelyzerBlockEntity place(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLELYZERS.get(0).get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumblelyzerBlockEntity analyzer)) {
            throw new GameTestAssertException("Bumblelyzer BlockEntity missing");
        }
        return analyzer;
    }

    private static void tick(GameTestHelper helper, BlockPos absolute,
        BumblelyzerBlockEntity analyzer) {
        BumblelyzerBlockEntity.serverTick(helper.getLevel(), absolute,
            helper.getLevel().getBlockState(absolute), analyzer);
    }

    private static BumblelyzerVisualState state(GameTestHelper helper, BlockPos absolute) {
        var blockState = helper.getLevel().getBlockState(absolute);
        if (!blockState.hasProperty(BumblelyzerBlock.VISUAL_STATE)) {
            throw new GameTestAssertException("Bumblelyzer is missing machine_state");
        }
        return blockState.getValue(BumblelyzerBlock.VISUAL_STATE);
    }

    private static void assertVisual(GameTestHelper helper, BlockPos absolute,
        BumblelyzerBlockEntity analyzer, BumblelyzerVisualState expected, String message) {
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == analyzer,
            "visual blockstate sync replaced the BlockEntity");
        BumblelyzerVisualState actual = state(helper, absolute);
        helper.assertTrue(actual == expected,
            message + " (expected " + expected + ", got " + actual + ")");
    }

    private static void fillScanningInputs(BumblelyzerBlockEntity analyzer) {
        analyzer.inventory().setStackInSlot(BumblelyzerMenu.SLOT_BEE, bee(false));
        analyzer.inventory().setStackInSlot(BumblelyzerMenu.SLOT_PLATE, plate());
        analyzer.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
    }

    private static ItemStack bee(boolean scanned) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(),
            BumbleSpeciesCatalog.all().get(0).id());
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        return stack;
    }

    private static ItemStack plate() {
        Item item = Gt6Items.catalogFormItems().get(ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "form_plate_tiny")).get();
        ItemStack stack = new ItemStack(item);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:paper");
        return stack;
    }

    private static void charge(BumblelyzerBlockEntity analyzer, long units) {
        analyzer.energyBuffer().receive(new EnergyPacket(ELECTRICITY,
            analyzer.maximumInputUnits(), units / analyzer.maximumInputUnits()), false);
    }
}
