// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;

/**
 * P12-E02 S2: enforces a cover's resource-level fluid predicates on top of the machine's raw
 * tank view.
 *
 * <p>The coarse {@code AttachmentAccessPolicy} gate (allowsFill/allowsDrain) stays the caller's
 * precondition; this wrapper adds the per-{@link FluidStack} decision. It is only installed
 * while a cover is present, so a machine without covers keeps returning the unwrapped view.</p>
 */
public final class PolicyGatedFluidHandler implements IFluidHandler {
    private final IFluidHandler delegate;
    private final SideAttachmentComponent attachments;
    private final AttachmentSide side;

    public PolicyGatedFluidHandler(
        IFluidHandler delegate, SideAttachmentComponent attachments, AttachmentSide side
    ) {
        this.delegate = delegate;
        this.attachments = attachments;
        this.side = side;
    }

    @Override
    public int getTanks() {
        return delegate.getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return delegate.getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return delegate.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return attachments.allowsFluidFill(side, stack) && delegate.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (!attachments.allowsFluidFill(side, resource)) return 0;
        return delegate.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!attachments.allowsFluidDrain(side, resource)) return FluidStack.EMPTY;
        return delegate.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) return FluidStack.EMPTY;
        // Resolve the candidate through the delegate's own SIMULATE path, so the fluid,
        // components and amount all match exactly what an untyped drain would have produced.
        // The visible tanks queried via getFluidInTank need not agree with the delegate's
        // actual drain selection, so we must not pre-scan them.
        FluidStack candidate = delegate.drain(maxDrain, FluidAction.SIMULATE);
        if (candidate.isEmpty()) return FluidStack.EMPTY;
        if (!attachments.allowsFluidDrain(side, candidate)) return FluidStack.EMPTY;
        if (action.simulate()) return candidate;
        // Execute through the typed overload, constraining fluid and components to the
        // simulated candidate; never execute the untyped form blindly.
        return delegate.drain(candidate, FluidAction.EXECUTE);
    }
}
