// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.OptionalLong;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidTags;
import org.gt6modern.core.machine.FluidTapDefinition;
import org.gt6modern.core.machine.FluidTapCauldronPlan;
import org.gt6modern.core.machine.FluidTapTransferPlan;
import org.gt6modern.core.machine.LegacyTapFluidClassification;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/**
 * Server-side adapter for the legacy tap's empty-hand, top-open container path.
 * Controller wiring deliberately lives elsewhere: this class takes the already resolved
 * host-side source and target handlers so it cannot accidentally expose a generic fluid port.
 */
public final class FluidTapTransfer {
    private FluidTapTransfer() {
    }

    public static int fillTopOpenTarget(
        FluidTapDefinition tap,
        IFluidHandler source,
        IFluidHandler target
    ) {
        if (source == null || target == null) return 0;
        FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty()) return 0;
        OptionalLong limit = allowedLimit(tap, offered);
        if (limit.isEmpty()) return 0;
        return move(source, target, offered, Math.toIntExact(Math.min(offered.getAmount(), limit.getAsLong())));
    }

    /**
     * Fills exactly one held container copy.  The caller owns survival-stack consumption and
     * inventory insertion, which prevents this isolated adapter from mutating player state.
     */
    public static HeldContainerFill fillHeldContainer(
        FluidTapDefinition tap,
        IFluidHandler source,
        net.minecraft.world.item.ItemStack heldStack
    ) {
        if (source == null || heldStack == null || heldStack.isEmpty()) return HeldContainerFill.none();
        FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || !isAllowed(tap, offered)) {
            return HeldContainerFill.none();
        }
        net.minecraft.world.item.ItemStack one = heldStack.copyWithCount(1);
        IFluidHandlerItem target = FluidUtil.getFluidHandler(one).orElse(null);
        if (target == null) return HeldContainerFill.none();
        int transferred = move(source, target, offered, offered.getAmount());
        return transferred == 0 ? HeldContainerFill.none() : new HeldContainerFill(target.getContainer(), transferred);
    }

    /**
     * Builds the one-item result without mutating the source. The returned isolated item copy
     * lets the controller prove that player inventory has room before the real source drain.
     */
    public static HeldContainerFill previewHeldContainer(
        FluidTapDefinition tap,
        IFluidHandler source,
        net.minecraft.world.item.ItemStack heldStack
    ) {
        if (source == null || heldStack == null || heldStack.isEmpty()) return HeldContainerFill.none();
        FluidStack offered = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty() || !isAllowed(tap, offered)) return HeldContainerFill.none();
        net.minecraft.world.item.ItemStack one = heldStack.copyWithCount(1);
        IFluidHandlerItem target = FluidUtil.getFluidHandler(one).orElse(null);
        if (target == null) return HeldContainerFill.none();
        int transferred = target.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        return transferred <= 0
            ? HeldContainerFill.none()
            : new HeldContainerFill(target.getContainer(), transferred);
    }

    /** Legacy voiding-item branch: intentionally bypasses gas and acid eligibility. */
    public static int voidAll(IFluidHandler source) {
        if (source == null) return 0;
        FluidStack drained = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        return drained.isEmpty() ? 0 : drained.getAmount();
    }

    /**
     * Produces the cauldron world-update plan only.  The controller must first execute the
     * exact source drain, then apply the returned level in the same server-thread action;
     * standard IFluidHandler has no atomic transaction with vanilla cauldron block state.
     */
    public static java.util.Optional<FluidTapCauldronPlan> cauldronPlan(
        FluidTapDefinition tap, FluidStack offered, int currentLevel
    ) {
        if (offered == null || offered.isEmpty() || !isAllowed(tap, offered)
            || !isLegacyWater(offered)) return java.util.Optional.empty();
        return FluidTapCauldronPlan.forWater(currentLevel, offered.getAmount());
    }

    /** Mirrors legacy {@code FL.water}: vanilla water plus every catalog FLUIDS_GT.WATER member. */
    static boolean isLegacyWater(FluidStack offered) {
        if (offered == null || offered.isEmpty()) return false;
        if (offered.is(Fluids.WATER)) return true;
        return Gt6Fluids.idOf(offered.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .map(entry -> entry.definition().hasTag(FluidTags.WATER))
            .orElse(false);
    }

    private static int move(IFluidHandler source, IFluidHandler target, FluidStack offered, int maximum) {
        if (!(source instanceof FluidTapTransactionalSource transactionalSource)) return 0;
        FluidStack request = offered.copyWithAmount(maximum);
        int accepted = target.fill(request, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return 0;
        FluidStack drained = source.drain(request.copyWithAmount(Math.min(maximum, accepted)), IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return 0;
        int delivered;
        try {
            delivered = Math.min(drained.getAmount(), target.fill(drained, IFluidHandler.FluidAction.EXECUTE));
        } catch (RuntimeException exception) {
            rollback(transactionalSource, drained);
            throw exception;
        }
        if (delivered < drained.getAmount()) {
            rollback(transactionalSource, drained.copyWithAmount(drained.getAmount() - delivered));
        }
        return delivered;
    }

    /** Result of the held-item seam; empty means no source or item mutation occurred. */
    public record HeldContainerFill(net.minecraft.world.item.ItemStack filledContainer, int transferredMb) {
        public HeldContainerFill {
            if (filledContainer == null) throw new IllegalArgumentException("filledContainer");
            if (transferredMb < 0) throw new IllegalArgumentException("transferredMb");
        }

        public static HeldContainerFill none() {
            return new HeldContainerFill(net.minecraft.world.item.ItemStack.EMPTY, 0);
        }

        public boolean transferred() {
            return transferredMb > 0;
        }
    }

    private static FluidPhase phaseOf(FluidStack stack) {
        return Gt6Fluids.idOf(stack.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .map(entry -> entry.phase())
            // FL.gas first excludes names in FluidsGT.LIQUID, then delegates to
            // Fluid#isGaseous.  Catalog liquids/plasma therefore retain their phase;
            // only an unclassified lighter-than-air platform fluid is conservatively gas.
            .orElse(stack.getFluid().getFluidType().isLighterThanAir()
                ? FluidPhase.GAS : FluidPhase.LIQUID);
    }

    private static OptionalLong allowedLimit(FluidTapDefinition tap, FluidStack offered) {
        if (!isAllowed(tap, offered)) return OptionalLong.empty();
        if (offered.is(Fluids.LAVA)) return OptionalLong.of(1_000);
        if (isLegacyWater(offered)) return OptionalLong.of(250);
        OptionalLong materialUnitAmount = materialUnitAmount(offered);
        return materialUnitAmount.isPresent() ? materialUnitAmount : OptionalLong.of(250);
    }

    public static boolean isAllowed(FluidTapDefinition tap, FluidStack offered) {
        boolean catalogAcid = Gt6Fluids.idOf(offered.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .map(LegacyTapFluidClassification::isCatalogAcid)
            .orElse(false);
        return FluidTapTransferPlan.isAllowed(
            tap, phaseOf(offered), catalogAcid || LegacyTapFluidClassification.isLegacyAcidName(legacyName(offered))
        );
    }

    private static String legacyName(FluidStack stack) {
        String catalogLegacyAcidName = Gt6Fluids.idOf(stack.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .flatMap(entry -> entry.legacyNames().stream()
                .filter(LegacyTapFluidClassification::isLegacyAcidName)
                .sorted()
                .findFirst())
            .orElse(null);
        if (catalogLegacyAcidName != null) return catalogLegacyAcidName;
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? "" : id.getPath();
    }

    private static OptionalLong materialUnitAmount(FluidStack stack) {
        return Gt6Fluids.idOf(stack.getFluid())
            .flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
            .filter(entry -> !entry.materialId().isBlank())
            .map(entry -> OptionalLong.of(entry.amountPerMaterialUnitMb()))
            .orElseGet(OptionalLong::empty);
    }

    private static void rollback(FluidTapTransactionalSource source, FluidStack remainder) {
        source.restoreExactly(remainder);
    }
}
