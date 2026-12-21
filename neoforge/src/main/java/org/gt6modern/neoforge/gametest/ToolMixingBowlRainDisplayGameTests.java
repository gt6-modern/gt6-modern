// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolMixingBowlBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlRainDisplayGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);
    private static final String RAIN_BATCH = "tool_mixing_bowl_rain";
    /** Day time and weather are level-wide; both are restored after the rain batch. */
    private static GameTestWeather.Snapshot savedWeather;

    @BeforeBatch(batch = RAIN_BATCH)
    public static void isolateWeatherBeforeBatch(ServerLevel level) {
        savedWeather = GameTestWeather.capture(level);
    }

    @AfterBatch(batch = RAIN_BATCH)
    public static void restoreWeatherAfterBatch(ServerLevel level) {
        GameTestWeather.restore(level, savedWeather);
        savedWeather = null;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650, skyAccess = true, batch = RAIN_BATCH)
    public void mixingBowlOpenWarmRainAddsSourceScaledWaterOnItsSixHundredTickPhase(GameTestHelper helper) {
        ToolMixingBowlBlockEntity bowl = place(helper);
        helper.getLevel().setWeatherParameters(0, 1000, true, false);
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
            bowl.getBlockPos(), Direction.UP);
        require(handler != null && handler.getFluidInTank(0).isEmpty(), "rain fixture started with fluid");
        helper.succeedWhen(() -> require(handler.getFluidInTank(0).is(Fluids.WATER)
            && handler.getFluidInTank(0).getAmount() > 0,
            "open warm rain did not enter the mixing input on its source cadence"));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    @SuppressWarnings("unchecked")
    public void modelDataPrioritizesOutputFluidThenInputFluidThenLastItem(GameTestHelper helper) {
        ToolMixingBowlBlockEntity bowl = place(helper);
        var saved = bowl.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = new net.minecraft.nbt.CompoundTag();
        data.putInt("version", 1);
        var items = new net.neoforged.neoforge.items.ItemStackHandler(7);
        items.setStackInSlot(6, new ItemStack(Items.COBBLESTONE));
        data.put("items", items.serializeNBT(helper.getLevel().registryAccess()));
        data.put("input_tanks", tanks("minecraft:water", 250, 6));
        data.put("output_tanks", tanks("gt6modern:fish_oil", 125, 2));
        saved.put("gt6modern_mixing_bowl", data);
        bowl.loadWithComponents(saved, helper.getLevel().registryAccess());
        try {
            var field = ToolMixingBowlBlockEntity.class.getField("DISPLAY_FLUID");
            var property = (net.neoforged.neoforge.client.model.data.ModelProperty<java.util.Optional<org.gt6modern.core.fluid.FluidId>>) field.get(null);
            var displayed = bowl.getModelData().get(property);
            require(displayed.isPresent() && displayed.get().equals(org.gt6modern.core.fluid.FluidId.parse("gt6modern:fish_oil")),
                "mixing display did not prioritize output fluid over input fluid and item");
        } catch (ReflectiveOperationException missingDisplayContract) {
            throw new GameTestAssertException("mixing bowl omitted its source display model-data contract");
        }
        helper.succeed();
    }

    private static ToolMixingBowlBlockEntity place(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32706")));
        return (ToolMixingBowlBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(RELATIVE));
    }
    private static net.minecraft.nbt.ListTag tanks(String id, long firstAmount, int count) {
        var result = new net.minecraft.nbt.ListTag();
        for (int index = 0; index < count; index++) {
            var tank = new net.minecraft.nbt.CompoundTag();
            if (index == 0) { tank.putString("fluid_id", id); tank.putLong("amount_mb", firstAmount); }
            result.add(tank);
        }
        return result;
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
