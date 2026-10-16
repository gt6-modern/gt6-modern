// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B04StorageCoverPreservationTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final List<String> REPRESENTATIVES = List.of("7100188", "7159", "7006", "7900227", "7839",
        "7300183", "7359", "4000185", "4059", "6000186", "6059", "8000190", "8059", "8200191", "8259",
        "7000226", "7001", "7002", "7003", "7004", "7005", "6200187", "6998", "6992", "6991", "6990", "6999", "6983", "6989", "6988", "6987", "6986", "6997", "6985", "6984", "6996", "6995", "6994", "6993", "32745", "32709");

    @Test void finiteSupportedFamiliesExcludeUnimplementedAndDedicatedRecoveryHosts() {
        int count = 0;
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.family() != org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM) continue;
            var registration = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString()));
            if (registration == null || !(registration.get() instanceof EntityBlock block)) continue;
            var entity = block.newBlockEntity(BlockPos.ZERO, registration.get().defaultBlockState());
            if (entity instanceof MachineBlockEntity host && host.preservesB04LiveCovers()) count++;
        }
        assertEquals(403, count); // 377 expanded identities plus26 exact existing-main paid-cover owners.
        for (String id : List.of("0177", "500178", "559", "8700229", "8600189", "7800228", "7500184", "32751")) {
            assertFalse(host(id).preservesB04LiveCovers(), id);
        }
    }

    @Test void freshAndCachedMalformedLiveCoversRoundTripAndRecoverExactly() {
        for (String id : REPRESENTATIVES) {
            var donor = host(id);
            var side = legalSide(donor);
            var expected = Gt6Attachments.SHUTTER.defaultAttachment().withState(AttachmentFields.of("mode", "inverted"));
            var supported = save(donor);
            var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            covers.install(side, expected);
            supported.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
            donor.loadAdditional(supported, REGISTRIES);
            for (Tag raw : malformed(supported.getCompound("gt6modern_machine").getCompound("covers"))) {
                for (boolean cached : new boolean[] {false, true}) {
                    var entity = host(id);
                    if (cached) entity.loadAdditional(supported, REGISTRIES);
                    var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("covers", raw.copy());
                    entity.loadAdditional(broken, REGISTRIES);
                    assertTrue(entity.hasUnreadableB04StorageCovers(), id + ": " + raw);
                    for (var face : AttachmentSide.values()) {
                        assertTrue(entity.attachments().attachment(face).isEmpty(), "cached cover stayed live: " + id);
                        assertFalse(entity.canInstallAttachment(face));
                    }
                    entity.loadAdditional(new CompoundTag(), REGISTRIES);
                    var saved = save(entity);
                    assertEquals(raw, saved.getCompound("gt6modern_machine").get("covers"));
                    if (broken.getCompound("gt6modern_machine").get("covers") instanceof CompoundTag compound)
                        compound.putString("caller_mutation", "must not alias");
                    assertEquals(saved, save(entity));
                    var emitted = save(entity);
                    if (emitted.getCompound("gt6modern_machine").get("covers") instanceof CompoundTag compound)
                        compound.putString("output_mutation", "must not alias");
                    assertEquals(saved, save(entity));
                    var restored = host(id); restored.loadAdditional(saved, REGISTRIES);
                    assertEquals(saved, save(restored));
                    restored.loadAdditional(supported, REGISTRIES);
                    assertFalse(restored.hasUnreadableB04StorageCovers());
                    assertEquals(expected, restored.attachments().attachment(side).orElseThrow());
                    assertEquals(restored.enderGarbageBin() == null, restored.canInstallAttachment(side));
                    var removed = restored.attachments().remove(side).orElseThrow();
                    assertTrue(ItemStack.isSameItemSameComponents(SideAttachmentInteractions.returnedCover(expected),
                        SideAttachmentInteractions.returnedCover(removed)));
                    assertTrue(restored.attachments().remove(side).isEmpty());
                    var finalHost = host(id); finalHost.loadAdditional(save(restored), REGISTRIES);
                    assertTrue(finalHost.attachments().attachment(side).isEmpty(), "removed cover replayed");
                    restored.loadAdditional(saved, REGISTRIES);
                    var empty = supported.copy(); empty.getCompound("gt6modern_machine").remove("covers");
                    restored.loadAdditional(empty, REGISTRIES);
                    assertFalse(restored.hasUnreadableB04StorageCovers());
                    assertTrue(restored.attachments().attachment(side).isEmpty());
                }
            }
        }
    }

    @Test void lockerKeepsRejectedInventoryAndCoversTogetherUntilCompleteRecovery() {
        var old = host("7300183"); old.locker().setItem(3, new ItemStack(Items.IRON_HELMET));
        var donor = host("7300183"); donor.locker().setItem(3, new ItemStack(Items.DIAMOND_HELMET));
        donor.attachments().install(AttachmentSide.UP, Gt6Attachments.SHUTTER.defaultAttachment());
        var supported = save(donor);
        var broken = supported.copy(); broken.getCompound("gt6modern_machine").putString("covers", "paid opaque");
        old.loadAdditional(broken, REGISTRIES);
        assertTrue(old.locker().getItem(3).is(Items.IRON_HELMET), "rejected update partially committed inventory");
        assertFalse(old.lockerRunning());
        assertEquals(broken.get("gt6modern_machine"), save(old).get("gt6modern_machine"));
        var fresh = host("7300183"); fresh.loadAdditional(save(old), REGISTRIES);
        assertEquals(broken.get("gt6modern_machine"), save(fresh).get("gt6modern_machine"));
        fresh.loadAdditional(supported, REGISTRIES);
        assertTrue(fresh.locker().getItem(3).is(Items.DIAMOND_HELMET));
        assertTrue(fresh.lockerRunning());
        assertEquals(donor.attachments().savePersistent(), fresh.attachments().savePersistent());
    }

    @Test void legalFacesStayFamilySpecificAfterRecovery() {
        for (String id : REPRESENTATIVES) {
            var entity = host(id);
            boolean[] allowed = new boolean[6];
            for (var side : AttachmentSide.values()) allowed[side.ordinal()] = entity.canInstallAttachment(side);
            var supported = save(entity); var bad = supported.copy(); bad.getCompound("gt6modern_machine").putString("covers", "bad");
            entity.loadAdditional(bad, REGISTRIES); entity.loadAdditional(supported, REGISTRIES);
            for (var side : AttachmentSide.values()) assertEquals(allowed[side.ordinal()], entity.canInstallAttachment(side), id);
        }
    }

    @Test void combinedOuterOrMainFailuresRetainWholeOwnerBeforeCoverDecoding() {
        for (String id : REPRESENTATIVES) {
            var donor = host(id); seedMain(donor);
            var supported = save(donor); var key = mainKey(donor);
            var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            covers.install(legalSide(donor), Gt6Attachments.SHUTTER.defaultAttachment());
            supported.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
            for (boolean cached : new boolean[] {false, true}) for (int corruption = 0; corruption < 10; corruption++) {
                for (boolean opaqueCovers : new boolean[] {false, true}) {
                    var entity = host(id);
                    if (cached) entity.loadAdditional(supported, REGISTRIES);
                    var beforeMain = save(entity).getCompound("gt6modern_machine").get(key).copy();
                    var bad = supported.copy(); var machine = bad.getCompound("gt6modern_machine");
                    machine.putString("unrecognized_paid_metadata", "whole owner must survive");
                    if (opaqueCovers) machine.putString("covers", "opaque paid record");
                    switch (corruption) {
                        case 0 -> machine.putString(key, "malformed main");
                        case 1 -> { var main = machine.getCompound(key); main.putInt("schema_version", 99); main.putInt("schema", 99); main.putInt("version", 99); }
                        case 2 -> machine.putInt("schema_version", 99);
                        case 3 -> machine.putString("schema_version", "2");
                        case 4 -> machine.putLong("schema_version", 2);
                        case 5 -> machine.remove("machine_id");
                        case 6 -> machine.putString("machine_id", "foreign:owner");
                        case 7 -> bad.putString("gt6modern_machine", "opaque whole root");
                        case 8 -> bad.put("gt6modern_machine", new ListTag());
                        case 9 -> machine.put(key, new CompoundTag());
                        default -> throw new AssertionError();
                    }
                    var raw = bad.get("gt6modern_machine").copy();
                    entity.loadAdditional(bad, REGISTRIES);
                    assertTrue(entity.hasUnreadableB04StorageSnapshot(), id + ": " + corruption);
                    assertEquals(raw, save(entity).get("gt6modern_machine"));
                    for (var face : AttachmentSide.values()) {
                        assertFalse(entity.canInstallAttachment(face));
                        assertTrue(entity.attachments().attachment(face).isEmpty());
                    }
                    entity.loadAdditional(new CompoundTag(), REGISTRIES);
                    assertEquals(raw, save(entity).get("gt6modern_machine"));
                    // The codec staging must not have touched the previous runtime draft.
                    assertEquals(beforeMain, runtimeMain(entity));
                    if (bad.get("gt6modern_machine") instanceof CompoundTag compound) compound.putString("caller_mutation", "must not alias");
                    else bad.putString("gt6modern_machine", "caller replacement");
                    assertEquals(raw, save(entity).get("gt6modern_machine"));
                    var emitted = save(entity);
                    if (emitted.get("gt6modern_machine") instanceof CompoundTag compound) compound.putString("output_mutation", "must not alias");
                    else emitted.putString("gt6modern_machine", "output replacement");
                    assertEquals(raw, save(entity).get("gt6modern_machine"));
                    var reloaded = host(id); reloaded.loadAdditional(save(entity), REGISTRIES);
                    assertTrue(reloaded.hasUnreadableB04StorageSnapshot());
                    assertEquals(raw, save(reloaded).get("gt6modern_machine"));
                    entity.loadAdditional(supported, REGISTRIES);
                    assertFalse(entity.hasUnreadableB04StorageSnapshot());
                    assertEquals(supported.getCompound("gt6modern_machine").get(key), runtimeMain(entity));
                    assertEquals(supported.getCompound("gt6modern_machine").get("covers"),
                        save(entity).getCompound("gt6modern_machine").get("covers"));
                }
            }
        }
    }

    @Test void supportedOldShellMissingMainKeepsHealthySemanticsButCannotReleaseOpaqueOwner() {
        for (String id : REPRESENTATIVES) for (int schema : new int[] {1, 2}) {
            var donor = host(id); seedMain(donor); var supported = save(donor); var key = mainKey(donor);
            var expectedEmpty = runtimeMain(host(id));
            for (int previous = 0; previous < 3; previous++) {
                var entity = host(id);
                if (previous > 0) entity.loadAdditional(supported, REGISTRIES);
                if (previous == 2) {
                    var bad = supported.copy(); bad.getCompound("gt6modern_machine").putString(key, "future main");
                    entity.loadAdditional(bad, REGISTRIES); assertTrue(entity.hasUnreadableB04StorageSnapshot());
                }
                var legacy = new CompoundTag(); var machine = new CompoundTag();
                machine.putInt("schema_version", schema); machine.putString("machine_id", donor.entry().id().toString());
                legacy.put("gt6modern_machine", machine);
                var beforeMissingMain = save(entity);
                entity.loadAdditional(legacy, REGISTRIES);
                if (previous == 2) {
                    assertTrue(entity.hasUnreadableB04StorageSnapshot());
                    assertEquals(beforeMissingMain, save(entity), "partial old-shell update released original raw owner");
                } else {
                    assertFalse(entity.hasUnreadableB04StorageSnapshot());
                    var expected = previous == 0 || entity.locker() != null ? expectedEmpty
                        : supported.getCompound("gt6modern_machine").get(key);
                    assertEquals(expected, runtimeMain(entity), id + ": " + previous);
                    var once = save(entity); entity.loadAdditional(once, REGISTRIES); assertEquals(once, save(entity));
                }
                if (previous == 2) {
                    var empty = save(host(id));
                    entity.loadAdditional(empty, REGISTRIES);
                    assertFalse(entity.hasUnreadableB04StorageSnapshot(), "explicit supported empty main must recover");
                    assertEquals(expectedEmpty, runtimeMain(entity));
                }
                entity.loadAdditional(supported, REGISTRIES);
                assertEquals(supported.getCompound("gt6modern_machine").get(key), runtimeMain(entity), "healthy settings/components changed");
            }
        }
    }

    private static String mainKey(MachineBlockEntity host) {
        return host.bookshelf() != null ? "catalog_bookshelf" : host.drawer() != null ? "catalog_drawer"
            : host.hopper() != null ? "catalog_hopper" : host.massStorage() != null ? "catalog_mass_storage"
            : host.chest() != null ? "catalog_chest" : host.locker() != null ? "catalog_locker" : "ender_garbage_bin";
    }
    private static CompoundTag runtimeMain(MachineBlockEntity host) {
        if (host.bookshelf() != null) return host.bookshelf().save(REGISTRIES);
        if (host.drawer() != null) return host.drawer().save(REGISTRIES);
        if (host.hopper() != null) return host.hopper().save(REGISTRIES);
        if (host.massStorage() != null) return host.massStorage().save(REGISTRIES);
        if (host.chest() != null) return host.chest().save(REGISTRIES);
        if (host.locker() != null) return host.locker().save(REGISTRIES);
        return host.enderGarbageBin().save(REGISTRIES);
    }
    private static void seedMain(MachineBlockEntity host) {
        var stack = new ItemStack(Items.DIAMOND, 7);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("retained payload"));
        if (host.bookshelf() != null) {
            var main = host.bookshelf().save(REGISTRIES); main.putInt("redstone_delay", 12);
            var item = new CompoundTag(); item.putInt("Slot", 0);
            main.getList("Items", 10).add(stack.copyWithCount(1).save(REGISTRIES, item));
            host.bookshelf().load(main, REGISTRIES);
        } else if (host.drawer() != null) host.drawer().setItem(0, stack);
        else if (host.hopper() != null) { host.hopper().setItem(0, stack); host.hopper().setMode(1); }
        else if (host.massStorage() != null) {
            var draft = new CatalogMassStorageRuntime(host.massStorage().capacity(), () -> { }, () -> true);
            draft.insert(stack, false); draft.setMode(1); host.massStorage().load(draft.save(REGISTRIES), REGISTRIES);
        } else if (host.chest() != null) host.chest().setItem(0, stack);
        else if (host.locker() != null) host.locker().setItem(3, new ItemStack(Items.DIAMOND_HELMET));
        else host.enderGarbageBin().setItem(0, stack);
    }

    private static List<Tag> malformed(CompoundTag good) {
        var result = new ArrayList<Tag>(); result.add(StringTag.valueOf("opaque live covers")); result.add(new CompoundTag());
        var future = good.copy(); future.putInt("schema_version", 99); result.add(future);
        var unknown = good.copy(); unknown.getList("sides", 10).getCompound(0).putString("id", "missing:paid_cover"); result.add(unknown);
        var missing = good.copy(); missing.remove("sides"); result.add(missing);
        var wrongSides = good.copy(); var list = new ListTag(); list.add(StringTag.valueOf("paid side")); wrongSides.put("sides", list); result.add(wrongSides);
        var wrongHost = good.copy(); wrongHost.putString("host_state", "opaque state"); result.add(wrongHost);
        var wrongVersion = good.copy(); wrongVersion.putLong("schema_version", 1); result.add(wrongVersion);
        var wrongState = good.copy(); wrongState.getList("sides", 10).getCompound(0).putInt("state", 1); result.add(wrongState);
        var wrongLegacy = new ListTag(); wrongLegacy.add(IntTag.valueOf(1)); result.add(wrongLegacy);
        return result;
    }

    private static AttachmentSide legalSide(MachineBlockEntity host) {
        if (host.enderGarbageBin() != null) return AttachmentSide.UP; // Historical recovery fixture only.
        for (var side : AttachmentSide.values()) if (host.canInstallAttachment(side)) return side;
        throw new AssertionError("No cover face: " + host.entry().id());
    }
    private static CompoundTag save(MachineBlockEntity host) { var tag = new CompoundTag(); host.saveAdditional(tag, REGISTRIES); return tag; }
    private static MachineBlockEntity host(String tail) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/" + tail)).get();
        return (MachineBlockEntity) ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
