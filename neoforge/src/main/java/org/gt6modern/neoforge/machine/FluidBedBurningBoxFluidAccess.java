// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;

/** Live sole-tank view; exclusive tap/funnel transfers own precisely their reversible delta. */
final class FluidBedBurningBoxFluidAccess implements IFluidHandler,FluidFunnelTransactionalTarget,FluidTapTransactionalSource {
    private static final FluidStackAdapter ADAPTER=new FluidStackAdapter();
    private final FluidBedBurningBoxRuntime runtime;
    private final Direction side,openingFacing;
    private final boolean exclusive,tap;
    private boolean closed;
    private long refundable;
    private FluidVolume expected,transferred;

    FluidBedBurningBoxFluidAccess(FluidBedBurningBoxRuntime runtime,Direction side,boolean exclusive,boolean tap){
        this.runtime=runtime;this.side=side;this.exclusive=exclusive;this.tap=tap;
        openingFacing=runtime.host.facing();
    }
    static FluidStack stack(FluidVolume v){return v==null?FluidStack.EMPTY:ADAPTER.toPlatform(v);}
    private FluidVolume contents(){return runtime.box.snapshot().fluid();}
    private boolean accessible(){
        return !closed&&runtime.live()&&runtime.host.facing()==openingFacing
            &&(exclusive?runtime.session==this:runtime.session==null);
    }
    private static void requireTank(int tank){if(tank!=0)throw new IllegalArgumentException("tank");}
    @Override public int getTanks(){return 1;}
    @Override public int getTankCapacity(int tank){requireTank(tank);return runtime.box.definition().capacity();}
    @Override public FluidStack getFluidInTank(int tank){requireTank(tank);return accessible()?stack(contents()):FluidStack.EMPTY;}
    @Override public boolean isFluidValid(int tank,FluidStack offered){
        requireTank(tank);if(!accessible()||tap||offered.isEmpty()||!offered.getComponentsPatch().isEmpty())return false;
        return ADAPTER.toCore(offered).filter(v->runtime.box.canFill(v.fluidId())).isPresent()&&runtime.allowsFluid(side,offered,true);
    }
    @Override public int fill(FluidStack offered,FluidAction action){
        if(!isFluidValid(0,offered)||refundable>0)return 0;
        var v=ADAPTER.toCore(offered).orElseThrow();int n=Math.toIntExact(runtime.box.fill(v,action.simulate()));
        if(action.execute()&&n>0)changed(v.withAmount(n));
        return n;
    }
    @Override public int fill(FluidStack offered,boolean simulate){return fill(offered,simulate?FluidAction.SIMULATE:FluidAction.EXECUTE);}
    @Override public FluidStack drain(int amount,FluidAction action){
        if(!accessible()||exclusive&&!tap||refundable>0)return FluidStack.EMPTY;
        var v=runtime.box.drain(amount,tap,true);if(v.isEmpty())return FluidStack.EMPTY;
        var fluid=stack(v.orElseThrow());if(!runtime.allowsFluid(side,fluid,false))return FluidStack.EMPTY;
        if(action.execute()){runtime.box.drain(fluid.getAmount(),tap,false);changed(v.orElseThrow());}
        return fluid;
    }
    @Override public FluidStack drain(FluidStack fluid,FluidAction action){
        if(fluid.isEmpty())return FluidStack.EMPTY;
        var simulated=drain(fluid.getAmount(),FluidAction.SIMULATE);
        return FluidStack.isSameFluidSameComponents(fluid,simulated)?drain(fluid.getAmount(),action):FluidStack.EMPTY;
    }
    private void changed(FluidVolume delta){
        runtime.host.setChanged();
        if(exclusive){expected=contents();transferred=delta;refundable=delta.amountMb();}
    }
    private void refund(FluidStack fluid){
        if(!exclusive||closed||runtime.session!=this||fluid.isEmpty()||fluid.getAmount()>refundable
            ||!FluidStack.isSameFluidSameComponents(stack(transferred),fluid)||!Objects.equals(contents(),expected))
            throw new IllegalStateException("Fluid bed burning box transfer no longer owns its tank delta");
        long amount=(expected==null?0:expected.amountMb())+(tap?fluid.getAmount():-fluid.getAmount());
        runtime.box.replaceFluid(amount==0?null:transferred.withAmount(amount));
        refundable-=fluid.getAmount();expected=contents();runtime.host.setChanged();
    }
    @Override public FluidStack removeExactly(FluidStack fluid){
        if(tap||fluid.isEmpty())return FluidStack.EMPTY;refund(fluid);return fluid.copy();
    }
    @Override public void restoreExactly(FluidStack fluid){if(!tap)throw new IllegalStateException("Not a tap");refund(fluid);}
    @Override public void close(){closed=true;if(runtime.session==this)runtime.session=null;}
}
