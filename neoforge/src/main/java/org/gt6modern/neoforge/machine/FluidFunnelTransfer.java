// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.FluidFunnelDefinition;
import org.gt6modern.core.machine.FluidFunnelEligibility;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/**
 * No-player/no-world transaction seam for one held fluid container and one explicit
 * funnel-owned target. The caller places {@link Result#producedContainer()} itself.
 */
public final class FluidFunnelTransfer {
    private FluidFunnelTransfer() {
    }

    /** Platform classification is performed before a host target is ever opened or mutated. */
    public static boolean isAllowed(FluidFunnelDefinition funnel, FluidStack offered) {
        if (offered == null || offered.isEmpty()) return false;
        var catalog = Gt6Fluids.idOf(offered.getFluid()).flatMap(id -> CompleteFluidCatalog.loadDefault().get(id));
        FluidPhase phase = catalog.map(entry -> entry.phase()).orElse(
            offered.getFluid().getFluidType().isLighterThanAir() ? FluidPhase.GAS : FluidPhase.LIQUID
        );
        boolean acid = catalog.map(LegacyTapFluidClassification::isCatalogAcid).orElse(false)
            || LegacyTapFluidClassification.isLegacyAcidName(legacyName(offered));
        return FluidFunnelEligibility.allows(funnel, phase, acid);
    }

    private static String legacyName(FluidStack stack) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? "" : id.getPath();
    }

    /**
     * Mirrors {@code MultiTileEntityFluidFunnel#onBlockActivated3}: ordinary full
     * containers move only when the target can accept all contents. A partial move is
     * permitted solely for a singular mutable {@link IFluidHandlerItem}.
     */
    public static Result transfer(
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target
    ) {
        return transfer(null, held, container, target);
    }

    /** The definition is deliberately checked in the same handler which performs the drain. */
    public static Result transfer(
        FluidFunnelDefinition definition,
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target
    ) {
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(target, "target");
        if (held.isEmpty()) return Result.notTransferred(held);

        FluidStack offered = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || definition != null && !isAllowed(definition, offered)) return Result.notTransferred(held);
        int simulated = Math.min(offered.getAmount(), target.fill(offered, true));
        if (simulated <= 0) return Result.notTransferred(held);

        if (simulated == offered.getAmount()) {
            return moveAll(held, container, target, offered);
        }
        if (held.getCount() != 1) return Result.notTransferred(held);
        return movePartial(held, container, target, offered.copyWithAmount(simulated));
    }

    /**
     * Mutates only the caller-owned isolated container. The target is queried in simulate
     * mode, allowing the world controller to prove its player-output destination before
     * opening the execute half of the transaction.
     */
    public static Result preview(
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target
    ) {
        return preview(null, held, container, target);
    }

    /** Preview rechecks eligibility to prevent a classifier/preview/execute handler drift. */
    public static Result preview(
        FluidFunnelDefinition definition,
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target
    ) {
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(target, "target");
        if (held.isEmpty()) return Result.notTransferred(held);

        FluidStack offered = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || definition != null && !isAllowed(definition, offered)) return Result.notTransferred(held);
        int simulated = Math.max(0, Math.min(offered.getAmount(), target.fill(offered, true)));
        if (simulated == 0) return Result.notTransferred(held);
        if (simulated < offered.getAmount() && held.getCount() != 1) {
            return Result.notTransferred(held);
        }
        FluidStack requested = offered.copyWithAmount(simulated);
        FluidStack drained = container.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        if (!sameAmount(requested, drained)) return Result.notTransferred(held);
        if (simulated == offered.getAmount()) {
            ItemStack remaining = held.copy();
            remaining.shrink(1);
            return new Result(requested, remaining, container.getContainer().copy());
        }
        return new Result(requested, container.getContainer().copy(), ItemStack.EMPTY);
    }

    private static Result moveAll(
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target,
        FluidStack offered
    ) {
        int accepted = executeTarget(target, offered);
        if (accepted != offered.getAmount()) return Result.notTransferred(held);
        FluidStack drained;
        try {
            drained = container.drain(offered, IFluidHandler.FluidAction.EXECUTE);
        } catch (RuntimeException exception) {
            rollbackTarget(target, offered);
            throw exception;
        }
        if (!sameAmount(offered, drained)) {
            rollbackSource(container, drained);
            rollbackTarget(target, offered);
            return Result.notTransferred(held);
        }
        ItemStack remaining = held.copy();
        remaining.shrink(1);
        return new Result(offered, remaining, container.getContainer().copy());
    }

    private static Result movePartial(
        ItemStack held,
        IFluidHandlerItem container,
        FluidFunnelTransactionalTarget target,
        FluidStack requested
    ) {
        int accepted = executeTarget(target, requested);
        if (accepted != requested.getAmount()) return Result.notTransferred(held);
        FluidStack drained;
        try {
            drained = container.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        } catch (RuntimeException exception) {
            rollbackTarget(target, requested);
            throw exception;
        }
        if (!sameAmount(requested, drained)) {
            rollbackSource(container, drained);
            rollbackTarget(target, requested);
            return Result.notTransferred(held);
        }
        return new Result(requested, container.getContainer().copy(), ItemStack.EMPTY);
    }

    private static int executeTarget(FluidFunnelTransactionalTarget target, FluidStack offered) {
        int accepted;
        try {
            accepted = Math.max(0, Math.min(offered.getAmount(), target.fill(offered, false)));
        } catch (RuntimeException exception) {
            throw exception;
        }
        if (accepted != offered.getAmount()) {
            if (accepted > 0) rollbackTarget(target, offered.copyWithAmount(accepted));
            return 0;
        }
        return accepted;
    }

    private static void rollbackTarget(FluidFunnelTransactionalTarget target, FluidStack inserted) {
        FluidStack removed = target.removeExactly(inserted);
        if (!sameAmount(inserted, removed)) {
            throw new IllegalStateException("Fluid funnel target rollback failed");
        }
    }

    private static void rollbackSource(IFluidHandlerItem container, FluidStack drained) {
        if (drained.isEmpty()) return;
        int restored = container.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        if (restored != drained.getAmount()) {
            throw new IllegalStateException("Fluid funnel container rollback failed");
        }
    }

    private static boolean sameAmount(FluidStack expected, FluidStack actual) {
        return !actual.isEmpty()
            && FluidStack.isSameFluidSameComponents(expected, actual)
            && expected.getAmount() == actual.getAmount();
    }

    public record Result(FluidStack transferredFluid, ItemStack remainingHeld, ItemStack producedContainer) {
        public Result {
            transferredFluid = Objects.requireNonNull(transferredFluid, "transferredFluid").copy();
            remainingHeld = Objects.requireNonNull(remainingHeld, "remainingHeld").copy();
            producedContainer = Objects.requireNonNull(producedContainer, "producedContainer").copy();
        }

        public int transferredMb() { return transferredFluid.getAmount(); }
        @Override public FluidStack transferredFluid() { return transferredFluid.copy(); }

        private static Result notTransferred(ItemStack held) {
            return new Result(FluidStack.EMPTY, held, ItemStack.EMPTY);
        }
    }
}
