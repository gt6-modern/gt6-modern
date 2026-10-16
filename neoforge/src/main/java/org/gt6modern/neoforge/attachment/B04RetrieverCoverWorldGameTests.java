// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.paidTool;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.payload;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.transport.RetrieverPipeNetwork;

/** NOT_RUN source acceptance: real registered paid covers; ordinary server ticks only. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04RetrieverCoverWorldGameTests {
    static final List<String> FAMILIES = List.of("brass", "gt6modern:transport/item_pipe/25003");
    private B04RetrieverCoverWorldGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 350, batch = "b04_retriever")
    public static void b04retriever_both_pipe_families_inbound_multihop_visited_prefix_natural_phase(GameTestHelper h) {
        Fixture f = new Fixture(h); Probe[] probe = new Probe[1]; var sequence = h.startSequence();
        for (int index = 0; index < FAMILIES.size(); index++) {
            final int family = index; BlockEntity[][] pipes = {null};
            sequence.thenExecute(() -> {
                var p = f.origin.offset(family * 8, 0, 0);
                // Dead WEST branch is cheaper than the remote source, but is not on its route.
                pipes[0] = new BlockEntity[] {pipe(f, p, FAMILIES.get(family)), pipe(f, p.west(), FAMILIES.get(family)),
                    pipe(f, p.north(), FAMILIES.get(family)), pipe(f, p.north(2), FAMILIES.get(family))};
                f.chest(p.east()); f.chest(p.north(3));
                if (family == 1) {
                    var upstream = pipes[0][3]; f.actor.setPos(Vec3.atCenterOf(upstream.getBlockPos()).add(0, 0, 1.5));
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, upstream.getBlockPos(), Direction.NORTH); use(f.actor, upstream.getBlockPos(), Direction.NORTH);
                    require((pipeData(f.level, upstream).getInt("disabled_inputs") & (1 << Direction.NORTH.ordinal())) != 0, "actual upstream inventory input disabled");
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1023)); use(f.actor, upstream.getBlockPos(), Direction.NORTH);
                    require(f.actor.getMainHandItem().isEmpty(), "paid1023 filter on external-source pipe face");
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT)); use(f.actor, upstream.getBlockPos(), Direction.NORTH);
                    require(!attachments(upstream).accessPolicy(AttachmentSide.NORTH).allowsConnection(), "filter disallows pipe-to-pipe edge, independently of physical external arm");
                }
                installRetriever(f.actor, pipes[0][0], Direction.EAST, cover(1031));
            }).thenWaitUntil(() -> ready(f.level, pipes[0])).thenExecute(() -> {
                var scanned = RetrieverPipeNetwork.scan(f.level, pipes[0][0]);
                require(scanned.size() == 4, "four connected capacity-eligible pipes, including off-route branch: family=" + family + " scan=" + scanned + " states=" + java.util.Arrays.stream(pipes[0]).map(BlockEntity::getBlockState).toList());
                var p = pipes[0][0].getBlockPos(); var source = container(f.level, p.north(3)); var target = container(f.level, p.east());
                var stack = payload(Items.DIAMOND, 64, "retriever-prefix-" + family); boolean[] seeded = {false}; boolean[] moved = {false};
                probe[0] = new Probe(h, 20, tick -> {
                    if (!seeded[0]) { seeded[0] = true; source.setItem(0, stack.copy()); source.setItem(1, stack.copyWithCount(1)); }
                }, tick -> {
                    if (tick % 20 == 15 && !moved[0]) {
                        moved[0] = true;
                        for (var owner : pipes[0]) require(pipeData(f.level, owner).getInt("transfers") == 1,
                            "successful scan charges every visited prefix member, including dead branch");
                    } else if (!moved[0]) for (var owner : pipes[0]) require(pipeData(f.level, owner).getInt("transfers") == 0, "not due: no fee");
                    require(count(target) == (moved[0] ? 64 : 0) && count(source) == (moved[0] ? 1 : 65), "literal global server%20==15, one source/target slot, <=64");
                    for (var owner : pipes[0]) require(pipeCount(owner) == 0, "Retriever transports directly; no pipe inventory staging");
                    if (moved[0]) require(ItemStack.matches(target.getItem(0), stack), "all optional components retained in transfer");
                });
            }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_retriever")
    public static void b04retriever_empty_both_inversions_and_metadata_only_filter(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var source = f.chest(f.origin.west()); var target = f.chest(f.origin.east());
        installRetriever(f.actor, owner, Direction.EAST, cover(1031)); Probe[] probe = new Probe[1]; var seq = h.startSequence().thenWaitUntil(() -> ready(f.level, new BlockEntity[] {owner}));
        for (int phase = 0; phase < 4; phase++) {
            final int step = phase;
            seq.thenExecute(() -> {
                source.clearContent(); target.clearContent();
                if (step == 1 || step == 2 || step == 3) paidTool(f.actor, owner, Direction.EAST, "screwdriver", 1000, false);
                if (step == 2) capture(f.actor, owner, payload(Items.DIAMOND, 37, "ghost-only-components"));
                require(RetrieverCoverState.inverted(installed(owner)) == (step == 1 || step == 3), "paid inversion state");
                var matching = payload(Items.DIAMOND, 7, "different-optional-components"); var other = payload(Items.IRON_INGOT, 9, "different-carrier");
                boolean[] seeded = {false}, moved = {false};
                probe[0] = new Probe(h, 20, tick -> { if (!seeded[0]) { seeded[0] = true; source.setItem(0, matching.copy()); source.setItem(1, other.copy()); } }, tick -> {
                    if (tick % 20 == 15) moved[0] = true;
                    int expected = step == 3 ? 9 : 7;
                    require(count(target) == (moved[0] ? expected : 0) && count(source) == 16 - count(target), "empty means all in both modes; sampled carrier comparison ignores optional data");
                    if (moved[0]) require(ItemStack.matches(target.getItem(0), step == 3 ? other : matching), "first accepted source retains full components");
                });
            }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); });
        }
        seq.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_retriever")
    public static void b04retriever_stopped_resume_consumes_pending_off_phase_and_failed_scan_free(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var source = f.chest(f.origin.west()); var target = f.chest(f.origin.east());
        installRetriever(f.actor, owner, Direction.EAST, cover(1031));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(f.actor, f.origin, Direction.UP); require(f.actor.getMainHandItem().isEmpty(), "paid stop controller");
        boolean[] opened = {false}, closed = {false}; Probe[] probe = new Probe[1];
        h.startSequence().thenWaitUntil(() -> { ready(f.level, new BlockEntity[] {owner}); require(attachments(owner).hostState().stopped(), "await natural controller stop"); }).thenExecute(() -> {
            source.setItem(0, payload(Items.DIAMOND, 13, "resume"));
            probe[0] = new Probe(h, 42, tick -> {
                if (!opened[0] && tick % 20 == 3) { opened[0] = true; f.set(f.origin.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); }
                else if (opened[0] && !closed[0]) { closed[0] = true; f.set(f.origin.above(), Blocks.AIR.defaultBlockState()); }
            }, tick -> {
                require(count(target) == (opened[0] ? 13 : 0) && count(source) == (opened[0] ? 0 : 13), "resume pending runs off phase once and stop prevents catch-up");
                require(RetrieverCoverState.pending(installed(owner)) == 0, "runnable attempt consumes pending before scan");
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenExecute(() -> {
            // Resume into empty source. The marker is consumed even when nothing moves, and no fee is charged.
            boolean[] resumed = {false};
            probe[0] = new Probe(h, 21, tick -> { if (!resumed[0]) { resumed[0] = true; f.set(f.origin.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); } }, tick -> {
                require(RetrieverCoverState.pending(installed(owner)) == 0 && pipeData(f.level, owner).getInt("transfers") == 0, "failed scan consumes pending, never pipe capacity");
                require(count(target) == 13 && count(source) == 0, "failed resume preserves total");
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "b04_retriever")
    public static void b04retriever_real_air_rail_solid_fire_and_registered_dump(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var source = f.chest(f.origin.west()); var target = f.origin.east();
        installRetriever(f.actor, owner, Direction.EAST, cover(1031)); f.set(target.below(), Blocks.NETHERRACK.defaultBlockState());
        var payload = payload(Items.DIAMOND, 11, "retriever-world-" + java.util.UUID.randomUUID());
        var pool = org.gt6modern.neoforge.machine.EnderGarbageItemPool.get(f.level); Probe[] probe = new Probe[1]; var seq = h.startSequence().thenWaitUntil(() -> ready(f.level, new BlockEntity[] {owner}));
        for (int phase = 0; phase < 4; phase++) {
            final int step = phase;
            seq.thenExecute(() -> {
                source.clearContent(); f.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(target).inflate(3)).forEach(net.minecraft.world.entity.item.ItemEntity::discard);
                f.set(target, switch (step) { case 0 -> Blocks.STONE.defaultBlockState(); case 1 -> Blocks.RAIL.defaultBlockState(); case 2 -> Blocks.AIR.defaultBlockState(); default -> Blocks.FIRE.defaultBlockState(); });
                boolean[] seeded = {false}, due = {false};
                probe[0] = new Probe(h, 20, tick -> { if (!seeded[0]) { seeded[0] = true; source.setItem(0, payload.copy()); } }, tick -> {
                    if (tick % 20 == 15) due[0] = true;
                    boolean accepted = due[0] && step >= 2;
                    require(count(source) == (accepted ? 0 : 11) && pipeCount(owner) == 0, "solid/rail refuse, air/fire consume only on natural phase");
                    if (due[0] && step == 2) {
                        var loose = f.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(target).inflate(3));
                        require(loose.stream().filter(e -> ItemStack.isSameItemSameComponents(e.getItem(), payload)).mapToInt(e -> e.getItem().getCount()).sum() == 11, "real entity ejection retains exact full components");
                    }
                    if (due[0] && step == 3) require(B04ConveyorCoverWorldGameTests.pooled(pool, payload) == 11, "fire credits shared pool rather than deleting");
                });
            }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); });
        }
        seq.thenExecute(() -> {
            f.set(target, Blocks.STONE.defaultBlockState()); var dump = f.origin.south(3); var output = f.chest(dump.below());
            for (int slot = 0; slot < output.getContainerSize(); slot++) output.setItem(slot, new ItemStack(Items.DIRT, 64));
            output.setItem(0, payload.copyWithCount(53)); f.machine(dump, "gt6modern:machine/storage_item/32710");
        }).thenWaitUntil(() -> require(ItemStack.matches(container(f.level, f.origin.south(3).below()).getItem(0), payload.copyWithCount(64)), "ordinary registered Dump32710 recovers exactly the eleven original fire items"))
          .thenSucceed();
    }

    /** Narrow adapter contract; unlike the world methods this deliberately exercises rollback directly. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_retriever")
    public static void b04retriever_component_variant_identity_and_commit_rejection_rollback(GameTestHelper h) {
        var source = new net.neoforged.neoforge.items.ItemStackHandler(3);
        var copper = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "plate_curved", 11);
        var tin = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("tin"), "plate_curved", 9);
        copper.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("optional name must not filter"));
        var identity = org.gt6modern.neoforge.machine.FilterItemIdentities.metadataOnly(copper, h.getLevel().registryAccess()).orElseThrow();
        var config = new org.gt6modern.core.attachment.RetrieverCoverProfile.Configuration(identity, false);
        source.setStackInSlot(0, tin.copy()); source.setStackInSlot(1, copper.copy());
        var rejectCommit = new net.neoforged.neoforge.items.ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return simulate ? ItemStack.EMPTY : stack.copy(); }
        };
        require(RetrieverCoverRuntime.move(source, rejectCommit, config, h.getLevel().registryAccess()) == 0
            && ItemStack.matches(source.getStackInSlot(0), tin) && ItemStack.matches(source.getStackInSlot(1), copper), "commit rejection rolls back exact original components and counts");
        var destination = new net.neoforged.neoforge.items.ItemStackHandler(2);
        require(RetrieverCoverRuntime.move(source, destination, config, h.getLevel().registryAccess()) == 11 && ItemStack.matches(destination.getStackInSlot(0), copper)
            && ItemStack.matches(source.getStackInSlot(0), tin), "shared material carrier still distinguishes metadata-equivalent variant");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_retriever")
    public static void b04retriever_external_drawer_keeps_physical_sided_source_order(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var drawer = f.machine(f.origin.above(), DRAWER); var target = f.chest(f.origin.east());
        f.actor.setPos(Vec3.atCenterOf(drawer.getBlockPos()).add(0, 0, 1.5)); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); use(f.actor, drawer.getBlockPos(), Direction.NORTH);
        require(drawer.drawer().isSidedAccess(), "actual Drawer144 sided mode"); installRetriever(f.actor, owner, Direction.EAST, cover(1031));
        var hidden = payload(Items.DIAMOND, 3, "physical upper compartment"); var visible = payload(Items.IRON_INGOT, 7, "physical lower compartment"); Probe[] probe = new Probe[1];
        h.startSequence().thenWaitUntil(() -> ready(f.level, new BlockEntity[] {owner})).thenExecute(() -> {
            boolean[] seeded = {false}, moved = {false}; probe[0] = new Probe(h, 20, tick -> { if (!seeded[0]) { seeded[0] = true; drawer.drawer().setItem(0, hidden.copy()); drawer.drawer().setItem(72, visible.copy()); } }, tick -> {
                if (tick % 20 == 15) moved[0] = true;
                require(ItemStack.matches(drawer.drawer().getItem(0), hidden) && count(target) == (moved[0] ? 7 : 0)
                    && count(drawer.drawer()) + count(target) == 10, "unselected endpoint retains DOWN sided membership; never bypasses raw0");
                if (moved[0]) require(ItemStack.matches(target.getItem(0), visible), "physical lower-slot source full components");
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_retriever")
    public static void b04retriever_never_extracts_pipe_owned_inventory_as_external_source(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var upstream = pipe(f, f.origin.west(), "brass"); var target = f.chest(f.origin.east());
        installRetriever(f.actor, owner, Direction.EAST, cover(1031)); var original = payload(Items.DIAMOND, 17, "pipe-owned excluded source");
        require(ConveyorCoverHosts.destination(upstream, Direction.UP).insertItem(0, original.copy(), false).isEmpty(), "seed actual pipe inventory through public handler");
        // Saved directional masks isolate Retriever from the independent pipe mover; they do not sever physical connectivity.
        for (var pipe : List.of(owner, upstream)) { var saved = pipe.saveWithoutMetadata(f.level.registryAccess()); saved.getCompound(pipeKey(pipe)).putInt("disabled_outputs", 63); pipe.loadWithComponents(saved, f.level.registryAccess()); }
        Probe[] probe = new Probe[1]; h.startSequence().thenWaitUntil(() -> ready(f.level, new BlockEntity[] {owner, upstream})).thenExecute(() -> {
            probe[0] = new Probe(h, 21, tick -> { }, tick -> {
                require(count(target) == 0 && pipeCount(owner) == 0 && pipeCount(upstream) == 17, "connected pipe is never treated as external source; inventory untouched");
                require(ItemStack.matches(ConveyorCoverHosts.destination(upstream, Direction.UP).getStackInSlot(0), original)
                    && pipeData(f.level, owner).getInt("transfers") == 0 && pipeData(f.level, upstream).getInt("transfers") == 0, "failed scan cannot charge either pipe or alter components");
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_retriever")
    public static void b04retriever_persisted_nonzero_pending_waits_for_actual_capacity_gate(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = pipe(f, f.origin, "brass"); var source = f.chest(f.origin.west()); var target = f.chest(f.origin.east());
        installRetriever(f.actor, owner, Direction.EAST, cover(1031)); Probe[] probe = new Probe[1];
        h.startSequence().thenWaitUntil(() -> { ready(f.level, new BlockEntity[] {owner}); long phase = Math.floorMod(f.level.getGameTime(), 20); require(phase >= 2 && phase <= 10, "capacity fixture starts inside one game-time counter window"); }).thenExecute(() -> {
            // A valid saved resume marker is test input; capacity and consumption run only through natural ticks.
            var old = installed(owner); require(attachments(owner).updateRetriever(AttachmentSide.EAST, old, RetrieverCoverState.pending(old, (short) 7)), "seed saved nonzero resume marker");
            source.setItem(0, payload(Items.DIAMOND, 13, "capacity-gated pending")); int[] stage = {0};
            probe[0] = new Probe(h, 4, tick -> {
                var saved = owner.saveWithoutMetadata(f.level.registryAccess()); var data = saved.getCompound(pipeKey(owner));
                data.putLong("counter_window", Math.floorDiv(f.level.getGameTime(), 20)); data.putInt("transfers", stage[0] < 3 ? 1 : 0);
                owner.loadWithComponents(saved, f.level.registryAccess());
            }, tick -> {
                boolean blocked = stage[0] < 3;
                require(RetrieverCoverState.pending(installed(owner)) == (blocked ? 7 : 0), "unavailable capacity preserves marker; first eligible entrance consumes before scan");
                require(count(source) == (blocked ? 13 : 0) && count(target) == (blocked ? 0 : 13), "capacity-gated pending runs once when opened regardless global phase"); stage[0]++;
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenSucceed();
    }

    static SideAttachmentComponent attachments(BlockEntity owner) { return ((SideAttachmentHost) owner).attachments(); }
    static SideAttachment installed(BlockEntity owner) { return attachments(owner).attachment(AttachmentSide.EAST).orElseThrow(); }
    static BlockEntity pipe(Fixture f, BlockPos p, String family) { f.set(p, family.equals("brass") ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(family)); return f.level.getBlockEntity(p); }
    static String pipeKey(BlockEntity owner) { return owner instanceof BrassItemPipeBlockEntity ? "gt6modern_item_pipe" : "gt6modern_catalog_item_pipe"; }
    static CompoundTag pipeData(ServerLevel level, BlockEntity owner) { return owner.saveWithoutMetadata(level.registryAccess()).getCompound(pipeKey(owner)); }
    static int pipeCount(BlockEntity owner) { return count(ConveyorCoverHosts.destination(owner, Direction.UP)); }
    static long ticks(BlockEntity owner) { return owner instanceof BrassItemPipeBlockEntity p ? p.observedServerTicks() : ((CatalogTransportBlockEntity) owner).observedServerTicks(); }
    static void ready(ServerLevel level, BlockEntity[] owners) {
        for (var owner : owners) {
            var p = owner.getBlockPos(); var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            require(chunk != null && ConveyorCoverHosts.current(level, owner) && chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && level.isPositionEntityTicking(p) && level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(p).toLong()) && ticks(owner) > 0,
                "await actual owner, entity IO readiness, and observed natural tick");
        }
    }
    static void installRetriever(ServerPlayer actor, BlockEntity owner, Direction face, ItemStack supplied) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(false); int before = supplied.getCount();
        actor.setItemInHand(InteractionHand.MAIN_HAND, supplied); use(actor, owner.getBlockPos(), face); actor.closeContainer();
        require(actor.getMainHandItem().getCount() == before - 1 && attachments(owner).attachment(AttachmentDirections.attachmentSide(face)).orElseThrow().id()
            .equals(AttachmentId.gt6Modern("cover_retriever_item")), "real survival1031 installation charges one registered item");
    }
    static void capture(ServerPlayer actor, BlockEntity owner, ItemStack sample) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, sample); var before = sample.copy();
        use(actor, owner.getBlockPos(), Direction.EAST); actor.closeContainer();
        require(ItemStack.matches(actor.getMainHandItem(), before) && ItemStack.matches(RetrieverCoverSamples.read(installed(owner), owner.getLevel().registryAccess()).orElseThrow(), before.copyWithCount(1)), "ghost sample copies exactly one, never debits held input");
    }
}
