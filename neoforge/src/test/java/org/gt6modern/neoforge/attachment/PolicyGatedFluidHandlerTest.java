// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P12-E02 S2 regression: {@link PolicyGatedFluidHandler#drain(int, IFluidHandler.FluidAction)}
 * must gate on the fluid the delegate would actually drain — resolved via the delegate's own
 * SIMULATE path — not on a separately scanned visible tank, and must execute through the typed
 * overload with the simulated candidate.
 */
final class PolicyGatedFluidHandlerTest {

    private static SideAttachmentComponent attachments(SideAttachment cover) {
        SideAttachmentComponent component =
            new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        component.install(AttachmentSide.NORTH, cover);
        return component;
    }

    private static SideAttachment waterWhitelist() {
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(Fluids.WATER);
        return Gt6Attachments.FLUID_FILTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.FLUID_FILTER.defaultAttachment(),
            AttachmentInteraction.configure(
                new NamespacedId(key.getNamespace(), key.getPath()), 0, 0, false)
        ).attachment();
    }

    private static FluidTank tank(Fluid fluid, int amount) {
        FluidTank tank = new FluidTank(8000);
        if (amount > 0) tank.setFluid(new FluidStack(fluid, amount));
        return tank;
    }

    /**
     * Deliberately mismatched fixture: {@code getTanks()/getFluidInTank} expose a visible
     * input at index 0 and an output at index 1, but BOTH drain overloads only ever touch the
     * output (index 1). This proves the wrapper must not pre-scan visible tanks.
     */
    private static final class OutputOnlyHandler implements IFluidHandler {
        private final FluidTank visibleInput;
        private final FluidTank output;
        int typedExecuteCount;
        int untypedExecuteCount;
        FluidStack lastTypedRequest = FluidStack.EMPTY;

        OutputOnlyHandler(FluidTank visibleInput, FluidTank output) {
            this.visibleInput = visibleInput;
            this.output = output;
        }

        @Override public int getTanks() { return 2; }

        @Override public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? visibleInput.getFluid() : output.getFluid();
        }

        @Override public int getTankCapacity(int tank) {
            return tank == 0 ? visibleInput.getCapacity() : output.getCapacity();
        }

        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 1 && output.isFluidValid(stack);
        }

        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            if (action.execute()) {
                typedExecuteCount++;
                lastTypedRequest = resource.copy();
            }
            return output.drain(resource, action);
        }

        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            if (action.execute()) untypedExecuteCount++;
            return output.drain(maxDrain, action);
        }
    }

    /**
     * A genuinely empty handler exposing no tanks at all; drains return empty regardless of
     * action. Used to prove the wrapper's zero-tank path without nullable OutputOnlyHandler
     * branches.
     */
    private static final class ZeroTankHandler implements IFluidHandler {
        @Override public int getTanks() { return 0; }

        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }

        @Override public int getTankCapacity(int tank) { return 0; }

        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }

        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    @Test
    void blockedOutputDeniedBothActionsOnFirstVisibleTankMismatch() {
        // Visible input at index 0 is WATER (allowed); the actual output at index 1 is LAVA
        // (disallowed). The wrapper must deny both actions and leave both tanks unchanged.
        SideAttachmentComponent att = attachments(waterWhitelist());
        OutputOnlyHandler delegate = new OutputOnlyHandler(tank(Fluids.WATER, 50), tank(Fluids.LAVA, 80));
        IFluidHandler gated = new PolicyGatedFluidHandler(delegate, att, AttachmentSide.NORTH);

        // Control: the raw delegate really would drain LAVA 80 from the output, so denial is
        // caused by the policy gate and not by an empty/failing delegate.
        FluidStack rawSimulate = delegate.drain(80, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(80, rawSimulate.getAmount(), "raw simulate must resolve the output amount");
        assertEquals(Fluids.LAVA, rawSimulate.getFluid(), "raw simulate must resolve the output identity");

        assertTrue(gated.drain(80, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "disallowed output must simulate as empty");
        assertTrue(gated.drain(80, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "disallowed output must execute as empty");
        assertEquals(50, delegate.getFluidInTank(0).getAmount(), "visible input must be untouched");
        assertEquals(80, delegate.getFluidInTank(1).getAmount(), "blocked output must not mutate");
        assertEquals(Fluids.LAVA, delegate.getFluidInTank(1).getFluid(),
            "blocked output identity must be preserved");
        assertEquals(Fluids.WATER, delegate.getFluidInTank(0).getFluid(),
            "visible input identity (WATER) must be preserved");
        assertEquals(0, delegate.typedExecuteCount, "denied drain must not execute typed overload");
        assertEquals(0, delegate.untypedExecuteCount, "denied drain must not execute untyped overload");
    }

    @Test
    void allowedOutputWithDisallowedFirstVisibleTankSimulateThenExecute() {
        // Visible input at index 0 is LAVA (disallowed); the actual output at index 1 is WATER
        // (allowed). The raw delegate would drain the output, so the gated view must too.
        SideAttachmentComponent att = attachments(waterWhitelist());
        OutputOnlyHandler delegate = new OutputOnlyHandler(tank(Fluids.LAVA, 90), tank(Fluids.WATER, 60));
        IFluidHandler gated = new PolicyGatedFluidHandler(delegate, att, AttachmentSide.NORTH);

        FluidStack simulated = gated.drain(40, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(40, simulated.getAmount(), "allowed output must simulate requested amount");
        assertEquals(Fluids.WATER, simulated.getFluid(), "simulated identity must match the output");
        assertEquals(90, delegate.getFluidInTank(0).getAmount(), "simulate must not touch visible input");
        assertEquals(Fluids.LAVA, delegate.getFluidInTank(0).getFluid(),
            "simulate must not alter visible input identity");
        assertEquals(60, delegate.getFluidInTank(1).getAmount(), "simulate must not mutate output");
        assertEquals(0, delegate.untypedExecuteCount, "simulate must not call untyped execute");

        FluidStack executed = gated.drain(40, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(40, executed.getAmount(), "execute must drain exactly the simulated candidate amount");
        assertEquals(Fluids.WATER, executed.getFluid(), "execute identity must match the candidate");
        assertEquals(90, delegate.getFluidInTank(0).getAmount(), "execute must not touch visible input");
        assertEquals(Fluids.LAVA, delegate.getFluidInTank(0).getFluid(),
            "execute must not alter visible input identity");
        assertEquals(20, delegate.getFluidInTank(1).getAmount(), "output must decrease by exactly 40");
        assertEquals(1, delegate.typedExecuteCount, "execution must use the typed overload");
        assertEquals(0, delegate.untypedExecuteCount, "execution must never use the untyped EXECUTE form");
    }

    @Test
    void emptyOutputDespiteVisibleInputYieldsNothing() {
        SideAttachmentComponent att = attachments(waterWhitelist());
        OutputOnlyHandler delegate = new OutputOnlyHandler(tank(Fluids.WATER, 70), tank(Fluids.WATER, 0));
        IFluidHandler gated = new PolicyGatedFluidHandler(delegate, att, AttachmentSide.NORTH);

        assertEquals(70, delegate.getFluidInTank(0).getAmount(), "visible input must start populated");
        assertEquals(0, delegate.getFluidInTank(1).getAmount(), "output must start empty");
        assertTrue(gated.drain(40, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "empty output must simulate as empty even with a visible matching input");
        assertTrue(gated.drain(40, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "empty output must execute as empty even with a visible matching input");
        assertEquals(70, delegate.getFluidInTank(0).getAmount(), "visible input must be untouched");
        assertEquals(0, delegate.typedExecuteCount, "empty output must not execute typed overload");
        assertEquals(0, delegate.untypedExecuteCount, "empty output must not execute untyped overload");
    }

    @Test
    void emptyHandlerAndNonpositiveMaxDrainYieldNothing() {
        SideAttachmentComponent att = attachments(waterWhitelist());
        OutputOnlyHandler empty = new OutputOnlyHandler(tank(Fluids.WATER, 0), tank(Fluids.WATER, 0));
        IFluidHandler gatedEmpty = new PolicyGatedFluidHandler(empty, att, AttachmentSide.NORTH);

        assertTrue(gatedEmpty.drain(40, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "fully empty handler must simulate as empty");
        assertTrue(gatedEmpty.drain(40, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "fully empty handler must execute as empty");
        assertEquals(0, empty.typedExecuteCount, "empty handler must not execute");

        OutputOnlyHandler nonpositive = new OutputOnlyHandler(tank(Fluids.WATER, 30), tank(Fluids.WATER, 30));
        IFluidHandler gatedNonpositive = new PolicyGatedFluidHandler(nonpositive, att, AttachmentSide.NORTH);

        assertTrue(gatedNonpositive.drain(0, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "maxDrain == 0 must yield empty on simulate");
        assertTrue(gatedNonpositive.drain(0, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "maxDrain == 0 must yield empty on execute");
        assertTrue(gatedNonpositive.drain(-5, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "negative maxDrain must yield empty on execute");
        assertTrue(gatedNonpositive.drain(-5, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "negative maxDrain must yield empty on simulate");
        assertEquals(30, nonpositive.getFluidInTank(1).getAmount(), "nonpositive maxDrain must not mutate");
        assertEquals(0, nonpositive.typedExecuteCount, "nonpositive maxDrain must not execute");
        assertEquals(0, nonpositive.untypedExecuteCount, "nonpositive maxDrain must not call untyped execute");

        ZeroTankHandler noTank = new ZeroTankHandler();
        IFluidHandler gatedNoTank = new PolicyGatedFluidHandler(noTank, att, AttachmentSide.NORTH);
        assertTrue(gatedNoTank.drain(40, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
            "a handler with no tanks must yield empty");
        assertTrue(gatedNoTank.drain(40, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "a handler with no tanks must simulate as empty");
    }

    @Test
    void allowedDrainRequestExceedingOutputPinsActualSimulatedAmount() {
        // Requested 500 but only 40 present: simulate and execute must both report exactly 40,
        // matching what the raw delegate would produce.
        SideAttachmentComponent att = attachments(waterWhitelist());

        OutputOnlyHandler rawDelegate = new OutputOnlyHandler(tank(Fluids.LAVA, 90), tank(Fluids.WATER, 40));
        FluidStack rawSimulate = rawDelegate.drain(500, IFluidHandler.FluidAction.SIMULATE);
        FluidStack rawExecute = rawDelegate.drain(500, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(40, rawSimulate.getAmount(), "raw simulate must be pinned by available output");
        assertEquals(40, rawExecute.getAmount(), "raw execute must be pinned by available output");
        assertEquals(Fluids.WATER, rawExecute.getFluid());
        assertEquals(0, rawDelegate.getFluidInTank(1).getAmount(), "raw execute must empty the output");

        OutputOnlyHandler gatedDelegate = new OutputOnlyHandler(tank(Fluids.LAVA, 90), tank(Fluids.WATER, 40));
        IFluidHandler gated = new PolicyGatedFluidHandler(gatedDelegate, att, AttachmentSide.NORTH);

        FluidStack gatedSimulate = gated.drain(500, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(rawSimulate.getAmount(), gatedSimulate.getAmount(),
            "gated simulate amount must match the raw delegate");
        assertEquals(rawSimulate.getFluid(), gatedSimulate.getFluid(),
            "gated simulate identity must match the raw delegate");

        FluidStack gatedExecute = gated.drain(500, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(rawExecute.getAmount(), gatedExecute.getAmount(),
            "gated execute amount must match the raw delegate");
        assertEquals(rawExecute.getFluid(), gatedExecute.getFluid(),
            "gated execute identity must match the raw delegate");
        assertEquals(0, gatedDelegate.getFluidInTank(1).getAmount(), "gated execute must empty the output");
        assertEquals(1, gatedDelegate.typedExecuteCount, "gated execute must use the typed overload");
        assertEquals(0, gatedDelegate.untypedExecuteCount, "gated execute must not use the untyped form");
        assertEquals(90, gatedDelegate.getFluidInTank(0).getAmount(),
            "visible input must remain untouched by amount");
        assertEquals(Fluids.LAVA, gatedDelegate.getFluidInTank(0).getFluid(),
            "visible input must remain untouched by identity");
        assertEquals(40, gatedExecute.getAmount(),
            "executed request must be constrained to 40, not the requested 500");
        assertEquals(40, gatedDelegate.lastTypedRequest.getAmount(),
            "the typed EXECUTE must carry the simulated candidate amount (40), not the requested 500");
        assertEquals(Fluids.WATER, gatedDelegate.lastTypedRequest.getFluid(),
            "the typed EXECUTE request identity must match the simulated candidate");
    }
}
