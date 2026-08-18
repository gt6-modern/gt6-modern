// SPDX-License-Identifier: LGPL-3.0-or-later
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
}
