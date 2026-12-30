// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.transport.ConstructionFoamState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CatalogFluidPipeFoamTest {
    static CatalogTransportBlockEntity pipe(int id) {
        var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + id)).get();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    @Test void detachedHostTicksCannotDrawRandomnessOrHardenCoating() {
        var host = pipe(26122);
        var wet = new ConstructionFoamState(true, false, true, 7, new UUID(1, 2));
        host.foam().load(CatalogFluidPipeFoam.encode(wet, true));
        host.foam().tick();
        for (long time = 1; time <= 101; time++) {
            host.foam().tick(time, bound -> { fail("Detached host must not draw randomness"); return 0; });
        }
        assertEquals(wet, host.foam().state());
    }
    @Test void worldAndItemEnvelopesRoundTripWithoutChangingFluidComponents() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for (int color = 0; color < 16; color++) for (boolean dry : new boolean[]{false, true}) {
            var original = pipe(26122); var foam = new ConstructionFoamState(true, dry, true, color, new UUID(1,2));
            original.foam().load(CatalogFluidPipeFoam.encode(foam, true));
            FluidStack fluid = new FluidStack(Fluids.WATER, 37);
            fluid.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("exact"));
            assertEquals(37, original.fluidHandler(null).fill(fluid, FluidAction.EXECUTE));
            CompoundTag saved = original.saveWithoutMetadata(registries);
            var restored = pipe(26122); restored.loadAdditional(saved, registries);
            assertEquals(foam, restored.foam().state());
            assertTrue(FluidStack.isSameFluidSameComponents(fluid, restored.fluidHandler(null).getFluidInTank(0)));
            assertEquals(37, restored.fluidHandler(null).getFluidInTank(0).getAmount());
            ItemStack drop = new ItemStack(original.getBlockState().getBlock()); restored.foam().writeItem(drop);
            assertEquals(new ConstructionFoamState(true, dry, true, color, null), CatalogFluidPipeFoam.itemState(drop));
            assertTrue(CatalogFluidPipeFoam.validItem(drop, original.definition()));
            assertFalse(CatalogFluidPipeFoam.validItem(drop, pipe(26124).definition()));
            assertFalse(restored.foam().apply(2, false, null)); // detached/client-style objects cannot mutate gameplay
            assertFalse(restored.foam().dry()); assertFalse(restored.foam().remove(null));
        }
    }
    @Test void unsupportedFoamIsRetainedWhileAllStoredFluidRemainsReadable() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for (int id : new int[]{26122, 26125, 26126}) {
            var original = pipe(id);
            for (int i = 0; i < original.fluidHandler(null).getTanks(); i++) {
                FluidStack fluid = new FluidStack(Fluids.WATER, 11 + i);
                fluid.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("channel" + i));
                assertEquals(11 + i, original.fluidHandler(null).fill(fluid, FluidAction.EXECUTE));
            }
            CompoundTag saved = original.saveWithoutMetadata(registries);
            var raw = StringTag.valueOf("future opaque envelope"); saved.put(CatalogFluidPipeFoam.KEY, raw);
            var restored = pipe(id); restored.loadAdditional(saved, registries);
            assertFalse(restored.foam().readable()); assertFalse(restored.foam().allows(null));
            assertEquals(raw, restored.saveWithoutMetadata(registries).get(CatalogFluidPipeFoam.KEY));
            for (int i = 0; i < restored.fluidHandler(null).getTanks(); i++) assertEquals(11 + i, restored.fluidHandler(null).getFluidInTank(i).getAmount());
            ItemStack drop = new ItemStack(restored.getBlockState().getBlock()); restored.foam().writeItem(drop);
            assertFalse(CatalogFluidPipeFoam.validItem(drop, restored.definition()));
            restored.foam().load(CatalogFluidPipeFoam.encode(ConstructionFoamState.BARE, true));
            assertTrue(restored.foam().readable()); assertEquals(ConstructionFoamState.BARE, restored.foam().state());
        }
    }
    @Test void coatedItemTooltipUsesLazyStateAndOwnerKeys() {
        var host=pipe(26122);var stack=new ItemStack(host.getBlockState().getBlock());
        var item=(CatalogTransportBlockItem)stack.getItem();
        for(boolean dry:new boolean[]{false,true}) {
            host.foam().load(CatalogFluidPipeFoam.encode(new ConstructionFoamState(true,dry,true,7,new UUID(1,2)),true));
            host.foam().writeItem(stack);
            var lines=new java.util.ArrayList<net.minecraft.network.chat.Component>();
            item.appendHoverText(stack,net.minecraft.world.item.Item.TooltipContext.EMPTY,lines,net.minecraft.world.item.TooltipFlag.NORMAL);
            assertEquals(dry?"tooltip.gt6modern.foam.dry":"tooltip.gt6modern.foam.wet",
                assertInstanceOf(net.minecraft.network.chat.contents.TranslatableContents.class,lines.get(0).getContents()).getKey());
            assertEquals("tooltip.gt6modern.foam.owned",
                assertInstanceOf(net.minecraft.network.chat.contents.TranslatableContents.class,lines.get(1).getContents()).getKey());
        }
    }
    @Test void invalidTypesVersionsAndFlagsFailWithoutSynthesizingCoating() {
        var tag = CatalogFluidPipeFoam.encode(ConstructionFoamState.BARE, true);
        tag.putInt("schema", 2); assertThrows(IllegalArgumentException.class, () -> CatalogFluidPipeFoam.decode(tag));
        tag.putInt("schema", 1); tag.putByte("owned", (byte) 2);
        assertThrows(IllegalArgumentException.class, () -> CatalogFluidPipeFoam.decode(tag));
        tag.putBoolean("owned", false); tag.putString("owner", "not a uuid");
        assertThrows(IllegalArgumentException.class, () -> CatalogFluidPipeFoam.decode(tag));
        var host = pipe(26124); host.foam().load(CatalogFluidPipeFoam.encode(new ConstructionFoamState(true, false, false, 0, null), true));
        assertFalse(host.foam().readable()); assertFalse(host.foam().state().foamed());
        host.foam().load(null); assertTrue(host.foam().readable()); assertEquals(ConstructionFoamState.BARE, host.foam().state());
    }
}
