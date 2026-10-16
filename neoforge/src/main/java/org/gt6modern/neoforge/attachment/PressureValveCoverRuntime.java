// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.PressureValveCoverProfile;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.gt6modern.neoforge.machine.ToolThermalProtection;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Source post-work pressure release. No generic cover action supplies these effects. */
public final class PressureValveCoverRuntime {
    private PressureValveCoverRuntime() { }
    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!PressureValveCoverHosts.supports(owner) || PressureValveCoverHosts.unreadable(owner)
                || !PumpCoverHosts.current(level, owner) || !(owner instanceof SideAttachmentHost host)
                || host.attachments().hostState().stopped() || PressureValveCoverHosts.age(owner) <= 2) return;
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed == null || PressureValveCoverProfile.find(installed.id()).isEmpty()) continue;
            var face = AttachmentDirections.direction(side);
            PressureValveCoverHosts.setDisconnected(owner, face, true); // Even empty/not-full pipes disconnect first.
            try (PressureValveOwnedSource source = PressureValveCoverHosts.source(owner, face)) {
                if (source == null || source.capacity() <= 0 || source.storedAmount() != source.capacity()) continue;
                long amount = source.storedAmount();
                FluidStack identity = source.getFluidInTank(0);
                if (identity.isEmpty()) continue;
                var target = PressureValveCoverHosts.target(level, owner, face);
                if (target.presence() == PressureValveCoverHosts.Presence.SUPPORTED_TANK) {
                    move(source, target.handler(), amount, () -> PumpCoverHosts.current(level, owner)
                        && PumpCoverHosts.current(level, target.owner()));
                    continue; // A refusing tank must not become gas exhaust.
                }
                if (target.presence() != PressureValveCoverHosts.Presence.NO_TANK) continue;
                var key = BuiltInRegistries.FLUID.getKey(identity.getFluid());
                var fluid = Gt6Fluids.catalog().get(new FluidId(key.getNamespace(), key.getPath())).orElse(null);
                if (fluid == null || fluid.phase() != FluidPhase.GAS) continue;
                var pos = owner.getBlockPos().relative(face);
                var view = CatalogTransportBlockEntity.loadedSignalView(level);
                if (!view.getBlockState(pos).getCollisionShape(view, pos).isEmpty()) continue;
                if (exhaust(source, identity, amount) != amount) continue;
                level.playSound(null, owner.getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
                applyThermal(level, owner, fluid.temperatureKelvin());
            }
        }
    }
    static long move(PressureValveOwnedSource source, IFluidHandler target, long budget,
            java.util.function.BooleanSupplier current) {
        IFluidHandler liveTarget = new IFluidHandler() {
            @Override public int getTanks() { return target.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { return target.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return target.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return target.isFluidValid(tank, stack); }
            @Override public int fill(FluidStack stack, FluidAction action) {
                return current.getAsBoolean() ? target.fill(stack, action) : 0;
            }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
            @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
        };
        long moved = 0;
        while (moved < budget && current.getAsBoolean()) {
            int slice = (int) Math.min(Integer.MAX_VALUE, budget - moved);
            int delivered;
            try (var view = new PumpCoverRuntime.ReturnView(source)) {
                delivered = TransactionalFluidTransfer.move(view, liveTarget, slice);
            }
            if (delivered <= 0) break;
            moved += delivered;
            if (delivered < slice) break;
        }
        return moved;
    }
    /** All long-owned content or exact rollback on the original session; effects follow success. */
    static long exhaust(PressureValveOwnedSource source, FluidStack identity, long amount) {
        if (amount <= 0 || source.storedAmount() != amount || source.capacity() != amount) return 0;
        long debited = 0;
        while (debited < amount) {
            int slice = (int) Math.min(Integer.MAX_VALUE, amount - debited);
            FluidStack taken = source.drain(identity.copyWithAmount(slice), IFluidHandler.FluidAction.EXECUTE);
            if (!taken.isEmpty()) debited += taken.getAmount();
            if (taken.isEmpty() || taken.getAmount() != slice || !FluidStack.isSameFluidSameComponents(identity, taken)) {
                while (debited > 0) {
                    int restore = (int) Math.min(Integer.MAX_VALUE, debited);
                    source.restoreExactly(identity.copyWithAmount(restore));
                    debited -= restore;
                }
                return 0;
            }
        }
        return debited;
    }
    static void applyThermal(ServerLevel level, BlockEntity owner, long temperature) {
        float damage = PressureValveCoverProfile.all().getFirst().thermalDamage(temperature);
        if (damage <= 0) return;
        var pos = owner.getBlockPos();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos.getX()-2, pos.getY()-2, pos.getZ()-2, pos.getX()+3, pos.getY()+3, pos.getZ()+3))) {
            if (entity.isAlive() && !ToolThermalProtection.protects(entity, temperature))
                entity.hurt(temperature > 320 ? level.damageSources().hotFloor() : level.damageSources().freeze(), damage);
        }
    }
}
