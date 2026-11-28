// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.FuelEntry;
import org.gt6modern.core.fuel.FuelMap;
import org.gt6modern.core.fuel.FuelMapId;
import org.gt6modern.core.fuel.StarterFuelMaps;

/** Source HOT consumer: asymmetric tanks, soft output gate and unconditional buffered HU debit. */
public final class HotFluidGeneratorState {
    public record Snapshot(int schema,int legacyId,FluidVolume input,FluidVolume output,long energy,boolean active,long history) {}
    public record Tick(long offeredHeat,long batches,long discardedInput) {}
    private final HotFluidGeneratorDefinition definition;
    private final FuelMap fuels;
    private Snapshot state;
    public HotFluidGeneratorState(HotFluidGeneratorDefinition definition){this(definition,StarterFuelMaps.HOT);}
    public HotFluidGeneratorState(HotFluidGeneratorDefinition definition,FuelMap fuels){
        this.definition=Objects.requireNonNull(definition);
        this.fuels=Objects.requireNonNull(fuels);
        if(fuels.id()!=FuelMapId.HOT)throw new IllegalArgumentException("Not HOT fuel map");
        state=new Snapshot(1,definition.legacyId(),null,null,0,false,0);
    }
    public HotFluidGeneratorDefinition definition(){return definition;}
    public Snapshot snapshot(){return state;}
    public int activity(){return state.history==0?0:state.history==-1L?1:2;}
    public void restore(Snapshot value){
        if(value==null || value.schema!=1 || value.legacyId!=definition.legacyId() || value.energy<0
            || value.input!=null && value.input.amountMb()>definition.inputCapacity())throw new IllegalArgumentException("Invalid HOT snapshot");
        state=value;
    }
    private FuelEntry identity(FluidVolume fluid){
        return fluid==null?null:fuels.entries().stream().filter(f->f.inputFluid()!=null && f.inputItemId()==null && f.inputMaterial()==null
            && f.inputFluid().fluidId().equals(fluid.fluidId())).findFirst().orElse(null);
    }
    public long fill(FluidVolume offered,boolean simulate){
        if(identity(offered)==null || state.input!=null && !state.input.fluidId().equals(offered.fluidId()))return 0;
        long old=state.input==null?0:state.input.amountMb(),amount=Math.min(offered.amountMb(),definition.inputCapacity()-old);
        if(!simulate && amount>0)replaceTank(0,offered.withAmount(old+amount));
        return amount;
    }
    /** Indexed withdrawal lets the platform distinguish output-only ports from source tap fallback. */
    public Optional<FluidVolume> drain(int tank,long maximum,boolean simulate){
        if(tank<0 || tank>1)throw new IllegalArgumentException("tank");
        var fluid=tank==0?state.input:state.output;
        if(fluid==null || maximum<=0)return Optional.empty();
        var taken=fluid.withAmount(Math.min(maximum,fluid.amountMb()));
        if(!simulate)replaceTank(tank,subtract(fluid,taken.amountMb()));
        return Optional.of(taken);
    }
    /** Exact transaction restoration over one tank; host owns exclusion and validates its delta. */
    public void replaceTank(int tank,FluidVolume fluid){
        if(tank<0 || tank>1)throw new IllegalArgumentException("tank");
        restore(new Snapshot(1,state.legacyId,tank==0?fluid:state.input,tank==1?fluid:state.output,state.energy,state.active,state.history));
    }
    public Tick tick(){
        long offered=Math.min(definition.rate(),state.energy),energy=state.energy-offered,batches=0,discarded=0;
        FluidVolume input=state.input,output=state.output;
        boolean active=state.active;
        if(energy<definition.rate()*2){
            active=false;
            if(output==null || output.amountMb()<definition.outputStartThreshold()){
                var recipe=identity(input);
                if(recipe==null){discarded=input==null?0:input.amountMb();
                                input=null;}
                else {
                    var product=recipe.fluidOutputs().isEmpty()?null:recipe.fluidOutputs().getFirst();
                    if(canAppend(output,product)){
                        if(input.amountMb()>=recipe.inputFluid().amountMb()){
                            long heat=Math.multiplyExact(recipe.absoluteFuelValue(),definition.efficiency())/10000;
                            do {
                                energy=Math.addExact(energy,heat);
                                input=subtract(input,recipe.inputFluid().amountMb());
                                if(product!=null)output=product.withAmount(Math.addExact(output==null?0:output.amountMb(),product.amountMb()));
                                batches++;
                                active=true;
                            } while(energy<definition.rate()*2 && input!=null && input.amountMb()>=recipe.inputFluid().amountMb() && canAppend(output,product));
                        } else if(state.history==0){discarded=input.amountMb();
                                input=null;}
                    }
                }
            }
        }
        state=new Snapshot(1,definition.legacyId(),input,output,energy,active,(state.history<<1)|(active?1:0));
        return new Tick(offered,batches,discarded);
    }
    private static boolean canAppend(FluidVolume output,FluidVolume product){
        return product==null || output==null || output.fluidId().equals(product.fluidId()) && product.amountMb()<=Long.MAX_VALUE-output.amountMb();
    }
    private static FluidVolume subtract(FluidVolume fluid,long amount){return amount==fluid.amountMb()?null:fluid.withAmount(fluid.amountMb()-amount);}
}
