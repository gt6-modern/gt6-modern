// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.BOX;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.INSERTER;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.TEMPLATE;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.click;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.closePlayer;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.named;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.place;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.player;
import static org.gt6modern.neoforge.machine.B04StorageInserterGameTests.require;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Same-JVM physical chunk lifecycle; positive transfers use plain ServerPlayer game-mode clicks. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04StorageInserterLifecycleGameTests {
    private static final String BATCH = "b04_storage_inserter_lifecycle";
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final long RESIDUE = MaterialAmount.UNITS_PER_WHOLE / 36;

    private B04StorageInserterLifecycleGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void targetNonFullAndPhysicalReloadPreserveStateWithoutLoading(GameTestHelper helper) {
        Fixture f = new Fixture(helper, new BlockPos(912014, 200, 912008));
        f.setup();
        ItemStack identity = named(Items.STONE, 1, "inserter reload components");
        seed(f.target, identity.copyWithCount(5));
        f.target.massStorage().setMode(MassStorageState.MODE_RESET_FILTER | MassStorageState.MODE_OVERFLOW);
        ItemStack nugget = MaterialFormStacks.create(COPPER, "nugget", 1);
        seed(f.upper, nugget);
        seed(f.upper, MaterialFormStacks.create(COPPER, "chunk_gt", 1));
        f.upper.massStorage().setMode(MassStorageState.MODE_OVERFLOW);
        require(f.upper.massStorage().wholeCount() == 3 && f.upper.massStorage().partialUnits() == RESIDUE,
                "fractional lifecycle seed must contain three nuggets plus U/36");

        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(2));
        deposit(f, 7, "before target unload");
        MachineBlockEntity oldTarget = f.target;
        MachineBlockEntity oldUpper = f.upper;
        MachineBlockEntity oldSource = f.source;
        LevelChunk oldChunk = loaded(f.level, f.targetChunk);
        LevelChunk oldSourceChunk = loaded(f.level, f.sourceChunk);
        CompoundTag targetSaved = oldTarget.massStorage().save(f.level.registryAccess());
        CompoundTag upperSaved = oldUpper.massStorage().save(f.level.registryAccess());
        IItemHandler staleHandler = oldTarget.itemHandler(Direction.WEST);
        require(staleHandler != null, "target front handler must exist before unload");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(3));
        f.level.getChunkSource().save(true);
        f.drop(f.targetChunk);
        long[] firstTick = {-1};
        int[] observations = {0};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    require(loaded(f.level, f.targetChunk) == null, "waiting for target chunk to stop being FULL");
                    assertNoTickets(f.level, f.targetChunk);
                })
                .thenExecute(() -> firstTick[0] = f.level.getGameTime())
                .thenExecuteFor(45, () -> {
                    assertUnavailable(f, f.targetChunk);
                    require(f.source.canUseStorage(f.actor), "source must remain live and usable");
                    require(!oldTarget.isRemoved() && !oldUpper.isRemoved(),
                            "adjacent source ticket must retain target BEs in a non-FULL chunk");
                    require(!oldTarget.canUseStorageInserterTarget(f.actor),
                            "retained non-FULL target remained eligible");
                    require(click(f.actor, f.sourcePos, Direction.EAST, InteractionHand.MAIN_HAND).consumesAction(),
                            "legitimate click must be consumed while target is unavailable");
                    requireStack(f.actor.getMainHandItem(), identity, 3, "unavailable-target hand");
                    require(targetSaved.equals(oldTarget.massStorage().save(f.level.registryAccess())),
                            "unavailable target backing state changed");
                    require(upperSaved.equals(oldUpper.massStorage().save(f.level.registryAccess())),
                            "unavailable fractional target backing state changed");
                    require(staleHandler.insertItem(0, identity.copy(), false).getCount() == 1,
                            "unloaded target cached handler accepted an item");
                    assertUnavailable(f, f.targetChunk);
                    observations[0]++;
                })
                .thenExecute(() -> {
                    require(observations[0] >= 45 && f.level.getGameTime() - firstTick[0] >= 45,
                            "target must stay unavailable for 45 observed natural game ticks");
                    // An adjacent radius-0 source ticket retains the target below FULL. Drop
                    // that last owned ticket separately to exercise genuine physical unload.
                    f.drop(f.sourceChunk);
                })
                .thenWaitUntil(() -> {
                    require(loaded(f.level, f.sourceChunk) == null && loaded(f.level, f.targetChunk) == null,
                            "waiting for both fixture chunks to become unavailable");
                    require(oldSource.isRemoved() && oldTarget.isRemoved() && oldUpper.isRemoved(),
                            "waiting for physical unload to remove all old BEs");
                    assertNoTickets(f.level, f.sourceChunk);
                    assertNoTickets(f.level, f.targetChunk);
                })
                .thenExecuteFor(45, () -> {
                    assertUnavailable(f, f.sourceChunk);
                    assertUnavailable(f, f.targetChunk);
                    require(!oldSource.canUseStorage(f.actor), "physically unloaded source regained authority");
                    require(!oldTarget.canUseStorageInserterTarget(f.actor), "physically unloaded target regained authority");
                    requireStack(f.actor.getMainHandItem(), identity, 3, "physically unloaded fixture hand");
                    require(targetSaved.equals(oldTarget.massStorage().save(f.level.registryAccess())),
                            "physical unload changed old named backing state");
                    require(upperSaved.equals(oldUpper.massStorage().save(f.level.registryAccess())),
                            "physical unload changed old fractional backing state");
                })
                .thenExecute(() -> {
                    f.add(f.sourceChunk);
                    f.add(f.targetChunk);
                })
                .thenWaitUntil(() -> {
                    LevelChunk sourceCurrent = loaded(f.level, f.sourceChunk);
                    require(sourceCurrent != null && sourceCurrent != oldSourceChunk,
                            "source must physically reload as a new LevelChunk");
                    require(sourceCurrent.getBlockEntities().get(f.sourcePos) instanceof MachineBlockEntity fresh
                                    && fresh != oldSource && !fresh.isRemoved(),
                            "source must physically reload as a fresh live BE");
                    LevelChunk current = loaded(f.level, f.targetChunk);
                    require(current != null && current != oldChunk, "target must reload as a new LevelChunk");
                    require(current.getBlockEntities().get(f.targetPos) instanceof MachineBlockEntity fresh
                                    && fresh != oldTarget && !fresh.isRemoved(),
                            "target must reload as a fresh live BE");
                    require(current.getBlockEntities().get(f.upperPos) instanceof MachineBlockEntity fresh
                                    && fresh != oldUpper && !fresh.isRemoved(),
                            "fractional target must reload as a fresh live BE");
                })
                .thenExecute(() -> {
                    f.source = currentHost(f.level, f.sourcePos);
                    f.target = currentHost(f.level, f.targetPos);
                    f.upper = currentHost(f.level, f.upperPos);
                    require(f.source.canUseStorage(f.actor), "physically reloaded source did not recover authority");
                    require(targetSaved.equals(f.target.massStorage().save(f.level.registryAccess())),
                            "physical reload lost named components, count, filter or mode");
                    require(upperSaved.equals(f.upper.massStorage().save(f.level.registryAccess())),
                            "physical reload lost material components, count, partial, filter or mode");
                    requireStack(f.target.massStorage().filterStack(), identity, 1, "reloaded named filter");
                    requireStack(f.upper.massStorage().filterStack(), nugget, 1, "reloaded material filter");
                    require(!oldTarget.massStorageRemoval().removed(),
                            "physical unload must not consume the target removal owner");
                    // Clear only lifecycle flags on the detached old objects. Their unchanged
                    // removal owner now leaves current FULL-chunk identity as the denying gate.
                    oldSource.clearRemoved();
                    oldTarget.clearRemoved();
                    try {
                        require(!oldSource.canUseStorage(f.actor), "old source regained authority after reload");
                        require(!oldTarget.canUseStorageInserterTarget(f.actor), "old target regained eligibility after reload");
                        require(staleHandler.insertItem(0, identity.copy(), false).getCount() == 1,
                                "old target handler accepted after a new BE loaded");
                    } finally {
                        oldSource.setRemoved();
                        oldTarget.setRemoved();
                    }
                    requireStack(f.actor.getMainHandItem(), identity, 3, "hand before fresh target click");
                    deposit(f, 10, "fresh target click");
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, nugget.copyWithCount(2));
                    require(click(f.actor, f.sourcePos, Direction.EAST, InteractionHand.MAIN_HAND).consumesAction(),
                            "fresh fractional target click must be consumed");
                    require(f.actor.getMainHandItem().isEmpty(), "fresh fractional target did not accept two nuggets");
                    require(f.upper.massStorage().wholeCount() == 5 && f.upper.massStorage().partialUnits() == RESIDUE,
                            "fresh fractional target lost exact material units");
                    require(f.target.massStorage().wholeCount() == 10, "fractional click changed named store");
                    require(upperSaved.equals(oldUpper.massStorage().save(f.level.registryAccess())),
                            "fresh click mutated the old fractional runtime");
                    require(targetSaved.equals(oldTarget.massStorage().save(f.level.registryAccess())),
                            "fresh click mutated the old named runtime");
                    assertNoDrops(f);
                })
                .thenExecuteFor(10, () -> {
                    require(f.actor.getMainHandItem().isEmpty(), "idle period recreated a held item");
                    require(f.target.massStorage().wholeCount() == 10, "idle period replayed named insertion");
                    require(f.upper.massStorage().wholeCount() == 5 && f.upper.massStorage().partialUnits() == RESIDUE,
                            "idle period replayed fractional insertion");
                    assertNoDrops(f);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void sourceNonFullRejectsAuthorityAndCurrentClickRecovers(GameTestHelper helper) {
        Fixture f = new Fixture(helper, new BlockPos(912174, 200, 912008));
        f.setup();
        ItemStack identity = named(Items.STONE, 1, "inserter source lifecycle");
        seed(f.target, identity.copyWithCount(5));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(2));
        deposit(f, 7, "before source unload");
        MachineBlockEntity oldSource = f.source;
        CompoundTag targetSaved = f.target.massStorage().save(f.level.registryAccess());
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(3));
        f.level.getChunkSource().save(true);
        f.drop(f.sourceChunk);
        long[] firstTick = {-1};
        int[] observations = {0};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    require(loaded(f.level, f.sourceChunk) == null, "waiting for source chunk to stop being FULL");
                    assertNoTickets(f.level, f.sourceChunk);
                })
                .thenExecute(() -> firstTick[0] = f.level.getGameTime())
                .thenExecuteFor(45, () -> {
                    assertUnavailable(f, f.sourceChunk);
                    // Vanilla useItemOn reads the clicked block before the Inserter helper, so it
                    // would itself load an absent source. Exercise the exact host authority gate
                    // here; all positive actions before/after unload remain ordinary game-mode clicks.
                    require(!oldSource.isRemoved(), "target ticket must retain the non-FULL source BE");
                    require(!oldSource.canUseStorage(f.actor), "unavailable source retained interaction authority");
                    requireStack(f.actor.getMainHandItem(), identity, 3, "unavailable-source hand");
                    require(loaded(f.level, f.targetChunk) != null, "target must remain FULL during source outage");
                    require(targetSaved.equals(f.target.massStorage().save(f.level.registryAccess())),
                            "source outage changed the live target");
                    assertUnavailable(f, f.sourceChunk);
                    observations[0]++;
                })
                .thenExecute(() -> {
                    require(observations[0] >= 45 && f.level.getGameTime() - firstTick[0] >= 45,
                            "source must stay unavailable for 45 observed natural game ticks");
                    f.add(f.sourceChunk);
                })
                .thenWaitUntil(() -> {
                    LevelChunk current = loaded(f.level, f.sourceChunk);
                    require(current != null, "source must become FULL again");
                    require(current.getBlockEntities().get(f.sourcePos) == oldSource && !oldSource.isRemoved(),
                            "non-FULL source must retain the current BE when made FULL again");
                })
                .thenExecute(() -> {
                    f.source = currentHost(f.level, f.sourcePos);
                    require(f.source.canUseStorage(f.actor), "current FULL source did not recover interaction authority");
                    require(targetSaved.equals(f.target.massStorage().save(f.level.registryAccess())),
                            "source reload replayed a transfer before a click");
                    requireStack(f.actor.getMainHandItem(), identity, 3, "hand before fresh source click");
                    deposit(f, 10, "fresh source click");
                    require(click(f.actor, f.sourcePos, Direction.EAST, InteractionHand.MAIN_HAND).consumesAction(),
                            "repeat empty click must still be consumed");
                    require(f.target.massStorage().wholeCount() == 10, "repeat empty click duplicated a transfer");
                    assertNoDrops(f);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void replacedSourceAndConsumedTargetCannotAcceptStaleTransfers(GameTestHelper helper) {
        Fixture f = new Fixture(helper, new BlockPos(912334, 200, 912008));
        f.setup();
        ItemStack identity = named(Items.STONE, 1, "inserter current owner");
        seed(f.target, identity.copyWithCount(2));
        // Isolate the lower owner's denial without another eligible empty target.
        f.upper.massStorage().setMode(MassStorageState.MODE_SEALED);
        require(f.upper.massStorage().wholeCount() == 0 && f.upper.massStorage().partialUnits() == 0
                        && f.upper.massStorage().filterStack().isEmpty(), "sealed upper fixture must be empty");
        CompoundTag upperSaved = f.upper.massStorage().save(f.level.registryAccess());
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copy());
        deposit(f, 3, "before removal-owner consumption");
        MachineBlockEntity oldTarget = f.target;
        IItemHandler staleHandler = oldTarget.itemHandler(Direction.WEST);
        require(staleHandler != null, "live target front handler missing");
        List<ItemStack> taken = oldTarget.massStorageRemoval().takeDropsForRemoval(f.level.registryAccess(), false);
        require(taken.size() == 1, "ordinary removal should return one component-preserving stack");
        requireStack(taken.getFirst(), identity, 3, "captured removal contents");
        require(oldTarget.massStorageRemoval().removed() && !oldTarget.isRemoved(),
                "fixture must isolate consumed removal owner while BE is still current and live");
        require(!oldTarget.canUseStorageInserterTarget(f.actor), "consumed removal owner remained eligible");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(4));
        require(click(f.actor, f.sourcePos, Direction.EAST, InteractionHand.MAIN_HAND).consumesAction(),
                "click at consumed target must still consume source interaction");
        requireStack(f.actor.getMainHandItem(), identity, 4, "consumed-target remainder");
        require(upperSaved.equals(f.upper.massStorage().save(f.level.registryAccess())),
                "consumed-target click changed the sealed empty upper store");
        require(oldTarget.massStorage().wholeCount() == 0, "consumed target accepted items");
        require(staleHandler.insertItem(0, identity.copy(), false).getCount() == 1,
                "consumed target cached handler accepted items");
        require(oldTarget.massStorageRemoval().takeDropsForRemoval(f.level.registryAccess(), false).isEmpty(),
                "removal owner emitted contents twice");

        f.level.setBlock(f.targetPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        require(oldTarget.isRemoved(), "real target replacement did not remove old BE");
        f.target = place(f.level, f.targetPos, BOX, Direction.WEST);
        require(f.target != oldTarget, "replacement retained old target identity");
        oldTarget.clearRemoved();
        try {
            require(!oldTarget.canUseStorageInserterTarget(f.actor), "non-current target regained eligibility");
            require(staleHandler.insertItem(0, identity.copy(), false).getCount() == 1,
                    "stale target handler reached replacement contents");
        } finally {
            oldTarget.setRemoved();
        }
        deposit(f, 4, "replacement target click");
        require(oldTarget.massStorage().wholeCount() == 0, "replacement click mutated old runtime");

        MachineBlockEntity oldSource = f.source;
        f.level.setBlock(f.sourcePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        require(oldSource.isRemoved(), "real source replacement did not remove old BE");
        f.source = place(f.level, f.sourcePos, INSERTER, Direction.NORTH);
        require(f.source != oldSource, "replacement retained old source identity");
        oldSource.clearRemoved();
        try {
            require(!oldSource.canUseStorage(f.actor), "non-current source retained authority");
        } finally {
            oldSource.setRemoved();
        }
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, identity.copyWithCount(2));
        deposit(f, 6, "replacement source click");
        require(taken.getFirst().getCount() + f.target.massStorage().wholeCount() == 9,
                "replacement/removal lifecycle failed total item conservation");
        require(upperSaved.equals(f.upper.massStorage().save(f.level.registryAccess())),
                "replacement lifecycle changed the sealed empty upper store");
        assertNoDrops(f);
        helper.succeed();
    }

    private static void seed(MachineBlockEntity host, ItemStack stack) {
        require(host.massStorage().insert(stack.copy(), false).isEmpty(), "lifecycle setup insert rejected");
    }

    private static void deposit(Fixture f, int whole, String label) {
        require(click(f.actor, f.sourcePos, Direction.EAST, InteractionHand.MAIN_HAND).consumesAction(),
                label + ": source click was not consumed");
        require(f.actor.getMainHandItem().isEmpty(), label + ": accepted hand stack was not consumed");
        require(f.target.massStorage().wholeCount() == whole, label + ": wrong accepted target count");
    }

    private static void requireStack(ItemStack actual, ItemStack identity, int count, String label) {
        require(actual.getCount() == count && ItemStack.isSameItemSameComponents(actual, identity),
                label + ": count or complete components changed");
    }

    private static LevelChunk loaded(ServerLevel level, ChunkPos pos) {
        return level.getChunkSource().getChunkNow(pos.x, pos.z);
    }

    private static MachineBlockEntity currentHost(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = loaded(level, new ChunkPos(pos));
        require(chunk != null, "expected a current FULL fixture chunk");
        require(chunk.getBlockEntities().get(pos) instanceof MachineBlockEntity, "current fixture BE missing");
        return (MachineBlockEntity) chunk.getBlockEntities().get(pos);
    }

    private static void assertUnavailable(Fixture f, ChunkPos pos) {
        require(!f.ownedChunks.contains(pos), "fixture retained its unavailable-chunk ticket");
        require(loaded(f.level, pos) == null, "observation or interaction loaded unavailable chunk");
        require(!f.level.getForcedChunks().contains(pos.toLong()), "unavailable chunk became force-loaded");
        assertNoTickets(f.level, pos);
    }

    @SuppressWarnings("unchecked")
    private static void assertNoTickets(ServerLevel level, ChunkPos pos) {
        try {
            Field managerField = ServerChunkCache.class.getDeclaredField("distanceManager");
            managerField.setAccessible(true);
            DistanceManager manager = (DistanceManager) managerField.get(level.getChunkSource());
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(manager);
            SortedArraySet<Ticket<?>> atPosition = tickets.get(pos.toLong());
            require(atPosition == null || atPosition.isEmpty(), "unavailable chunk acquired a direct ticket: " + pos);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect real chunk tickets", exception);
        }
    }

    private static void assertNoDrops(Fixture f) {
        require(f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.sourcePos).inflate(5)).isEmpty(),
                "inserter lifecycle unexpectedly spawned item entities");
    }

    private static final class Fixture {
        final ServerLevel level;
        final BlockPos sourcePos;
        final BlockPos floorPos;
        final BlockPos targetPos;
        final BlockPos upperPos;
        final ChunkPos sourceChunk;
        final ChunkPos targetChunk;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> ownedChunks = new LinkedHashSet<>();
        final List<BlockPos> placed = new ArrayList<>();
        final GameTestHelper helper;
        MachineBlockEntity source;
        MachineBlockEntity target;
        MachineBlockEntity upper;
        ServerPlayer actor;
        boolean closed;

        Fixture(GameTestHelper helper, BlockPos sourcePos) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.sourcePos = sourcePos;
            this.floorPos = sourcePos.east().below();
            this.targetPos = sourcePos.east(2);
            this.upperPos = targetPos.above(2);
            this.sourceChunk = new ChunkPos(sourcePos);
            this.targetChunk = new ChunkPos(targetPos);
            this.ticket = TicketType.create("b04_inserter_" + sourcePos.getX(),
                    Comparator.comparingLong(ChunkPos::toLong));
        }

        void setup() {
            helper.testInfo.addListener(new GameTestListener() {
                @Override public void testStructureLoaded(GameTestInfo info) {}
                @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { close(); }
                @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { close(); }
                @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                        GameTestRunner runner) { close(); }
            });
            try {
                require((sourcePos.getX() & 15) == 14 && sourceChunk.x + 1 == targetChunk.x
                                && sourceChunk.z == targetChunk.z,
                        "lifecycle source and target must straddle one chunk boundary");
                require(!level.getForcedChunks().contains(sourceChunk.toLong())
                                && !level.getForcedChunks().contains(targetChunk.toLong()),
                        "refusing to share a preexisting forced fixture chunk");
                add(sourceChunk);
                add(targetChunk);
                for (BlockPos pos : List.of(sourcePos, sourcePos.east(), floorPos, targetPos, upperPos)) {
                    require(level.getBlockState(pos).isAir(), "refusing to overwrite occupied fixture position " + pos);
                }
                // Also own the empty clicked-face cell so an erroneous vanilla item fallthrough
                // is cleaned up if it places a block there before the assertion fails.
                placed.add(sourcePos.east());
                // The EAST clicked-face seed is x%16=15. Its source-side floor remains available
                // while the two correctly WEST-facing stores in the adjacent chunk unload.
                placed.add(floorPos);
                level.setBlock(floorPos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                placed.add(sourcePos);
                source = place(level, sourcePos, INSERTER, Direction.NORTH);
                placed.add(targetPos);
                target = place(level, targetPos, BOX, Direction.WEST);
                placed.add(upperPos);
                upper = place(level, upperPos, BOX, Direction.WEST);
                actor = player(level, sourcePos);
                require(source.canUseStorage(actor), "plain survival player must be able to use source");
            } catch (RuntimeException | Error failure) {
                close();
                throw failure;
            }
        }

        void add(ChunkPos chunk) {
            if (ownedChunks.add(chunk)) level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
            level.getChunk(chunk.x, chunk.z);
        }

        void drop(ChunkPos chunk) {
            if (ownedChunks.remove(chunk)) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
        }

        void close() {
            if (closed) return;
            closed = true;
            try {
                if (actor != null) closePlayer(actor);
                for (BlockPos pos : placed.reversed()) {
                    // Loading here is cleanup only, after observation has ended. Clear owned
                    // runtime contents before removing the block so the fixture emits no drops.
                    level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                    if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.massStorage() != null) {
                        host.massStorageRemoval().takeDropsForRemoval(level.registryAccess(), true);
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            } finally {
                for (ChunkPos chunk : Set.copyOf(ownedChunks)) drop(chunk);
            }
        }
    }
}
