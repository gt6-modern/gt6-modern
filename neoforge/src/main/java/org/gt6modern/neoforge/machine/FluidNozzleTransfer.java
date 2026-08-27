// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.FluidNozzleDefinition;
import org.gt6modern.core.machine.FluidNozzleTransferPlan;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/**
 * Host-to-one-held-container adapter for a legacy nozzle. It has neither player nor world
 * access: the controller decides voiding, XP/mob/OpenBlocks compatibility, and player-stack
 * mutation after receiving this immutable result.
 */
public final class FluidNozzleTransfer {
    private FluidNozzleTransfer() {
    }

    /** Fills an isolated one-item copy only; the passed held stack is never changed. */
    public static HeldContainerFill fillHeldContainer(
        FluidNozzleDefinition nozzle, FluidTapTransactionalSource source, ItemStack heldStack
    ) {
        if (source == null || heldStack == null || heldStack.isEmpty()) return HeldContainerFill.none();
        ItemStack one = heldStack.copyWithCount(1);
        IFluidHandlerItem target = FluidUtil.getFluidHandler(one).orElse(null);
        return target == null ? HeldContainerFill.none() : fill(nozzle, source, target);
    }

    /**
     * Builds the isolated one-item result without draining the source. The controller uses
     * this to prove player inventory capacity before it starts the real source transaction.
     */
    public static HeldContainerFill previewHeldContainer(
        FluidNozzleDefinition nozzle, FluidTapTransactionalSource source, ItemStack heldStack
    ) {
        if (source == null || heldStack == null || heldStack.isEmpty()) return HeldContainerFill.none();
        FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || !isAllowed(nozzle, offered)) return HeldContainerFill.none();
        ItemStack one = heldStack.copyWithCount(1);
        IFluidHandlerItem target = FluidUtil.getFluidHandler(one).orElse(null);
        if (target == null) return HeldContainerFill.none();
        int transferred = Math.max(0, Math.min(
            offered.getAmount(), target.fill(offered, IFluidHandler.FluidAction.EXECUTE)
        ));
        return transferred == 0
            ? HeldContainerFill.none()
            : new HeldContainerFill(target.getContainer(), transferred);
    }

    /** Package-visible production-adapter seam for deterministic capability tests. */
    static HeldContainerFill fill(
        FluidNozzleDefinition nozzle, FluidTapTransactionalSource source, IFluidHandlerItem target
    ) {
        if (nozzle == null || source == null || target == null) return HeldContainerFill.none();
        FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || !isAllowed(nozzle, offered)) return HeldContainerFill.none();
        int accepted = target.fill(offered, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return HeldContainerFill.none();

        FluidStack drained = source.drain(offered.copyWithAmount(Math.min(offered.getAmount(), accepted)),
            IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return HeldContainerFill.none();
        int delivered;
        try {
            delivered = Math.max(0, Math.min(
                drained.getAmount(), target.fill(drained, IFluidHandler.FluidAction.EXECUTE)
            ));
        } catch (RuntimeException failure) {
            source.restoreExactly(drained);
            throw failure;
        }
        if (delivered < drained.getAmount()) {
            source.restoreExactly(drained.copyWithAmount(drained.getAmount() - delivered));
        }
        return delivered == 0 ? HeldContainerFill.none() : new HeldContainerFill(target.getContainer(), delivered);
    }

    /** Legacy {@code FL.gas} resolution, including unlisted platform gaseous fluids. */
    public static boolean isAllowed(FluidNozzleDefinition nozzle, FluidStack offered) {
        if (nozzle == null || offered == null || offered.isEmpty()) return false;
        return FluidNozzleTransferPlan.isAllowed(nozzle, phaseOf(offered), isAcid(offered));
    }

    private static FluidPhase phaseOf(FluidStack stack) {
        Optional<FluidPhase> catalogPhase = Gt6Fluids.idOf(stack.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .map(entry -> entry.phase());
        return resolvePhase(catalogPhase, stack.getFluid().getFluidType().isLighterThanAir());
    }

    /** Production fallback seam for fluids outside the pinned GT6 catalog. */
    static FluidPhase resolvePhase(Optional<FluidPhase> catalogPhase, boolean lighterThanAir) {
        return catalogPhase.orElse(lighterThanAir ? FluidPhase.GAS : FluidPhase.LIQUID);
    }

    private static boolean isAcid(FluidStack stack) {
        boolean catalogAcid = Gt6Fluids.idOf(stack.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .map(LegacyTapFluidClassification::isCatalogAcid)
            .orElse(false);
        if (catalogAcid) return true;
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id != null && LegacyTapFluidClassification.isLegacyAcidName(id.getPath());
    }

    /** Immutable snapshot: callers cannot mutate the internally retained result stack. */
    public record HeldContainerFill(ItemStack filledContainer, int transferredMb) {
        public HeldContainerFill {
            if (filledContainer == null) throw new IllegalArgumentException("filledContainer");
            if (transferredMb < 0) throw new IllegalArgumentException("transferredMb");
            filledContainer = filledContainer.copy();
        }

        @Override
        public ItemStack filledContainer() {
            return filledContainer.copy();
        }

        public static HeldContainerFill none() {
            return new HeldContainerFill(ItemStack.EMPTY, 0);
        }

        public boolean transferred() {
            return transferredMb > 0;
        }
    }
}
