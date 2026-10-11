// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.IntTag;

import java.util.Optional;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.machine.MassStorageDisplayState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * Component/profile/registry-stage tests for the six-ID duct-tape adapter.
 *
 * <p>Scope is limited to item identity, the immutable profile mapping and the
 * per-stack remaining-uses component. No first-use world behavior, player
 * interaction or first-use claim is exercised here; the adapter is a
 * partial-stage shell and these tests must not imply otherwise.
 */
class DuctTapeItemTest {

    private static final ResourceLocation FULL_0 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12000");
    private static final ResourceLocation USED_0 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001");
    private static final ResourceLocation FULL_1 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12002");
    private static final ResourceLocation USED_1 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12003");
    private static final ResourceLocation FULL_2 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12008");
    private static final ResourceLocation USED_2 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12009");

    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

@Test
    void sixRegisteredIdsAreDuctapeItemsWithExpectedCapacitiesAndQualities() {
        for (ResourceLocation id : new ResourceLocation[] {FULL_0, USED_0, FULL_1, USED_1, FULL_2, USED_2}) {
            Item item = BuiltInRegistries.ITEM.get(id);
            assertNotSame(Items.AIR, item, id.toString());
            assertTrue(item instanceof DuctTapeItem, id + " must be a DuctTapeItem, was " + item.getClass());
            assertEquals(64, item.getDefaultMaxStackSize(), id + " native max stack size");
            assertEquals(0, new ItemStack(item).getMaxDamage(), id + " max damage");
        }

        assertProfile(DuctTapeStateAdapter.PROFILE_0, FULL_0, USED_0, 10000, 0);
        assertProfile(DuctTapeStateAdapter.PROFILE_1, FULL_1, USED_1, 100000, 1);
        assertProfile(DuctTapeStateAdapter.PROFILE_2, FULL_2, USED_2, 10000000, 2);

        assertTrue(DuctTapeStateAdapter.matchesExactProfile(FULL_0));
        assertTrue(DuctTapeStateAdapter.matchesExactProfile(USED_0));
        assertFalse(DuctTapeStateAdapter.matchesExactProfile(ResourceLocation.fromNamespaceAndPath("gt6modern", "not_a_tape")));
        assertEquals(Optional.empty(), DuctTapeStateAdapter.profileForId(ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12xxx")));
    }

@Test
    public void fullCountOneTransmutesPreservingExplicitComponents() {
        ItemStack original = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0));
        original.set(DataComponents.CUSTOM_NAME, Component.literal("named tape"));
        original.set(DataComponents.MAX_STACK_SIZE, 1);
        original.set(DataComponents.MAX_DAMAGE, 300);
        original.set(DataComponents.DAMAGE, 7);
        original.set(Gt6DataComponents.TAPE_REMAINING.get(), 1234);
        ItemStack before = original.copy();
        ItemStack result = DuctTapeStateAdapter.initializeForUse(original);
        assertNotSame(original, result);
        assertEquals(BuiltInRegistries.ITEM.get(USED_0), result.getItem());
        assertEquals(1, result.getCount());
        assertEquals(Component.literal("named tape"), result.get(DataComponents.CUSTOM_NAME));
        assertEquals(1, result.get(DataComponents.MAX_STACK_SIZE));
        assertEquals(300, result.get(DataComponents.MAX_DAMAGE));
        assertEquals(7, result.get(DataComponents.DAMAGE));
        assertEquals(10000, result.get(Gt6DataComponents.TAPE_REMAINING.get()));
        assertTrue(ItemStack.matches(before, original));
    }

@Test
    void usedCountAndUnknownStayUnchanged() {
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        used.set(DataComponents.DAMAGE, 7);
        assertSame(used, DuctTapeStateAdapter.initializeForUse(used));
        assertEquals(7, used.get(DataComponents.DAMAGE));
        assertFalse(used.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(0, DuctTapeStateAdapter.remaining(used));

        ItemStack full64 = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0), 64);
        ItemStack before = full64.copy();
        assertSame(full64, DuctTapeStateAdapter.initializeForUse(full64));
        assertEquals(true, ItemStack.matches(before, full64));
        assertEquals(64, full64.getCount());
        assertFalse(full64.has(Gt6DataComponents.TAPE_REMAINING.get()));

