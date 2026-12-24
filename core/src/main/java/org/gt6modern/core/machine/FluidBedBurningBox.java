// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.FuelEntry;
import org.gt6modern.core.fuel.StarterFuelMaps;
import org.gt6modern.core.registry.NamespacedId;

/** Paid two-input FM.FluidBed state, including the source's deferred ash output. */
public final class FluidBedBurningBox {
    public record Definition(int legacyId, int rate, int efficiency) {
        public int capacity() { return Math.max(rate, MAX_FLUID_INPUT); }
    }
    public record Stack(NamespacedId material, String form, int count) {
        public Stack {
            if (material == null || form == null || form.isBlank() || count <= 0 || count > 64)
                throw new IllegalArgumentException("Invalid fluid bed stack");
        }
        boolean sameKind(Stack other) {
            return other != null && material.equals(other.material) && form.equals(other.form);
        }
        Stack withCount(int amount) { return amount == 0 ? null : new Stack(material, form, amount); }
    }
    public record Snapshot(int schema, int legacyId, Stack fuel, FluidVolume fluid,
                           Stack ash, Stack pending, long heat, boolean burning) {}
    public record Tick(long offeredHeat, long paidHeat, int paidItems, long paidFluid, boolean burnFront) {}

    private static final int MAX_FLUID_INPUT = StarterFuelMaps.FLUID_BED.entries().stream()
        .mapToInt(row -> Math.toIntExact(row.inputFluid().amountMb())).max().orElseThrow();
    private static final int[] RATES = {64,80,96,64,128,448,384,512,512,1024,384,96,112};
    private static final int[] EFFICIENCIES = {5000,4500,7500,10000,7000,8500,8500,10000,9000,10000,9000,8000,9000};

    public static boolean supports(int id) {
        return (id >= 9000 && id <= 9012) || (id >= 9050 && id <= 9062);
    }
    public static Optional<Definition> definition(int id) {
        if (!supports(id)) return Optional.empty();
        int index = (id - 9000) % 50;
        return Optional.of(new Definition(id, RATES[index] * (id >= 9050 ? 4 : 1), EFFICIENCIES[index]));
    }

    private final Definition definition;
    private Snapshot state;

