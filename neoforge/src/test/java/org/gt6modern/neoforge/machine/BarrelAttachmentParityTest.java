// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BarrelAttachmentParityTest {
    @Test void openAttachmentOwnsMutationAndAClosedHandleCannotWriteAgain() {
        for (int id : new int[]{32715, 32716, 32072}) {
            var entity = barrel(id);
            var host = assertInstanceOf(FluidFunnelHost.class, entity);
            var tapHost = assertInstanceOf(FluidTapHost.class, entity);
            var exposed = entity instanceof CatalogFluidStorageBlockEntity catalog
                ? catalog.fluidHandler(Direction.UP) : ((BronzeDrumBlockEntity) entity).fluidHandler(Direction.UP);
            var water = new FluidStack(Fluids.WATER, 1000);
            var session = host.openFluidFunnelTarget(Direction.NORTH);
            assertNotNull(session);
            assertNull(host.openFluidFunnelTarget(Direction.SOUTH));
            assertNull(tapHost.openFluidTapSource(Direction.SOUTH));
            assertEquals(0, exposed.fill(water, IFluidHandler.FluidAction.EXECUTE));
            assertEquals(1000, session.fill(water, false));
            assertTrue(exposed.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty());
            session.close();
            assertThrows(IllegalStateException.class, () -> session.fill(water, false));
            assertEquals(1000, exposed.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount());
        }
    }
    @Test void allSixFacesSupportFunnelAndTapWithExactComponentRollback() {
        // TileEntityBase08Barrel269-275 never restricts aSide; modern transactions must conserve identity.
        for (int id : new int[]{32715, 32716, 32072}) {
            for (var side : Direction.values()) {
                var entity = barrel(id);
                var funnelHost = assertInstanceOf(FluidFunnelHost.class, entity);
                var tapHost = assertInstanceOf(FluidTapHost.class, entity);
                var water = new FluidStack(Fluids.WATER, 1000);
                water.set(DataComponents.CUSTOM_NAME, Component.literal("Attachment identity"));
                try (var funnel = funnelHost.openFluidFunnelTarget(side)) {
                    assertNotNull(funnel, "Funnel refused side " + side + " for " + id);
                    assertEquals(1000, funnel.fill(water, true));
                    assertEquals(1000, funnel.fill(water, false));
                    var rollback = funnel.removeExactly(water);
                    assertEquals(1000, rollback.getAmount());
                    assertTrue(FluidStack.isSameFluidSameComponents(water, rollback));
                }
                try (var funnel = funnelHost.openFluidFunnelTarget(side)) {
                    assertEquals(1000, funnel.fill(water, false));
                }
                try (var tap = tapHost.openFluidTapSource(side)) {
                    assertNotNull(tap, "Tap refused side " + side + " for " + id);
                    var drained = tap.drain(333, IFluidHandler.FluidAction.EXECUTE);
                    assertEquals(333, drained.getAmount());
                    assertTrue(FluidStack.isSameFluidSameComponents(water, drained));
                    tap.restoreExactly(drained);
                    assertEquals(1000, tap.getFluidInTank(0).getAmount());
                }
            }
        }
    }

    @Test void sealedBarrelsCannotOpenEitherAttachmentPath() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for (int id : new int[]{32715, 32716}) {
            var entity = barrel(id);
            var saved = entity.saveWithFullMetadata(registries);
            var mode = new CompoundTag();
            mode.putInt("mode", 2);
            mode.putLong("sealed_ticks", 0);
            saved.put("gt6modern_barrel", mode);
            entity.loadWithComponents(saved, registries);
            var funnel = assertInstanceOf(FluidFunnelHost.class, entity);
            var tap = assertInstanceOf(FluidTapHost.class, entity);
            for (var side : Direction.values()) {
                assertNull(funnel.openFluidFunnelTarget(side));
                assertNull(tap.openFluidTapSource(side));
            }
        }
    }

    private static BlockEntity barrel(int id) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
