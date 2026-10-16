// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class RobotArmCoverHostContractTest {
    @Test void all401LiteralAutomatedStorageDefinitionsAreLocalHosts() {
        var expected = expectedLocalHosts();
        var counts = new java.util.HashMap<String, Integer>();
        for (var row : expected.entrySet()) {
            var host = machine(row.getKey());
            assertTrue(RobotArmCoverHosts.supports(host), row.getKey());
            assertFalse(RobotArmCoverHosts.isItemPipe(host));
            assertTrue(switch (row.getValue()) {
                case "bookshelf" -> host.bookshelf() != null;
                case "drawer" -> host.drawer() != null;
                case "locker" -> host.locker() != null;
                case "hopper" -> host.hopper() != null;
                case "mass" -> host.massStorage() != null;
                default -> false;
            }, row.getKey());
            counts.merge(row.getValue(), 1, Integer::sum);
        }
        assertEquals(Map.of("bookshelf", 83, "drawer", 60, "locker", 60, "hopper", 120, "mass", 78), counts);
        assertEquals(401, expected.size());
    }

    @Test void manualOnlySafesAndUnsupportedStorageNeverYieldAutomationEndpoints() {
        for (int base : new int[] {2000, 3000}) {
            for (int offset = 0; offset < 60; offset++) {
                String tail = offset == 0 ? (base == 2000 ? "2000179" : "3000180") : Integer.toString(base + offset);
                var host = machine(tail);
                assertFalse(RobotArmCoverHosts.supports(host), tail);
                for (Direction face : Direction.values()) {
                    for (boolean designated : new boolean[] {false, true}) {
                        assertNull(RobotArmItemEndpoints.local(host, face, designated, false), tail);
                        assertNull(RobotArmItemEndpoints.local(host, face, designated, true), tail);
                    }
                }
            }
        }
        for (String tail : List.of("7800228", "0177", "8600189")) {
            assertFalse(RobotArmCoverHosts.supports(machine(tail)), tail);
        }
        assertFalse(RobotArmCoverHosts.supports(null));
        assertFalse(RobotArmCoverHosts.isItemPipe(null));
        // A vanilla neighbor is not a host that can carry this cover.
        assertFalse(RobotArmCoverHosts.supports(new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState())));
    }

    @Test void all126CatalogItemPipesAndNoOtherCatalogTransportAreHosts() {
        int count = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var host = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            boolean item = entry.kind() == TransportKind.ITEM_PIPE;
            assertEquals(item, RobotArmCoverHosts.supports(host), entry.id().toString());
            assertEquals(item, RobotArmCoverHosts.isItemPipe(host), entry.id().toString());
            if (item) count++;
        }
        assertEquals(126, count);
    }

    @Test void realBatteryBoxesAndCrystalChargersDeclareTheirOwnLocalInventory() {
        for (int legacyId : new int[] {10080, 10090, 10130, 10140}) {
            var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
            var state = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState();
            var host = new BatteryBoxBlockEntity(BlockPos.ZERO, state);
            assertTrue(RobotArmCoverHosts.supports(host));
            assertFalse(RobotArmCoverHosts.isItemPipe(host));
            var endpoint = RobotArmCoverHosts.local(host, Direction.EAST, true, false);
            assertNotNull(endpoint);
            assertEquals(Set.of(host), endpoint.owners());
        }
    }

    @Test void ownerSetsAreCopiedAndAnySharedChestHalfRejectsTheMove() {
        var first = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        var second = new ChestBlockEntity(BlockPos.ZERO.east(), Blocks.CHEST.defaultBlockState());
        var third = new ChestBlockEntity(BlockPos.ZERO.west(), Blocks.CHEST.defaultBlockState());
        var owners = new HashSet<BlockEntity>(Set.of(first, second));
        var combined = new RobotArmCoverHosts.Endpoint(new ItemStackHandler(54), owners);
        owners.clear();
        assertEquals(Set.of(first, second), combined.owners());
        assertThrows(UnsupportedOperationException.class, () -> combined.owners().clear());
        var firstHalf = new RobotArmCoverHosts.Endpoint(new ItemStackHandler(27), Set.of(first));
        var secondHalf = new RobotArmCoverHosts.Endpoint(new ItemStackHandler(27), Set.of(second));
        var separate = new RobotArmCoverHosts.Endpoint(new ItemStackHandler(27), Set.of(third));
        assertFalse(RobotArmCoverHosts.disjoint(combined, firstHalf));
        assertFalse(RobotArmCoverHosts.disjoint(secondHalf, combined));
        assertFalse(RobotArmCoverHosts.disjoint(firstHalf, firstHalf));
        assertTrue(RobotArmCoverHosts.disjoint(combined, separate));
        assertTrue(RobotArmCoverHosts.disjoint(separate, combined));
        assertFalse(RobotArmCoverHosts.disjoint(null, separate));
        assertFalse(RobotArmCoverHosts.disjoint(combined, null));
    }

    @Test void localEndpointDeclaresExactlyItsConcreteOwner() {
        var host = machine("4000185");
        for (boolean designated : new boolean[] {false, true}) {
            for (boolean extracting : new boolean[] {false, true}) {
                var endpoint = RobotArmCoverHosts.local(host, Direction.EAST, designated, extracting);
                assertNotNull(endpoint);
                assertEquals(Set.of(host), endpoint.owners());
            }
        }
        assertNull(RobotArmCoverHosts.local(host, null, true, true));
    }

    @Test void allTenToolsKeepSignedSelectionIndependentOfDirectionAndRoundTrip() {
        for (int meta = 12080; meta <= 12089; meta++) {
            var dirty = new AtomicInteger();
            var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, dirty::incrementAndGet);
            var id = AttachmentId.gt6Modern("cover_robot_arm_" + meta);
            var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(id);
            component.install(AttachmentSide.EAST, behavior.defaultAttachment());
            assertTrue(component.configureRobotArm(AttachmentSide.EAST, false, "screwdriver", true));
            var sourceZero = component.attachment(AttachmentSide.EAST).orElseThrow();
            assertEquals(-1, behavior.slot(sourceZero));
            assertTrue(behavior.outward(sourceZero));
            assertTrue(component.configureRobotArm(AttachmentSide.EAST, false, "monkeywrench", false));
            var importing = component.attachment(AttachmentSide.EAST).orElseThrow();
            assertEquals(-1, behavior.slot(importing));
            assertFalse(behavior.outward(importing));
            assertTrue(component.configureRobotArm(AttachmentSide.EAST, false, "screwdriver", false));
            assertEquals(0, behavior.slot(component.attachment(AttachmentSide.EAST).orElseThrow()));
            assertFalse(component.configureRobotArm(AttachmentSide.EAST, false, "cutter", false));
            assertTrue(dirty.get() > 0);
            var restored = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            restored.loadPersistent(component.savePersistent());
            assertEquals(component.attachment(AttachmentSide.EAST), restored.attachment(AttachmentSide.EAST));
            var client = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            assertTrue(client.applyVisualUpdateTag(component.createVisualUpdateTag()));
            assertEquals("0", client.visibleVisuals(true).get(AttachmentSide.EAST).fields().require("outward"));
            assertEquals(id, restored.remove(AttachmentSide.EAST).orElseThrow().id());
            assertTrue(restored.remove(AttachmentSide.EAST).isEmpty());
        }
    }

    @Test void pipeMonkeywrenchRepairsHistoricalTargetSelectionAndLocksImport() {
        var id = AttachmentId.gt6Modern("cover_robot_arm_12080");
        var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(id);
        var original = behavior.defaultAttachment();
        var historical = original.withState(original.state().with("slot", "23"));
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        component.install(AttachmentSide.NORTH, historical);
        assertTrue(component.configureRobotArm(AttachmentSide.NORTH, true, "monkeywrench", false));
        var repaired = component.attachment(AttachmentSide.NORTH).orElseThrow();
        assertFalse(behavior.outward(repaired));
        assertEquals(-24, behavior.slot(repaired));
        assertTrue(component.configureRobotArm(AttachmentSide.NORTH, true, "monkeywrench", true));
        assertEquals(repaired, component.attachment(AttachmentSide.NORTH).orElseThrow());
        var min = repaired.withState(repaired.state().with("slot", Short.toString(Short.MIN_VALUE)));
        component.remove(AttachmentSide.NORTH);
        component.install(AttachmentSide.NORTH, min);
        assertTrue(component.configureRobotArm(AttachmentSide.NORTH, true, "screwdriver", true));
        assertEquals(Short.MIN_VALUE, behavior.slot(component.attachment(AttachmentSide.NORTH).orElseThrow()));
    }

    private static Map<String, String> expectedLocalHosts() {
        var expected = new LinkedHashMap<String, String>();
        for (String tail : List.of("7000226", "7001", "7002", "7003", "7004", "7005", "7006", "7007",
                "7037", "7038", "7039", "7097", "7098", "7099", "7054", "7055", "7062", "7063",
                "7900227", "7901", "7902", "7903", "7839")) assertNull(expected.put(tail, "bookshelf"));
        sourceRange(expected, "bookshelf", 7100, "7100188");
        sourceRange(expected, "locker", 7300, "7300183");
        sourceRange(expected, "drawer", 4000, "4000185");
        sourceRange(expected, "mass", 6000, "6000186");
        sourceRange(expected, "hopper", 8000, "8000190");
        sourceRange(expected, "hopper", 8200, "8200191");
        for (String tail : List.of("6200187", "6998", "6992", "6991", "6990", "6999", "6983", "6989",
                "6988", "6987", "6986", "6997", "6985", "6984", "6996", "6995", "6994", "6993")) {
            assertNull(expected.put(tail, "mass"));
        }
        return Map.copyOf(expected);
    }
    private static void sourceRange(Map<String, String> expected, String family, int base, String first) {
        for (int i = 0; i < 60; i++) assertNull(expected.put(i == 0 ? first : Integer.toString(base + i), family));
    }
    static MachineBlockEntity machine(String tail) {
        String id = "gt6modern:machine/storage_item/" + tail;
        return new MachineBlockEntity(BlockPos.ZERO,
            Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get().defaultBlockState(), NamespacedId.parse(id));
    }
}