    public FluidBedBurningBox(int id) {
        definition = definition(id).orElseThrow(() -> new IllegalArgumentException("Unknown fluid bed " + id));
        state = new Snapshot(1,id,null,null,null,null,0,false);
    }
    public Definition definition() { return definition; }
    public Snapshot snapshot() { return state; }
    public boolean canInsert(NamespacedId material, String form) {
        return StarterFuelMaps.FLUID_BED.find(material, form) != null;
    }
    public boolean canFill(FluidId id) {
        return id != null && StarterFuelMaps.FLUID_BED.entries().stream()
            .anyMatch(row -> row.inputFluid().fluidId().equals(id));
    }
    private static boolean validAsh(Stack stack, boolean pending) {
        return stack == null || StarterFuelMaps.FLUID_BED.entries().stream()
            .flatMap(row -> row.itemOutputs().stream()).anyMatch(row ->
                row.material().equals(stack.material()) && row.form().equals(stack.form())
                && (!pending || row.count() == stack.count()));
    }
    public void restore(Snapshot saved) {
        long maxHeat = StarterFuelMaps.FLUID_BED.entries().stream()
            .mapToLong(FuelEntry::absoluteFuelValue).max().orElseThrow() * definition.efficiency() / 10000
            + 2L * definition.rate() - 1;
        if (saved == null || saved.schema()!=1 || saved.legacyId()!=definition.legacyId()
            || saved.heat()<0 || saved.heat()>maxHeat
            || saved.fuel()!=null && !canInsert(saved.fuel().material(),saved.fuel().form())
            || saved.fluid()!=null && (!canFill(saved.fluid().fluidId()) || saved.fluid().amountMb()>definition.capacity())
            || !validAsh(saved.ash(),false) || !validAsh(saved.pending(),true))
            throw new IllegalArgumentException("Invalid fluid bed state");
        state=saved;
    }
    public void ignite() { setBurning(true); }
    public void extinguish() { setBurning(false); }
    private void setBurning(boolean burning) {
        state=new Snapshot(1,definition.legacyId(),state.fuel(),state.fluid(),state.ash(),state.pending(),state.heat(),burning);
    }
    public int insert(NamespacedId material,String form,int amount,boolean simulate) {
        if (amount<=0 || !canInsert(material,form)) return 0;
        Stack fuel=state.fuel();
        if (fuel!=null && (!fuel.material().equals(material)||!fuel.form().equals(form))) return 0;
        int old=fuel==null?0:fuel.count(), accepted=Math.min(amount,64-old);
        if (!simulate && accepted>0) setStacks(new Stack(material,form,old+accepted),state.ash());
        return accepted;
    }
    public Stack extractFuel(int amount,boolean simulate) {
        if (state.burning()||state.fuel()==null||amount<=0) return null;
        Stack fuel=state.fuel();
        int taken=Math.min(amount,fuel.count());
        if(!simulate)setStacks(fuel.withCount(fuel.count()-taken),state.ash());
        return fuel.withCount(taken);
    }
    public Stack extractAsh(int amount,boolean simulate) {
        Stack ash=state.ash();
        if(ash==null||amount<=0)return null;
        int taken=Math.min(amount,ash.count());
        if(!simulate)setStacks(state.fuel(),ash.withCount(ash.count()-taken));
        return ash.withCount(taken);
    }
    private void setStacks(Stack fuel,Stack ash) {
        state=new Snapshot(1,definition.legacyId(),fuel,state.fluid(),ash,state.pending(),state.heat(),state.burning());
    }
    public long fill(FluidVolume offered,boolean simulate) {
        if(offered==null||!canFill(offered.fluidId())||state.fluid()!=null&&!state.fluid().fluidId().equals(offered.fluidId()))return 0;
        long old=state.fluid()==null?0:state.fluid().amountMb(), accepted=Math.min(definition.capacity()-old,offered.amountMb());
        if(!simulate&&accepted>0) replaceFluid(offered.withAmount(old+accepted));
        return accepted;
    }
    public Optional<FluidVolume> drain(long maximum,boolean tap,boolean simulate) {
        FluidVolume fluid=state.fluid();
        if(maximum<=0||fluid==null||(!tap&&state.burning()))return Optional.empty();
        long amount=Math.min(maximum,fluid.amountMb());
        if(!simulate)replaceFluid(subtract(fluid,amount));
        return Optional.of(fluid.withAmount(amount));
    }
    public void replaceFluid(FluidVolume fluid) {
        if(fluid!=null&&(!canFill(fluid.fluidId())||fluid.amountMb()>definition.capacity()))
            throw new IllegalArgumentException("Invalid fluid bed tank");
        state=new Snapshot(1,definition.legacyId(),state.fuel(),fluid,state.ash(),state.pending(),state.heat(),state.burning());
    }
    public Tick tick(boolean openMouth) {
        if(!state.burning())return new Tick(0,0,0,0,false);
        long heat=state.heat(), offered=heat>=definition.rate()?definition.rate():0;
        heat-=offered;
        boolean burnFront=heat<2L*definition.rate();
        Stack fuel=state.fuel(), ash=state.ash(), pending=state.pending();
        FluidVolume fluid=state.fluid();
        long paidHeat=0,paidFluid=0;
        int paidItems=0;
        if(burnFront) {
            if(pending!=null && (ash==null || ash.sameKind(pending)&&ash.count()+pending.count()<=64)) {
                ash=ash==null?pending:ash.withCount(ash.count()+pending.count());
                pending=null;
            }
            if(pending==null&&openMouth&&fuel!=null&&fluid!=null) {
                FuelEntry row=StarterFuelMaps.FLUID_BED.find(fuel.material(),fuel.form());
                if(row!=null&&row.inputFluid().fluidId().equals(fluid.fluidId())&&fluid.amountMb()>=row.inputFluid().amountMb()) {
                    paidFluid=row.inputFluid().amountMb();
                    paidHeat=row.absoluteFuelValue()*definition.efficiency()/10000;
                    paidItems=1;
                    fuel=fuel.withCount(fuel.count()-1);
                    fluid=subtract(fluid,paidFluid);
                    heat+=paidHeat;
                    if(!row.itemOutputs().isEmpty()) {
                        var yield=row.itemOutputs().getFirst();
                        pending=new Stack(yield.material(),yield.form(),Math.toIntExact(yield.count()));
                    }
                }
            }
        }
        state=new Snapshot(1,definition.legacyId(),fuel,fluid,ash,pending,heat,heat>=definition.rate());
        return new Tick(offered,paidHeat,paidItems,paidFluid,burnFront);
    }
    private static FluidVolume subtract(FluidVolume volume,long amount) {
        return volume.amountMb()==amount?null:volume.withAmount(volume.amountMb()-amount);
    }
}
