// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.item.ConstructionFoamSprayState;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeFoamGameTests.*;

@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B04FluidPipeFoamLifecycleGameTests {
    @GameTest(template = TEMPLATE)
    public static void controlledHardeningTicksRespectAgeRandomBoundAndDuplicateTime(GameTestHelper h) {
        var pipe = place(h, 26120, h.absolutePos(new BlockPos(2, 2, 2)));
        var owner = player(h, "foam-tick-owner");
        require(use(h, pipe, owner, can(1132 + 2 * 7)).consumesAction(), "paid owned wet coating");
        var wet = pipe.foam().state();
        var fluid = new FluidStack(Fluids.WATER, 37);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("foam-hardening-fluid"));
        fill(pipe, fluid);
        int[] draws = {0};
        java.util.function.IntUnaryOperator miss = bound -> {
            require(bound == 5900, "hardening must draw exactly one in 5900");
            draws[0]++;
            return 5899;
        };
        // Synchronous controlled platform ticks, not elapsed world ticks.
        for (long time = 1; time <= 99; time++) {
            pipe.foam().tick(time, miss);
            pipe.foam().tick(time, miss);
        }
        require(draws[0] == 0 && pipe.foam().state().equals(wet), "99 distinct ticks cannot draw or harden");
        pipe.foam().tick(100, miss);
        require(draws[0] == 1 && pipe.foam().state().equals(wet), "first eligible draw may miss");
        java.util.function.IntUnaryOperator hit = bound -> {
            require(bound == 5900, "hardening bound must remain 5900");
            draws[0]++;
            return 0;
        };
        pipe.foam().tick(100, hit);
        require(draws[0] == 1 && pipe.foam().state().equals(wet), "duplicate time cannot redraw a miss");
        pipe.foam().tick(101, hit);
        require(draws[0] == 2 && pipe.foam().state().equals(wet.dry()), "zero draw hardens without changing owner or color");
        pipe.foam().tick(102, hit);
        require(draws[0] == 2, "dry foam must not consume more random draws");
        var stored = pipe.fluidHandler(null).getFluidInTank(0);
        require(stored.getAmount() == 37 && FluidStack.isSameFluidSameComponents(fluid, stored), "hardening preserves exact fluid");
        require(Blocks.TORCH.defaultBlockState().canSurvive(h.getLevel(), pipe.getBlockPos().above()), "hardening supplies full-face support");
        require(!pipe.foam().allows(player(h, "foam-tick-other")) && pipe.foam().allows(owner), "hardening activates owner permission");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140)
    public static void naturalHostTicksAgeBarePipeBeforeControlledHardening(GameTestHelper h) {
        var pipe = place(h, 26120, h.absolutePos(new BlockPos(2, 2, 2)));
        var owner = player(h, "foam-aged-owner");
        // No direct serverTick/foam.tick calls during this wait: the registered world ticker ages a bare host.
        h.startSequence().thenIdle(105).thenExecute(() -> {
            require(!pipe.foam().state().foamed(), "naturally ticking bare host stays bare");
            require(use(h, pipe, owner, can(1132)).consumesAction(), "coat already aged host");
            var wet = pipe.foam().state();
            int[] draws = {0};
            // An isolated time avoids the current world's duplicate guard; only the final draw is controlled.
            pipe.foam().tick(Long.MIN_VALUE + 1, bound -> {
                require(bound == 5900, "naturally aged host uses the legacy random bound");
                draws[0]++;
                return 0;
            });
            require(draws[0] == 1 && pipe.foam().state().equals(wet.dry()), "host age, not coating age, makes new foam eligible");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650, batch = "b04_foam_lifecycle")
    public static void physicalChunkReloadPreservesDryOwnerColorFluidAndPartialCan(GameTestHelper h) {
        var level = h.getLevel(); var cache = level.getChunkSource(); var pos = new BlockPos(943304,200,943304);
        var chunk = new ChunkPos(pos);
        require(!level.getForcedChunks().contains(chunk.toLong()), "foam fixture must not own an existing force ticket");
        cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);
        require(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.east(2)),"fresh lifecycle fixture only");
        final boolean[] cleaned = {false};
        Runnable cleanup = () -> {
            if (cleaned[0]) return; cleaned[0]=true;
            cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);
            if (level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity current)
                current.fluidHandler(null).drain(Integer.MAX_VALUE,FluidAction.EXECUTE);
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),3); level.setBlock(pos.east(2),Blocks.AIR.defaultBlockState(),3);
        };
        h.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo i) {}
            @Override public void testPassed(GameTestInfo i, GameTestRunner r) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo i, GameTestRunner r) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo a, GameTestInfo b, GameTestRunner r) { cleanup.run(); }
        });
        var old = place(h,26122,pos); var owner=player(h,"foam-disk-owner");
        require(use(h,old,owner,can(1132+2*15)).consumesAction(),"paid white owned coating");
        var partial=owner.getMainHandItem().copy();
        require(ConstructionFoamSprayState.remaining(partial)==2550,"initial partial charge");
        require(use(h,old,owner,can(1198)).consumesAction(),"paid dry state");
        var fluid=new FluidStack(Fluids.WATER,37);fluid.set(DataComponents.CUSTOM_NAME,Component.literal("foam-disk-fluid"));fill(old,fluid);
        var before=old.foam().state(); var stale=old.fluidHandler(Direction.UP);
        level.setBlock(pos.east(2),Blocks.CHEST.defaultBlockState(),3);
        ((net.minecraft.world.Container)level.getBlockEntity(pos.east(2))).setItem(0,partial);
        level.getBlockEntity(pos.east(2)).setChanged(); cache.save(true);
        h.startSequence().thenWaitUntil(()->require(cache.getChunkNow(chunk.x,chunk.z)==null&&old.isRemoved(),"waiting for physical foam chunk eviction"))
            .thenExecute(()->{
                require(stale.drain(1,FluidAction.EXECUTE).isEmpty(),"old fluid capability stayed closed");
                require(!old.foam().dry()&&!old.foam().remove(owner),"old foam owner stayed closed");
                require(cache.getChunkNow(chunk.x,chunk.z)==null,"stale calls did not reload chunk");
                cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);
                var fresh=(CatalogTransportBlockEntity)level.getBlockEntity(pos);
                require(fresh!=null&&fresh!=old&&fresh.foam().state().equals(before),"disk restored exact owner/color/dry state");
                require(fresh.foam().allows(owner)&&!fresh.foam().allows(player(h,"foam-disk-other")),"disk owner permissions");
                var restored=fresh.fluidHandler(null).getFluidInTank(0);
                require(restored.getAmount()==37&&FluidStack.isSameFluidSameComponents(fluid,restored),"disk fluid identity and amount");
                var restoredCan=((net.minecraft.world.Container)level.getBlockEntity(pos.east(2))).getItem(0);
                require(ConstructionFoamSprayState.remaining(restoredCan)==2550,"disk item charge cannot refill");
                require(use(h,fresh,owner,can(1196)).consumesAction(),"restored owner can remove");
                cleanup.run();
            }).thenSucceed();
    }
    @GameTest(template = TEMPLATE)
    public static void malformedFoamKeepsOpaqueEnvelopeAndAllFluidAcrossFreshOwnerReload(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var old=place(h,26122,pos);var owner=player(h,"foam-opaque-owner");
        fill(old,new FluidStack(Fluids.WATER,31));
        CompoundTag saved=old.saveWithoutMetadata(h.getLevel().registryAccess());
        var opaque=StringTag.valueOf("future foam state must be retained");saved.put(CatalogFluidPipeFoam.KEY,opaque);
        old.loadAdditional(saved,h.getLevel().registryAccess());
        require(!old.foam().readable()&&old.fluidHandler(null).getFluidInTank(0).getAmount()==31,"opaque foam must not discard fluid");
        require(!use(h,old,owner,can(1100)).consumesAction()&&ConstructionFoamSprayState.remaining(owner.getMainHandItem())==2560,"opaque state cannot be overwritten with paid spray");
        var rewritten=old.saveWithoutMetadata(h.getLevel().registryAccess());
        require(opaque.equals(rewritten.get(CatalogFluidPipeFoam.KEY)),"opaque tag round trip");
        var fresh=new CatalogTransportBlockEntity(pos,old.getBlockState());fresh.loadAdditional(rewritten,h.getLevel().registryAccess());
        require(!fresh.foam().readable()&&fresh.fluidHandler(null).getFluidInTank(0).getAmount()==31,"fresh owner retains fluid and unknown foam");
        require(opaque.equals(fresh.saveWithoutMetadata(h.getLevel().registryAccess()).get(CatalogFluidPipeFoam.KEY)),"fresh owner cannot normalize unknown tag");
        h.succeed();
    }
}
