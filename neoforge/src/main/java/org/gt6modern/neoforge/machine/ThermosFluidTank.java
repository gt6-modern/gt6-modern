// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.ThermosSnapshot;
import org.gt6modern.core.machine.ThermosState;

final class ThermosFluidTank implements IFluidHandler {
    static final String SCHEMA="schema_version", CONTENTS="contents";
    private final ThermosState state; private final Runnable changed; private FluidStack identity=FluidStack.EMPTY;
    ThermosFluidTank(ThermosState state, Runnable changed) { this.state=state; this.changed=changed; }
    @Override public int getTanks(){return 1;} @Override public int getTankCapacity(int i){check(i);return 4000;}
    @Override public FluidStack getFluidInTank(int i){check(i); return identity.isEmpty()?FluidStack.EMPTY:identity.copyWithAmount(Math.toIntExact(state.contents().orElseThrow().amountMb()));}
    @Override public boolean isFluidValid(int i, FluidStack s){check(i);return ThermosFluidPolicy.classify(s).filter(state::accepts).isPresent() && (identity.isEmpty() || FluidStack.isSameFluidSameComponents(identity,s));}
    @Override public int fill(FluidStack s, FluidAction action){if(!isFluidValid(0,s))return 0; CeramicJugFluid f=ThermosFluidPolicy.classify(s).orElseThrow(); long n=state.insert(f,action==FluidAction.SIMULATE);if(n>0&&action==FluidAction.EXECUTE){if(identity.isEmpty())identity=s.copyWithAmount(1);changed.run();}return Math.toIntExact(n);}
    @Override public FluidStack drain(FluidStack s, FluidAction action){if(s==null||s.isEmpty()||identity.isEmpty()||!FluidStack.isSameFluidSameComponents(identity,s))return FluidStack.EMPTY;long n=state.extractAny(s.getAmount(),action==FluidAction.SIMULATE);return finishDrain(n,action);}
    @Override public FluidStack drain(int n, FluidAction action){return n<=0||identity.isEmpty()?FluidStack.EMPTY:finishDrain(state.extractAny(n,action==FluidAction.SIMULATE),action);}
    private FluidStack finishDrain(long n, FluidAction a){if(n<=0)return FluidStack.EMPTY; FluidStack out=identity.copyWithAmount(Math.toIntExact(n));if(a==FluidAction.EXECUTE){if(state.contents().isEmpty())identity=FluidStack.EMPTY;changed.run();}return out;}
    FluidStack portable(){return getFluidInTank(0);} void loadPortable(FluidStack s){if(s==null||s.isEmpty()){state.restore(new ThermosSnapshot(1,Optional.empty()));identity=FluidStack.EMPTY;return;}CeramicJugFluid f=ThermosFluidPolicy.classify(s).filter(state::accepts).orElseThrow(()->new IllegalArgumentException("Invalid thermos portable contents"));state.restore(new ThermosSnapshot(1,Optional.of(f)));identity=s.copyWithAmount(1);}
    CompoundTag save(HolderLookup.Provider r){CompoundTag tag=new CompoundTag();tag.putInt(SCHEMA,1);tag.put(CONTENTS,identity.isEmpty()?new CompoundTag():portable().saveOptional(r));return tag;}
    void load(CompoundTag tag,HolderLookup.Provider r){if(!tag.contains(SCHEMA,Tag.TAG_INT)||tag.getInt(SCHEMA)!=1||!tag.contains(CONTENTS,Tag.TAG_COMPOUND))throw new IllegalArgumentException("Invalid thermos save");CompoundTag contents=tag.getCompound(CONTENTS);loadPortable(contents.isEmpty()?FluidStack.EMPTY:FluidStack.parse(r,contents).orElseThrow(()->new IllegalArgumentException("Invalid thermos fluid")));}
    void restoreExactly(FluidStack expected,ThermosSnapshot opening){if(!FluidStack.isSameFluidSameComponents(getFluidInTank(0),expected))throw new IllegalStateException("Thermos changed during transaction");state.restore(opening);identity=opening.contents().isEmpty()?FluidStack.EMPTY:identity.copyWithAmount(Math.toIntExact(opening.contents().orElseThrow().amountMb()));changed.run();}
    private static void check(int i){if(i!=0)throw new IndexOutOfBoundsException();}
}
