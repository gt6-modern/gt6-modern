// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.FluidCapNozzleDefinition;
import org.gt6modern.core.machine.FluidCapNozzleTransferPlan;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** No-player/no-world transaction seam for one held container and one cap-nozzle host. */
public final class FluidCapNozzleTransfer {
    private FluidCapNozzleTransfer() { }

    public static boolean isAllowed(FluidCapNozzleDefinition nozzle, FluidStack offered) {
        if (nozzle == null || offered == null || offered.isEmpty()) return false;
        var catalog = Gt6Fluids.idOf(offered.getFluid()).flatMap(id -> CompleteFluidCatalog.loadDefault().get(id));
        FluidPhase phase = catalog.map(entry -> entry.phase()).orElse(
            offered.getFluid().getFluidType().isLighterThanAir() ? FluidPhase.GAS : FluidPhase.LIQUID
        );
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(legacyName(offered));
        return FluidCapNozzleTransferPlan.isAllowed(nozzle, phase, acid);
    }

    private static String legacyName(FluidStack stack) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? "" : id.getPath();
    }

    /** Preview performs no target mutation but drains only the caller's isolated handler. */
    public static Result preview(FluidCapNozzleDefinition definition, ItemStack held,
                                 IFluidHandlerItem container, FluidCapNozzleTransactionalTarget target) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(target, "target");
        if (held.isEmpty()) return Result.none(held);
        FluidStack offered = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!isAllowed(definition, offered)) return Result.none(held);
        int accepted;
        try {
            accepted = Math.max(0, Math.min(
                offered.getAmount(), target.capnozzleFill(offered, true)
            ));
        } catch (RuntimeException failure) {
            rollbackTarget(target, failure);
            throw failure;
        }
        if (accepted <= 0) return Result.none(held);
        if (accepted < offered.getAmount() && held.getCount() != 1) return Result.none(held);
        FluidStack requested = offered.copyWithAmount(accepted);
        FluidStack drained = container.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        if (!same(requested, drained)) return Result.none(held);
        if (accepted == offered.getAmount()) {
            ItemStack remaining = held.copy();
            remaining.shrink(1);
            return new Result(requested, remaining, container.getContainer());
        }
        return new Result(requested, container.getContainer(), ItemStack.EMPTY);
    }

    /**
     * Full containers only commit when the host accepts all contents. A singular mutable
     * handler may commit a partial fill, exactly as the legacy IFluidContainerItem branch.
     */
    public static Result transfer(FluidCapNozzleDefinition definition, ItemStack held,
                                  IFluidHandlerItem container, FluidCapNozzleTransactionalTarget target) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(target, "target");
        if (held.isEmpty()) return Result.none(held);
        FluidStack offered = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!isAllowed(definition, offered)) return Result.none(held);
        int accepted;
        try {
            accepted = Math.max(0, Math.min(
                offered.getAmount(), target.capnozzleFill(offered, true)
            ));
        } catch (RuntimeException failure) {
            rollbackTarget(target, failure);
            throw failure;
        }
        if (accepted <= 0 || accepted < offered.getAmount() && held.getCount() != 1) return Result.none(held);
        FluidStack requested = offered.copyWithAmount(accepted);
        int executed;
        try {
            executed = Math.max(0, Math.min(
                requested.getAmount(), target.capnozzleFill(requested, false)
            ));
        } catch (RuntimeException failure) {
            rollbackTarget(target, failure);
            throw failure;
        }
        if (executed != requested.getAmount()) {
            rollbackTarget(target);
            return Result.none(held);
        }
        FluidStack drained;
        try {
            drained = container.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        } catch (RuntimeException failure) {
            rollbackTarget(target, failure);
            throw failure;
        }
        if (!same(requested, drained)) {
            rollbackBoth(container, drained, target);
            return Result.none(held);
        }
        if (accepted == offered.getAmount()) {
            ItemStack remaining = held.copy();
            remaining.shrink(1);
            return new Result(requested, remaining, container.getContainer());
        }
        return new Result(requested, container.getContainer(), ItemStack.EMPTY);
    }

    private static void rollbackTarget(FluidCapNozzleTransactionalTarget target) {
        target.rollbackExactly();
    }

    private static void rollbackTarget(
        FluidCapNozzleTransactionalTarget target, RuntimeException original
    ) {
        try {
            target.rollbackExactly();
        } catch (RuntimeException rollbackFailure) {
            original.addSuppressed(rollbackFailure);
        }
    }

    private static void rollbackSource(IFluidHandlerItem container, FluidStack drained) {
        if (drained.isEmpty()) return;
        if (container.fill(drained, IFluidHandler.FluidAction.EXECUTE) != drained.getAmount()) {
            throw new IllegalStateException("Fluid cap nozzle container rollback failed");
        }
    }

    private static void rollbackBoth(
        IFluidHandlerItem container,
        FluidStack drained,
        FluidCapNozzleTransactionalTarget target
    ) {
        RuntimeException failure = null;
        try {
            rollbackSource(container, drained);
        } catch (RuntimeException sourceFailure) {
            failure = sourceFailure;
        }
        try {
            rollbackTarget(target);
        } catch (RuntimeException targetFailure) {
            if (failure == null) failure = targetFailure;
            else failure.addSuppressed(targetFailure);
        }
        if (failure != null) throw failure;
    }

    static boolean same(FluidStack expected, FluidStack actual) {
        return actual != null && !actual.isEmpty()
            && FluidStack.isSameFluidSameComponents(expected, actual)
            && expected.getAmount() == actual.getAmount();
    }

    public record Result(FluidStack transferredFluid, ItemStack remainingHeld, ItemStack producedContainer) {
        public Result {
            transferredFluid = Objects.requireNonNull(transferredFluid, "transferredFluid").copy();
            remainingHeld = Objects.requireNonNull(remainingHeld, "remainingHeld").copy();
            producedContainer = Objects.requireNonNull(producedContainer, "producedContainer").copy();
        }
        @Override public FluidStack transferredFluid() { return transferredFluid.copy(); }
        public int transferredMb() { return transferredFluid.getAmount(); }
        static Result none(ItemStack held) { return new Result(FluidStack.EMPTY, held, ItemStack.EMPTY); }
    }
}
