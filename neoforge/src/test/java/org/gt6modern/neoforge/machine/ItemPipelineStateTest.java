// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

class ItemPipelineStateTest {
    @Test void worldRetainsStopHintAndCompleteCoversWithoutClaimOrInventory() {
        var covers = covers();
        covers.install(AttachmentSide.NORTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        CompoundTag data = ItemPipelineState.saveWorld(true, new BlockPos(10, 2, -4), BlockPos.ZERO, covers);
        var state = ItemPipelineState.readWorld(root(data), BlockPos.ZERO).orElseThrow();
        assertTrue(state.stopped());
        assertEquals(new BlockPos(10, 2, -4), state.targetHint());
        assertEquals(covers.savePersistent(), state.covers());
        assertEquals(Set.of("schema_version", "machine_id", "stopped", "has_target_hint", "target_x", "target_y", "target_z", "covers"), data.getAllKeys());
    }
    @Test void failedSelfHintIsNeitherWrittenNorRestoredAsTarget() {
        CompoundTag data = ItemPipelineState.saveWorld(false, BlockPos.ZERO, BlockPos.ZERO, covers());
        assertFalse(data.getBoolean("has_target_hint"));
        assertFalse(data.contains("target_x"));
        data.putBoolean("has_target_hint", true);
        data.putInt("target_x", 0); data.putInt("target_y", 0); data.putInt("target_z", 0);
        assertNull(ItemPipelineState.readWorld(root(data), BlockPos.ZERO).orElseThrow().targetHint());
    }
    @Test void unknownVersionIdentityWrongTypesAndIncompleteCoordinatesAreRejected() {
        CompoundTag valid = ItemPipelineState.saveWorld(true, new BlockPos(2, 3, 4), BlockPos.ZERO, covers());
        for (String key : List.of("schema_version", "machine_id", "stopped", "has_target_hint", "target_x", "covers")) {
            CompoundTag bad = valid.copy(); bad.remove(key);
            assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(root(bad), BlockPos.ZERO), key);
        }
        CompoundTag version = valid.copy(); version.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(root(version), BlockPos.ZERO));
        CompoundTag foreign = valid.copy(); foreign.putString("machine_id", "gt6modern:machine/fluid_tank/10061");
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(root(foreign), BlockPos.ZERO));
        CompoundTag typed = valid.copy(); typed.putInt("stopped", 1);
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(root(typed), BlockPos.ZERO));
    }
    @Test void bothReachableGenericSchemasAcceptConfiguredCompoundOrOldSideIdentityList() {
        var source = covers(); source.install(AttachmentSide.WEST, Gt6Attachments.SHUTTER.defaultAttachment());
        for (int schema : new int[] {1, 2}) {
            CompoundTag old = legacy(schema);
            old.put("covers", source.savePersistent());
            var loaded = ItemPipelineState.readWorld(legacyRoot(old), BlockPos.ZERO).orElseThrow();
            assertEquals(source.savePersistent(), loaded.covers());
            assertFalse(loaded.stopped()); assertNull(loaded.targetHint());
            ListTag list = new ListTag(); list.add(side("north", Gt6Attachments.ITEM_FILTER.id().toString()));
            old.put("covers", list);
            var staged = covers(); staged.loadPersistent(ItemPipelineState.readWorld(legacyRoot(old), BlockPos.ZERO).orElseThrow().covers());
            assertEquals(Gt6Attachments.ITEM_FILTER.defaultAttachment(), staged.attachment(AttachmentSide.NORTH).orElseThrow());
            assertTrue(staged.attachment(AttachmentSide.WEST).isEmpty());
            old.remove("covers");
            assertEquals(covers().savePersistent(), ItemPipelineState.readWorld(legacyRoot(old), BlockPos.ZERO).orElseThrow().covers());
        }
    }
    @Test void genericMalformedCoverTailRejectsWholeMigrationAndNewInvalidEnvelopeCannotFallBack() {
        CompoundTag old = legacy(2);
        ListTag list = new ListTag();
        list.add(side("north", Gt6Attachments.ITEM_FILTER.id().toString()));
        list.add(side("north", Gt6Attachments.SHUTTER.id().toString()));
        old.put("covers", list);
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(legacyRoot(old), BlockPos.ZERO));
        old.putString("covers", "broken");
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(legacyRoot(old), BlockPos.ZERO));
        old.remove("covers");
        CompoundTag both = legacyRoot(old); both.putString(ItemPipelineState.WORLD_KEY, "broken");
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readWorld(both, BlockPos.ZERO));
    }
    @Test void portableCopiesOnlyOneHostDropAndContainsCoversOnly() {
        var covers = covers(); covers.install(AttachmentSide.SOUTH, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        covers.refreshHostState(side -> 0);
        ItemStack original = new ItemStack(Items.STICK);
        CompoundTag custom = new CompoundTag(); custom.putString("unrelated", "keep");
        original.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        var drops = ItemPipelineState.decorateDrops(List.of(new ItemStack(Items.STONE, 8), new ItemStack(Items.STICK, 2), original, new ItemStack(Items.STICK)), Items.STICK, covers);
        assertEquals(4, drops.size()); assertNotSame(original, drops.get(2));
        assertFalse(original.get(DataComponents.CUSTOM_DATA).copyTag().contains(ItemPipelineState.PORTABLE_KEY));
        assertFalse(drops.get(3).has(DataComponents.CUSTOM_DATA));
        CompoundTag data = drops.get(2).get(DataComponents.CUSTOM_DATA).copyTag();
        assertEquals("keep", data.getString("unrelated"));
        CompoundTag envelope = data.getCompound(ItemPipelineState.PORTABLE_KEY);
        assertEquals(Set.of("schema_version", "machine_id", "covers"), envelope.getAllKeys());
        assertFalse(envelope.getCompound("covers").contains("host_state"));
        var read = ItemPipelineState.readPortable(drops.get(2), Items.STICK).orElseThrow();
        var restored = covers(); restored.loadPersistent(read);
        assertEquals(covers.attachment(AttachmentSide.SOUTH), restored.attachment(AttachmentSide.SOUTH));
        assertFalse(restored.hostState().stopped());
        read.remove("sides");
        assertTrue(ItemPipelineState.readPortable(drops.get(2), Items.STICK).orElseThrow().contains("sides"));
    }
    @Test void plainPortableNeedsNoPayloadAndInvalidPortableFailsBeforePlacement() {
        assertTrue(ItemPipelineState.readPortable(new ItemStack(Items.STICK), Items.STICK).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readPortable(new ItemStack(Items.STONE), Items.STICK));
        ItemStack item = new ItemStack(Items.STICK);
        CompoundTag custom = new CompoundTag(); custom.putString(ItemPipelineState.PORTABLE_KEY, "bad");
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        assertThrows(IllegalArgumentException.class, () -> ItemPipelineState.readPortable(item, Items.STICK));
        assertFalse(ItemPipelineState.decorateDrops(List.of(new ItemStack(Items.STICK)), Items.STICK, covers()).getFirst().has(DataComponents.CUSTOM_DATA));
    }
    private static SideAttachmentComponent covers() { return new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }); }
    private static CompoundTag root(CompoundTag data) { CompoundTag root = new CompoundTag(); root.put(ItemPipelineState.WORLD_KEY, data); return root; }
    private static CompoundTag legacyRoot(CompoundTag data) { CompoundTag root = new CompoundTag(); root.put("gt6modern_machine", data); return root; }
    private static CompoundTag legacy(int schema) { CompoundTag data = new CompoundTag(); data.putInt("schema_version", schema); data.putString("machine_id", ItemPipelineState.MACHINE_ID); return data; }
    private static CompoundTag side(String side, String id) { CompoundTag data = new CompoundTag(); data.putString("side", side); data.putString("id", id); return data; }

    @Test void craftingOldRecordRetainsOtherCoverStopAndTargetAcrossTwoFreshStates() {
        var original = covers(); var crafting = new org.gt6modern.core.attachment.SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
        original.install(AttachmentSide.NORTH, crafting);
        original.install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var target = new BlockPos(29, 3, -7);
        var saved = ItemPipelineState.saveWorld(true, target, BlockPos.ZERO, original);
        for (int generation = 0; generation < 2; generation++) {
            var state = ItemPipelineState.readWorld(root(saved), BlockPos.ZERO).orElseThrow();
            var fresh = covers(); fresh.loadPersistent(state.covers());
            assertEquals(original.savePersistent(), fresh.savePersistent());
            assertEquals(target, state.targetHint()); assertTrue(state.stopped());
            saved = ItemPipelineState.saveWorld(state.stopped(), state.targetHint(), BlockPos.ZERO, fresh);
        }
    }

}
