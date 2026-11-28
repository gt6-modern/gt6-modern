// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.amount;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Authored native consumer tests; only ordinary server ticks collect environmental gas. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04VentCoverWorldGameTests {
    static final String BRONZE = "gt6modern:bronze_fluid_pipe";
    static final String CATALOG = B04PumpCoverAcquisitionGameTests.PIPE;
    static final String MACHINE = "gt6modern:machine/basic_processing/20351";
    static final int OFFER = 256000;
    private B04VentCoverWorldGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 1500, batch = "b04_vent_dimensions")
    public static void b04vent_three_native_dimensions_real_empty_hosts_global_clock(GameTestHelper h) {
        List<NativeFixture> fixtures = new ArrayList<>();
        List<BlockEntity> owners = new ArrayList<>();
        List<String> gases = List.of("air", "netherair", "enderair");
        var dimensions = List.of(Level.OVERWORLD, Level.NETHER, Level.END);
        var overworld = h.getLevel().getServer().getLevel(Level.OVERWORLD);
        require(overworld != null, "native Overworld clock");
        var clock = (net.minecraft.world.level.storage.ServerLevelData) overworld.getLevelData();
        long oldTime = clock.getGameTime(); int startTick = overworld.getServer().getTickCount();
        clock.setGameTime((long) startTick + 123);
        cleanup(h, () -> clock.setGameTime(oldTime + overworld.getServer().getTickCount() - startTick));
        for (int d = 0; d < dimensions.size(); d++) {
            var level = h.getLevel().getServer().getLevel(dimensions.get(d));
            require(level != null, "real native dimension must exist " + dimensions.get(d));
            // Vanilla native dimensions share level data; that real clock is offset from server ticks.
            var f = new NativeFixture(h, level, new BlockPos(992008, level.getMaxBuildHeight() - 12, 992008));
            fixtures.add(f);
            int n = 0;
            for (String id : List.of(BRONZE, CATALOG, MACHINE)) {
                var owner = f.place(f.base.offset(n++ * 4, 0, 0), id);
                installVent(f.actor, owner, Direction.DOWN, cover(1022));
                installStop(f.actor, owner, Direction.UP);
                require(amount(tank(owner)) == 0, "native source begins empty, never seeded"); owners.add(owner);
            }
            f.keepDimensionActive();
        }
        var ready = new Readiness(owners); Probe[] p = new Probe[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked)
            .thenExecute(() -> {
                long[] expected = new long[owners.size()]; boolean[] started = {false};
                p[0] = new Probe(h, 361, tick -> {
                    for (int i = 0; i < owners.size(); i++) {
                        var owner = owners.get(i); var level = (ServerLevel) owner.getLevel();
                        if (!started[0]) signal(level, owner, Direction.UP, true);
                        if (tick % 360 == 30) {
                            require(level.getGameTime() % 360 != 30, "real world time differs from global Vent phase");
                            int accepted = tank(owner).fill(gas(gases.get(i / 3), OFFER), IFluidHandler.FluidAction.SIMULATE);
                            require(accepted > 0 || expected[i] > 0, "registered host must admit its real native gas"); expected[i] += accepted;
                        }
                    }
                    started[0] = true;
                }, tick -> {
                    for (int i = 0; i < owners.size(); i++) {
                        var owner = owners.get(i);
                        require(!attachments(owner).hostState().stopped(), "controller runs before Vent pre-work");
                        require(amount(tank(owner)) == expected[i], "global server phase, independent of dimension gameTime " + i + " tick=" + tick);
                        if (expected[i] > 0) assertGas(tank(owner), gases.get(i / 3));
                    }
                });
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                for (var owner : owners) require(amount(tank(owner)) > 0, "real environmental consumer collected");
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1200, batch = "b04_vent_faces")
    public static void b04vent_six_faces_exact_phase_and_bottom_rejection_then_any(GameTestHelper h) {
        Fixture[] fixture = new Fixture[1]; List<BlockEntity> owners = new ArrayList<>();
        var ticket = TicketType.create("b04_vent_faces", Comparator.comparingLong(ChunkPos::toLong));
        Set<ChunkPos> ownedChunks = new LinkedHashSet<>();
        cleanup(h, () -> {
            try { if (fixture[0] != null) fixture[0].close(); }
            finally { for (var chunk : ownedChunks) h.getLevel().getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); }
        });
        Fixture f = new Fixture(h); fixture[0] = f;
        for (Direction side : Direction.values()) {
            var pos = f.origin.offset(side.ordinal() * 4, 0, 0);
            List<BlockPos> footprint = new ArrayList<>(); footprint.add(pos);
            for (Direction neighbor : Direction.values()) footprint.add(pos.relative(neighbor));
            for (var occupied : footprint) {
                var chunk = new ChunkPos(occupied);
                if (ownedChunks.add(chunk)) {
                    f.level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); f.level.getChunk(chunk.x, chunk.z);
                }
            }
            var owner = f.machine(pos, MACHINE);
            installVent(f.actor, owner, side, cover(1022));
            var controlPos = owner.getBlockPos().relative(controller(side));
            f.set(controlPos, f.level.getBlockState(controlPos));
            installStop(f.actor, owner, controller(side));
            f.set(owner.getBlockPos().relative(side), Blocks.AIR.defaultBlockState()); owners.add(owner);
        }
        var bottom = (MachineBlockEntity) owners.get(Direction.DOWN.ordinal());
        require(bottom.fluidHandler(Direction.DOWN).fill(gas("air", OFFER), IFluidHandler.FluidAction.SIMULATE) == 0
            && bottom.fluidHandler(null).fill(gas("air", OFFER), IFluidHandler.FluidAction.SIMULATE) == OFFER,
            "actual covered bottom output rejects fill while existing ANY input admits");
        var ready = new Readiness(owners); Probe[] p = new Probe[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> {
            int[] expected = new int[6]; boolean[] started = {false};
            p[0] = new Probe(h, 721, tick -> {
                for (Direction side : Direction.values()) {
                    var owner = owners.get(side.ordinal());
                    if (!started[0]) signal(f.level, owner, controller(side), true);
                    if (tick % 360 == 30 + 60 * side.ordinal()) expected[side.ordinal()] += OFFER;
                }
                started[0] = true;
            }, tick -> {
                for (Direction side : Direction.values()) require(amount(tank(owners.get(side.ordinal()))) == expected[side.ordinal()],
                    "literal legacy face phase " + side + " tick=" + tick);
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1700, batch = "b04_vent")
    public static void b04vent_nonair_collision_liquid_and_controller_gates(GameTestHelper h) {
        Fixture f = new Fixture(h); var owner = f.machine(f.origin, MACHINE);
        installVent(f.actor, owner, Direction.EAST, cover(1022));
        f.set(f.origin.above(), f.level.getBlockState(f.origin.above()));
        installStop(f.actor, owner, Direction.UP);
        for (Direction wall : Direction.values()) if (wall != Direction.WEST)
            f.set(f.origin.east().relative(wall), Blocks.STONE.defaultBlockState());
        var ready = new Readiness(List.of(owner)); Probe[] p = new Probe[1];
        var seq = h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked);
        // Torch is genuinely non-air and non-colliding; still a collectable environment.
        var states = List.of(Blocks.STONE.defaultBlockState(), Blocks.WATER.defaultBlockState(), Blocks.TORCH.defaultBlockState(), Blocks.AIR.defaultBlockState());
        int[] expected = {0};
        for (int stage = 0; stage < states.size(); stage++) {
            final int index = stage;
            seq.thenExecute(() -> {
                boolean[] started = {false}; int[] observed = {0};
                p[0] = new Probe(h, 361, tick -> {
                    if (!started[0]) {
                        f.set(f.origin.east().below(), Blocks.STONE.defaultBlockState()); f.set(f.origin.east(), states.get(index));
                        signal(f.level, owner, Direction.UP, index != 3); started[0] = true;
                    }
                    if (index == 2 && tick % 360 == 330) expected[0] += OFFER;
                }, tick -> {
                    require(amount(tank(owner)) == expected[0], "environment or stopped gate stage=" + index);
                    if (index == 2) require(!f.level.getBlockState(f.origin.east()).isAir()
                        && VentCoverRuntime.collectableAir(f.level, f.origin.east()), "real torch remains eligible non-air");
                    if (index == 3) require(attachments(owner).hostState().stopped(), "actual controller stop suppresses collection");
                    if (++observed[0] == 361) signal(f.level, owner, Direction.UP, false);
                });
            }).thenWaitUntil(() -> p[0].await());
        }
        seq.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1300, batch = "b04_vent")
    public static void b04vent_bronze_partial_then_full_from_prior_environmental_gas(GameTestHelper h) {
        Fixture f = new Fixture(h); f.set(f.origin, state(BRONZE)); var owner = f.level.getBlockEntity(f.origin);
        installVent(f.actor, owner, Direction.EAST, cover(1022));
        f.set(f.origin.above(), f.level.getBlockState(f.origin.above()));
        installStop(f.actor, owner, Direction.UP);
        var ready = new Readiness(List.of(owner)); Probe[] p = new Probe[1]; int capacity = tank(owner).getTankCapacity(0);
        require(capacity > 123 && capacity < OFFER, "finite Bronze lane makes a partial offer observable");
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> {
            boolean[] started = {false}; int[] expected = {0};
            p[0] = new Probe(h, 361, tick -> {
                if (!started[0]) { signal(f.level, owner, Direction.UP, true); started[0] = true; }
                if (tick % 360 == 330) expected[0] = capacity;
            }, tick -> require(amount(tank(owner)) == expected[0], "empty real Bronze fills only to existing finite capacity"));
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            // Withdraw in observed Pre so no unobserved due tick can refill between stages.
            int[] expected = {capacity - 123}; boolean[] withdrawn = {false};
            p[0] = new Probe(h, 721, tick -> {
                if (!withdrawn[0]) {
                    require(tank(owner).drain(123, IFluidHandler.FluidAction.EXECUTE).getAmount() == 123, "remove exactly 123 of real collected gas, never a fixture seed");
                    withdrawn[0] = true;
                }
                if (tick % 360 == 330) expected[0] = capacity;
            },
                tick -> require(amount(tank(owner)) == expected[0], "partial123 then full zero, exact native capacity balance"));
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1000, batch = "b04_vent_catalog_pipe_contract")
    public static void b04vent_catalog_gas_admission_leak_overheat_and_separate_bronze_lane(GameTestHelper h) {
        var overworld = h.getLevel().getServer().getLevel(Level.OVERWORLD);
        var nether = h.getLevel().getServer().getLevel(Level.NETHER);
        require(overworld != null && nether != null, "native material-policy dimensions");
        var a = new NativeFixture(h, overworld, new BlockPos(996008, overworld.getMaxBuildHeight() - 12, 996008));
        var b = new NativeFixture(h, nether, new BlockPos(996008, nether.getMaxBuildHeight() - 12, 996008));
        var wood = (CatalogTransportBlockEntity) a.place(a.base, "gt6modern:transport/fluid_pipe/26002");
        var rubber = (CatalogTransportBlockEntity) b.place(b.base, "gt6modern:transport/fluid_pipe/26522");
        var bronze = b.place(b.base.south(4), BRONZE);
        installVent(a.actor, wood, Direction.EAST, cover(1022)); installStop(a.actor, wood, Direction.UP);
        for (var owner : List.of(rubber, bronze)) { installVent(b.actor, owner, Direction.EAST, cover(1022)); installStop(b.actor, owner, Direction.UP); }
        a.keepDimensionActive(); b.keepDimensionActive();
        require(!wood.definition().hasFlag("GAS_PROOF") && wood.definition().maximumTemperature() >= 300,
            "real wood is gas-permeable but within air temperature limit");
        require(rubber.definition().hasFlag("GAS_PROOF") && rubber.definition().maximumTemperature() == 350,
            "real rubber is gas-proof but below native370K Nether air");
        require(tank(wood).fill(gas("air", OFFER), IFluidHandler.FluidAction.SIMULATE) == 300
            && tank(rubber).fill(gas("netherair", OFFER), IFluidHandler.FluidAction.SIMULATE) == 600
            && tank(bronze).fill(gas("netherair", OFFER), IFluidHandler.FluidAction.SIMULATE) == 900,
            "catalog admission and separate original Bronze capacity");
        var pool = org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(overworld);
        var air = gas("air", 1); var netherAir = gas("netherair", 1);
        long airBefore = B04PumpCoverWorldGameTests.poolQuantity(pool, air);
        long netherBefore = B04PumpCoverWorldGameTests.poolQuantity(pool, netherAir);
        var ready = new Readiness(List.of(wood, rubber, bronze)); Probe[] p = new Probe[1];
        h.startSequence().thenWaitUntil(ready::visible).thenExecute(ready::drainEntityIo).thenWaitUntil(ready::ticked).thenExecute(() -> {
            boolean[] opened = {false}; int[] expected = {0};
            p[0] = new Probe(h, 360, tick -> {
                if (!opened[0]) { signal(overworld, wood, Direction.UP, true); signal(nether, rubber, Direction.UP, true); signal(nether, bronze, Direction.UP, true); opened[0] = true; }
                if (tick % 360 == 330) expected[0] = 900;
            }, tick -> {
                boolean woodCurrent = overworld.getBlockEntity(wood.getBlockPos()) == wood && !wood.isRemoved();
                boolean rubberCurrent = nether.getBlockEntity(rubber.getBlockPos()) == rubber && !rubber.isRemoved();
                require(woodCurrent, "300 K air cannot overheat wood");
                long airRecovered = B04PumpCoverWorldGameTests.poolQuantity(pool, air) - airBefore;
                long netherRecovered = B04PumpCoverWorldGameTests.poolQuantity(pool, netherAir) - netherBefore;
                int woodStored = amount(tank(wood)); int rubberStored = rubberCurrent ? amount(tank(rubber)) : 0;
                require(woodStored + airRecovered == (expected[0] == 0 ? 0 : 300), "Vent air admission and leakage conserve actual components");
                require(rubberStored + netherRecovered == (expected[0] == 0 ? 0 : 600), "hot Vent gas remains stored or is recovered on melting");
                if (woodStored > 0) assertGas(tank(wood), "air");
                if (rubberStored > 0) assertGas(tank(rubber), "netherair");
                require(amount(tank(bronze)) == expected[0], "separate original Bronze lane gains no catalog thermal restriction");
                if (expected[0] > 0) assertGas(tank(bronze), "netherair");
            });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(B04PumpCoverWorldGameTests.poolQuantity(pool, air) > airBefore, "actual Vent air leaked from wood into the pool");
            require(amount(tank(bronze)) > 0, "actual Nether environment consumed by original Bronze lane");
        }).thenSucceed();
    }

    static Direction controller(Direction vent) { return vent == Direction.UP ? Direction.NORTH : Direction.UP; }
    static SideAttachmentComponent attachments(BlockEntity owner) { return ((SideAttachmentHost) owner).attachments(); }
    static void installVent(ServerPlayer actor, BlockEntity owner, Direction face, ItemStack supplied) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(false);
        int count = supplied.getCount(); actor.setItemInHand(InteractionHand.MAIN_HAND, supplied); use(actor, owner.getBlockPos(), face); actor.closeContainer();
        require(actor.getMainHandItem().getCount() == count - 1 && attachments(owner).attachment(AttachmentDirections.attachmentSide(face)).orElseThrow().id()
            .equals(AttachmentId.gt6Modern("cover_vent")), "paid survival existing1022 installation; item fixture is not natural acquisition");
    }
    static void installStop(ServerPlayer actor, BlockEntity owner, Direction side) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025));
        use(actor, owner.getBlockPos(), side); actor.closeContainer(); require(actor.getMainHandItem().isEmpty(), "paid real1025 controller");
        signal((ServerLevel) owner.getLevel(), owner, side, false);
    }
    static void signal(ServerLevel level, BlockEntity owner, Direction side, boolean on) {
        level.setBlockAndUpdate(owner.getBlockPos().relative(side), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
    }
    static IFluidHandler tank(BlockEntity owner) {
        if (owner instanceof BronzeFluidPipeBlockEntity pipe) return pipe.fluidHandler(null);
        if (owner instanceof CatalogTransportBlockEntity pipe) return pipe.fluidHandler(null);
        return ((MachineBlockEntity) owner).fluidHandler(null);
    }
    static FluidStack gas(String path, int amount) {
        var id = ResourceLocation.parse("gt6modern:" + path); var fluid = BuiltInRegistries.FLUID.get(id);
        require(BuiltInRegistries.FLUID.getKey(fluid).equals(id), "exact registered environmental gas " + id); return new FluidStack(fluid, amount);
    }
    static void assertGas(IFluidHandler handler, String path) {
        for (int i = 0; i < handler.getTanks(); i++) if (!handler.getFluidInTank(i).isEmpty()) require(
            BuiltInRegistries.FLUID.getKey(handler.getFluidInTank(i).getFluid()).equals(ResourceLocation.parse("gt6modern:" + path)), "exact environmental identity");
    }
    static long ticks(BlockEntity owner) {
        if (owner instanceof BronzeFluidPipeBlockEntity pipe) return pipe.observedServerTicks();
        if (owner instanceof CatalogTransportBlockEntity pipe) return pipe.observedServerTicks();
        return ((MachineBlockEntity) owner).observedServerTicks();
    }
    /** Futures, physical visibility, entity IO, then a new natural tick, including after reload. */
    static final class Readiness {
        final List<BlockEntity> owners; final long[] before;
        Readiness(List<BlockEntity> owners) {
            this.owners = List.copyOf(owners); before = new long[owners.size()];
            owners.stream().map(o -> (ServerLevel) o.getLevel()).distinct().forEach(l -> l.getChunkSource().save(true));
        }
        void visible() {
            for (var owner : owners) {
                var l = (ServerLevel) owner.getLevel(); var pos = owner.getBlockPos(); var c = l.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                require(c != null && c.getBlockEntity(pos) == owner && VentCoverHosts.current(l, owner)
                    && c.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING) && l.isPositionEntityTicking(pos), "await actual current owner visibility dimension=" + l.dimension().location() + " pos=" + pos
                        + " status=" + (c == null ? "unloaded" : c.getFullStatus()) + " entityTicking=" + l.isPositionEntityTicking(pos));
            }
        }
        void drainEntityIo() {
            owners.stream().map(o -> (ServerLevel) o.getLevel()).distinct().forEach(l -> l.save(null, true, false));
            for (int i = 0; i < owners.size(); i++) before[i] = ticks(owners.get(i));
        }
        void ticked() {
            visible();
            for (int i = 0; i < owners.size(); i++) {
                var o = owners.get(i); var l = (ServerLevel) o.getLevel();
                require(l.areEntitiesLoaded(new ChunkPos(o.getBlockPos()).toLong()) && ticks(o) > before[i]
                    && attachments(o).hostState().stopped(), "await fresh natural stopped tick after entity IO");
            }
        }
    }
    static final class NativeFixture {
        final ServerLevel level; final BlockPos base; final ChunkPos chunk; final ServerPlayer actor;
        final TicketType<ChunkPos> ticket; final List<BlockPos> positions = new ArrayList<>();
        final Set<ChunkPos> ownedChunks = new LinkedHashSet<>();
        boolean registeredPresence;
        NativeFixture(GameTestHelper h, ServerLevel level, BlockPos base) {
            this.level = level; this.base = base; chunk = new ChunkPos(base);
            ticket = TicketType.create("b04_vent_native", Comparator.comparingLong(ChunkPos::toLong));
            retain(base);
            actor = player(level, base);
            cleanup(h, () -> {
                if (registeredPresence) level.removePlayerImmediately(actor, Entity.RemovalReason.DISCARDED);
                close(actor);
                require(!level.players().contains(actor), "dimension presence removed during fixture cleanup");
                for (var owned : ownedChunks) { level.getChunkSource().addRegionTicket(ticket, owned, 2, owned); level.getChunk(owned.x, owned.z); }
                for (var p : positions) { level.removeBlockEntity(p); level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()); }
                for (var owned : ownedChunks) level.getChunkSource().removeRegionTicket(ticket, owned, 2, owned);
            });
        }
        void keepDimensionActive() {
            // Paid survival installation is already complete. This observer only prevents
            // native empty-dimension idling; it never performs a survival/tool assertion.
            actor.setGameMode(GameType.SPECTATOR);
            level.addNewPlayer(actor); registeredPresence = true;
            require(level.players().contains(actor), "real dimension presence registered");
        }
        private void retain(BlockPos p) {
            var owned = new ChunkPos(p);
            require(!level.getForcedChunks().contains(owned.toLong()), "fixture must not use a persisted forced chunk");
            if (ownedChunks.add(owned)) {
                level.getChunkSource().addRegionTicket(ticket, owned, 2, owned); level.getChunk(owned.x, owned.z);
            }
        }
        BlockEntity place(BlockPos p, String id) {
            retain(p);
            for (Direction side : Direction.values()) retain(p.relative(side));
            for (Direction side : Direction.values()) { var neighbor = p.relative(side); require(level.isEmptyBlock(neighbor), "native fixture neighbor occupied"); positions.add(neighbor); }
            require(level.isEmptyBlock(p), "native fixture owner occupied"); positions.add(p); level.setBlockAndUpdate(p, state(id));
            var owner = level.getBlockEntity(p); require(owner != null && VentCoverHosts.supports(owner), "real finite Vent host"); return owner;
        }
    }
}
