// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.FuelEntry;
import org.gt6modern.core.fuel.FuelMap;
import org.gt6modern.core.fuel.StarterFuelMaps;

/** Pure semantic state of MultiTileEntityMotorLiquid; world delivery/exhaust follows tick(). */
public final class LiquidMotorState {
    private final LiquidMotorDefinition definition;
    private final FuelMap fuels;
    private FluidVolume input;
    private FluidVolume output;
    private long energy;
    private boolean stopped;
    private boolean active;
    private long activityHistory;

    public LiquidMotorState(LiquidMotorDefinition definition) { this(definition,StarterFuelMaps.ENGINE); }
    public LiquidMotorState(LiquidMotorDefinition definition,FuelMap fuels) {
        this.definition=Objects.requireNonNull(definition);
        this.fuels=Objects.requireNonNull(fuels);
        if (!fuels.id().equals(definition.fuelMap())) throw new IllegalArgumentException("Wrong liquid motor fuel map");
    }
    public LiquidMotorDefinition definition() { return definition; }
    /** Null fluid fields mean empty tanks; no legacy NBT layout or world lifecycle is modeled. */
    public record Snapshot(int schema,int legacyId,FluidVolume input,FluidVolume output,long energy,
                           boolean stopped,boolean active,long activityHistory) { }
    public record Tick(Optional<EnergyPacket> emission,long burnedBatches,long consumedFuel,
                       long producedExhaust,long discardedFuel,int activity) { }
    public Snapshot snapshot() {
        return new Snapshot(1,definition.legacyId(),input,output,energy,stopped,active,activityHistory);
    }
    public void restore(Snapshot value) {
        if (value==null || value.schema()!=1 || value.legacyId()!=definition.legacyId() || value.energy()<0
                || !fitsTank(value.input()) || !fitsTank(value.output()))
            throw new IllegalArgumentException("Invalid liquid motor snapshot");
        input=value.input(); output=value.output(); energy=value.energy(); stopped=value.stopped();
        active=value.active(); activityHistory=value.activityHistory();
    }
    private boolean fitsTank(FluidVolume volume) {
        return volume==null || volume.amountMb()<=definition.tankCapacity();
    }
    // Recipe identity lookup must not hide a known-but-insufficient fuel remainder.
    private FuelEntry recipe(FluidVolume volume) {
        if (volume==null) return null;
        return fuels.entries().stream().filter(f->f.inputFluid()!=null
            && f.inputFluid().fluidId().equals(volume.fluidId()) && f.inputItemId()==null
            && f.inputMaterial()==null).findFirst().orElse(null);
    }
    public long fill(FluidVolume offered,boolean simulate) {
        if (recipe(offered)==null || input!=null && !input.fluidId().equals(offered.fluidId())) return 0;
        long current=input==null?0:input.amountMb();
        long accepted=Math.min(offered.amountMb(),definition.tankCapacity()-current);
        if (!simulate && accepted>0) input=offered.withAmount(current+accepted);
        return accepted;
    }
    public Optional<FluidVolume> drainOutput(long amount,boolean simulate) {
        if (amount<=0 || output==null) return Optional.empty();
        var drained=output.withAmount(Math.min(amount,output.amountMb()));
        if (!simulate) output=minus(output,drained.amountMb());
        return Optional.of(drained);
    }
    public Optional<FluidVolume> tapDrain(long amount,boolean simulate) {
        if (output!=null) return drainOutput(amount,simulate);
        if (amount<=0 || input==null) return Optional.empty();
        var drained=input.withAmount(Math.min(amount,input.amountMb()));
        if (!simulate) input=minus(input,drained.amountMb());
        return Optional.of(drained);
    }
    public Optional<FluidVolume> plunge(boolean simulate) { return tapDrain(definition.tankCapacity(),simulate); }
    /** Caller must establish gas phase AND a clear rear exhaust after neighbor transfer. */
    public Optional<FluidVolume> ventOutput(boolean gasCanEscape) {
        return gasCanEscape?drainOutput(definition.tankCapacity(),false):Optional.empty();
    }
    public void setStopped(boolean value) { stopped=value; }
    public int activity() { return stopped || activityHistory==0?0:activityHistory==-1L?1:2; }

    public Tick tick() {
        Optional<EnergyPacket> emission=Optional.empty();
        if (energy>=definition.rate()) {
            emission=Optional.of(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,definition.rate(),1));
            energy-=definition.rate(); // The source debits the offer even when no receiver accepts it.
        }
        long batches=0,consumed=0,produced=0,discarded=0;
        if (energy<definition.rate()*2 && !stopped) {
            active=false;
            FuelEntry recipe=recipe(input);
            if (recipe==null) {
                discarded=input==null?0:input.amountMb(); input=null;
            } else {
                // The pinned consumer uses only the first fluid output, not a second tank per byproduct.
                FluidVolume exhaust=recipe.fluidOutputs().isEmpty()?null:recipe.fluidOutputs().getFirst();
                if (outputFits(exhaust)) {
                    if (input.amountMb()>=recipe.inputFluid().amountMb()) {
                        long yield=Math.multiplyExact(recipe.absoluteFuelValue(),definition.efficiency())/10000;
                        do {
                            long nextEnergy=Math.addExact(energy,yield);
                            input=minus(input,recipe.inputFluid().amountMb());
                            energy=nextEnergy;
                            if (exhaust!=null) {
                                output=exhaust.withAmount((output==null?0:output.amountMb())+exhaust.amountMb());
                                produced+=exhaust.amountMb();
                            }
                            batches++; consumed+=recipe.inputFluid().amountMb(); active=true;
                        } while (energy<definition.rate()*2 && input!=null
                            && input.amountMb()>=recipe.inputFluid().amountMb() && outputFits(exhaust));
                    } else if (activityHistory==0) {
                        discarded=input.amountMb(); input=null;
                    }
                }
            }
        }
        activityHistory=(activityHistory<<1)|(active?1:0);
        return new Tick(emission,batches,consumed,produced,discarded,activity());
    }
    private boolean outputFits(FluidVolume exhaust) {
        return exhaust==null || (output==null || output.fluidId().equals(exhaust.fluidId()))
            && exhaust.amountMb()<=definition.tankCapacity()-(output==null?0:output.amountMb());
    }
    private static FluidVolume minus(FluidVolume volume,long amount) {
        return volume.amountMb()==amount?null:volume.withAmount(volume.amountMb()-amount);
    }
}
