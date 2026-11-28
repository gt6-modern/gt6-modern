// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;

/** Sided HOT views; attachment transfers reserve one tank delta, never a second fluid store. */
final class HotFluidGeneratorFluidAccess implements IFluidHandler, FluidTapTransactionalSource, FluidFunnelTransactionalTarget {
    private static final FluidStackAdapter ADAPTER=new FluidStackAdapter();
    private final HotFluidGeneratorBlockEntity host;
    private final Direction side, openingFacing;
    private final boolean exclusive, tap;
    private boolean closed;
    private int reservedTank;
    private long refundable;
    private FluidVolume expected, transferred;

    HotFluidGeneratorFluidAccess(HotFluidGeneratorBlockEntity host,Direction side,boolean exclusive,boolean tap) {
        this.host=host;this.side=side;this.exclusive=exclusive;this.tap=tap;openingFacing=host.facing();
    }
    static FluidStack stack(FluidVolume volume) {
        return volume==null?FluidStack.EMPTY:ADAPTER.toPlatform(volume.withAmount(Math.min(Integer.MAX_VALUE,volume.amountMb())));
    }
    private boolean accessible() {
        return !closed && host.live() && host.facing()==openingFacing && host.portAllowed(side)
            && (exclusive?host.session==this:host.session==null);
    }
    private FluidVolume contents(int tank) {
        if(tank<0 || tank>1)throw new IllegalArgumentException("tank");
        return tank==0?host.state().input():host.state().output();
    }
    @Override public int getTanks(){return 2;}
    @Override public int getTankCapacity(int tank){contents(tank);return tank==0?Math.toIntExact(host.generator.definition().inputCapacity()):Integer.MAX_VALUE;}
    @Override public FluidStack getFluidInTank(int tank){var value=contents(tank);return accessible()?stack(value):FluidStack.EMPTY;}
    @Override public boolean isFluidValid(int tank,FluidStack fluid){contents(tank);return tank==0 && fill(fluid,FluidAction.SIMULATE)>0;}
    @Override public int fill(FluidStack fluid,FluidAction action) {
        if(!accessible() || tap || refundable>0 || fluid.isEmpty() || !fluid.getComponentsPatch().isEmpty()
            || !host.allowsFluid(side,fluid,true))return 0;
        var volume=ADAPTER.toCore(fluid);if(volume.isEmpty())return 0;
        int accepted=Math.toIntExact(host.generator.fill(volume.orElseThrow(),action.simulate()));
        if(action.execute() && accepted>0)changed(0,volume.orElseThrow().withAmount(accepted));
        return accepted;
    }
    @Override public int fill(FluidStack fluid,boolean simulate){return fill(fluid,simulate?FluidAction.SIMULATE:FluidAction.EXECUTE);}
    @Override public FluidStack drain(int maximum,FluidAction action) {
        if(!accessible() || exclusive&&!tap || refundable>0)return FluidStack.EMPTY;
        int tank=tap && host.state().output()==null?0:1;
        var volume=host.generator.drain(tank,maximum,true);if(volume.isEmpty())return FluidStack.EMPTY;
        var fluid=stack(volume.orElseThrow());if(!host.allowsFluid(side,fluid,false))return FluidStack.EMPTY;
        if(action.execute()){host.generator.drain(tank,fluid.getAmount(),false);changed(tank,volume.orElseThrow());}
        return fluid;
    }
    @Override public FluidStack drain(FluidStack fluid,FluidAction action) {
        if(fluid.isEmpty())return FluidStack.EMPTY;
        var available=drain(fluid.getAmount(),FluidAction.SIMULATE);
        return FluidStack.isSameFluidSameComponents(available,fluid)?drain(fluid.getAmount(),action):FluidStack.EMPTY;
    }
    private void changed(int tank,FluidVolume amount) {
        host.setChanged();
        if(exclusive){reservedTank=tank;expected=contents(tank);transferred=amount;refundable=amount.amountMb();}
    }
    private void refund(FluidStack fluid) {
        if(!exclusive || closed || host.session!=this || fluid.isEmpty() || fluid.getAmount()>refundable
            || !FluidStack.isSameFluidSameComponents(stack(transferred),fluid) || !Objects.equals(contents(reservedTank),expected))
            throw new IllegalStateException("HOT transfer no longer owns its tank delta");
        long amount=(expected==null?0:expected.amountMb())+(tap?fluid.getAmount():-fluid.getAmount());
        host.generator.replaceTank(reservedTank,amount==0?null:transferred.withAmount(amount));
        refundable-=fluid.getAmount();expected=contents(reservedTank);host.setChanged();
    }
    @Override public FluidStack removeExactly(FluidStack fluid){if(tap || fluid.isEmpty())return FluidStack.EMPTY;refund(fluid);return fluid.copy();}
    @Override public void restoreExactly(FluidStack fluid){if(!tap)throw new IllegalStateException("Not a tap");refund(fluid);}
    @Override public void close(){closed=true;if(host.session==this)host.session=null;}
}
