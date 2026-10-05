// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.FluidNozzleDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BronzeDrumNozzleTest {
    private static final int[] DRUMS = {32102, 32064, 32716};
    private static final FluidNozzleDefinition NOZZLE = FluidNozzleDefinition.forLegacyId(32747);

    @Test void legacyDedicatedDrumIdsRegisterAsNozzleHosts() {
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            assertEquals(Gt6BlockEntities.BRONZE_DRUM.get(), entity.getType(),
                "drum " + id + " did not register the dedicated drum type");
            assertInstanceOf(FluidNozzleHost.class, entity, "drum " + id + " lacks FluidNozzleHost");
        }
    }

    @Test void productionNozzleDispatchAllFacesDeniesNullAndModeZeroOneAllowModeTwoThreeDeny() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var fixture = fixture();
            assertEquals(1000, entity.fluidHandler(Direction.UP).fill(fixture, IFluidHandler.FluidAction.EXECUTE));

            for (var side : Direction.values()) {
                try (var nozzle = FluidNozzleBlock.openNozzleSource(entity, side)) {
                    assertNotNull(nozzle, "nozzle refused side " + side + " for " + id);
                    assertContents(nozzle, fixture, 1000, "side " + side + " for " + id);
                }
            }
            assertNull(FluidNozzleBlock.openNozzleSource(entity, null), "null side accepted for " + id);

            for (int mode : new int[]{0, 1}) {
                entity.loadWithComponents(persistMode(entity, registries, mode), registries);
                assertContents(entity.fluidHandler(Direction.UP), fixture, 1000, "mode " + mode + " lost fluid for " + id);
                for (var side : Direction.values()) {
                    try (var nozzle = FluidNozzleBlock.openNozzleSource(entity, side)) {
                        assertNotNull(nozzle, "mode " + mode + " refused side " + side + " for " + id);
                        assertContents(nozzle, fixture, 1000, "mode " + mode + " side " + side + " for " + id);
                    }
                }
            }
            for (int mode : new int[]{2, 3}) {
                entity.loadWithComponents(persistMode(entity, registries, mode), registries);
                assertContents(entity.fluidHandler(Direction.UP), fixture, 1000, "mode " + mode + " lost fluid for " + id);
                for (var side : Direction.values()) {
                    assertNull(FluidNozzleBlock.openNozzleSource(entity, side),
                        "sealed mode " + mode + " opened nozzle on " + side + " for " + id);
                }
            }
        }
    }

    @Test void exclusiveNozzleOwnsTankAndStaleHandleCannotMutate() {
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var nozzleHost = assertInstanceOf(FluidNozzleHost.class, entity);
            var funnelHost = assertInstanceOf(FluidFunnelHost.class, entity);
            var tapHost = assertInstanceOf(FluidTapHost.class, entity);
            var capHost = assertInstanceOf(FluidCapNozzleHost.class, entity);
            var exposed = entity.fluidHandler(Direction.UP);
            var fixture = fixture();
            assertEquals(1000, exposed.fill(fixture, IFluidHandler.FluidAction.EXECUTE));

            var stale = nozzleHost.openFluidNozzleSource(Direction.NORTH);
            assertNotNull(stale, "nozzle refused for " + id);
            assertNull(nozzleHost.openFluidNozzleSource(Direction.SOUTH));
            assertNull(funnelHost.openFluidFunnelTarget(Direction.SOUTH));
            assertNull(tapHost.openFluidTapSource(Direction.SOUTH));
            assertNull(capHost.openFluidCapNozzleTarget(Direction.SOUTH));
            assertEquals(0, exposed.fill(fixture.copyWithAmount(500), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, exposed.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount());
            assertEquals(1000, exposed.getFluidInTank(0).getAmount());
            stale.close();
            assertThrows(IllegalStateException.class,
                () -> stale.drain(1, IFluidHandler.FluidAction.SIMULATE));

            try (var fresh = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(fresh, "release did not restore availability for " + id);
                assertContents(fresh, fixture, 1000, "fresh handle for " + id);
                stale.close();
                assertNull(nozzleHost.openFluidNozzleSource(Direction.SOUTH),
                    "stale close stole fresh ownership for " + id);
                assertThrows(IllegalStateException.class,
                    () -> stale.drain(1, IFluidHandler.FluidAction.EXECUTE));
                assertThrows(IllegalStateException.class,
                    () -> stale.restoreExactly(fixture.copyWithAmount(1)));
                assertContents(fresh, fixture, 1000, "stale handle mutated fresh for " + id);
            }
            assertContents(entity.fluidHandler(Direction.UP), fixture, 1000, "stale mutation leaked for " + id);
        }
    }

    @Test void reverseAttachmentOwnershipBlocksNozzleUntilRelease() {
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var nozzleHost = assertInstanceOf(FluidNozzleHost.class, entity);
            var funnelHost = assertInstanceOf(FluidFunnelHost.class, entity);
            var tapHost = assertInstanceOf(FluidTapHost.class, entity);
            var capHost = assertInstanceOf(FluidCapNozzleHost.class, entity);
            assertEquals(1000, entity.fluidHandler(Direction.UP)
                .fill(fixture(), IFluidHandler.FluidAction.EXECUTE));

            try (var funnel = funnelHost.openFluidFunnelTarget(Direction.NORTH)) {
                assertNotNull(funnel);
                assertNull(nozzleHost.openFluidNozzleSource(Direction.SOUTH),
                    "funnel ownership allowed nozzle for " + id);
            }
            try (var nozzle = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(nozzle, "nozzle still blocked after funnel release for " + id);
            }
            try (var tap = tapHost.openFluidTapSource(Direction.NORTH)) {
                assertNotNull(tap);
                assertNull(nozzleHost.openFluidNozzleSource(Direction.SOUTH),
                    "tap ownership allowed nozzle for " + id);
            }
            try (var nozzle = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(nozzle, "nozzle still blocked after tap release for " + id);
            }
            try (var cap = capHost.openFluidCapNozzleTarget(Direction.NORTH)) {
                assertNotNull(cap);
                assertNull(nozzleHost.openFluidNozzleSource(Direction.SOUTH),
                    "cap-nozzle ownership allowed nozzle for " + id);
            }
            try (var nozzle = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(nozzle, "nozzle still blocked after cap-nozzle release for " + id);
            }
        }
    }

    @Test void componentBearingNitrogenSimulationPartialCompleteExtractionAndRestorePreserveIdentity() {
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var nozzleHost = assertInstanceOf(FluidNozzleHost.class, entity);
            var fixture = fixture();
            assertEquals(1000, entity.fluidHandler(Direction.UP).fill(fixture, IFluidHandler.FluidAction.EXECUTE));

            try (var nozzle = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(nozzle);
                var simulated = nozzle.drain(500, IFluidHandler.FluidAction.SIMULATE);
                assertEquals(500, simulated.getAmount());
                assertTrue(FluidStack.isSameFluidSameComponents(fixture, simulated));
                assertContents(nozzle, fixture, 1000, "simulation mutated tank for " + id);
                assertThrows(IllegalArgumentException.class, () -> nozzle.restoreExactly(simulated));
                assertContents(nozzle, fixture, 1000, "unauthorized rollback mutated tank for " + id);

                var drained = nozzle.drain(500, IFluidHandler.FluidAction.EXECUTE);
                assertEquals(500, drained.getAmount());
                assertTrue(FluidStack.isSameFluidSameComponents(fixture, drained));
                assertContents(nozzle, fixture, 500, "execute drain mutated identity/amount for " + id);

                assertThrows(IllegalArgumentException.class,
                    () -> nozzle.restoreExactly(drained.copyWithAmount(2000)));
                assertThrows(IllegalArgumentException.class,
                    () -> nozzle.restoreExactly(new FluidStack(Fluids.WATER, 100)));
                var mismatched = fixture.copyWithAmount(500);
                mismatched.set(DataComponents.CUSTOM_NAME, Component.literal("Other identity"));
                assertThrows(IllegalArgumentException.class, () -> nozzle.restoreExactly(mismatched));
                assertContents(nozzle, fixture, 500, "rejection mutated tank for " + id);

                nozzle.restoreExactly(drained);
                assertContents(nozzle, fixture, 1000, "partial restore lost identity/amount for " + id);
                assertThrows(IllegalArgumentException.class, () -> nozzle.restoreExactly(drained));

                var all = nozzle.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                assertEquals(1000, all.getAmount());
                assertTrue(FluidStack.isSameFluidSameComponents(fixture, all));
                assertContents(nozzle, fixture, 0, "complete extraction left remainder for " + id);
                assertTrue(nozzle.getFluidInTank(0).isEmpty());
                nozzle.restoreExactly(all);
                assertContents(nozzle, fixture, 1000, "complete restore lost identity/amount for " + id);
            }
        }
    }

    @Test void nativeFillShortTransferAndThrowingTargetRestoreRealRegisteredHost() {
        for (int id : DRUMS) {
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var nozzleHost = assertInstanceOf(FluidNozzleHost.class, entity);
            var fixture = fixture();
            assertEquals(1000, entity.fluidHandler(Direction.UP).fill(fixture, IFluidHandler.FluidAction.EXECUTE));

            try (var source = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(source);
                var target = new PostExtractionCapacityTarget(400);
                var shortFill = FluidNozzleTransfer.fill(NOZZLE, source, target);
                assertEquals(400, shortFill.transferredMb());
                assertContents(source, fixture, 600, "short fill did not retain remainder for " + id);
                assertContents(target, fixture, 400, "short fill lost target identity/amount for " + id);
                assertEquals(1000, source.getFluidInTank(0).getAmount() + target.getFluidInTank(0).getAmount(),
                    "short fill lost fluid for " + id);
            }

            try (var source = nozzleHost.openFluidNozzleSource(Direction.NORTH)) {
                assertNotNull(source);
                assertThrows(IllegalStateException.class,
                    () -> FluidNozzleTransfer.fill(NOZZLE, source, new ThrowingTarget()));
                assertContents(source, fixture, 600, "throwing target did not restore source for " + id);
                assertEquals(1000, source.getFluidInTank(0).getAmount() + 400,
                    "throwing total conservation broken for " + id);
            }
        }
    }

    @Test void realDrumCapabilityAdmissionPolicyRemainsUnchanged() {
        for (int id : DRUMS) {
            var stainless = id == 32716;
            var entity = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id));
            var exposed = entity.fluidHandler(Direction.UP);
            assertEquals(1000, exposed.fill(fluid("gt6modern:nitrogen", 1000), IFluidHandler.FluidAction.EXECUTE),
                "nitrogen rejected for " + id);
            var plasma = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id)).fluidHandler(Direction.UP);
            assertEquals(0, plasma.fill(fluid("gt6modern:nitrogenplasma", 1000), IFluidHandler.FluidAction.EXECUTE),
                "plasma admitted for " + id);
            var steam = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id)).fluidHandler(Direction.UP);
            assertEquals(0, steam.fill(fluid("gt6modern:steam", 1000), IFluidHandler.FluidAction.EXECUTE),
                "steam admitted for " + id);
            var cryotheum = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id)).fluidHandler(Direction.UP);
            assertEquals(0, cryotheum.fill(fluid("gt6modern:cryotheum", 1000), IFluidHandler.FluidAction.EXECUTE),
                "magic admitted for " + id);
            var acid = assertInstanceOf(BronzeDrumBlockEntity.class, drum(id)).fluidHandler(Direction.UP);
            assertEquals(stainless ? 1000 : 0,
                acid.fill(fluid("gt6modern:hydrochloric_acid", 1000), IFluidHandler.FluidAction.EXECUTE),
                "acid admission wrong for " + id);
        }
    }

    private static FluidStack fixture() {
        var stack = fluid("gt6modern:nitrogen", 1000);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Drum identity"));
        return stack;
    }

    private static FluidStack fluid(String id, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }

    private static CompoundTag persistMode(BronzeDrumBlockEntity entity, RegistryAccess registries, int mode) {
        var saved = entity.saveWithFullMetadata(registries);
        var barrel = new CompoundTag();
        barrel.putInt("mode", mode);
        barrel.putLong("sealed_ticks", 0);
        saved.put("gt6modern_barrel", barrel);
        return saved;
    }

    private static void assertContents(IFluidHandler handler, FluidStack expected, int amount, String message) {
        var actual = handler.getFluidInTank(0);
        assertEquals(amount, actual.getAmount(), "amount mismatch: " + message);
        if (amount > 0) {
            assertTrue(FluidStack.isSameFluidSameComponents(expected, actual), "identity mismatch: " + message);
        } else {
            assertTrue(actual.isEmpty(), "expected empty tank: " + message);
        }
    }

    private static BlockEntity drum(int id) {
        var block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    /** Simulates full acceptance but caps EXECUTE at {@code capacity}; drains are inert. */
    private static final class PostExtractionCapacityTarget implements IFluidHandlerItem {
        private FluidStack contents = FluidStack.EMPTY;
        private final int capacity;
        PostExtractionCapacityTarget(int capacity) { this.capacity = capacity; }
        @Override public ItemStack getContainer() { return new ItemStack(Items.GLASS_BOTTLE); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return contents; }
        @Override public int getTankCapacity(int tank) { return capacity; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (action.simulate()) {
                return resource.getAmount();
            }
            int space = Math.max(0, capacity - contents.getAmount());
            int accepted = Math.min(space, resource.getAmount());
            if (accepted > 0) {
                contents = resource.copyWithAmount(contents.getAmount() + accepted);
            }
            return accepted;
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }

    /** Simulate reports full acceptance; EXECUTE refuses with an injected failure. */
    private static final class ThrowingTarget implements IFluidHandlerItem {
        @Override public ItemStack getContainer() { return new ItemStack(Items.GLASS_BOTTLE); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 1000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (action.execute()) throw new IllegalStateException("Injected target failure");
            return resource.getAmount();
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }
}
