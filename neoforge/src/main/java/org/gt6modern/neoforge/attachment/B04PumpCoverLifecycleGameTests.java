// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.*;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Paid survival actions; embedded server-player listeners do not claim a real TCP client test. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PumpCoverLifecycleGameTests {
    private static final String TEMPLATE=B04PumpCoverAcquisitionGameTests.TEMPLATE;
    private B04PumpCoverLifecycleGameTests() { }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_ten_tiers_pipe_tools_cost_once_and_paid_item_returns_once(GameTestHelper helper) {
        Fixture f=new Fixture(helper);f.set(f.origin,state(PIPE));var owner=f.level.getBlockEntity(f.origin);
        var component=((SideAttachmentHost)owner).attachments();
        for(var tier:PUMPS) {
            installPump(f.actor,owner,Direction.WEST,craftPump(f.actor,f.table(),tier),tier.meta());
            var screwdriver=tool("screwdriver");var before=screwdriver.copy();
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,screwdriver);use(f.actor,f.origin,Direction.WEST);
            require(!outward(owner,Direction.WEST),"pipe is import-only after valid tool click");
            assertWork(before,screwdriver,"screwdriver",1000);
            var crowbar=tool("crowbar");var initial=crowbar.copy();int prior=owned(f.actor,pump(tier.meta()));
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,crowbar);use(f.actor,f.origin,Direction.WEST);
            require(component.attachment(AttachmentDirections.attachmentSide(Direction.WEST)).isEmpty(),"paid removal");
            require(owned(f.actor,pump(tier.meta()))==prior+1,"return exactly one paid Pump");
            assertWork(initial,crowbar,"crowbar",10000);
            use(f.actor,f.origin,Direction.WEST);
            require(owned(f.actor,pump(tier.meta()))==prior+1,"repeated notification must not return another cover");
            assertWork(initial,crowbar,"crowbar",10000);
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_two_players_spectator_distance_and_exhausted_tools_preserve_payment(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var host=f.machine(f.origin,"gt6modern:machine/basic_processing/20351");
        var second=player(f.level,f.origin);cleanup(helper,()->close(second));
        installPump(f.actor,host,Direction.WEST,pump(12020),12020);
        second.setItemInHand(InteractionHand.MAIN_HAND,pump(12021));use(second,f.origin,Direction.WEST);
        require(second.getMainHandItem().is(pump(12021).getItem()) && second.getMainHandItem().getCount()==1,"second install never consumes item");
        require(outward(host,Direction.WEST),"second item does not reconfigure first Pump");
        var exhausted=tool("screwdriver");var state=ToolItemStateAdapter.read(exhausted).orElseThrow();
        ToolItemStateAdapter.write(exhausted,new ToolItemState(1,state.primaryMaterialId(),state.secondaryMaterialId(),
            100_000,99_991,0,0,0,"default"));var original=exhausted.copy();
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,exhausted);use(f.actor,f.origin,Direction.WEST);
        require(ItemStack.matches(original,exhausted)&&outward(host,Direction.WEST),"insufficient durability rejects state/payment together");
        for(boolean spectator:new boolean[]{true,false}) {
            var tool=tool("crowbar");var before=tool.copy();second.setItemInHand(InteractionHand.MAIN_HAND,tool);
            second.setGameMode(spectator?GameType.SPECTATOR:GameType.SURVIVAL);
            if(!spectator)second.setPos(f.origin.getX()+30,f.origin.getY(),f.origin.getZ());
            use(second,f.origin,Direction.WEST);
            require(ItemStack.matches(before,tool)&&outward(host,Direction.WEST),"denied interaction must retain paid cover/tool");
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_ordinary_direction_and_paid_stack_round_trip_then_reinstall_default(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var owner=f.machine(f.origin,"gt6modern:machine/basic_processing/20351");
        installPump(f.actor,owner,Direction.WEST,pump(12022),12022);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool("screwdriver"));use(f.actor,f.origin,Direction.WEST);
        require(!outward(owner,Direction.WEST),"ordinary IN configured");
        var before=owner.attachments().savePersistent();
        var saved=owner.saveWithoutMetadata(f.level.registryAccess());
        f.level.removeBlockEntity(f.origin);
        var replacement=new org.gt6modern.neoforge.machine.MachineBlockEntity(f.origin,owner.getBlockState());
        replacement.loadWithComponents(saved,f.level.registryAccess());f.level.setBlockEntity(replacement);
        require(replacement.attachments().savePersistent().equals(before)&&!outward(replacement,Direction.WEST),"same-JVM codec roundtrip preserves paid identity/direction");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool("crowbar"));use(f.actor,f.origin,Direction.WEST);
        ItemStack returned=ItemStack.EMPTY;
        for(int i=0;i<f.actor.getInventory().getContainerSize();i++) {
            var stack=f.actor.getInventory().getItem(i);
            if(stack.is(pump(12022).getItem())) {returned=stack.split(1);break;}
        }
        require(!returned.isEmpty(),"actual returned item");installPump(f.actor,replacement,Direction.WEST,returned,12022);
        require(outward(replacement,Direction.WEST),"reinstall ordinary default OUT rather than old IN configuration");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_old_drawer_hopper_bookshelf_nbt_uses_paid_recovery_only(GameTestHelper helper) {
        for (String id : java.util.List.of(DRAWER, "gt6modern:machine/storage_item/8201",
                "gt6modern:machine/storage_item/7000226")) {
            try (Fixture f = new Fixture(helper)) {
                var original = f.machine(f.origin, id);
                Direction face = original.hopper() != null ? Direction.UP : original.bookshelf() != null
                    ? original.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
                    : Direction.EAST;
                // Genuine previous side+id save format, decoded by the real MachineBlockEntity loader.
                var saved = original.saveWithoutMetadata(f.level.registryAccess());
                var oldCover = new net.minecraft.nbt.CompoundTag();
                oldCover.putString("side", AttachmentDirections.attachmentSide(face).serializedName());
                oldCover.putString("id", "gt6modern:cover_pump_12020");
                var oldCovers = new net.minecraft.nbt.ListTag(); oldCovers.add(oldCover);
                saved.getCompound("gt6modern_machine").put("covers", oldCovers);
                f.level.removeBlockEntity(f.origin);
                var restored = ((net.minecraft.world.level.block.EntityBlock) original.getBlockState().getBlock())
                    .newBlockEntity(f.origin, original.getBlockState());
                require(restored instanceof org.gt6modern.neoforge.machine.MachineBlockEntity, "registered historical host factory " + id);
                var host = (org.gt6modern.neoforge.machine.MachineBlockEntity) restored;
                host.loadWithComponents(saved, f.level.registryAccess()); f.level.setBlockEntity(host);
                var side = AttachmentDirections.attachmentSide(face);
                require(!PumpCoverHosts.supports(host) && host.attachments().attachment(side).isPresent(),
                    "old Pump remains recovery-only on " + id);
                f.actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(f.origin).add(0, 0, 1.5));
                var screwdriver = tool("screwdriver"); var before = screwdriver.copy();
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, screwdriver); use(f.actor, f.origin, face);
                require(outward(host, face) && ItemStack.matches(before, f.actor.getMainHandItem()),
                    "unsupported old Pump screwdriver must not pay/configure or enter book slot");
                var shortTool = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 99);
                before = shortTool.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, shortTool);
                use(f.actor, f.origin, face);
                require(host.attachments().attachment(side).isPresent() && ItemStack.matches(before, f.actor.getMainHandItem())
                    && owned(f.actor, pump(12020)) == 0, "old Pump insufficient crowbar retains paid identity " + id);
                var exactTool = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 100);
                before = exactTool.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, exactTool);
                use(f.actor, f.origin, face); assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
                require(host.attachments().attachment(side).isEmpty() && owned(f.actor, pump(12020)) == 1,
                    "old Pump full payment returns exactly one " + id);
                use(f.actor, f.origin, face);
                require(owned(f.actor, pump(12020)) == 1, "old Pump repeated notification returns nothing");
                var newPump = pump(12021); f.actor.setItemInHand(InteractionHand.MAIN_HAND, newPump);
                use(f.actor, f.origin, face); f.actor.closeContainer();
                require(newPump.getCount() == 1 && host.attachments().attachment(side).isEmpty(),
                    "recovery must not expand unsupported new installation");
            }
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_old_chest_inactive_nbt_checks_full_crowbar_payment_before_refund(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var original = f.machine(f.origin, "gt6modern:machine/storage_item/500178");
            var saved = original.saveWithoutMetadata(f.level.registryAccess());
            var old = new net.minecraft.nbt.CompoundTag(); old.putString("side", "east");
            old.putString("id", "gt6modern:cover_pump_12020");
            var covers = new net.minecraft.nbt.ListTag(); covers.add(old);
            saved.getCompound("gt6modern_machine").put("covers", covers);
            f.level.removeBlockEntity(f.origin);
            var host = new org.gt6modern.neoforge.machine.MachineBlockEntity(f.origin, original.getBlockState());
            host.loadWithComponents(saved, f.level.registryAccess()); f.level.setBlockEntity(host);
            require(host.isMaterialChest() && !PumpCoverHosts.supports(host)
                && host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.EAST).isEmpty(),
                "old Chest Pump must load inactive, not into public cover policy");
            var pending = host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").copy();
            require(!pending.isEmpty(), "inactive old paid Pump preserved by true save codec");
            f.actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(f.origin).add(0, 0, 1.5));
            var shortTool = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 99); var before = shortTool.copy();
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, shortTool); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
            require(ItemStack.matches(before, f.actor.getMainHandItem()) && owned(f.actor, pump(12020)) == 0
                && pending.equals(host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers")),
                "Chest insufficient tool must not mutate inactive paid cover or refund");
            var exactTool = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 100); before = exactTool.copy();
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, exactTool); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
            assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
            require(owned(f.actor, pump(12020)) == 1, "Chest returns exactly one old paid Pump");
            use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
            require(owned(f.actor, pump(12020)) == 1, "Chest repeated recovery returns no duplicate");
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=220,batch="b04_pump")
    public static void b04pump_six_real_faces_keep_independent_phase_budgets(GameTestHelper helper) {
        Fixture f = new Fixture(helper); f.set(f.origin, state(PIPE));
        var host = f.level.getBlockEntity(f.origin);
        for (Direction side : Direction.values()) {
            f.set(f.origin.relative(side), state(DRUM));
            installPump(f.actor, host, side, pump(12020), 12020);
        }
        Probe[] p = new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            boolean[] seeded = {false}; int[] remaining = {751};
            p[0] = new Probe(helper, 61, tick -> {
                if (!seeded[0]) {
                    for (Direction side : Direction.values()) require(fluid(f.level, f.origin.relative(side), side.getOpposite())
                        .fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 751),
                            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 751, "six actual source fills");
                    seeded[0] = true;
                }
                if (Math.floorMod(tick, 20) == 5) remaining[0] -= Math.min(250, remaining[0]);
            }, tick -> {
                for (Direction side : Direction.values()) require(amount(fluid(f.level, f.origin.relative(side), side.getOpposite())) == remaining[0],
                    "same global phase and separate 250 allowance on " + side);
                // All six installed Pump faces prohibit public output, so original routing cannot hide a budget mistake.
                require(amount(fluid(f.level, f.origin, Direction.UP)) == (751 - remaining[0]) * 6, "six-face exact conservation");
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_pump")
    public static void b04pump_real_break_and_explosion_replay_refund_once(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            f.set(f.origin, state(PIPE)); var host = f.level.getBlockEntity(f.origin);
            installPump(f.actor, host, Direction.WEST, pump(12020), 12020);
            f.level.destroyBlock(f.origin, true); f.level.destroyBlock(f.origin, true);
            require(droppedPump(f.level, f.origin, 12020) == 1, "ordinary repeated break returns one paid Pump");
        }
        try (Fixture f = new Fixture(helper)) {
            f.set(f.origin, state(PIPE)); var host = f.level.getBlockEntity(f.origin);
            installPump(f.actor, host, Direction.WEST, pump(12029), 12029);
            var before = host.getBlockState(); var center = net.minecraft.world.phys.Vec3.atCenterOf(f.origin);
            var explosion = new net.minecraft.world.level.Explosion(f.level, null, center.x, center.y, center.z, 1, false,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
            before.onExplosionHit(f.level, f.origin, explosion, (stack, where) -> {});
            require(f.level.isEmptyBlock(f.origin) && droppedPump(f.level, f.origin, 12029) == 1, "actual pipe explosion returns one paid Pump");
            before.getBlock().onBlockExploded(before, f.level, f.origin, explosion); f.level.destroyBlock(f.origin, true);
            require(droppedPump(f.level, f.origin, 12029) == 1, "explosion replay cannot duplicate paid Pump");
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1300,batch="b04_pump_unload")
    public static void b04pump_physical_chunk_eviction_invalidates_owned_session_and_resumes_at_phase(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new net.minecraft.core.BlockPos(960130, 200, 960130);
        var chunk = new net.minecraft.world.level.ChunkPos(base);
        var ticket = net.minecraft.server.level.TicketType.create("b04_pump_native_eviction",
            java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        level.setBlockAndUpdate(base, state(PIPE)); level.setBlockAndUpdate(base.west(), state(DRUM));
        var actor = player(level, base); var owner = (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) level.getBlockEntity(base);
        installPump(actor, owner, Direction.WEST, pump(12020), 12020);
        actor.setItemInHand(InteractionHand.MAIN_HAND, item("gt6modern:standalone_multi_item_technological_1025")); use(actor, base, Direction.UP);
        var payload = new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 750);
        payload.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("saved Pump eviction"));
        require(fluid(level, base.west(), Direction.EAST).fill(payload,
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 750, "eviction source seed");
        var held = owner.pumpSource(Direction.DOWN); require(held != null, "real owned pipe session");
        cleanup(helper, () -> {
            held.close(); close(actor); level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
            for (var pos : java.util.List.of(base, base.west(), base.east(), base.above())) {
                level.removeBlockEntity(pos); level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        });
        net.minecraft.nbt.CompoundTag[] covers = new net.minecraft.nbt.CompoundTag[1]; Probe[] p = new Probe[1];
        long initialFlow = owner.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time");
        var reloaded = new org.gt6modern.neoforge.transport.CatalogTransportBlockEntity[1]; long[] loadedFlow = new long[1];
        helper.startSequence().thenExecute(() -> level.getChunkSource().save(true)).thenWaitUntil(() -> {
            var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(loaded != null && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && loaded.getBlockEntity(base) == owner && level.isPositionEntityTicking(base),
                "waiting initial owner and entity visibility");
        }).thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
            require(level.areEntitiesLoaded(chunk.toLong()) && level.getBlockEntity(base) == owner && owner.attachments().hostState().stopped()
                && owner.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time") != initialFlow,
                "waiting actual ordinary stopped pipe tick before eviction");
        }).thenExecute(() -> {
            covers[0] = owner.attachments().savePersistent(); level.getChunkSource().save(true);
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        }).thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && owner.isRemoved(), "waiting actual Pump owner eviction"))
          .thenExecuteFor(20, () -> {
              requireClosedPumpSource(held, payload);
              require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale Pump source must not load its chunk");
          }).thenExecute(() -> {
              level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
              reloaded[0] = (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) level.getBlockEntity(base);
              require(reloaded[0] != null && reloaded[0] != owner, "capture actual fresh reloaded owner");
              loadedFlow[0] = reloaded[0].saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time");
              level.getChunkSource().save(true);
          }).thenWaitUntil(() -> {
              var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
              require(loaded != null && loaded.getBlockEntity(base) == reloaded[0] && !reloaded[0].isRemoved()
                  && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                  && level.isPositionEntityTicking(base),
                  "waiting actual reloaded owner and entity visibility");
          }).thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
              require(level.areEntitiesLoaded(chunk.toLong()) && level.getBlockEntity(base) == reloaded[0] && reloaded[0].attachments().hostState().stopped()
                  && reloaded[0].saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time") != loadedFlow[0],
                  "waiting fresh owner's first natural stopped pipe tick after reload");
          }).thenExecute(() -> {
              var fresh = (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) level.getBlockEntity(base);
              require(fresh.attachments().savePersistent().equals(covers[0]) && amount(fluid(level, base.west(), Direction.EAST)) == 750,
                  "real reload keeps saved direction/stop/components without catch-up");
              owner.clearRemoved(); requireClosedPumpSource(held, payload); owner.setRemoved();
              level.setBlockAndUpdate(base.east(), state(DRUM)); int[] expected = {750}; boolean[] started = {false};
              p[0] = new Probe(helper, 41, tick -> {
                  if (!started[0]) { level.setBlockAndUpdate(base.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()); started[0] = true; }
                  if (Math.floorMod(tick, 20) == 5) expected[0] -= Math.min(250, expected[0]);
              }, tick -> {
                  require(amount(fluid(level, base.west(), Direction.EAST)) == expected[0], "reloaded Pump uses next global phase only");
                  require(amount(fluid(level, base.west(), Direction.EAST)) + amount(fluid(level, base, Direction.UP))
                      + amount(fluid(level, base.east(), Direction.WEST)) == 750, "reloaded native consumer conserves original water");
              });
          }).thenWaitUntil(() -> { require(p[0] != null, "reload preparation must create phase probe"); p[0].await(); }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400,batch="b04_pump_dimensions")
    public static void b04pump_two_dimensions_and_different_install_ages_share_global_phase(GameTestHelper helper) {
        var first = helper.getLevel(); var second = first.getServer().getLevel(first.dimension().equals(net.minecraft.world.level.Level.NETHER)
            ? net.minecraft.world.level.Level.OVERWORLD : net.minecraft.world.level.Level.NETHER);
        require(second != null && second != first, "two real server dimensions");
        var levels = java.util.List.of(first, second); var chunk = new net.minecraft.world.level.ChunkPos(62004, 62004);
        var positions = new java.util.ArrayList<net.minecraft.core.BlockPos>();
        var actors = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        var forced = new java.util.ArrayList<net.minecraft.server.level.ServerLevel>();
        cleanup(helper, () -> {
            actors.forEach(B04ConveyorCoverAcquisitionGameTests::close);
            for (int i = 0; i < positions.size(); i++) {
                var level = levels.get(i); var pos = positions.get(i);
                for (var placed : java.util.List.of(pos, pos.west(), pos.east())) {
                    level.removeBlockEntity(placed); level.setBlockAndUpdate(placed, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
            }
            forced.forEach(level -> level.setChunkForced(chunk.x, chunk.z, false));
        });
        for (var level : levels) {
            require(level.setChunkForced(chunk.x, chunk.z, true), "dedicated unclaimed dimension chunk");
            forced.add(level); level.getChunk(chunk.x, chunk.z);
            var pos = new net.minecraft.core.BlockPos(chunk.getMinBlockX() + 3, level.getMaxBuildHeight() - 12, chunk.getMinBlockZ() + 3);
            for (var placed : java.util.List.of(pos, pos.west(), pos.east())) require(level.isEmptyBlock(placed), "dimension fixture never overwrites existing contents");
            positions.add(pos); actors.add(player(level, pos));
            level.setBlockAndUpdate(pos, state(PIPE)); level.setBlockAndUpdate(pos.west(), state(DRUM)); level.setBlockAndUpdate(pos.east(), state(DRUM));
        }
        installPump(actors.get(0), first.getBlockEntity(positions.get(0)), Direction.WEST, pump(12020), 12020);
        Probe[] probe = new Probe[1];
        helper.startSequence().thenIdle(7).thenExecute(() -> {
            installPump(actors.get(1), second.getBlockEntity(positions.get(1)), Direction.WEST, pump(12020), 12020);
            levels.forEach(level -> level.getChunkSource().save(true));
        }).thenWaitUntil(() -> {
            for (int i = 0; i < levels.size(); i++) {
                var level = levels.get(i); var pos = positions.get(i); var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(loaded != null && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                    && level.isPositionEntityTicking(pos), "awaiting real dimension chunk visibility in " + level.dimension().location());
            }
        }).thenExecute(() -> {
            // Separate entity IO from chunk visibility before unthrottled GameTestServer ticks.
            // This is the public save/flush; the Pump and pipe still run only on ordinary ticks.
            for (var level : levels) level.save(null, true, false);
            for (int i = 0; i < levels.size(); i++) {
                var level = levels.get(i); var pos = positions.get(i);
                require(amount(fluid(level, pos.west(), Direction.EAST)) == 0 && amount(fluid(level, pos, Direction.UP)) == 0
                    && amount(fluid(level, pos.east(), Direction.WEST)) == 0, "entity IO preparation precedes real payload seed");
            }
        }).thenWaitUntil(() -> {
            for (int i = 0; i < levels.size(); i++) {
                var level = levels.get(i); var pos = positions.get(i);
                require(level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess())
                    .getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time") > 0,
                    "awaiting real pipe ordinary tick in " + level.dimension().location());
            }
        }).thenExecute(() -> {
            boolean[] seeded = {false}; int[] expected = {751};
            probe[0] = new Probe(helper, 61, tick -> {
                if (!seeded[0]) {
                    for (int i = 0; i < levels.size(); i++) require(fluid(levels.get(i), positions.get(i).west(), Direction.EAST)
                        .fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 751),
                            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 751, "dimension real source seed");
                    seeded[0] = true;
                }
                if (Math.floorMod(tick, 20) == 5) expected[0] -= Math.min(250, expected[0]);
            }, tick -> {
                for (int i = 0; i < levels.size(); i++) {
                    var level = levels.get(i); var pos = positions.get(i);
                    require(amount(fluid(level, pos.west(), Direction.EAST)) == expected[0], "same phase despite dimension/install age " + i);
                    require(amount(fluid(level, pos.west(), Direction.EAST)) + amount(fluid(level, pos, Direction.UP))
                        + amount(fluid(level, pos.east(), Direction.WEST)) == 751, "dimension source/pipe/target conservation " + i);
                }
            });
        }).thenWaitUntil(() -> probe[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1000,batch="b04_pump_unload")
    public static void b04pump_actual_full_only_boundary_resolver_never_loads_missing_neighbor(GameTestHelper helper) {
        var level = helper.getLevel(); var ownChunk = new net.minecraft.world.level.ChunkPos(61008, 61000);
        var absent = new net.minecraft.world.level.ChunkPos(61009, 61000);
        var ticket = net.minecraft.server.level.TicketType.create("b04_pump_absent_endpoint",
            java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        var pos = new net.minecraft.core.BlockPos(ownChunk.getMinBlockX()+15, level.getMaxBuildHeight()-12, ownChunk.getMinBlockZ()+8);
        level.getChunkSource().addRegionTicket(ticket, ownChunk, 0, ownChunk);
        level.getChunkSource().addRegionTicket(ticket, absent, 0, absent);
        level.getChunk(ownChunk.x, ownChunk.z); level.getChunk(absent.x, absent.z);
        var actor = player(level, pos);
        cleanup(helper, () -> {
            close(actor); level.getChunk(ownChunk.x, ownChunk.z); level.getChunk(absent.x, absent.z);
            for (var p : java.util.List.of(pos, pos.east())) { level.removeBlockEntity(p); level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); }
            level.getChunkSource().removeRegionTicket(ticket, ownChunk, 0, ownChunk);
            level.getChunkSource().removeRegionTicket(ticket, absent, 0, absent);
        });
        require(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.east()), "boundary setup never overwrites world contents");
        level.setBlock(pos, state(PIPE), 2); level.setBlock(pos.east(), state(DRUM), 2);
        var owner = level.getBlockEntity(pos); installPump(actor, owner, Direction.EAST, pump(12020), 12020);
        var neighbor = level.getBlockEntity(pos.east()); var source = fluid(level, pos.east(), Direction.WEST);
        require(source.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 751),
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 751, "real boundary source seed");
        require(PumpCoverHosts.adjacent(level, owner, Direction.EAST) == neighbor, "real loaded neighbor baseline");
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, absent, 0, absent);
        helper.startSequence().thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(absent.x, absent.z) == null,
            "waiting true loss of neighbor FULL availability"))
          .thenExecuteFor(45, () -> {
              var loaded = level.getChunkSource().getChunkNow(ownChunk.x, ownChunk.z);
              require(loaded != null && !loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING),
                  "resolver-only FULL boundary is not represented as an ordinary BE tick");
              require(PumpCoverHosts.adjacent(level, owner, Direction.EAST) == null, "Pump refuses physically absent endpoint");
              require(level.getChunkSource().getChunkNow(absent.x, absent.z) == null && amount(source) == 751,
                  "endpoint lookup must not force chunk or debit old storage");
          }).thenSucceed();
    }

    private static void requireClosedPumpSource(org.gt6modern.neoforge.machine.FluidTapTransactionalSource source,
            net.neoforged.neoforge.fluids.FluidStack stack) {
        boolean rejected = false;
        try { source.drain(stack.copyWithAmount(1), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE); }
        catch (IllegalStateException expected) { rejected = true; }
        require(rejected, "unloaded or replaced owner must reject its old Pump session");
    }
    private static int droppedPump(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, int meta) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2)).stream()
            .filter(entity -> entity.getItem().is(pump(meta).getItem())).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    static int owned(net.minecraft.server.level.ServerPlayer actor,ItemStack reference) {
        int n=0;for(int i=0;i<actor.getInventory().getContainerSize();i++){var stack=actor.getInventory().getItem(i);if(stack.is(reference.getItem()))n+=stack.getCount();}return n;
    }
}
