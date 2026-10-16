// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.amount;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Real survival interactions and physical save/unload. Embedded players are not TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04VentCoverLifecycleGameTests {
    private B04VentCoverLifecycleGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_vent")
    public static void b04vent_paid1022_host_tools_no_generic_invert_and_exact_crowbar(GameTestHelper h) {
        Fixture f = new Fixture(h); int index = 0;
        for (String id : List.of(BRONZE, CATALOG, MACHINE)) {
            var pos = f.origin.offset(index++ * 4, 0, 0); f.set(pos, state(id)); var owner = f.level.getBlockEntity(pos);
            installVent(f.actor, owner, Direction.EAST, cover(1022));
            var installed = attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).orElseThrow();
            for (String action : List.of("screwdriver", "softhammer", "wrench")) {
                var tool = tool(action); var before = tool.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool);
                var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(.5, 0, 0), Direction.EAST, pos, false);
                require(SideAttachmentInteractions.useItemOn(tool, f.level, pos, f.actor, hit) == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,
                    "Vent forwards " + action + " to existing host route");
                require(ItemStack.matches(before, tool) && attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).orElseThrow().equals(installed),
                    "forwarding itself never invents a cover mode or tool fee");
                use(f.actor, pos, Direction.EAST); f.actor.closeContainer();
                require(attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).orElseThrow().equals(installed),
                    "actual host tool route must not flip generic Vent inversion");
            }
            f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, pos, Direction.EAST); f.actor.closeContainer(); f.actor.setShiftKeyDown(false);
            require(attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).orElseThrow().equals(installed), "no free empty-hand generic invert");
            var shortTool = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 99); var before = shortTool.copy();
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, shortTool); use(f.actor, pos, Direction.EAST);
            require(ItemStack.matches(before, f.actor.getMainHandItem()) && attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isPresent(), "insufficient10000 work leaves payment and cover intact");
            var crowbar = tool("crowbar"); before = crowbar.copy(); int owned = B04PumpCoverLifecycleGameTests.owned(f.actor, cover(1022));
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar); use(f.actor, pos, Direction.EAST);
            assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
            require(attachments(owner).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isEmpty()
                && B04PumpCoverLifecycleGameTests.owned(f.actor, cover(1022)) == owned + 1, "return exactly one paid1022");
            before = f.actor.getMainHandItem().copy(); use(f.actor, pos, Direction.EAST); f.actor.closeContainer();
            require(ItemStack.matches(before, f.actor.getMainHandItem()) && B04PumpCoverLifecycleGameTests.owned(f.actor, cover(1022)) == owned + 1, "repeated remove has no second refund or payment");
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_vent")
    public static void b04vent_rejected_hosts_and_second_player_preserve_paid_identity(GameTestHelper h) {
        Fixture f = new Fixture(h); int index = 0;
        for (String id : List.of("gt6modern:machine/fluid_tank/32067", "gt6modern:machine/boiler_tank/1202", "gt6modern:machine/storage_item/8201", "gt6modern:brass_item_pipe")) {
            var pos = f.origin.offset(index++ * 4, 0, 0); f.set(pos, state(id)); var owner = f.level.getBlockEntity(pos);
            require(owner != null && !VentCoverHosts.supports(owner), "finite domain rejects non-basic/non-fluid host " + id);
            f.actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1.5)); var supplied = cover(1022); f.actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
            use(f.actor, pos, Direction.EAST); f.actor.closeContainer();
            require(supplied.getCount() == 1, "unsupported host does not take paid cover " + id);
        }
        var owner = f.machine(f.origin.south(4), MACHINE); installVent(f.actor, owner, Direction.EAST, cover(1022));
        var second = player(f.level, owner.getBlockPos()); cleanup(h, () -> close(second));
        second.setItemInHand(InteractionHand.MAIN_HAND, cover(1022)); use(second, owner.getBlockPos(), Direction.EAST); second.closeContainer();
        require(second.getMainHandItem().getCount() == 1, "second occupied-side install cannot charge");
        var installed = attachments(owner).savePersistent();
        for (boolean spectator : new boolean[] {true, false}) {
            second.setGameMode(spectator ? GameType.SPECTATOR : GameType.SURVIVAL);
            if (!spectator) second.setPos(owner.getBlockPos().getX() + 30, owner.getBlockPos().getY(), owner.getBlockPos().getZ());
            var crowbar = tool("crowbar"); var before = crowbar.copy(); second.setItemInHand(InteractionHand.MAIN_HAND, crowbar);
            use(second, owner.getBlockPos(), Direction.EAST); second.closeContainer();
            require(ItemStack.matches(before, second.getMainHandItem()) && attachments(owner).savePersistent().equals(installed), "denied actor leaves paid cover/tool unchanged");
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1900, batch = "b04_vent_unload")
    public static void b04vent_actual_disk_eviction_current_owner_and_natural_resume(GameTestHelper h) {
        var level = h.getLevel(); var f = new NativeFixture(h, level, new BlockPos(994008, level.getMaxBuildHeight() - 12, 994008));
        var owner = f.place(f.base, BRONZE); installVent(f.actor, owner, Direction.EAST, cover(1022)); installStop(f.actor, owner, Direction.UP);
        var ready = new Readiness(List.of(owner)); Probe[] p = new Probe[1]; CompoundTag[] paid = new CompoundTag[1];
        BlockEntity[] fresh = new BlockEntity[1]; Readiness[] reload = new Readiness[1]; Runnable[] stopped = new Runnable[1];
        var oldChunk = level.getChunkSource().getChunkNow(f.chunk.x, f.chunk.z);
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> {
            boolean[] opened = {false}; int[] expected = {0};
            p[0] = new Probe(h, 361, tick -> {
                if (!opened[0]) { signal(level, owner, Direction.UP, true); opened[0] = true; }
                if (tick % 360 == 330) expected[0] = tank(owner).getTankCapacity(0);
            }, tick -> require(amount(tank(owner)) == expected[0], "first source is actual environment, never seeded"));
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(amount(tank(owner)) == 900, "original environmental Bronze gas");
            signal(level, owner, Direction.UP, false); long before = ticks(owner);
            stopped[0] = () -> require(ticks(owner) > before && attachments(owner).hostState().stopped(), "fresh natural stop before persistence");
        }).thenWaitUntil(() -> stopped[0].run()).thenExecute(() -> {
            require(tank(owner).drain(123, IFluidHandler.FluidAction.EXECUTE).getAmount() == 123, "controlled withdrawal of collected gas");
            paid[0] = attachments(owner).savePersistent(); level.save(null, true, false);
            level.getChunkSource().removeRegionTicket(f.ticket, f.chunk, 2, f.chunk);
        }).thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(f.chunk.x, f.chunk.z) == null && owner.isRemoved(), "physical owner chunk evicted"))
          .thenExecuteFor(20, () -> {
            require(!VentCoverHosts.current(level, owner) && VentCoverHosts.fill(owner, null, gas("air", 123)) == 0, "stale owner cannot accept environment");
            require(!VentCoverRuntime.collectableAir(level, f.base.east()) && level.getChunkSource().getChunkNow(f.chunk.x, f.chunk.z) == null
                && !level.getForcedChunks().contains(f.chunk.toLong()), "loaded-only environment check never force-loads");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(f.ticket, f.chunk, 2, f.chunk); level.getChunk(f.chunk.x, f.chunk.z); fresh[0] = level.getBlockEntity(f.base);
            require(fresh[0] != null && fresh[0] != owner && level.getChunkSource().getChunkNow(f.chunk.x, f.chunk.z) != oldChunk, "disk reload constructs new physical owner");
            reload[0] = new Readiness(List.of(fresh[0]));
        }).thenWaitUntil(() -> reload[0].visible()).thenExecute(() -> reload[0].drainEntityIo()).thenWaitUntil(() -> reload[0].ticked()).thenExecute(() -> {
            require(attachments(fresh[0]).savePersistent().equals(paid[0]) && amount(tank(fresh[0])) == 777, "original cover/controller and environmental gas persist exactly"); assertGas(tank(fresh[0]), "air");
            owner.clearRemoved(); require(!VentCoverHosts.current(level, owner) && VentCoverHosts.fill(owner, null, gas("air", 123)) == 0, "clearing removed does not steal new ownership"); owner.setRemoved();
            boolean[] opened = {false}; int[] expected = {777};
            p[0] = new Probe(h, 361, tick -> {
                if (!opened[0]) { signal(level, fresh[0], Direction.UP, true); opened[0] = true; }
                if (tick % 360 == 330) expected[0] = 900;
            }, tick -> require(amount(tank(fresh[0])) == expected[0], "new owner resumes only at global phase, no catch-up"));
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }
}
