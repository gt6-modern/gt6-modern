// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingInventory;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import static org.gt6modern.neoforge.gametest.B02AdvancedManufacturingGameTests.check;
import static org.gt6modern.neoforge.gametest.B02AdvancedManufacturingGameTests.fluid;

/** Supplied noble gas, alloy, seed, machines and energy; not natural acquisition or survival closure. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02RedstoneCrystalSupplyLifecycleGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(603040, 300, 603040);
    private static final BlockPos CUTTER = BASE.offset(2, 0, 0);
    private static final BlockPos MARKER = BASE.offset(8, 0, 0);
    private static final long TOTAL_HU = 72000L * 16;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2500, manualOnly = true)
    public void prepareSuppliedRedstoneAlloyCrystallisationAfterActualChunkEviction(GameTestHelper helper) {
        var level = helper.getLevel();
        force(level, true);
        check(level.getBlockState(BASE).isAir() && level.getBlockState(MARKER).isAir(), "requires fresh disposable crystal world");
        place(level, BASE, 20251);
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var machine = machine(level, BASE);
        var marker = new CompoundTag();
        marker.putString("process", PROCESS); marker.putString("run", UUID.randomUUID().toString());
        long[] released = {0};
        helper.startSequence().thenWaitUntil(() ->
            check(machine.observedServerTicks() >= 20, "waiting actual remote machine ticks: " + machine.observedServerTicks())
        ).thenExecute(() -> {
            check(machine.basicProcessing().state().phase() == ProcessingPhase.IDLE, "empty crucible started a recipe");
            var input = machine.itemHandler(Direction.UP);
            check(input.insertItem(0, new ItemStack(Items.COBBLESTONE), true).getCount() == 1, "wrong source item was admitted");
            check(input.insertItem(0, material("dust_tiny", 1), false).isEmpty(), "seed rejected");
            fill(level, BASE, "molten.redstonealloy", 559);
            fill(level, BASE, "helium", 1000);
        }).thenIdle(20).thenExecute(() -> {
            check(machine.basicProcessing().state().phase() == ProcessingPhase.IDLE, "insufficient molten input started recipe");
            check(ItemStack.matches(machine.basicProcessing().inventory().getStackInSlot(0), material("dust_tiny", 1)), "insufficient recipe consumed seed");
            check(fluidTotal(machine) == 1559, "insufficient recipe consumed fluids");
            fill(level, BASE, "molten.redstonealloy", 1);
        }).thenWaitUntil(() -> {
            var state = machine.basicProcessing().state();
            check(state.phase() == ProcessingPhase.PROCESSING, "waiting registered crystal recipe admission");
            check(GameTestAssertions.present(state.selectedRecipeId(), "B02RedstoneCrystalSupplyLifecycleGameTests.java:81: state.selectedRecipeId()").toString().contains("source_0685/helium"), "wrong published crystal recipe");
            check(state.progressTicks() == 0 && state.durationTicks() == 72000 && state.energyUnitsPerTick() == 16, "source duration/physical HU contract changed");
        }).thenExecute(() -> {
            check(offer(level, BASE, Direction.DOWN, 1600, 1) == 1600, "partial HU budget rejected");
        }).thenWaitUntil(() -> {
            check(machine.basicProcessing().state().progressTicks() == 100, "waiting one hundred actual crystal work ticks");
            check(machine.basicProcessing().energyBuffer().storedUnits() == 0, "partial job must be starved before eviction");
        }).thenExecute(() -> {
            inputsEmpty(machine);
            marker.putString("phase", "prepared"); marker.putLong("paid_hu", 1600);
            marker.putLong("progress", 100); marker.putLong("duration", 72000);
            marker.putString("recipe", GameTestAssertions.present(machine.basicProcessing().state().selectedRecipeId(), "B02RedstoneCrystalSupplyLifecycleGameTests.java:92: machine.basicProcessing().state().selectedRecipeId()").toString());
            write(level, marker);
            level.getChunkSource().save(true);
            released[0] = level.getGameTime();
            force(level, false);
        }).thenWaitUntil(() -> {
            var chunk = new ChunkPos(BASE);
            check(level.getGameTime() - released[0] < 1800, "crystal chunk eviction exceeded bound");
            check(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && machine.isRemoved(), "waiting actual crystal chunk eviction");
        }).thenExecute(() -> {
            // Never reload the evicted checkpoint in prepare.
            level.getChunkSource().save(true);
            helper.succeed();
            com.mojang.logging.LogUtils.getLogger().info("B02_REDSTONE_CRYSTAL_RESTART_PREPARED process={} run={} progress=100 paidHU=1600", PROCESS, marker.getString("run"));
        });
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 76000, manualOnly = true)
    public void independentRestartFinishesRedstoneCrystalAndCutsTinyPlates(GameTestHelper helper) {
        var level = helper.getLevel();
        force(level, true);
        var marker = read(level);
        check(marker.getString("phase").equals("prepared") && !marker.getString("process").equals(PROCESS), "requires same checkpoint in independent JVM");
        var crucible = machine(level, BASE);
        var state = crucible.basicProcessing().state();
        long restoredProgress = state.progressTicks();
        long restoredBuffer = crucible.basicProcessing().energyBuffer().storedUnits();
        check(state.phase() == ProcessingPhase.PROCESSING && restoredProgress >= 100 && restoredProgress < 72000
            && state.durationTicks() == 72000 && state.energyUnitsPerTick() == 16
            && state.selectedRecipeId().orElseThrow().toString().equals(marker.getString("recipe"))
            && marker.getString("recipe").endsWith("source_0685/helium"), "restored actual pending recipe/progress changed");
        check(marker.getLong("paid_hu") == 1600 && marker.getLong("progress") == 100
            && marker.getLong("duration") == 72000, "controlled prepare evidence changed");
        UUID.fromString(marker.getString("run"));
        UUID.fromString(marker.getString("process"));
        inputsEmpty(crucible);
        var pending = crucible.basicProcessing().save(level.registryAccess()).getList("universal_pending_items", 10);
        check(pending.size() == 1 && ItemStack.matches(ItemStack.parseOptional(level.registryAccess(), pending.getCompound(0)),
            material("boule_gt", 1)), "saved pending actual boule changed");
        // The independent external receipt is fixed before launch, never inferred from this candidate state.
        String expectedRun = System.getProperty("gt6modern.crystal.expectedRun", "");
        String expectedPrepare = System.getProperty("gt6modern.crystal.expectedPrepareProcess", "");
        String expectedPayment = System.getProperty("gt6modern.crystal.expectedPaidHu", "");
        boolean continuedAfterInterruption = !expectedRun.isEmpty() || !expectedPrepare.isEmpty() || !expectedPayment.isEmpty();
        long restoredPaid;
        if (continuedAfterInterruption) {
            check(!expectedRun.isEmpty() && !expectedPrepare.isEmpty() && !expectedPayment.isEmpty(), "incomplete frozen checkpoint receipt");
            long expectedPaid = Long.parseLong(expectedPayment);
            UUID.fromString(expectedRun); UUID.fromString(expectedPrepare);
            check(matchesFrozenCheckpoint(marker.getString("run"), marker.getString("process"), restoredProgress, restoredBuffer,
                expectedRun, expectedPrepare, expectedPaid), "restored state differs from independent frozen checkpoint receipt");
            restoredPaid = expectedPaid;
        } else {
            check(restoredProgress == 100 && restoredBuffer == 0, "controlled restart requires original 100tick/1600HU checkpoint");
            restoredPaid = 1600;
        }
        // Regression for review P2: plausible source progress alone must never mint prior payment.
        check(!matchesFrozenCheckpoint("run", "prepare", 71900, 0, "run", "prepare", 478704), "forged high progress minted paid HU");
        check(!matchesFrozenCheckpoint("wrong-run", "prepare", 27519, 38400, "run", "prepare", 478704), "wrong run accepted frozen payment");
        check(!matchesFrozenCheckpoint("run", "wrong-prepare", 27519, 38400, "run", "prepare", 478704), "wrong prepare identity accepted frozen payment");
        check(matchesFrozenCheckpoint("run", "prepare", 27519, 38400, "run", "prepare", 478704)
            && matchesFrozenCheckpoint("run", "prepare", 27620, 36784, "run", "prepare", 478704), "legitimate startup work did not conserve frozen payment");
        // Initial controlled restart adds declared blockers; interrupted continuation must retain them.
        for (int slot = BasicProcessingInventory.OUTPUT_START; slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            var existing = crucible.basicProcessing().inventory().getStackInSlot(slot);
            if (continuedAfterInterruption) check(existing.is(Items.COBBLESTONE) && existing.getCount() == 64, "interrupted output blocker changed");
            else {
                check(existing.isEmpty(), "prepared output slot not empty");
                crucible.basicProcessing().inventory().setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
        }
        check(chest(level).getItem(14).isEmpty() && chest(level).getItem(15).isEmpty(), "checkpoint already contains manufactured final output");
        com.mojang.logging.LogUtils.getLogger().info("B02_REDSTONE_CRYSTAL_CONTINUATION process={} prepareProcess={} run={} progress={} bufferHU={} durablePaidHU={} extraInterruption={}",
            PROCESS, marker.getString("process"), marker.getString("run"), restoredProgress, restoredBuffer, restoredPaid, continuedAfterInterruption);
        long start = level.getGameTime();
        long[] paid = {restoredPaid};
        String ledger = System.getProperty("gt6modern.crystal.paymentLedger", "");
        String ledgerIdentity = marker.getString("run") + "\t" + marker.getString("process") + "\t" + PROCESS;
        if (!ledger.isEmpty()) appendPayment(ledger, "v1\t" + ledgerIdentity + "\t0\t0\t" + restoredPaid, true);
        long[] paymentSequence = {0};
        helper.startSequence().thenWaitUntil(() -> {
            long accepted = offer(level, BASE, Direction.DOWN, TOTAL_HU - paid[0], 1);
            check(accepted >= 0 && accepted <= TOTAL_HU - paid[0], "actual HU acceptance exceeded remaining source payment");
            paid[0] += accepted;
            if (!ledger.isEmpty() && accepted > 0) appendPayment(ledger, "v1\t" + ledgerIdentity + "\t"
                + (++paymentSequence[0]) + "\t" + accepted + "\t" + paid[0], false);
            check(crucible.basicProcessing().state().phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting ordinary seventy-two-thousand-tick crystallisation");
        }).thenIdle(20).thenExecute(() -> {
            check(level.getGameTime() - start >= 72000 - restoredProgress, "crystal processing bypassed real elapsed ticks");
            check(paid[0] == TOTAL_HU && crucible.basicProcessing().energyBuffer().storedUnits() == 0, "crystal HU conservation failed");
            check(crucible.basicProcessing().state().phase() == ProcessingPhase.OUTPUT_BLOCKED
                && crucible.basicProcessing().state().progressTicks() == 72000, "blocked output lost completed work");
            for (int slot = 0; slot < BasicProcessingInventory.OUTPUT_SLOTS; slot++) {
                var blocker = crucible.itemHandler(Direction.DOWN).extractItem(slot, 64, false);
                check(blocker.is(Items.COBBLESTONE) && blocker.getCount() == 64, "blocked storage changed");
                // These supplied blockers are explicitly returned to the harness chest, not voided.
                chest(level).setItem(2 + slot, blocker);
            }
            chest(level).setChanged();
        }).thenWaitUntil(() -> {
            check(ItemStack.matches(crucible.itemHandler(Direction.DOWN).getStackInSlot(0), material("boule_gt", 1)), "waiting actual unblocked boule");
        }).thenExecute(() -> {
            var boule = extract(crucible, "boule_gt", 1);
            inputsEmpty(crucible); outputsEmpty(crucible);
            check(crucible.basicProcessing().state().phase() == ProcessingPhase.IDLE, "crystal completion not committed");
            place(level, CUTTER, 20061);
            cut(helper, boule, 192, 192, "plate_gem", 4, 0, () -> {
                var cutter = machine(level, CUTTER);
                var plates = extract(cutter, "plate_gem", 4);
                cut(helper, plates, 1024, 1024, "plate_gem_tiny", 32, 4, () -> {
                    var tiny = extract(cutter, "plate_gem_tiny", 32);
                    var residue = extract(cutter, "dust_tiny", 4);
                    chest(level).setItem(14, tiny); chest(level).setItem(15, residue); chest(level).setChanged();
                    helper.startSequence().thenIdle(20).thenExecute(() -> {
                        outputsEmpty(crucible); outputsEmpty(cutter); inputsEmpty(cutter);
                        check(crucible.basicProcessing().energyBuffer().storedUnits() == 0
                            && cutter.basicProcessing().energyBuffer().storedUnits() == 0, "repeat guard energy changed");
                        marker.putString("phase", "verified"); marker.putString("verify_process", PROCESS);
                        marker.putLong("paid_hu", paid[0]); marker.putLong("paid_ru", 38912);
                        marker.putBoolean("extra_interruption", continuedAfterInterruption);
                        marker.putLong("restored_progress", restoredProgress); marker.putLong("restored_buffer_hu", restoredBuffer);
                        marker.putLong("restored_durable_paid_hu", restoredPaid);
                        marker.putInt("water_mb", 1216); marker.putInt("tiny_plates", 32); marker.putInt("tiny_dust_residues", 4);
                        write(level, marker); level.getChunkSource().save(true);
                        force(level, false);
                        helper.succeed();
                        com.mojang.logging.LogUtils.getLogger().info("B02_REDSTONE_CRYSTAL_RESTART_VERIFIED process={} run={} tinyPlates=32 residues=4 paidHU={} paidRU=38912", PROCESS, marker.getString("run"), paid[0]);
                    });
                });
            });
        });
    }

    private static void cut(GameTestHelper helper, ItemStack actualInput, int water, int duration,
                            String outputForm, int outputCount, int residueCount, Runnable done) {
        var level = helper.getLevel();
        var cutter = machine(level, CUTTER);
        long[] paid = {0};
        long start = level.getGameTime();
        helper.startSequence().thenWaitUntil(() -> check(cutter.observedServerTicks() > 0, "waiting actual cutter admission binding"))
            .thenExecute(() -> {
                check(cutter.itemHandler(Direction.UP).insertItem(0, actualInput, false).isEmpty(), "actual manufactured cutter input rejected");
                fill(level, CUTTER, "water", water);
            }).thenWaitUntil(() -> {
                paid[0] += offer(level, CUTTER, cutter.facing().getOpposite(), duration * 32L - paid[0], 32);
                check(count(cutter, outputForm) == outputCount && count(cutter, "dust_tiny") == residueCount, "waiting actual cutter output and all source residue");
            }).thenExecute(() -> {
                check(level.getGameTime() - start >= duration, "cutter bypassed ordinary ticks");
                check(paid[0] == duration * 32L && cutter.basicProcessing().energyBuffer().storedUnits() == 0, "cutter RU conservation failed");
                inputsEmpty(cutter);
                done.run();
            });
    }

    // Test-only external receipt. A crash between receive, fsync and world save is not
    // repaired from candidate progress: the driver must reject any ledger/save mismatch.
    private static void appendPayment(String destination, String row, boolean first) {
        var options = first
            ? new StandardOpenOption[] {StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE}
            : new StandardOpenOption[] {StandardOpenOption.WRITE, StandardOpenOption.APPEND};
        try (var channel = FileChannel.open(Path.of(destination), options)) {
            var bytes = ByteBuffer.wrap((row + "\n").getBytes(StandardCharsets.UTF_8));
            while (bytes.hasRemaining()) channel.write(bytes);
            channel.force(true);
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot persist actual accepted HU receipt", failure);
        }
    }

    private static boolean matchesFrozenCheckpoint(String run, String prepare, long progress, long buffer,
                                                   String expectedRun, String expectedPrepare, long expectedPaid) {
        return run.equals(expectedRun) && prepare.equals(expectedPrepare)
            && progress >= 100 && progress < 72000 && buffer >= 0 && buffer <= TOTAL_HU
            && expectedPaid >= 1600 && expectedPaid <= TOTAL_HU && progress * 16 + buffer == expectedPaid;
    }

    private static long offer(ServerLevel level, BlockPos pos, Direction side, long remaining, long size) {
        if (remaining == 0) return 0;
        var capability = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        check(capability != null, "source energy side missing");
        var result = capability.receive(new EnergyPacket(capability.energyType(), size, remaining / size), false);
        check(!result.overcharged(), "source-sized energy overcharged fixture");
        return result.acceptedPackets() * size;
    }
    private static void fill(ServerLevel level, BlockPos pos, String name, int amount) {
        var volume = fluid(name, amount);
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        check(handler != null && handler.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(volume.fluidId().toString())), amount),
            IFluidHandler.FluidAction.EXECUTE) == amount, "exact supplied fluid rejected: " + name);
    }
    private static ItemStack material(String form, int count) { return MaterialFormStacks.create(MaterialId.gt6Modern("redstone_alloy"), form, count); }
    private static MachineBlockEntity machine(ServerLevel level, BlockPos pos) {
        check(level.getBlockEntity(pos) instanceof MachineBlockEntity, "source machine missing");
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }
    private static void place(ServerLevel level, BlockPos pos, int id) {
        check(level.getBlockState(pos).isAir(), "would overwrite prior fixture or outputs");
        level.setBlockAndUpdate(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get().defaultBlockState());
    }
    private static int count(MachineBlockEntity machine, String form) {
        int total = 0;
        for (int slot = 0; slot < BasicProcessingInventory.OUTPUT_SLOTS; slot++) {
            var stack = machine.itemHandler(Direction.DOWN).getStackInSlot(slot);
            if (ItemStack.isSameItemSameComponents(stack, material(form, 1))) total += stack.getCount();
        }
        return total;
    }
    private static ItemStack extract(MachineBlockEntity machine, String form, int expected) {
        check(count(machine, form) == expected, "exact manufactured output count differs: " + form);
        ItemStack result = ItemStack.EMPTY;
        for (int slot = 0; slot < BasicProcessingInventory.OUTPUT_SLOTS; slot++) {
            var handler = machine.itemHandler(Direction.DOWN);
            if (!ItemStack.isSameItemSameComponents(handler.getStackInSlot(slot), material(form, 1))) continue;
            var extracted = handler.extractItem(slot, expected, false);
            if (result.isEmpty()) result = extracted; else result.grow(extracted.getCount());
        }
        check(result.getCount() == expected, "extraction lost actual output");
        return result;
    }
    private static int fluidTotal(MachineBlockEntity machine) {
        var input = machine.basicProcessing().fluids().inputView(); int result = 0;
        for (int tank = 0; tank < input.getTanks(); tank++) result += input.getFluidInTank(tank).getAmount();
        return result;
    }
    private static void inputsEmpty(MachineBlockEntity machine) {
        for (int slot = 0; slot < BasicProcessingInventory.INPUT_SLOTS; slot++) check(machine.basicProcessing().inventory().getStackInSlot(slot).isEmpty(), "paid source input retained");
        check(fluidTotal(machine) == 0, "paid source fluid retained");
    }
    private static void outputsEmpty(MachineBlockEntity machine) {
        for (int slot = 0; slot < BasicProcessingInventory.OUTPUT_SLOTS; slot++) check(machine.itemHandler(Direction.DOWN).getStackInSlot(slot).isEmpty(), "unexpected or repeated manufactured output");
    }
    private static void force(ServerLevel level, boolean active) { var chunk = new ChunkPos(BASE); level.setChunkForced(chunk.x, chunk.z, active); }
    private static Container chest(ServerLevel level) { check(level.getBlockEntity(MARKER) instanceof Container, "checkpoint chest missing"); return (Container) level.getBlockEntity(MARKER); }
    private static void write(ServerLevel level, CompoundTag marker) {
        var paper = new ItemStack(Items.PAPER); paper.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        chest(level).setItem(0, paper); chest(level).setChanged();
    }
    private static CompoundTag read(ServerLevel level) {
        var paper = chest(level).getItem(0); check(paper.has(DataComponents.CUSTOM_DATA), "checkpoint marker missing");
        return paper.get(DataComponents.CUSTOM_DATA).copyTag();
    }
}
