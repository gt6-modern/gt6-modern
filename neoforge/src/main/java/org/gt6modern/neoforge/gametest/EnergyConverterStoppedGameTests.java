// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B00 defect 3, complete native regressions in both persisted schema versions
 * (v1 with schema_version/machine_id, v0 with those keys stripped from the
 * converter compound only). A stopped converter rejects current input
 * admission in both simulate and execute for normal and oversized packets
 * without any payload mutation and without overload escalation, keeps its
 * family advertisement, yet continues its buffered conversion pass every
 * explicit serverTick: ordinary conversion still emits through the front,
 * waste conversion still drains the buffer. Afterwards every scenario resumes:
 * a resumed converter accepts a recommended packet through the same cached
 * handler, and its whole snapshot is unchanged by simulate but reflects the
 * execute. All three families (transformer, laser, heater) prove resume.
 *
 * <p>All timing is explicit via the static {@code serverTick} entry point; the
 * dedicated compound is snapshotted through {@code saveWithFullMetadata} to
 * prove atomicity, and the front cell is inspected through its real injection
 * gate (a passive EU8/LU cell takes an 8-elem / 1-count packet — the four 8-EU
 * packets the transformer emits).</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyConverterStoppedGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String DATA = "gt6modern_energy_converter";
    private static final ResourceLocation TRANSFORMER = ResourceLocation.parse("gt6modern:machine/energy_converter/10040");
    private static final ResourceLocation HEATER = ResourceLocation.parse("gt6modern:machine/energy_converter/10001");
    private static final ResourceLocation LASER = ResourceLocation.parse("gt6modern:machine/laser_chain/10101");
    private static final ResourceLocation EU_SINK = ResourceLocation.parse("gt6modern:machine/battery_box/14000");
    private static final ResourceLocation LU_SINK = ResourceLocation.parse("gt6modern:machine/battery_box/14500");

    private record Fixture(EnergyConverterBlockEntity converter, PassiveBatteryBlockEntity sink,
                           Gt6EnergyHandler rear, BlockPos pos) {
    }

    private static Gt6EnergyHandler inputAt(GameTestHelper helper, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), side);
        if (handler == null) {
            throw new GameTestAssertException("converter exposed no expected input handler");
        }
        return handler;
    }

    /** Seeds owned fields and cache handler before stopping. Invariant or default conversion. */
    private static Fixture build(GameTestHelper helper, ResourceLocation converterId,
                                 ResourceLocation sinkId, long stored, long totalEmitted) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(converterId).get().defaultBlockState());
        EnergyConverterBlockEntity converter = (EnergyConverterBlockEntity) helper.getBlockEntity(pos);
        Gt6EnergyHandler rear = inputAt(helper, pos, converterId.equals(TRANSFORMER) ? Direction.NORTH : Direction.SOUTH);

        PassiveBatteryBlockEntity sink = null;
        if (sinkId != null) {
            BlockPos front = converterId.equals(TRANSFORMER) ? pos.south() : pos.north();
            helper.setBlock(front, Gt6Blocks.machineBlocks().get(sinkId).get().defaultBlockState());
            sink = (PassiveBatteryBlockEntity) helper.getBlockEntity(front);
        }

        // Seed through real NBT: schema-1 marker + all owned fields, correct field name "storage".
        CompoundTag saved = converter.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag root = saved.getCompound(DATA);
        root.putLong("storage", stored);
        root.putLong("total_emitted", totalEmitted);
        root.putInt("mode", 0);
        root.putBoolean("stopped", true);
        root.putInt("overload_strikes", 4);
        converter.loadWithComponents(saved, helper.getLevel().registryAccess());
        return new Fixture(converter, sink, rear, pos);
    }

    private static CompoundTag stripVersion(CompoundTag saved) {
        CompoundTag root = saved.getCompound(DATA).copy();
        root.remove("schema_version");
        root.remove("machine_id");
        CompoundTag copy = saved.copy();
        copy.put(DATA, root);
        return copy;
    }

    /**
     * Reloads the converter under the requested schema version from its actual
     * saved payload, so the cached handler sees the versioned state.
     */
    private static void applyVersion(GameTestHelper helper, Fixture fixture, boolean v1) {
        CompoundTag saved = fixture.converter()
            .saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!v1) {
            saved = stripVersion(saved);
        }
        fixture.converter().loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    private static CompoundTag snapshot(EnergyConverterBlockEntity converter, GameTestHelper helper) {
        return converter.saveWithFullMetadata(helper.getLevel().registryAccess()).getCompound(DATA).copy();
    }

    private static void tick(GameTestHelper helper, Fixture fixture) {
        EnergyConverterBlockEntity converter = fixture.converter();
        EnergyConverterBlockEntity.serverTick(
            helper.getLevel(), helper.absolutePos(fixture.pos()),
            helper.getLevel().getBlockState(helper.absolutePos(fixture.pos())), converter);
    }

    /**
     * Shared stopped-intake gate: EU advertisement only, normal (32) and
     * oversized (128) packets rejected in simulate and execute with no
     * overcharge, no payload mutation and the machine still present.
     */
    private static void assertStoppedIntakeRejected(GameTestHelper helper, Fixture fixture) {
        CompoundTag before = snapshot(fixture.converter(), helper);
        Gt6EnergyHandler rear = fixture.rear();
        if (!rear.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY)) {
            throw new GameTestAssertException("stopped converter lost EU family advertisement");
        }
        if (rear.acceptsEnergyType(StarterEnergyTypes.LIGHT)) {
            throw new GameTestAssertException("converter advertised the wrong family");
        }

        long[] sizes = {32L, 128L};
        for (long size : sizes) {
            EnergyReception probe = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, size, 1), true);
            if (probe.acceptedPackets() != 0 || probe.overcharged()) {
                throw new GameTestAssertException("stopped simulate size " + size + " was accepted/overcharged");
            }
            EnergyReception exec = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, size, 1), false);
            if (exec.acceptedPackets() != 0 || exec.overcharged()) {
                throw new GameTestAssertException("stopped execute size " + size + " was accepted/overcharged");
            }
            if (!snapshot(fixture.converter(), helper).equals(before)) {
                throw new GameTestAssertException("stopped intake mutated the converter payload at size " + size);
            }
        }
        if (helper.getBlockEntity(fixture.pos()) == null) {
            throw new GameTestAssertException("stopped intake destroyed the machine");
        }
    }

    /**
     * Resumes through real NBT only: the payload is saved, {@code stopped} is
     * cleared, and it is re-loaded under the same schema version. The cached
     * handler must then admit a recommended packet in simulate (snapshot
     * unchanged) and execute (exactly 32 stored).
     */
    private static void assertResumes(GameTestHelper helper, Fixture fixture, boolean v1) {
        CompoundTag saved = fixture.converter()
            .saveWithFullMetadata(helper.getLevel().registryAccess());
        saved.getCompound(DATA).putBoolean("stopped", false);
        if (!v1) {
            saved = stripVersion(saved);
        }
        fixture.converter().loadWithComponents(saved, helper.getLevel().registryAccess());

        Gt6EnergyHandler rear = fixture.rear();
        CompoundTag resumed = snapshot(fixture.converter(), helper);
        EnergyReception probe = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), true);
        if (probe.acceptedPackets() != 1 || probe.overcharged()) {
            throw new GameTestAssertException("resumed simulate probe was not accepted exactly once");
        }
        if (!snapshot(fixture.converter(), helper).equals(resumed)) {
            throw new GameTestAssertException("resumed simulate probe mutated the payload");
        }
        EnergyReception exec = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
        if (exec.acceptedPackets() != 1 || exec.overcharged()) {
            throw new GameTestAssertException("resumed execute was not accepted exactly once");
        }
        if (fixture.converter().storageEnergy() != 32) {
            throw new GameTestAssertException("resumed execute stored " + fixture.converter().storageEnergy());
        }
    }

    // --- ordinary transformer: stopped intake reject + still emits + resume ---

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedTransformerRejectsIntakeButStillEmitsV1(GameTestHelper helper) {
        runStoppedTransformer(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedTransformerRejectsIntakeButStillEmitsV0(GameTestHelper helper) {
        runStoppedTransformer(helper, false);
    }

    private void runStoppedTransformer(GameTestHelper helper, boolean v1) {
        Fixture fixture = build(helper, TRANSFORMER, EU_SINK, 32L, 9L);
        applyVersion(helper, fixture, v1);
        if (fixture.converter().storageEnergy() != 32) {
            throw new GameTestAssertException("transformer fixture buffered "
                + fixture.converter().storageEnergy() + " instead of 32");
        }
        if (fixture.converter().totalEmittedUnits() != 9) {
            throw new GameTestAssertException("transformer fixture emitted "
                + fixture.converter().totalEmittedUnits() + " instead of 9");
        }
        assertStoppedIntakeRejected(helper, fixture);
        // Explicit synchronous tick: 32 EU buffered is emitted as four 8-EU packets.
        tick(helper, fixture);
        if (fixture.sink().energyStored() != 32) {
            throw new GameTestAssertException("stopped transformer emitted "
                + fixture.sink().energyStored() + " instead of 32");
        }
        if (fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("transformer kept " + fixture.converter().storageEnergy());
        }
        if (fixture.converter().totalEmittedUnits() != 41) {
            throw new GameTestAssertException("Emitted " + fixture.converter().totalEmittedUnits() + " instead of 41");
        }
        assertResumes(helper, fixture, v1);
        helper.succeed();
    }

    // --- waste laser: stopped intake reject + still emits + resume ---

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedWasteLaserRejectsIntakeButStillEmitsV1(GameTestHelper helper) {
        runStoppedWasteLaser(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedWasteLaserRejectsIntakeButStillEmitsV0(GameTestHelper helper) {
        runStoppedWasteLaser(helper, false);
    }

    private void runStoppedWasteLaser(GameTestHelper helper, boolean v1) {
        Fixture fixture = build(helper, LASER, LU_SINK, 32L, 9L);
        applyVersion(helper, fixture, v1);
        if (fixture.converter().storageEnergy() != 32) {
            throw new GameTestAssertException("laser fixture buffered "
                + fixture.converter().storageEnergy() + " instead of 32");
        }
        if (fixture.converter().totalEmittedUnits() != 9) {
            throw new GameTestAssertException("laser fixture emitted "
                + fixture.converter().totalEmittedUnits() + " instead of 9");
        }
        assertStoppedIntakeRejected(helper, fixture);
        // Explicit tick: 32 EU becomes 16 LU into the sink; waste drains nothing further.
        tick(helper, fixture);
        if (fixture.sink().energyStored() != 16) {
            throw new GameTestAssertException("stopped laser emitted "
                + fixture.sink().energyStored() + " instead of 16");
        }
        if (fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("laser kept " + fixture.converter().storageEnergy());
        }
        if (fixture.converter().totalEmittedUnits() != 25) {
            throw new GameTestAssertException("Emitted " + fixture.converter().totalEmittedUnits() + " instead of 25");
        }
        assertResumes(helper, fixture, v1);
        helper.succeed();
    }

    // --- waste heater: stopped intake reject + still drains + resume ---

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedWasteHeaterRejectsIntakeButStillDrainsV1(GameTestHelper helper) {
        runStoppedWasteHeater(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void stoppedWasteHeaterRejectsIntakeButStillDrainsV0(GameTestHelper helper) {
        runStoppedWasteHeater(helper, false);
    }

    private void runStoppedWasteHeater(GameTestHelper helper, boolean v1) {
        Fixture fixture = build(helper, HEATER, null, 64L, 9L);
        applyVersion(helper, fixture, v1);
        if (fixture.converter().storageEnergy() != 64) {
            throw new GameTestAssertException("heater fixture buffered "
                + fixture.converter().storageEnergy() + " instead of 64");
        }
        if (fixture.converter().totalEmittedUnits() != 9) {
            throw new GameTestAssertException("heater fixture emitted "
                + fixture.converter().totalEmittedUnits() + " instead of 9");
        }
        assertStoppedIntakeRejected(helper, fixture);
        tick(helper, fixture);
        if (fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("stopped waste drain left " + fixture.converter().storageEnergy());
        }
        if (fixture.converter().totalEmittedUnits() != 9) {
            throw new GameTestAssertException("neighbourless emission counted: "
                + fixture.converter().totalEmittedUnits());
        }
        assertResumes(helper, fixture, v1);
        helper.succeed();
    }
}