        ItemStack unknown = new ItemStack(Items.STICK);
        assertSame(unknown, DuctTapeStateAdapter.initializeForUse(unknown));
        assertFalse(unknown.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(0, DuctTapeStateAdapter.remaining(unknown));
    }

@Test
void usedStackRoundtripPreservesComponents() {
    ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0), 3);
    used.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("roundtrip tape"));
    used.set(Gt6DataComponents.TAPE_REMAINING.get(), 1234);
    used.set(DataComponents.DAMAGE, 7);
    CompoundTag saved = (CompoundTag) used.saveOptional(REGISTRIES);
    ItemStack restored = ItemStack.parseOptional(REGISTRIES, saved);
    assertEquals(3, restored.getCount());
    assertTrue(ItemStack.isSameItemSameComponents(used, restored));
    assertEquals(1234, restored.get(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(7, restored.get(DataComponents.DAMAGE));
    DuctTapeStateAdapter.writeRemaining(restored, 10000);
    assertEquals(10000, DuctTapeStateAdapter.remaining(restored));
    DuctTapeStateAdapter.writeRemaining(restored, 0);
    assertFalse(restored.has(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(0, DuctTapeStateAdapter.remaining(restored));
}

    private static void assertProfile(DuctTapeStateAdapter.Profile profile, ResourceLocation fullId, ResourceLocation usedId, int capacity, int quality) {
        assertEquals(fullId, profile.fullId());
        assertEquals(usedId, profile.usedId());
        assertEquals(capacity, profile.capacity());
        assertEquals(quality, profile.quality());
    }
    /**
     * Real ItemStack persistent migration: a stack saved under the legacy bare-int
     * encoding must load through the current versioned-or-legacy codec and keep all
     * identity/name/damage/component data, then resave as the versioned compound form.
     */
    @Test
    void legacyBareIntTapeRemainingMigratesAndResavesVersioned() {
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0), 3);
        used.set(DataComponents.CUSTOM_NAME, Component.literal("legacy tape"));
        used.set(DataComponents.DAMAGE, 7);
        used.set(Gt6DataComponents.TAPE_REMAINING.get(), 1234);

        // Serialize with the current codec, then rewrite tape_remaining to the
        // legacy bare-int shape to simulate an old save.
        CompoundTag saved = (CompoundTag) used.saveOptional(REGISTRIES);
        CompoundTag components = saved.getCompound("components");

        components.putInt("gt6modern:tape_remaining", 1234);
        saved.put("components", components);

        ItemStack restored = ItemStack.parseOptional(REGISTRIES, saved);
        assertFalse(restored.isEmpty(), "legacy-encoded stack must load, not vanish");
        assertEquals(3, restored.getCount());
        assertEquals(Component.literal("legacy tape"), restored.get(DataComponents.CUSTOM_NAME));
        assertEquals(7, restored.get(DataComponents.DAMAGE));
        assertEquals(1234, restored.get(Gt6DataComponents.TAPE_REMAINING.get()));

        // Resave must emit the versioned compound form {schema:1, remaining:1234}.
        CompoundTag resaved = (CompoundTag) restored.saveOptional(REGISTRIES);
        Tag remainingTag = resaved.getCompound("components").get("gt6modern:tape_remaining");
        assertEquals(Tag.TAG_COMPOUND, remainingTag.getId(), "resave must use versioned compound form");
        CompoundTag remainingCompound = (CompoundTag) remainingTag;
        assertEquals(1, remainingCompound.getInt("schema"));
        assertEquals(1234, remainingCompound.getInt("remaining"));

        // Loading the resaved form yields an equal stack.
        ItemStack reloaded = ItemStack.parseOptional(REGISTRIES, resaved);
        assertTrue(ItemStack.matches(restored, reloaded));

        // A used stack missing the component reports zero remaining.
        ItemStack usedNoComponent = new ItemStack(BuiltInRegistries.ITEM.get(USED_0), 3);
        usedNoComponent.set(DataComponents.DAMAGE, 7);
        assertFalse(usedNoComponent.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(0, DuctTapeStateAdapter.remaining(usedNoComponent));

        // A full stack's ID always derives the full-tier capacity, even when the component is missing.
        ItemStack fullNoComponent = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0), 3);
        assertFalse(fullNoComponent.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(10000, DuctTapeStateAdapter.remaining(fullNoComponent), "full ID must read the full-tier capacity");
    }

    /**
     * Registered codec errors: schema/remaining range violations must fail both
     * versioned and legacy bare-int forms, while valid values round-trip to the
     * versioned compound encoding. No default/full-capacity fallback is allowed.
     */
    @Test
    void tapeRemainingCodecRejectsOutOfRangeAndRoundTripsValid() {
        Codec<Integer> codec = Gt6DataComponents.TAPE_REMAINING.get().codecOrThrow();

        // Invalid schema.
        CompoundTag schema99 = new CompoundTag();
        schema99.putInt("schema", 99);
        schema99.putInt("remaining", 50);
        assertThrows(RuntimeException.class, () -> codec.parse(NbtOps.INSTANCE, schema99).getOrThrow());

        // Invalid remaining (-1 and 10000001) in versioned form.
        CompoundTag remainingNeg = new CompoundTag();
        remainingNeg.putInt("schema", 1);
        remainingNeg.putInt("remaining", -1);
        assertThrows(RuntimeException.class, () -> codec.parse(NbtOps.INSTANCE, remainingNeg).getOrThrow());

        CompoundTag remainingTooBig = new CompoundTag();
        remainingTooBig.putInt("schema", 1);
        remainingTooBig.putInt("remaining", 10000001);
        assertThrows(RuntimeException.class, () -> codec.parse(NbtOps.INSTANCE, remainingTooBig).getOrThrow());

        // Invalid remaining in legacy bare-int form.
        assertThrows(RuntimeException.class, () -> codec.parse(NbtOps.INSTANCE, IntTag.valueOf(-1)).getOrThrow());
        assertThrows(RuntimeException.class, () -> codec.parse(NbtOps.INSTANCE, IntTag.valueOf(10000001)).getOrThrow());

        // Valid boundaries in legacy bare-int form.
        assertEquals(0, codec.parse(NbtOps.INSTANCE, IntTag.valueOf(0)).getOrThrow());
        assertEquals(10000000, codec.parse(NbtOps.INSTANCE, IntTag.valueOf(10000000)).getOrThrow());

        // Valid values encode to the versioned compound with the exact value.
        DataResult<Tag> encoded0 = codec.encodeStart(NbtOps.INSTANCE, 0);
        Tag tag0 = encoded0.getOrThrow();
        assertEquals(Tag.TAG_COMPOUND, tag0.getId());
        CompoundTag compound0 = (CompoundTag) tag0;
        assertEquals(1, compound0.getInt("schema"));
        assertEquals(0, compound0.getInt("remaining"));

        DataResult<Tag> encodedMax = codec.encodeStart(NbtOps.INSTANCE, 10000000);
        Tag tagMax = encodedMax.getOrThrow();
        assertEquals(Tag.TAG_COMPOUND, tagMax.getId());
        CompoundTag compoundMax = (CompoundTag) tagMax;
        assertEquals(1, compoundMax.getInt("schema"));
        assertEquals(10000000, compoundMax.getInt("remaining"));
    }

    @Test
    void clientSealPredicateAcceptsExactCoversAndProjectsUsedTape() {
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        used.set(DataComponents.CUSTOM_NAME, Component.literal("named tape"));
        used.set(Gt6DataComponents.TAPE_REMAINING.get(), 50);
        ItemStack dataBefore = used.copy();
        org.gt6modern.neoforge.machine.MassStorageDisplayState projection =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 1, false);
        org.gt6modern.core.attachment.AttachmentId conductorIn =
                org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in");
        org.gt6modern.core.attachment.AttachmentId conductorOut =
                org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_out");
        org.gt6modern.core.attachment.AttachmentId redstone =
                org.gt6modern.core.attachment.AttachmentId.gt6Modern("redstone_emitter_cover");
        assertTrue(DuctTapeItem.predictsSeal(used, false, projection, null));
        assertTrue(DuctTapeItem.predictsSeal(used, false, projection, conductorIn));
        assertTrue(DuctTapeItem.predictsSeal(used, false, projection, conductorOut));
        assertTrue(DuctTapeItem.predictsSeal(used, false, projection, redstone));
        assertTrue(ItemStack.matches(dataBefore, used));
        assertEquals(50, used.get(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(1, projection.whole());
        assertFalse(projection.sealed());
        assertEquals(Items.IRON_INGOT, projection.filterStack().getItem());

        ItemStack full = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0));
        ItemStack fullBefore = full.copy();
        org.gt6modern.neoforge.machine.MassStorageDisplayState big =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 9999, false);
        assertTrue(DuctTapeItem.predictsSeal(full, false, big, null));
        assertTrue(ItemStack.matches(fullBefore, full));
        assertTrue(full.get(Gt6DataComponents.TAPE_REMAINING.get()) == null);

        ItemStack exhausted = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        ItemStack exhaustedBefore = exhausted.copy();
        assertFalse(exhausted.has(Gt6DataComponents.TAPE_REMAINING.get()));
        org.gt6modern.neoforge.machine.MassStorageDisplayState zero =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 0, false);
        org.gt6modern.neoforge.machine.MassStorageDisplayState one =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 1, false);
        assertTrue(DuctTapeItem.predictsSeal(exhausted, false, zero, null));
        assertFalse(DuctTapeItem.predictsSeal(exhausted, false, one, null));
        assertTrue(DuctTapeItem.predictsSeal(exhausted, true, new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 10000, false), null));
        assertFalse(DuctTapeItem.predictsSeal(exhausted, true, new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 10001, false), null));
        assertTrue(ItemStack.matches(exhaustedBefore, exhausted));
    }

    @Test
    void clientSealPredicateRejectsInvalidTapeDisplayAndCover() {
        ItemStack full = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0));
        full.setCount(64);
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        used.set(Gt6DataComponents.TAPE_REMAINING.get(), 50);
        ItemStack before = used.copy();
        org.gt6modern.neoforge.machine.MassStorageDisplayState ok =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 1, false);
        org.gt6modern.neoforge.machine.MassStorageDisplayState sealed =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 1, true);
        org.gt6modern.neoforge.machine.MassStorageDisplayState empty =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(ItemStack.EMPTY, 0, false);
        org.gt6modern.neoforge.machine.MassStorageDisplayState over =
                new org.gt6modern.neoforge.machine.MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 51, false);
        org.gt6modern.core.attachment.AttachmentId shutter =
                org.gt6modern.core.attachment.AttachmentId.gt6Modern("shutter_cover");
        org.gt6modern.core.attachment.AttachmentId itemFilter =
                org.gt6modern.core.attachment.AttachmentId.gt6Modern("item_filter_cover");
        assertFalse(DuctTapeItem.predictsSeal(full, false, ok, null));
        assertFalse(DuctTapeItem.predictsSeal(stick, false, ok, null));
        assertFalse(DuctTapeItem.predictsSeal(used, false, null, null));
        assertFalse(DuctTapeItem.predictsSeal(used, false, sealed, null));
        assertFalse(DuctTapeItem.predictsSeal(used, false, empty, null));
        assertFalse(DuctTapeItem.predictsSeal(used, false, over, null));
        assertFalse(DuctTapeItem.predictsSeal(used, false, ok, shutter));
        assertFalse(DuctTapeItem.predictsSeal(used, true, ok, itemFilter));
        assertTrue(ItemStack.matches(before, used));
        assertEquals(50, used.get(Gt6DataComponents.TAPE_REMAINING.get()));
    }


