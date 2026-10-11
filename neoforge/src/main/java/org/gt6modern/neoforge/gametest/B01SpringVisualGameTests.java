// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.FluidSpringBlock;
import org.gt6modern.neoforge.worldgen.FluidSpringBlockEntity;

/** Real ServerLevel regression for the derived spring visual blockstate. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B01SpringVisualGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String TAG_KEY = "gt6modern_fluid_spring";

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void springVisualAndActivationLifecycle(GameTestHelper helper) {
        List<FluidSpringDefinition> definitions = new ArrayList<>(OverworldFluidSprings.springs());
        definitions.add(NetherLavaSprings.LAVA);
        BlockPos localPos = new BlockPos(3, 1, 3);
        BlockPos absolute = helper.absolutePos(localPos);

        List<FluidSpringBlock.Visual> expectedVisuals = List.of(
            FluidSpringBlock.Visual.LIQUID_EXTRA_HEAVY_OIL,
            FluidSpringBlock.Visual.LIQUID_HEAVY_OIL,
            FluidSpringBlock.Visual.LIQUID_MEDIUM_OIL,
            FluidSpringBlock.Visual.LIQUID_LIGHT_OIL,
            FluidSpringBlock.Visual.GAS_NATURAL_GAS,
            FluidSpringBlock.Visual.WATERGEOTHERMAL,
            FluidSpringBlock.Visual.LAVA,
            FluidSpringBlock.Visual.LAVA);

        for (int index = 0; index < definitions.size(); index++) {
            FluidSpringDefinition definition = definitions.get(index);
            FluidSpringBlock.Visual expected = expectedVisuals.get(index);
            helper.setBlock(localPos, Blocks.AIR);
            helper.setBlock(localPos.above(), Blocks.WATER);
            helper.setBlock(localPos, Gt6Blocks.FLUID_SPRING.get());
            if (!(helper.getBlockEntity(localPos) instanceof FluidSpringBlockEntity spring)) {
                throw new GameTestAssertException("Generated spring BlockEntity missing for " + definition.springId());
            }

            spring.initialize(definition);
            helper.assertTrue(spring.initialized(), "spring not initialized for " + definition.springId());
            helper.assertTrue(!spring.state().active(), "spring unexpectedly active for " + definition.springId());
            helper.assertTrue(
                spring.state().snapshot().payloadMb() == definition.springFluidAmountMb(),
                "payload not canonical after init for " + definition.springId());
            assertVisual(helper, localPos, spring, expected);

            // stale/uninitialized blockstate must be repaired by the server tick.
            helper.getLevel().setBlock(absolute,
                helper.getLevel().getBlockState(absolute).setValue(
                    FluidSpringBlock.VISUAL, FluidSpringBlock.Visual.UNINITIALIZED),
                Block.UPDATE_CLIENTS);
            var beforeTick = helper.getLevel().getBlockEntity(absolute);
            var snapshotBeforeTick = spring.state().snapshot();
            FluidSpringBlockEntity.serverTick(helper.getLevel(), absolute,
                helper.getLevel().getBlockState(absolute), spring, () -> 1);
            helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == beforeTick,
                "serverTick replaced the BlockEntity for " + definition.springId());
            assertVisual(helper, localPos, spring, expected);
            helper.assertTrue(spring.state().snapshot().equals(snapshotBeforeTick),
                "state snapshot mutated by serverTick for " + definition.springId());

            // save the identity/render payload, mark active in-tag, reload into same BE.
            CompoundTag saved = spring.savePersistentData(helper.getLevel().registryAccess());
            saved.getCompound(TAG_KEY).putBoolean("active", true);
            spring.loadPersistentData(saved, helper.getLevel().registryAccess());
            helper.assertTrue(spring.state().active(), "reload lost active flag for " + definition.springId());
            helper.assertTrue(
                spring.state().snapshot().payloadMb() == definition.springFluidAmountMb(),
                "reload mutated payload for " + definition.springId());
            assertVisual(helper, localPos, spring, expected);

            // recreate BE from world and load saved tag.
            helper.setBlock(localPos, Blocks.AIR);
            helper.setBlock(localPos, Gt6Blocks.FLUID_SPRING.get());
            if (!(helper.getBlockEntity(localPos) instanceof FluidSpringBlockEntity recreated)) {
                throw new GameTestAssertException("Recreated spring BlockEntity missing for " + definition.springId());
            }
            recreated.loadPersistentData(saved, helper.getLevel().registryAccess());
            helper.assertTrue(recreated.state().snapshot().equals(spring.state().snapshot()),
                "recreated snapshot mismatch for " + definition.springId());
            assertVisual(helper, localPos, recreated, expected);

            // force uninitialized, onLoad must repair in place.
            helper.getLevel().setBlock(absolute,
                helper.getLevel().getBlockState(absolute).setValue(
                    FluidSpringBlock.VISUAL, FluidSpringBlock.Visual.UNINITIALIZED),
                Block.UPDATE_CLIENTS);
            var beforeLoad = helper.getLevel().getBlockEntity(absolute);
            recreated.onLoad();
            helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == beforeLoad,
                "onLoad replaced the BlockEntity for " + definition.springId());
            assertVisual(helper, localPos, recreated, expected);
        }

        // fresh spring forced to LAVA with a roll that must never be called.
        helper.setBlock(localPos, Blocks.AIR);
        helper.setBlock(localPos.above(), Blocks.WATER);
        helper.setBlock(localPos, Gt6Blocks.FLUID_SPRING.get());
        if (!(helper.getBlockEntity(localPos) instanceof FluidSpringBlockEntity fresh)) {
            throw new GameTestAssertException("Fresh spring BlockEntity missing");
        }
        helper.getLevel().setBlock(absolute,
            helper.getLevel().getBlockState(absolute).setValue(
                FluidSpringBlock.VISUAL, FluidSpringBlock.Visual.LAVA),
            Block.UPDATE_CLIENTS);
        var beforeFresh = helper.getLevel().getBlockEntity(absolute);
        FluidSpringBlockEntity.serverTick(helper.getLevel(), absolute,
            helper.getLevel().getBlockState(absolute), fresh, () -> {
                throw new GameTestAssertException("roll invoked on uninitialized spring");
            });
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == beforeFresh,
            "serverTick replaced the fresh BlockEntity");
        assertVisual(helper, localPos, fresh, FluidSpringBlock.Visual.UNINITIALIZED);
        helper.assertTrue(!fresh.initialized(), "fresh spring unexpectedly initialized");

        helper.succeed();
    }

    private static void assertVisual(GameTestHelper helper, BlockPos localPos,
                                     FluidSpringBlockEntity spring, FluidSpringBlock.Visual expected) {
        BlockPos absolute = helper.absolutePos(localPos);
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == spring,
            "BlockEntity instance changed at " + localPos);
        var actual = helper.getLevel().getBlockState(absolute).getValue(FluidSpringBlock.VISUAL);
        helper.assertTrue(actual == expected, "visual mismatch, expected " + expected + " got " + actual);
    }
}
