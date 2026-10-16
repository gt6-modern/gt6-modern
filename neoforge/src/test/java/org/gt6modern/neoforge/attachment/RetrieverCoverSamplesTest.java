// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.junit.jupiter.api.Test;

class RetrieverCoverSamplesTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_retriever_item");
    @Test void rawSampleIsCountOneAndRetainsDisplayComponentsWithoutConsumingHeldStack() {
        var held = new ItemStack(Items.DIAMOND, 37);
        held.set(DataComponents.CUSTOM_NAME, Component.literal("original"));
        var captured = RetrieverCoverSamples.capture(RetrieverCoverState.fresh(ID), held, REGISTRIES).orElseThrow();
        assertEquals(37, held.getCount());
        var sample = RetrieverCoverSamples.read(captured, REGISTRIES).orElseThrow();
        assertEquals(1, sample.getCount());
        assertEquals(held.get(DataComponents.CUSTOM_NAME), sample.get(DataComponents.CUSTOM_NAME));
        assertTrue(RetrieverCoverState.sample(captured).optionalData().isEmpty());
        assertTrue(RetrieverCoverSamples.capture(captured, new ItemStack(Items.DIRT), REGISTRIES).isEmpty());
    }
    @Test void malformedUnknownWrongCountAndIdentityMismatchNeverBecomeEmptyAllPass() {
        var captured = RetrieverCoverSamples.capture(RetrieverCoverState.fresh(ID), new ItemStack(Items.STONE), REGISTRIES).orElseThrow();
        for (String raw : new String[] {"{", "{}", "{id:'absent:unknown',count:1}", "{id:'minecraft:stone',count:2}", "{id:'minecraft:dirt',count:1}"}) {
            var invalid = captured.withConfiguration(captured.configuration().with("sample_raw", raw));
            assertFalse(RetrieverCoverSamples.valid(invalid, REGISTRIES));
            assertEquals(raw, RetrieverCoverState.rawSample(invalid));
            assertNotNull(RetrieverCoverState.sample(invalid));
            assertTrue(RetrieverCoverSamples.valid(RetrieverCoverState.clear(invalid), REGISTRIES));
        }
    }
    @Test void wrongElementTypesAndUnknownEnvelopeFieldsAreRejectedBeforeGenericCodecCanDropThem() {
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        component.install(org.gt6modern.core.attachment.AttachmentSide.NORTH, RetrieverCoverState.fresh(ID));
        var owner = new CompoundTag(); owner.put("gt6modern_attachments", component.savePersistent());
        RetrieverCoverSamples.validateEnvelope(owner);
        var bad = owner.copy(); var list = new net.minecraft.nbt.ListTag(); list.add(net.minecraft.nbt.StringTag.valueOf(ID.toString()));
        bad.getCompound("gt6modern_attachments").put("sides", list);
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverSamples.validateEnvelope(bad));
        var future = owner.copy(); future.getCompound("gt6modern_attachments").putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverSamples.validateEnvelope(future));
        var unknown = owner.copy(); unknown.getCompound("gt6modern_attachments").putString("future", "preserve me");
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverSamples.validateEnvelope(unknown));
        assertEquals("preserve me", unknown.getCompound("gt6modern_attachments").getString("future"));
    }

    @Test void opaqueIdentityDetectionIncludesMalformedAndFutureNestedRecords() {
        var tag = new CompoundTag(); var nested = new CompoundTag();
        nested.putString("id", ID.toString()); nested.putInt("future_schema", 999);
        tag.put("unknown_future", nested);
        assertTrue(RetrieverCoverSamples.containsRetriever(tag));
        assertFalse(RetrieverCoverSamples.containsRetriever(new CompoundTag()));
        assertFalse(RetrieverCoverSamples.containsRetriever(null));
    }
}