@Test
void clientControllerFourTargetVisualsAreReadOnly() {
    for (String path : new String[]{"redstone_emitter_cover", "cover_scale_progress", "cover_redstone_conductor_in", "cover_redstone_conductor_out"}) {
        java.util.concurrent.atomic.AtomicInteger serverChanges = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger clientChanges = new java.util.concurrent.atomic.AtomicInteger();
        SideAttachmentComponent server = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, serverChanges::incrementAndGet);
        server.install(AttachmentSide.NORTH, org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        server.install(AttachmentSide.WEST, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern(path)).defaultAttachment());
        CompoundTag update = server.createVisualUpdateTag();
        SideAttachmentComponent client = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, clientChanges::incrementAndGet);
        assertTrue(client.applyVisualUpdateTag(update));
        assertTrue(client.attachment(AttachmentSide.NORTH).isEmpty());
        assertTrue(client.attachment(AttachmentSide.WEST).isEmpty());
        var visuals = client.visibleVisuals(true);
        assertEquals(org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.id(), visuals.get(AttachmentSide.NORTH).id());
        assertEquals(org.gt6modern.core.attachment.AttachmentId.gt6Modern(path), visuals.get(AttachmentSide.WEST).id());

        ItemStack full = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0));
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        used.set(Gt6DataComponents.TAPE_REMAINING.get(), 200);
        MassStorageDisplayState display = new MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 150, false);
        BlockPos pos = new BlockPos(37, 64, -19);
        Vec3 vec = new Vec3(pos.getX() + .1, pos.getY() + .5, pos.getZ());
        ItemStack fullSnapshot = full.copy();
        ItemStack usedSnapshot = used.copy();
        var visualSnapshot = new java.util.HashMap<>(visuals);
        int serverBefore = serverChanges.get();
        int clientBefore = clientChanges.get();
        assertTrue(DuctTapeItem.predictsVisibleSeal(full, false, display, net.minecraft.core.Direction.NORTH, pos, vec, visuals));
        assertTrue(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, vec, visuals));
        assertTrue(ItemStack.matches(fullSnapshot, full));
        assertTrue(ItemStack.matches(usedSnapshot, used));
        assertFalse(full.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(200, used.get(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(visualSnapshot, visuals);
        assertEquals(serverBefore, serverChanges.get());
        assertEquals(clientBefore, clientChanges.get());
        assertEquals(150, display.whole());
        assertFalse(display.sealed());
        assertTrue(display.filterStack().is(Items.IRON_INGOT));
    }
}

@Test
void clientControllerLeftThresholdAndCenterAreReadOnly() {
    java.util.concurrent.atomic.AtomicInteger serverChanges = new java.util.concurrent.atomic.AtomicInteger();
    java.util.concurrent.atomic.AtomicInteger clientChanges = new java.util.concurrent.atomic.AtomicInteger();
    SideAttachmentComponent server = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, serverChanges::incrementAndGet);
    server.install(AttachmentSide.NORTH, org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
    server.install(AttachmentSide.WEST, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in")).defaultAttachment());
    CompoundTag update = server.createVisualUpdateTag();
    SideAttachmentComponent client = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, clientChanges::incrementAndGet);
    assertTrue(client.applyVisualUpdateTag(update));
    assertTrue(client.attachment(AttachmentSide.NORTH).isEmpty());
    assertTrue(client.attachment(AttachmentSide.WEST).isEmpty());
    var visuals = client.visibleVisuals(true);
    assertEquals(org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.id(), visuals.get(AttachmentSide.NORTH).id());
    assertEquals(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in"), visuals.get(AttachmentSide.WEST).id());

    ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
    used.set(Gt6DataComponents.TAPE_REMAINING.get(), 200);
    MassStorageDisplayState display = new MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 150, false);
    BlockPos pos = new BlockPos(37, 64, -19);
    ItemStack usedSnapshot = used.copy();
    var visualSnapshot = new java.util.HashMap<>(visuals);
    int serverBefore = serverChanges.get();
    int clientBefore = clientChanges.get();
    assertFalse(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(pos.getX() + .5, pos.getY() + .5, pos.getZ()), visuals));
    assertFalse(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(pos.getX() + .25, pos.getY() + .5, pos.getZ()), visuals));
    assertTrue(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(Math.nextDown(pos.getX() + .25), pos.getY() + .5, pos.getZ()), visuals));
    assertTrue(ItemStack.matches(usedSnapshot, used));
    assertEquals(200, used.get(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(visualSnapshot, visuals);
    assertEquals(serverBefore, serverChanges.get());
    assertEquals(clientBefore, clientChanges.get());
    assertEquals(150, display.whole());
    assertFalse(display.sealed());
    assertTrue(display.filterStack().is(Items.IRON_INGOT));
}

@Test
void clientControllerRightThresholdAndCornerAreReadOnly() {
    java.util.concurrent.atomic.AtomicInteger serverChanges = new java.util.concurrent.atomic.AtomicInteger();
    java.util.concurrent.atomic.AtomicInteger clientChanges = new java.util.concurrent.atomic.AtomicInteger();
    SideAttachmentComponent server = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, serverChanges::incrementAndGet);
    server.install(AttachmentSide.NORTH, org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
    server.install(AttachmentSide.EAST, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in")).defaultAttachment());
    server.install(AttachmentSide.SOUTH, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in")).defaultAttachment());
    CompoundTag update = server.createVisualUpdateTag();
    SideAttachmentComponent client = new SideAttachmentComponent(org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, clientChanges::incrementAndGet);
    assertTrue(client.applyVisualUpdateTag(update));
    assertTrue(client.attachment(AttachmentSide.NORTH).isEmpty());
    assertTrue(client.attachment(AttachmentSide.EAST).isEmpty());
    assertTrue(client.attachment(AttachmentSide.SOUTH).isEmpty());
    var visuals = client.visibleVisuals(true);
    assertEquals(org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.id(), visuals.get(AttachmentSide.NORTH).id());
    assertEquals(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in"), visuals.get(AttachmentSide.EAST).id());
    assertEquals(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_redstone_conductor_in"), visuals.get(AttachmentSide.SOUTH).id());

    ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
    used.set(Gt6DataComponents.TAPE_REMAINING.get(), 200);
    MassStorageDisplayState display = new MassStorageDisplayState(new ItemStack(Items.IRON_INGOT), 150, false);
    BlockPos pos = new BlockPos(37, 64, -19);
    ItemStack usedSnapshot = used.copy();
    var visualSnapshot = new java.util.HashMap<>(visuals);
    int serverBefore = serverChanges.get();
    int clientBefore = clientChanges.get();
    assertFalse(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(pos.getX() + .5, pos.getY() + .5, pos.getZ()), visuals));
    assertFalse(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(pos.getX() + .75, pos.getY() + .5, pos.getZ()), visuals));
    assertTrue(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(Math.nextUp(pos.getX() + .75), pos.getY() + .5, pos.getZ()), visuals));
    assertTrue(DuctTapeItem.predictsVisibleSeal(used, false, display, net.minecraft.core.Direction.NORTH, pos, new Vec3(pos.getX() + .1, pos.getY() + .1, pos.getZ()), visuals));
    assertTrue(ItemStack.matches(usedSnapshot, used));
    assertEquals(200, used.get(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(visualSnapshot, visuals);
    assertEquals(serverBefore, serverChanges.get());
    assertEquals(clientBefore, clientChanges.get());
    assertEquals(150, display.whole());
    assertFalse(display.sealed());
    assertTrue(display.filterStack().is(Items.IRON_INGOT));
}
}
