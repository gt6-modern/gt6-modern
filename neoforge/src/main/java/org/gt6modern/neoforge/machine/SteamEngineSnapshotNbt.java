// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.SteamEngineSnapshot;

/** Strict semantic NBT codec for the first steam engine state. */
final class SteamEngineSnapshotNbt {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String STEAM_TANK = "steam_tank";
    private static final String CONDENSATE_TANK = "condensate_tank";
    private static final String FLUID_SCHEMA_VERSION = "schema_version";
    private static final String FLUID_ID = "fluid_id";
    private static final String AMOUNT_MB = "amount_mb";
    private static final String STORED_KINETIC = "stored_kinetic_units";
    private static final String STOPPED = "stopped";
    private static final String PISTON_PHASE = "piston_phase";

    private SteamEngineSnapshotNbt() {
    }

    static CompoundTag write(SteamEngineSnapshot snapshot) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        root.put(STEAM_TANK, writeTank(snapshot.steamTank()));
        root.put(CONDENSATE_TANK, writeTank(snapshot.condensateTank()));
        root.putLong(STORED_KINETIC, snapshot.storedKineticUnits());
        root.putBoolean(STOPPED, snapshot.stopped());
        root.putInt(PISTON_PHASE, snapshot.pistonPhase());
        return root;
    }

    static SteamEngineSnapshot read(CompoundTag root) {
        require(root, SCHEMA_VERSION, Tag.TAG_INT);
        require(root, STEAM_TANK, Tag.TAG_COMPOUND);
        require(root, STORED_KINETIC, Tag.TAG_LONG);
        require(root, STOPPED, Tag.TAG_BYTE);
        int schemaVersion = root.getInt(SCHEMA_VERSION);
        if (schemaVersion >= 2) {
            require(root, PISTON_PHASE, Tag.TAG_INT);
        }
        if (schemaVersion >= 3) {
            require(root, CONDENSATE_TANK, Tag.TAG_COMPOUND);
        }
        FluidTankSnapshot steamTank = readTank(root.getCompound(STEAM_TANK), "steam");
        FluidTankSnapshot condensateTank = schemaVersion >= 3
            ? readTank(root.getCompound(CONDENSATE_TANK), "condensate")
            : FluidTankSnapshot.empty();
        return new SteamEngineSnapshot(
            schemaVersion,
            steamTank,
            condensateTank,
            root.getLong(STORED_KINETIC),
            root.getBoolean(STOPPED),
            schemaVersion >= 2 ? root.getInt(PISTON_PHASE) : 0
        );
    }

    private static CompoundTag writeTank(FluidTankSnapshot snapshot) {
        CompoundTag tank = new CompoundTag();
        tank.putInt(FLUID_SCHEMA_VERSION, snapshot.schemaVersion());
        snapshot.contents().ifPresent(contents -> {
            tank.putString(FLUID_ID, contents.fluidId().toString());
            tank.putLong(AMOUNT_MB, contents.amountMb());
        });
        return tank;
    }

    private static FluidTankSnapshot readTank(CompoundTag tank, String tankName) {
        require(tank, FLUID_SCHEMA_VERSION, Tag.TAG_INT);
        boolean hasFluid = tank.contains(FLUID_ID, Tag.TAG_STRING);
        boolean hasAmount = tank.contains(AMOUNT_MB, Tag.TAG_LONG);
        if (hasFluid != hasAmount) {
            throw new IllegalArgumentException("Incomplete " + tankName + " tank state");
        }
        Optional<FluidVolume> contents = hasFluid
            ? Optional.of(new FluidVolume(
                FluidId.parse(tank.getString(FLUID_ID)),
                tank.getLong(AMOUNT_MB)
            ))
            : Optional.empty();
        return new FluidTankSnapshot(tank.getInt(FLUID_SCHEMA_VERSION), contents);
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) {
            throw new IllegalArgumentException("Missing steam engine field: " + key);
        }
    }
}
