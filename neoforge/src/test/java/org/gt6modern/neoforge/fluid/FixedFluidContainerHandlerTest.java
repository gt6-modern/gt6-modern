// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class FixedFluidContainerHandlerTest {
    @Test
    void simulateExecuteAndRollbackConserveExactContainerContents() {
        var definition = CompleteFluidCatalog.loadDefault().fixedContainers().getFirst();
        var item = Gt6Items.catalogStandaloneItems().get(
            ResourceLocation.parse(definition.fullItemId().toString())
        ).get();
        FluidStack contents = new FluidStack(
            Gt6Fluids.source(definition.contents().fluidId()).get(),
            Math.toIntExact(definition.contents().amountMb())
        );
        FixedFluidContainerHandler handler = new FixedFluidContainerHandler(
            new ItemStack(item), definition, contents
        );

        assertSameContents(contents, handler.getFluidInTank(0));
        assertSameContents(contents, handler.drain(contents.getAmount(), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(definition.fullItemId().toString(), itemId(handler.getContainer()));
        assertTrue(handler.drain(contents.getAmount() - 1, IFluidHandler.FluidAction.EXECUTE).isEmpty());

        assertSameContents(contents, handler.drain(contents.getAmount(), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(definition.emptyItemId().toString(), itemId(handler.getContainer()));
        assertTrue(handler.getFluidInTank(0).isEmpty());

        assertEquals(contents.getAmount(), handler.fill(contents, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(definition.fullItemId().toString(), itemId(handler.getContainer()));
        assertSameContents(contents, handler.getFluidInTank(0));
    }

    @Test
    void emptyBottleSelectsOneCatalogFluidAndRoundTripsExactly() {
        var catalog = CompleteFluidCatalog.loadDefault();
        var definition = catalog.fixedContainers().get(73);
        FluidStack contents = new FluidStack(
            Gt6Fluids.source(definition.contents().fluidId()).get(),
            Math.toIntExact(definition.contents().amountMb())
        );
        EmptyFixedFluidContainerHandler handler = new EmptyFixedFluidContainerHandler(
            new ItemStack(Items.GLASS_BOTTLE), catalog.fixedContainers()
        );

        assertEquals(contents.getAmount(), handler.fill(contents, IFluidHandler.FluidAction.SIMULATE));
        assertEquals("minecraft:glass_bottle", itemId(handler.getContainer()));
        assertTrue(handler.getFluidInTank(0).isEmpty());

        assertEquals(contents.getAmount(), handler.fill(contents, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(definition.fullItemId().toString(), itemId(handler.getContainer()));
        assertSameContents(contents, handler.getFluidInTank(0));
        assertEquals(0, handler.fill(contents, IFluidHandler.FluidAction.EXECUTE));

        assertSameContents(contents, handler.drain(contents.getAmount(), IFluidHandler.FluidAction.EXECUTE));
        assertEquals("minecraft:glass_bottle", itemId(handler.getContainer()));
        assertTrue(handler.getFluidInTank(0).isEmpty());
    }

    private static void assertSameContents(FluidStack expected, FluidStack actual) {
        assertTrue(FluidStack.isSameFluidSameComponents(expected, actual));
        assertEquals(expected.getAmount(), actual.getAmount());
    }

    private static String itemId(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
