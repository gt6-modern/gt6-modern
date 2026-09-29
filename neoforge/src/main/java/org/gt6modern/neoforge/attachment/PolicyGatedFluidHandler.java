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
        // The tank-agnostic drain form is resolved by the delegate, so consult the first
        // non-empty tank before letting it drain a blocked resource.
        for (int tank = 0; tank < delegate.getTanks(); tank++) {
            FluidStack present = delegate.getFluidInTank(tank);
            if (present.isEmpty()) continue;
            if (!attachments.allowsFluidDrain(side, present)) return FluidStack.EMPTY;
            return delegate.drain(maxDrain, action);
        }
        return FluidStack.EMPTY;
    }
}
