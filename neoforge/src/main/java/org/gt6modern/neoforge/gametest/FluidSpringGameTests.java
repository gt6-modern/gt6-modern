// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.FluidSpringBlockEntity;

/** Real ServerLevel regression for activation and source production. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidSpringGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 800)
    public void uncoveredSourceActivatesAndPlacesExactlyOneSource(GameTestHelper helper) {
        BlockPos source = new BlockPos(3, 1, 3);
        BlockPos above = source.above();
        helper.setBlock(source, Gt6Blocks.FLUID_SPRING.get());
        if (!(helper.getBlockEntity(source) instanceof FluidSpringBlockEntity spring)) {
            throw new GameTestAssertException("Generated spring BlockEntity missing");
        }
        spring.initialize(OverworldFluidSprings.springs().get(5));
        helper.setBlock(above, Blocks.WATER); // liquid cover must keep it inactive
        helper.startSequence()
            .thenIdle(21)
            .thenExecute(() -> {
                if (spring.state().active()) throw new GameTestAssertException("Liquid-covered source activated");
                helper.setBlock(above, Blocks.AIR);
            })
            .thenIdle(21)
            .thenExecute(() -> {
                if (helper.getLevel().getBlockState(helper.absolutePos(above)).isAir()) {
                    FluidSpringBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(source),
                        helper.getLevel().getBlockState(helper.absolutePos(source)), spring, () -> 0);
                }
                if (helper.getLevel().getBlockState(helper.absolutePos(above)).isAir()) {
                    throw new GameTestAssertException("Uncovered active source did not produce fluid");
                }
                // Replace the actual world BE before loading its saved tag: the
                // restored instance, not the stale Java object, receives the tick.
                var saved = spring.savePersistentData(helper.getLevel().registryAccess());
                helper.setBlock(source, Blocks.AIR);
                helper.setBlock(source, Gt6Blocks.FLUID_SPRING.get());
                var restored = (FluidSpringBlockEntity) helper.getBlockEntity(source);
                restored.loadPersistentData(saved, helper.getLevel().registryAccess());
                if (!restored.initialized() || !restored.state().active()) {
                    throw new GameTestAssertException("Active spring state did not survive real NBT load");
                }
                FluidSpringBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(source),
                    helper.getLevel().getBlockState(helper.absolutePos(source)), restored, () -> 0);
                BlockPos north = helper.absolutePos(above.north());
                if (helper.getLevel().getBlockState(north).isAir()) {
                    throw new GameTestAssertException("Second production did not use first NORTH neighbour");
                }
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void solidCoverActivatesAndPersistsEvenWhenProductionFails(GameTestHelper helper) {
        BlockPos source = new BlockPos(2, 1, 2);
        helper.setBlock(source, Gt6Blocks.FLUID_SPRING.get());
        var spring = (FluidSpringBlockEntity) helper.getBlockEntity(source);
        helper.setBlock(source.above(), Blocks.STONE);
        helper.startSequence()
            .thenWaitUntil(() -> {
                if (helper.getLevel().getGameTime() % 20 != 1) {
                    throw new GameTestAssertException("Waiting for activation tick");
                }
            })
            .thenExecute(() -> {
                spring.initialize(OverworldFluidSprings.springs().get(5));
                helper.getLevel().getChunkAt(helper.absolutePos(source)).setUnsaved(false);
                FluidSpringBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(source),
                    helper.getLevel().getBlockState(helper.absolutePos(source)), spring, () -> 0);
                if (!spring.state().active()) throw new GameTestAssertException("Solid cover did not activate source");
                if (!helper.getLevel().getChunkAt(helper.absolutePos(source)).isUnsaved()) {
                    throw new GameTestAssertException("Activation did not mark the containing chunk dirty");
                }
                if (!helper.getLevel().getBlockState(helper.absolutePos(source.above())).is(Blocks.STONE)) {
                    throw new GameTestAssertException("Failed production altered solid stone cover");
                }
                var tag = spring.savePersistentData(helper.getLevel().registryAccess());
                var restored = new FluidSpringBlockEntity(helper.absolutePos(source),
                    helper.getLevel().getBlockState(helper.absolutePos(source)));
                restored.loadPersistentData(tag, helper.getLevel().registryAccess());
                if (!restored.initialized() || !restored.state().active()) {
                    throw new GameTestAssertException("Failed production lost dirty active state");
                }
            })
            .thenSucceed();
    }
}
