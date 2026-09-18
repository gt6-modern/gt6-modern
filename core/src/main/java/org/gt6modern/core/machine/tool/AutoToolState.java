// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;

/** Native packet state of the ten pinned automatic tools, independent of world effects. */
public final class AutoToolState {
    private final boolean hammer;
    private final long input;
    private long energy;
    private boolean pullingBack;
    private boolean stopped;
    private int cooldown;

    public AutoToolState(boolean hammer, long input) {
        if (input <= 0 || input > Long.MAX_VALUE / 10) throw new IllegalArgumentException("Invalid auto tool input");
        this.hammer = hammer;
        this.input = input;
    }
    public EnergyTypeId energyType() { return hammer ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.ELECTRICITY; }
    public long energy() { return energy; }

    /** Source igniter spends accumulated energy even when its world action finds no target. */
    public long tickIgniter(long serverTick) {
        if (hammer || serverTick % 10 != 0) return 0;
        if (cooldown > 0) cooldown--;
        if (energy <= 0) return 0;
        long spent = energy;
        energy = 0;
        cooldown = 10;
        return spent;
    }

    public EnergyReception receive(EnergyPacket packet, boolean simulate) {
        if (!packet.energyType().equals(energyType()) || stopped || (!hammer && packet.signedSize() < 0)) {
            return new EnergyReception(0, energy, false);
        }
        // Root.doEnergyInjection consumes undersized packets without invoking the machine.
        long minimum = hammer ? input / 8 : input / 2;
        if (packet.absoluteSize() < minimum) return new EnergyReception(packet.packetCount(), energy, false);
        long accepted = hammer ? packet.packetCount() : 1;
        if (hammer && packet.signedSize() < 0) {
            if (!simulate) pullingBack = true;
            return new EnergyReception(accepted, energy, false);
        }
        boolean overcharge = packet.absoluteSize() > input * 2;
        if (!simulate && !overcharge && (hammer || energy < input * 10 && cooldown <= 0)) {
            energy = Math.addExact(energy, Math.multiplyExact(packet.absoluteSize(), accepted));
            if (hammer) pullingBack = false;
        }
        return new EnergyReception(accepted, energy, overcharge);
    }

    public record Snapshot(int version, boolean hammer, long input, long energy,
        boolean pullingBack, boolean stopped, int cooldown) { }

    public Snapshot snapshot() { return new Snapshot(1, hammer, input, energy, pullingBack, stopped, cooldown); }
    public void restore(Snapshot snapshot) {
        if (snapshot.version() != 1 || snapshot.hammer() != hammer || snapshot.input() != input
            || snapshot.energy() < 0 || snapshot.cooldown() < 0 || snapshot.cooldown() > 10) {
            throw new IllegalArgumentException("Incompatible auto tool state");
        }
        energy = snapshot.energy();
        pullingBack = snapshot.pullingBack();
        stopped = snapshot.stopped();
        cooldown = snapshot.cooldown();
    }
}
