// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.FuelEntry;
import org.gt6modern.core.fuel.FuelMap;
import org.gt6modern.core.fuel.FuelMapId;
import org.gt6modern.core.fuel.StarterFuelMaps;

/** Paid FM.Burn fluid-fuel state (source liquid and gas families), distinct from passive HOT and solid burners. */
public final class LiquidBurningBox {
    public record Definition(int legacyId,int rate,int efficiency,FluidPhase phase) {
        public int capacity() { return Math.multiplyExact(rate,10); }
    }
    public record Snapshot(int schema,int legacyId,FluidVolume fuel,long energy,boolean burning,int cooldown) {}
    public record Tick(long offeredHeat,long paidFuelMb,long discardedFuelMb) {}
    private static final Map<Integer,Definition> DEFINITIONS=definitions();
    private static Map<Integer,Definition> definitions() {
        int[] ids={1402,1411,1412,1403,1404,1405,1406,1410,1407,1408,1409};
        int[] rates={24,24,28,16,32,112,96,96,128,128,256};
        int[] efficiencies={7500,8000,9000,10000,7000,8500,8500,9000,10000,9000,10000};
        var result=new java.util.HashMap<Integer,Definition>();
        for(int i=0;i<ids.length;i++) {
            result.put(ids[i],new Definition(ids[i],rates[i],efficiencies[i],FluidPhase.LIQUID));
            result.put(ids[i]+50,new Definition(ids[i]+50,rates[i]*4,efficiencies[i],FluidPhase.LIQUID));
            result.put(ids[i]+200,new Definition(ids[i]+200,rates[i],efficiencies[i],FluidPhase.GAS));
            result.put(ids[i]+250,new Definition(ids[i]+250,rates[i]*4,efficiencies[i],FluidPhase.GAS));
        }
        return Map.copyOf(result);
    }
    public static boolean supports(int id) { return DEFINITIONS.containsKey(id); }
    public static Optional<Definition> definition(int id) { return Optional.ofNullable(DEFINITIONS.get(id)); }

    private final Definition definition;
    private final FuelMap fuels;
    private Snapshot state;

    public LiquidBurningBox(int legacyId) { this(legacyId,StarterFuelMaps.BURN); }
    public LiquidBurningBox(int legacyId,FuelMap fuels) {
        definition=definition(legacyId).orElseThrow(()->new IllegalArgumentException("Unknown liquid burning box "+legacyId));
        this.fuels=Objects.requireNonNull(fuels);
        if(!FuelMapId.BURN.equals(fuels.id())) throw new IllegalArgumentException("Not BURN fuel map");
        state=new Snapshot(1,legacyId,null,0,false,0);
    }
    public Definition definition() { return definition; }
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot saved) {
        if(saved==null||saved.schema()!=1||saved.legacyId()!=definition.legacyId()||saved.energy()<0
            ||saved.cooldown()<0||saved.cooldown()>100
            ||saved.fuel()!=null&&(saved.fuel().amountMb()>definition.capacity()||identity(saved.fuel().fluidId())==null))
            throw new IllegalArgumentException("Invalid liquid burning box state");
        state=saved;
    }
    public void ignite() {
        state=new Snapshot(1,definition.legacyId(),state.fuel(),state.energy(),true,100);
    }
    public void extinguish() {
        state=new Snapshot(1,definition.legacyId(),state.fuel(),state.energy(),false,0);
    }
    public boolean gas() { return definition.phase()==FluidPhase.GAS; }
    /** Source gas control: off extinguishes only a presently burning box; on never ignites. */
    public void setGasOn(boolean on) {
        if (gas() && !on && state.burning()) extinguish();
    }
    public boolean canFill(FluidId id) { return identity(id)!=null; }
    private FuelEntry identity(FluidId id) {
        if(id==null||CompleteFluidCatalog.loadDefault().get(id).map(e->e.phase()!=definition.phase()).orElse(true))return null;
        return fuels.entries().stream().filter(f->f.inputFluid()!=null&&f.inputItemId()==null&&f.inputMaterial()==null
            &&f.inputFluid().fluidId().equals(id)).findFirst().orElse(null);
    }
    public long fill(FluidVolume offered,boolean simulate) {
        if(offered==null||!canFill(offered.fluidId())||state.fuel()!=null&&!state.fuel().fluidId().equals(offered.fluidId()))return 0;
        long old=state.fuel()==null?0:state.fuel().amountMb();
        long accepted=Math.min(definition.capacity()-old,offered.amountMb());
        if(!simulate&&accepted>0)replaceFuel(offered.withAmount(old+accepted));
        return accepted;
    }
    public Optional<FluidVolume> drain(long maximum,boolean tap,boolean simulate) {
        if(maximum<=0||state.fuel()==null||!tap&&(state.burning()||state.cooldown()>0))return Optional.empty();
        var result=state.fuel().withAmount(Math.min(maximum,state.fuel().amountMb()));
        if(!simulate)replaceFuel(subtract(state.fuel(),result.amountMb()));
        return Optional.of(result);
    }
    /** Exact transaction rollback on the sole tank, retaining paid heat and ignition state. */
    public void replaceFuel(FluidVolume fluid) {
        restore(new Snapshot(1,definition.legacyId(),fluid,state.energy(),state.burning(),state.cooldown()));
    }
    public Tick tick(boolean oxygen) {
        long energy=state.energy(),offered=0,paid=0,discarded=0;
        FluidVolume fuel=state.fuel();
        boolean burning=state.burning();
        int cooldown=state.cooldown();
        if(burning||cooldown>0) {
            if(energy>=definition.rate()) {
                offered=definition.rate();
                energy-=offered;
            }
            if(energy<definition.rate()*2L) {
                burning=false;
                if(oxygen) {
                    var recipe=fuel==null?null:identity(fuel.fluidId());
                    if(recipe==null||fuel.amountMb()<recipe.inputFluid().amountMb()) {
                        discarded=fuel==null?0:fuel.amountMb();
                        fuel=null;
                    } else {
                        long heat=Math.multiplyExact(recipe.absoluteFuelValue(),definition.efficiency())/10000;
                        do {
                            paid=Math.addExact(paid,recipe.inputFluid().amountMb());
                            fuel=subtract(fuel,recipe.inputFluid().amountMb());
                            energy=Math.addExact(energy,heat);
                            burning=true;cooldown=100;
                        }while(energy<definition.rate()*2L&&fuel!=null&&fuel.amountMb()>=recipe.inputFluid().amountMb());
                    }
                }else cooldown=0;
            }
            if(energy<definition.rate())burning=false;
        }
        if(cooldown>0)cooldown--;
        state=new Snapshot(1,definition.legacyId(),fuel,energy,burning,cooldown);
        return new Tick(offered,paid,discarded);
    }
    private static FluidVolume subtract(FluidVolume volume,long amount) {
        return volume.amountMb()==amount?null:volume.withAmount(volume.amountMb()-amount);
    }
}
