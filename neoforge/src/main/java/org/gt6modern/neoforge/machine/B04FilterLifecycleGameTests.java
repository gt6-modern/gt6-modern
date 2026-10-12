// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04FilterTestSupport.*;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/**
 * Actual drops/placement and same-process physical chunk reconstruction.
 * Radius-zero tickets keep selected chunks FULL but not block-ticking. The 45-tick
 * windows test whether held facade operations add tickets or load unavailable
 * chunks; they do not claim that the unrelated ordinary host neighbor-refresh
 * tick is load-free. Physical reconstruction is not an independent server restart.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FilterLifecycleGameTests {
    private static final String BATCH = "b04_filter_lifecycle";

    private B04FilterLifecycleGameTests() { }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void fourProfilesBreakDropAndPlaceConfigurationWithoutGhostOrNeighborDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos neighborPos = pos.east();
        BlockPos floor = pos.below();
        ServerPlayer actor = player(helper, pos);
        try {
            level.setBlockAndUpdate(neighborPos, Blocks.CHEST.defaultBlockState());
            ChestBlockEntity neighbor = (ChestBlockEntity) level.getBlockEntity(neighborPos);
            require(neighbor != null, "portable test neighbor missing");
            ItemStack kept = named(new ItemStack(Items.DIAMOND, 29), "real adjacent inventory");
            neighbor.setItem(0, kept.copy());
            CompoundTag neighborSaved = neighbor.saveWithoutMetadata(level.registryAccess());
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            for (int id : new int[]{30256, 30257, 30258, 30259}) {
                MachineBlockEntity host = placeMachine(helper, pos, id, Direction.NORTH);
                configure(actor, host);
                host.filter().setFront(Direction.UP);
                host.filter().setSecond(Direction.UP);
                CompoundTag expected = FilterStateCodec.save(host.filter(), level.registryAccess(), false);
                require(expected.getBoolean("inverted"), "portable test must carry inversion");
                actor.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                require(actor.gameMode.destroyBlock(pos), "ordinary survival break failed for " + id);
                require(host.isRemoved() && level.getBlockState(pos).isAir(), "break kept old host for " + id);
                List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                require(drops.size() == 1, "break must emit only one configured host, no ghost/neighbor contents: " + id);
                ItemStack portable = drops.getFirst().getItem().copy();
                require(portable.is(machineBlock(id).asItem()) && portable.getCount() == 1, "wrong dropped host " + id);
                CompoundTag envelope = portable.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getCompound(FilterPortable.ROOT_KEY);
                require(expected.equals(envelope.getCompound("configuration")), "drop lost exact rules/prefix/inversion " + id);
                require(!envelope.getCompound("configuration").contains("front")
                        && !envelope.getCompound("configuration").contains("second"), "portable item retained world facings " + id);
                require(neighborSaved.equals(neighbor.saveWithoutMetadata(level.registryAccess())), "break changed adjacent real inventory");
                drops.getFirst().discard();
                for (float pitch : new float[]{65, -65, 64, -64}) {
                    actor.setYRot(0);
                    actor.setXRot(pitch);
                    actor.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, portable.copy());
                    require(click(actor, floor, Direction.UP).consumesAction(), "actual block-item placement failed " + id + "/" + pitch);
                    require(actor.getMainHandItem().isEmpty(), "survival placement did not consume exactly one host");
                    require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "placement did not create host");
                    MachineBlockEntity placed = (MachineBlockEntity) level.getBlockEntity(pos);
                    Direction front = pitch >= 65 ? Direction.DOWN : pitch <= -65 ? Direction.UP : Direction.SOUTH;
                    require(placed.filter().front() == front && placed.filter().second() == front.getOpposite(),
                            "placement must recompute exact inverse pitch threshold facings " + id + "/" + pitch);
                    require(expected.equals(FilterStateCodec.save(placed.filter(), level.registryAccess(), false)),
                            "placement failed to restore only portable configuration " + id);
                    require(neighborSaved.equals(neighbor.saveWithoutMetadata(level.registryAccess())), "placement changed neighbor");
                    require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "placement spawned ghost sample");
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        } finally {
            closePlayer(actor);
            if (level.getBlockEntity(neighborPos) instanceof Container container) container.clearContent();
            for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) drop.discard();
            cleanup(helper, pos, neighborPos, floor);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void heldFacadesFollowEndpointReplacementButNeverReplacementHost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos itemPos = pos.east();
        BlockPos fluidPos = pos.south();
        ServerPlayer actor = player(helper, pos);
        try {
            MachineBlockEntity host = placeMachine(helper, pos, 30258, Direction.EAST);
            configure(actor, host);
            host.filter().setFront(Direction.EAST);
            host.filter().setSecond(Direction.SOUTH);
            level.setBlockAndUpdate(itemPos, Blocks.CHEST.defaultBlockState());
            ChestBlockEntity originalChest = (ChestBlockEntity) level.getBlockEntity(itemPos);
            level.setBlockAndUpdate(fluidPos, machineBlock(32067).defaultBlockState());
            BlockEntity originalDrum = level.getBlockEntity(fluidPos);
            IItemHandler heldItems = itemView(level, pos);
            IFluidHandler heldFluids = fluidView(level, pos);
            ItemStack moved = named(new ItemStack(Items.DIRT, 7), "replacement carried components");
            require(heldItems.insertItem(0, moved.copy(), false).isEmpty(), "initial endpoint item insert failed");
            require(heldFluids.fill(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE) == 700,
                    "initial endpoint fluid fill failed");
            require(ItemStack.matches(heldItems.extractItem(0, 7, false), moved), "initial extraction changed components");
            require(heldFluids.drain(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE).getAmount() == 700,
                    "initial drain lost fluid");
            CompoundTag oldChest = originalChest.saveWithoutMetadata(level.registryAccess());
            CompoundTag oldDrum = originalDrum.saveWithoutMetadata(level.registryAccess());
            level.setBlockAndUpdate(itemPos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(fluidPos, Blocks.AIR.defaultBlockState());
            require(originalChest.isRemoved() && originalDrum.isRemoved(), "real endpoint removal did not invalidate BEs");
            reject(heldItems, heldFluids, moved, "removed endpoints");
            level.setBlockAndUpdate(itemPos, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(fluidPos, machineBlock(32067).defaultBlockState());
            require(level.getBlockEntity(itemPos) != originalChest && level.getBlockEntity(fluidPos) != originalDrum,
                    "endpoint replacement reused old identity");
            require(heldItems.insertItem(0, moved.copy(), false).isEmpty(), "held facade did not resolve current item endpoint");
            require(heldFluids.fill(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE) == 700,
                    "held facade did not resolve current fluid endpoint");
            require(oldChest.equals(originalChest.saveWithoutMetadata(level.registryAccess()))
                    && oldDrum.equals(originalDrum.saveWithoutMetadata(level.registryAccess())), "held facade mutated detached endpoint");
            CompoundTag config = host.filter().save(level.registryAccess());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            require(host.isRemoved(), "host replacement must remove old BE");
            reject(heldItems, heldFluids, moved, "removed host");
            MachineBlockEntity replacement = placeMachine(helper, pos, 30258, Direction.EAST);
            configure(actor, replacement);
            replacement.filter().setFront(Direction.EAST);
            replacement.filter().setSecond(Direction.SOUTH);
            reject(heldItems, heldFluids, moved, "replacement host must not resurrect old facade");
            require(config.equals(host.filter().save(level.registryAccess())), "replacement mutated detached configuration");
            require(ItemStack.matches(itemView(level, pos).extractItem(0, 7, false), moved), "fresh host could not reach current item endpoint");
            require(fluidView(level, pos).drain(700, IFluidHandler.FluidAction.EXECUTE).getAmount() == 700,
                    "fresh host could not reach current fluid endpoint");
            require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "replacement spawned ghost/neighbor items");
        } finally {
            closePlayer(actor);
            cleanup(helper, itemPos, fluidPos, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void bothFilterNaturalNonFullWindowsAndPhysicalChunkReconstruction(GameTestHelper helper) {
        physical(helper, 30258, new BlockPos(920015, 200, 920015));
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void prefixFilterNaturalNonFullWindowsAndPhysicalChunkReconstruction(GameTestHelper helper) {
        physical(helper, 30259, new BlockPos(920335, 200, 920015));
    }

    private static void physical(GameTestHelper helper, int id, BlockPos pos) {
        Fixture f = new Fixture(helper, id, pos);
        f.setup();
        MachineBlockEntity oldHost = f.host;
        ChestBlockEntity oldChest = f.chest;
        BlockEntity oldDrum = f.drum;
        LevelChunk hostChunk = loaded(f.level, f.hostChunk);
        LevelChunk itemChunk = loaded(f.level, f.itemChunk);
        LevelChunk fluidChunk = loaded(f.level, f.fluidChunk);
        IItemHandler oldItems = itemView(f.level, f.pos);
        IFluidHandler oldFluids = fluidView(f.level, f.pos);
        ItemStack moved = named(new ItemStack(Items.DIRT, 7), "physical reload full components");
        require(oldItems.insertItem(0, moved.copy(), false).isEmpty(), "physical item seed rejected");
        require(oldFluids.fill(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE) == 700,
                "physical fluid seed rejected");
        CompoundTag config = f.host.filter().save(f.level.registryAccess());
        CompoundTag chestSaved = f.chest.saveWithoutMetadata(f.level.registryAccess());
        CompoundTag drumSaved = f.drum.saveWithoutMetadata(f.level.registryAccess());
        long[] windowStart = {-1};
        int[] observations = {0};
        f.level.getChunkSource().save(true);
        f.drop(f.hostChunk);

        helper.startSequence()
                .thenWaitUntil(() -> unavailable(f, f.hostChunk))
                .thenExecute(() -> { windowStart[0] = f.level.getGameTime(); observations[0] = 0; })
                .thenExecuteFor(45, () -> {
                    unavailable(f, f.hostChunk);
                    require(!oldHost.isRemoved(), "adjacent endpoint tickets must retain non-FULL host BE");
                    reject(oldItems, oldFluids, moved, "non-FULL host");
                    require(config.equals(oldHost.filter().save(f.level.registryAccess())), "non-FULL host configuration mutated");
                    require(chestSaved.equals(oldChest.saveWithoutMetadata(f.level.registryAccess()))
                            && drumSaved.equals(oldDrum.saveWithoutMetadata(f.level.registryAccess())), "non-FULL host changed live endpoints");
                    unavailable(f, f.hostChunk);
                    observations[0]++;
                })
                .thenExecute(() -> { elapsed(f, windowStart[0], observations[0]); f.add(f.hostChunk); })
                .thenWaitUntil(() -> require(loaded(f.level, f.hostChunk) != null
                        && loaded(f.level, f.hostChunk).getBlockEntities().get(f.pos) == oldHost,
                        "non-FULL recovery must retain original host identity"))
                .thenExecute(() -> {
                    require(oldItems.getStackInSlot(0).getCount() == 7, "held item facade failed non-FULL recovery");
                    require(oldFluids.getFluidInTank(0).getAmount() == 700, "held fluid facade failed non-FULL recovery");
                    f.drop(f.itemChunk);
                })
                .thenWaitUntil(() -> unavailable(f, f.itemChunk))
                .thenExecute(() -> { windowStart[0] = f.level.getGameTime(); observations[0] = 0; })
                .thenExecuteFor(45, () -> {
                    unavailable(f, f.itemChunk);
                    require(!oldChest.isRemoved(), "host ticket must retain non-FULL item endpoint BE");
                    rejectItems(oldItems, moved, "non-FULL item endpoint");
                    require(oldFluids.getFluidInTank(0).getAmount() == 700, "item outage incorrectly blocked independent fluid endpoint");
                    require(chestSaved.equals(oldChest.saveWithoutMetadata(f.level.registryAccess())), "unavailable item endpoint mutated");
                    unavailable(f, f.itemChunk);
                    observations[0]++;
                })
                .thenExecute(() -> { elapsed(f, windowStart[0], observations[0]); f.add(f.itemChunk); })
                .thenWaitUntil(() -> require(loaded(f.level, f.itemChunk) != null
                        && loaded(f.level, f.itemChunk).getBlockEntities().get(f.itemPos) == oldChest,
                        "non-FULL item recovery lost identity"))
                .thenExecute(() -> f.drop(f.fluidChunk))
                .thenWaitUntil(() -> unavailable(f, f.fluidChunk))
                .thenExecute(() -> { windowStart[0] = f.level.getGameTime(); observations[0] = 0; })
                .thenExecuteFor(45, () -> {
                    unavailable(f, f.fluidChunk);
                    require(!oldDrum.isRemoved(), "host ticket must retain non-FULL fluid endpoint BE");
                    rejectFluids(oldFluids, "non-FULL fluid endpoint");
                    require(oldItems.getStackInSlot(0).getCount() == 7, "fluid outage incorrectly blocked independent item endpoint");
                    require(drumSaved.equals(oldDrum.saveWithoutMetadata(f.level.registryAccess())), "unavailable fluid endpoint mutated");
                    unavailable(f, f.fluidChunk);
                    observations[0]++;
                })
                .thenExecute(() -> { elapsed(f, windowStart[0], observations[0]); f.add(f.fluidChunk); })
                .thenWaitUntil(() -> require(loaded(f.level, f.fluidChunk) != null
                        && loaded(f.level, f.fluidChunk).getBlockEntities().get(f.fluidPos) == oldDrum,
                        "non-FULL fluid recovery lost identity"))
                .thenExecute(() -> {
                    f.level.getChunkSource().save(true);
                    f.drop(f.hostChunk);
                    f.drop(f.itemChunk);
                    f.drop(f.fluidChunk);
                })
                .thenWaitUntil(() -> {
                    unavailable(f, f.hostChunk);
                    unavailable(f, f.itemChunk);
                    unavailable(f, f.fluidChunk);
                    require(oldHost.isRemoved() && oldChest.isRemoved() && oldDrum.isRemoved(),
                            "waiting for genuine physical unload of all old BEs");
                })
                .thenExecute(() -> { windowStart[0] = f.level.getGameTime(); observations[0] = 0; })
                .thenExecuteFor(45, () -> {
                    unavailable(f, f.hostChunk);
                    unavailable(f, f.itemChunk);
                    unavailable(f, f.fluidChunk);
                    reject(oldItems, oldFluids, moved, "physically unloaded host");
                    require(config.equals(oldHost.filter().save(f.level.registryAccess())), "physical unload mutated old configuration");
                    require(chestSaved.equals(oldChest.saveWithoutMetadata(f.level.registryAccess()))
                            && drumSaved.equals(oldDrum.saveWithoutMetadata(f.level.registryAccess())), "physical unload mutated old endpoint contents");
                    unavailable(f, f.hostChunk);
                    unavailable(f, f.itemChunk);
                    unavailable(f, f.fluidChunk);
                    observations[0]++;
                })
                .thenExecute(() -> {
                    elapsed(f, windowStart[0], observations[0]);
                    f.add(f.hostChunk);
                    f.add(f.itemChunk);
                    f.add(f.fluidChunk);
                })
                .thenWaitUntil(() -> {
                    require(loaded(f.level, f.hostChunk) != null && loaded(f.level, f.hostChunk) != hostChunk,
                            "host must reconstruct as a new LevelChunk");
                    require(loaded(f.level, f.itemChunk) != null && loaded(f.level, f.itemChunk) != itemChunk,
                            "item endpoint must reconstruct as a new LevelChunk");
                    require(loaded(f.level, f.fluidChunk) != null && loaded(f.level, f.fluidChunk) != fluidChunk,
                            "fluid endpoint must reconstruct as a new LevelChunk");
                    require(loaded(f.level, f.hostChunk).getBlockEntities().get(f.pos) instanceof MachineBlockEntity fresh
                            && fresh != oldHost && !fresh.isRemoved(), "host must reconstruct a new live BE");
                    require(loaded(f.level, f.itemChunk).getBlockEntities().get(f.itemPos) instanceof ChestBlockEntity fresh
                            && fresh != oldChest && !fresh.isRemoved(), "item endpoint must reconstruct a new live BE");
                    require(loaded(f.level, f.fluidChunk).getBlockEntities().get(f.fluidPos) != null
                            && loaded(f.level, f.fluidChunk).getBlockEntities().get(f.fluidPos) != oldDrum,
                            "fluid endpoint must reconstruct a new BE");
                })
                .thenExecute(() -> {
                    f.host = (MachineBlockEntity) loaded(f.level, f.hostChunk).getBlockEntities().get(f.pos);
                    f.chest = (ChestBlockEntity) loaded(f.level, f.itemChunk).getBlockEntities().get(f.itemPos);
                    f.drum = loaded(f.level, f.fluidChunk).getBlockEntities().get(f.fluidPos);
                    require(config.equals(f.host.filter().save(f.level.registryAccess())), "physical reload lost rules/prefix/inversion/facings");
                    require(f.host.filter().front() == Direction.EAST && f.host.filter().second() == Direction.SOUTH,
                            "world save lost non-opposite double facings");
                    require(chestSaved.equals(f.chest.saveWithoutMetadata(f.level.registryAccess()))
                            && drumSaved.equals(f.drum.saveWithoutMetadata(f.level.registryAccess())), "physical reload lost endpoint amounts/components");
                    reject(oldItems, oldFluids, moved, "old facade after new chunk/new BE reconstruction");
                    IItemHandler freshItems = itemView(f.level, f.pos);
                    IFluidHandler freshFluids = fluidView(f.level, f.pos);
                    require(ItemStack.matches(freshItems.extractItem(0, 7, false), moved), "fresh item facade did not restore exact components/count");
                    require(freshFluids.drain(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE).getAmount() == 700,
                            "fresh fluid facade did not restore exactly 700 mB");
                    require(freshItems.getStackInSlot(0).isEmpty() && freshFluids.getFluidInTank(0).isEmpty(), "restored endpoint replayed transferred resource");
                    require(config.equals(oldHost.filter().save(f.level.registryAccess()))
                            && chestSaved.equals(oldChest.saveWithoutMetadata(f.level.registryAccess()))
                            && drumSaved.equals(oldDrum.saveWithoutMetadata(f.level.registryAccess())), "new facade mutated old detached objects");
                    require(f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.pos).inflate(4)).isEmpty(), "reload spawned ghost or neighbor contents");
                })
                .thenSucceed();
    }

    private static void configure(ServerPlayer actor, MachineBlockEntity host) {
        FilterMenu menu = openMenu(actor, host);
        if (host.filter().profile().prefix()) {
            ghost(actor, menu, 0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 8));
            require(host.filter().state().prefix().equals("ingot"), "prefix fixture selection failed");
        } else {
            if (host.filter().profile().inventory()) ghost(actor, menu, 0,
                    named(new ItemStack(Items.STONE, 9), "persisted optional rule"));
            if (host.filter().profile().fluid()) fluidGhost(actor, menu, 1);
        }
        host.filter().toggleInverted();
        require(host.filter().state().inverted(), "fixture inversion failed");
        actor.closeContainer();
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    private static IItemHandler itemView(ServerLevel level, BlockPos pos) {
        IItemHandler view = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
        require(view != null, "registered item facade missing");
        return view;
    }
    private static IFluidHandler fluidView(ServerLevel level, BlockPos pos) {
        // Front access deliberately routes to the independently loaded SOUTH endpoint.
        IFluidHandler view = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.EAST);
        require(view != null, "registered fluid facade missing");
        return view;
    }
    private static void reject(IItemHandler items, IFluidHandler fluids, ItemStack sample, String label) {
        rejectItems(items, sample, label);
        rejectFluids(fluids, label);
    }
    private static void rejectItems(IItemHandler items, ItemStack sample, String label) {
        require(items.getSlots() == 0, label + ": exposed endpoint slots");
        require(items.getStackInSlot(0).isEmpty(), label + ": exposed endpoint contents");
        for (boolean simulate : new boolean[]{true, false}) {
            require(ItemStack.matches(items.insertItem(0, sample.copy(), simulate), sample), label + ": accepted or changed item");
            require(items.extractItem(0, 7, simulate).isEmpty(), label + ": extracted item");
        }
    }
    private static void rejectFluids(IFluidHandler fluids, String label) {
        require(fluids.getTanks() == 0 && fluids.getFluidInTank(0).isEmpty(), label + ": exposed fluid endpoint");
        for (IFluidHandler.FluidAction action : IFluidHandler.FluidAction.values()) {
            require(fluids.fill(new FluidStack(Fluids.WATER, 19), action) == 0, label + ": accepted water");
            require(fluids.drain(new FluidStack(Fluids.WATER, 19), action).isEmpty(), label + ": typed drain returned water");
            require(fluids.drain(19, action).isEmpty(), label + ": amount drain returned water");
        }
    }
    private static LevelChunk loaded(ServerLevel level, ChunkPos pos) {
        return level.getChunkSource().getChunkNow(pos.x, pos.z);
    }
    private static void elapsed(Fixture f, long first, int observations) {
        require(observations >= 45 && f.level.getGameTime() - first >= 45,
                "required 45 observations over 45 natural world ticks");
    }
    private static void unavailable(Fixture f, ChunkPos chunk) {
        require(!f.owned.contains(chunk), "fixture still owns unavailable chunk ticket");
        require(loaded(f.level, chunk) == null, "operation made absent/non-FULL chunk FULL");
        require(!f.level.getForcedChunks().contains(chunk.toLong()), "operation force-loaded unavailable chunk");
        assertNoTickets(f.level, chunk);
    }
    @SuppressWarnings("unchecked")
    private static void assertNoTickets(ServerLevel level, ChunkPos chunk) {
        try {
            Field managerField = ServerChunkCache.class.getDeclaredField("distanceManager");
            managerField.setAccessible(true);
            DistanceManager manager = (DistanceManager) managerField.get(level.getChunkSource());
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(manager);
            SortedArraySet<Ticket<?>> found = tickets.get(chunk.toLong());
            require(found == null || found.isEmpty(), "unavailable chunk acquired a direct ticket " + chunk);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect actual chunk tickets", exception);
        }
    }

    private static final class Fixture implements AutoCloseable {
        final GameTestHelper helper;
        final ServerLevel level;
        final int id;
        final BlockPos pos;
        final BlockPos itemPos;
        final BlockPos fluidPos;
        final ChunkPos hostChunk;
        final ChunkPos itemChunk;
        final ChunkPos fluidChunk;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> owned = new LinkedHashSet<>();
        MachineBlockEntity host;
        ChestBlockEntity chest;
        BlockEntity drum;
        boolean closed;

        Fixture(GameTestHelper helper, int id, BlockPos pos) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.id = id;
            this.pos = pos;
            itemPos = pos.east();
            fluidPos = pos.south();
            hostChunk = new ChunkPos(pos);
            itemChunk = new ChunkPos(itemPos);
            fluidChunk = new ChunkPos(fluidPos);
            ticket = TicketType.create("b04_filter_" + id, Comparator.comparingLong(ChunkPos::toLong));
        }
        void setup() {
            helper.testInfo.addListener(new GameTestListener() {
                @Override public void testStructureLoaded(GameTestInfo info) { }
                @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { close(); }
                @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { close(); }
                @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo next, GameTestRunner runner) { close(); }
            });
            ServerPlayer actor = null;
            try {
                require(Set.of(hostChunk, itemChunk, fluidChunk).size() == 3, "fixture must span three chunks");
                for (ChunkPos chunk : List.of(hostChunk, itemChunk, fluidChunk)) {
                    require(!level.getForcedChunks().contains(chunk.toLong()), "refusing preexisting force-loaded fixture chunk");
                    add(chunk);
                }
                require(level.getBlockState(pos).isAir() && level.getBlockState(itemPos).isAir()
                        && level.getBlockState(fluidPos).isAir(), "refusing occupied lifecycle fixture");
                host = placeMachine(helper, pos, id, Direction.EAST);
                level.setBlockAndUpdate(itemPos, Blocks.CHEST.defaultBlockState());
                chest = (ChestBlockEntity) level.getBlockEntity(itemPos);
                level.setBlockAndUpdate(fluidPos, machineBlock(32067).defaultBlockState());
                drum = level.getBlockEntity(fluidPos);
                require(chest != null && drum != null, "physical endpoints missing");
                actor = player(helper, pos);
                configure(actor, host);
                host.filter().setFront(Direction.EAST);
                host.filter().setSecond(Direction.SOUTH);
            } catch (RuntimeException | Error failure) {
                close();
                throw failure;
            } finally {
                closePlayer(actor);
            }
        }
        void add(ChunkPos chunk) {
            if (owned.add(chunk)) level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
            level.getChunk(chunk.x, chunk.z);
        }
        void drop(ChunkPos chunk) {
            if (owned.remove(chunk)) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            try {
                for (BlockPos at : List.of(itemPos, fluidPos, pos)) {
                    // Cleanup may load after the asserted observation window has ended.
                    level.getChunk(at.getX() >> 4, at.getZ() >> 4);
                    if (level.getBlockEntity(at) instanceof Container inventory) inventory.clearContent();
                    level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                }
                for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4))) drop.discard();
            } finally {
                for (ChunkPos chunk : Set.copyOf(owned)) drop(chunk);
            }
        }
    }
}
