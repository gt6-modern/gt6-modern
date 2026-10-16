// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.junit.jupiter.api.Test;

class CatalogTransportBlockEntityTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test
    void everyCatalogDefinitionHasAWorldBlockAndMatchingItem() {
        assertEquals(1_096, Gt6Blocks.catalogTransportBlocks().size());
        assertEquals(Gt6Blocks.catalogTransportBlocks().keySet(),
            Gt6Items.catalogTransportItems().keySet());
        Gt6Blocks.catalogTransportBlocks().forEach((id, block) -> {
            CatalogTransportBlock transport = (CatalogTransportBlock) block.get();
            assertEquals(id.toString(), transport.definition().id().toString());
            assertEquals(
                block.get(),
                ((CatalogTransportBlockItem) Gt6Items.catalogTransportItems().get(id).get()).getBlock()
            );
        });
    }

    @Test
    void electricNodeExposesExactNativeConductorAndAttachmentRequirements() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "transport/electric_cable/28066"
        );
        CatalogTransportBlock block = (CatalogTransportBlock)
            Gt6Blocks.catalogTransportBlocks().get(id).get();
        CatalogTransportBlockEntity entity = new CatalogTransportBlockEntity(
            BlockPos.ZERO, block.defaultBlockState()
        );

        assertEquals(TransportKind.ELECTRIC_CABLE, entity.definition().kind());
        assertEquals(31, entity.transferEnergy(new EnergyPacket(
            StarterEnergyTypes.ELECTRICITY, 32, 1
        ), false).output().orElseThrow().signedSize());
        assertFalse(entity.supportsAttachment(AttachmentHostRequirement.FLUID));
        assertThrows(IllegalArgumentException.class, () -> entity.setRedstoneSignal(1));
    }

    @Test
    void redstoneAndFluidNodesAdvertiseOnlyTheirNativeHostContracts() {
        CatalogTransportBlock redstoneBlock = Gt6Blocks.catalogTransportBlocks().values().stream()
            .map(supplier -> (CatalogTransportBlock) supplier.get())
            .filter(block -> block.definition().kind() == TransportKind.REDSTONE_WIRE)
            .findFirst().orElseThrow();
        CatalogTransportBlockEntity redstone = new CatalogTransportBlockEntity(
            BlockPos.ZERO, redstoneBlock.defaultBlockState()
        );
        redstone.setRedstoneSignal(12);
        assertEquals(12, redstone.redstoneSignal());
        assertTrue(redstone.supportsAttachment(AttachmentHostRequirement.REDSTONE_WIRE));

        CatalogTransportBlock fluidBlock = Gt6Blocks.catalogTransportBlocks().values().stream()
            .map(supplier -> (CatalogTransportBlock) supplier.get())
            .filter(block -> block.definition().kind() == TransportKind.FLUID_PIPE)
            .findFirst().orElseThrow();
        CatalogTransportBlockEntity fluid = new CatalogTransportBlockEntity(
            BlockPos.ZERO, fluidBlock.defaultBlockState()
        );
        assertTrue(fluid.supportsAttachment(AttachmentHostRequirement.FLUID));
        assertFalse(fluid.supportsAttachment(AttachmentHostRequirement.ITEM));
    }

    @Test
    void redstoneAndAttachmentStateRoundTripAndFutureSchemasFailClosed() {
        CatalogTransportBlock redstoneBlock = Gt6Blocks.catalogTransportBlocks().values().stream()
            .map(supplier -> (CatalogTransportBlock) supplier.get())
            .filter(block -> block.definition().kind() == TransportKind.REDSTONE_WIRE)
            .findFirst().orElseThrow();
        CatalogTransportBlockEntity original = new CatalogTransportBlockEntity(
            BlockPos.ZERO, redstoneBlock.defaultBlockState()
        );
        original.setRedstoneSignal(12);
        original.attachments().install(
            AttachmentSide.NORTH,
            Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
        );
        CompoundTag saved = new CompoundTag();
        original.saveAdditional(saved, REGISTRIES);

        CatalogTransportBlockEntity restored = new CatalogTransportBlockEntity(
            BlockPos.ZERO, redstoneBlock.defaultBlockState()
        );
        restored.loadAdditional(saved, REGISTRIES);
        assertEquals(12, restored.redstoneSignal());
        assertEquals(
            Gt6Attachments.REDSTONE_EMITTER.id(),
            restored.attachments().attachment(AttachmentSide.NORTH).orElseThrow().id()
        );

        saved.getCompound("gt6modern_transport").putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () ->
            restored.loadAdditional(saved, REGISTRIES)
        );
    }

    @Test void craftingOldRecordSurvivesFreshCatalogItemAndFluidOwnersWithContents() {
        for (TransportKind kind : new TransportKind[]{TransportKind.ITEM_PIPE, TransportKind.FLUID_PIPE}) {
            var block = Gt6Blocks.catalogTransportBlocks().values().stream()
                .map(s -> (CatalogTransportBlock) s.get()).filter(b -> b.definition().id().toString().equals(
                    kind == TransportKind.ITEM_PIPE ? "gt6modern:transport/item_pipe/25003" : "gt6modern:transport/fluid_pipe/26604"))
                .findFirst().orElseThrow();
            var original = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            if (kind == TransportKind.ITEM_PIPE) assertTrue(original.itemHandler(null).insertItem(0,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 7), false).isEmpty());
            else assertEquals(100, original.fluidHandler(null).fill(new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 100), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
            original.attachments().install(AttachmentSide.NORTH, new org.gt6modern.core.attachment.SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768"))));
            original.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            var expected = original.attachments().savePersistent();
            var saved = new CompoundTag(); original.saveAdditional(saved, REGISTRIES);
            for (int generation = 0; generation < 2; generation++) {
                var fresh = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
                fresh.loadAdditional(saved, REGISTRIES); assertEquals(expected, fresh.attachments().savePersistent());
                if (kind == TransportKind.ITEM_PIPE) assertEquals(7, fresh.itemHandler(null).getStackInSlot(0).getCount());
                else assertEquals(100, fresh.fluidHandler(null).getFluidInTank(0).getAmount());
                var next = new CompoundTag(); fresh.saveAdditional(next, REGISTRIES); saved = next;
            }
        }
    }

}
