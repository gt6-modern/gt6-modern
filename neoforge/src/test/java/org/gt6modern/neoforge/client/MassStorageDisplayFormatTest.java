// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.MassStorageDisplayState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MassStorageDisplayFormatTest {

    private static final int FULL = 4096;

    private static MassStorageDisplayFormat.Display fmt(int id, int whole, int capacity) {
        return MassStorageDisplayFormat.format(id, whole, capacity);
    }

    @Test
    void boxIdsUseFourColumnsNormalColorAndRedOnFull() {
        int[] boxIds = {
                6993, 6994, 6995, 6996,
                6983, 6984, 6985, 6986, 6987, 6988, 6989, 6990, 6991, 6992,
                6997, 6998, 6999
        };
        assertEquals(17, boxIds.length);

        for (int id : boxIds) {
            boolean box = id >= 6993 && id <= 6996;
            MassStorageDisplayFormat.Display empty = fmt(id, 0, FULL);
            assertEquals("   0", empty.cells(), "id=" + id);
            assertEquals(box ? 0xFFFFFF : 0x202020, empty.rgb(), "id=" + id);
            assertEquals(4, empty.columns(), "id=" + id);

            MassStorageDisplayFormat.Display full = fmt(id, FULL, FULL);
            assertEquals(box ? "4096" : "100%", full.cells(), "id=" + id);
            assertEquals(0xFF0000, full.rgb(), "id=" + id);
            assertEquals(4, full.columns(), "id=" + id);
        }
    }

    @Test
    void standardAndLogisticsFormattingAndScaling() {
        MassStorageDisplayFormat.Display std = fmt(6000186, 12345, 1_000_000);
        assertEquals(" 12345", std.cells());
        assertEquals(0xFFFFFF, std.rgb());
        assertEquals(6, std.columns());

        MassStorageDisplayFormat.Display log = fmt(6200187, 12345, 1_000_000);
        assertEquals(" 12345", log.cells());
        assertEquals(0x00FFFF, log.rgb());
        assertEquals(6, log.columns());

        MassStorageDisplayFormat.Display stdFull = fmt(6000186, 1_000_000, 1_000_000);
        assertEquals(" 100% ", stdFull.cells());
        assertEquals(0xFF0000, stdFull.rgb());

        MassStorageDisplayFormat.Display logFull = fmt(6200187, 1_000_000, 1_000_000);
        assertEquals(" 100% ", logFull.cells());
        assertEquals(0xFF0000, logFull.rgb());
    }

    @Test
    void overflowTruncatesLeadingDigitsAndPercentBoundaries() {
        assertEquals("0001", fmt(6993, 10001, FULL).cells());
        assertEquals("3647", fmt(6993, Integer.MAX_VALUE, FULL).cells());

        MassStorageDisplayFormat.Display stdMax =
                fmt(6000186, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(" 100% ", stdMax.cells());
        assertEquals(0xFF0000, stdMax.rgb());

        assertEquals("   9", fmt(6983, 9, FULL).cells());
        assertEquals("  10", fmt(6983, 10, FULL).cells());
        assertEquals("  99", fmt(6983, 99, FULL).cells());
        assertEquals(" 100", fmt(6983, 100, FULL).cells());
    }

    @Test
    void invalidArgumentsThrowAndGeometryIsExact() {
        assertThrows(IllegalArgumentException.class, () -> fmt(42, 0, FULL));
        assertThrows(IllegalArgumentException.class, () -> fmt(6000186, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> fmt(6993, -1, FULL));
        assertThrows(IllegalArgumentException.class, () -> fmt(6993, 0, -5));

        MassStorageDisplayFormat.Display four = fmt(6993, 0, FULL);
        assertEquals(0.25, four.xStart(), 1e-9);
        assertEquals(0.75, four.xEnd(), 1e-9);
        assertEquals(0.75, four.yStart(), 1e-9);
        assertEquals(0.875, four.yEnd(), 1e-9);

        MassStorageDisplayFormat.Display six = fmt(6000186, 0, 1_000_000);
        assertEquals(0.125, six.xStart(), 1e-9);
        assertEquals(0.875, six.xEnd(), 1e-9);
        assertEquals(0.75, six.yStart(), 1e-9);
        assertEquals(0.875, six.yEnd(), 1e-9);
    }
    @Test
    void displayPlaneClearsNonOpaqueCover() {
        assertEquals(0.502f, MassStorageDisplayFormat.frontDepth(false));
        assertEquals(0.508f, MassStorageDisplayFormat.frontDepth(true));
        org.junit.jupiter.api.Assertions.assertTrue(
            MassStorageDisplayFormat.frontDepth(true) - 0.0005f > 0.506f);
    }
    @Test
    void allSixtyStandardIdentitiesReachTheActualRendererThroughSyncedDisplayState() throws Exception {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var renderFormat = rendererMethod("formatFor", MachineCatalogEntry.class, MassStorageDisplayState.class);
        int count = 0;
        for (var variant : MaterialDrawerMassVariant.all()) {
            if (!variant.standardMassStorage()) continue;
            count++;
            var entry = variant.entry();
            String id = entry.id().toString();
            var server = host(entry, Direction.NORTH);
            var mirror = host(entry, Direction.NORTH);
            assertEquals(1_000_000, server.massStorage().capacity(), id);
            mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
            assertTrue(mirror.massStorageDisplay().filterStack().isEmpty(), id);
            assertEquals("     0", rendered(renderFormat, entry, mirror.massStorageDisplay()).cells(), id);
            ItemStack iron = new ItemStack(Items.IRON_INGOT);
            iron.set(DataComponents.CUSTOM_NAME, Component.literal("display-" + entry.legacyId()));
            assertTrue(server.massStorage().insert(iron, false).isEmpty(), id);
            var saved = server.massStorage().save(registries);
            for (int whole : new int[]{0, 999_999, 1_000_000, 1_000_256}) {
                saved.putInt("whole", whole);
                saved.putInt("mode", MassStorageState.MODE_OVERFLOW);
                server.massStorage().load(saved, registries);
                var before = server.massStorage().save(registries);
                mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
                assertEquals(before, server.massStorage().save(registries), "capture cannot mutate " + id);
                var display = mirror.massStorageDisplay();
                var packet = displayPacket(server, registries);
                var packetMirror = host(entry, Direction.NORTH);
                packetMirror.onDataPacket(null, packet, registries);
                assertEquals(display, packetMirror.massStorageDisplay(), "packet and initial update tag agree: " + id);
                assertEquals(whole, display.whole(), id);
                assertEquals(iron.get(DataComponents.CUSTOM_NAME), display.filterStack().get(DataComponents.CUSTOM_NAME), id);
                var actual = rendered(renderFormat, entry, display);
                assertEquals(whole >= 1_000_000 ? " 100% " : whole == 0 ? "     0" : "999999", actual.cells(), id);
                assertEquals(whole >= 1_000_000 ? 0xFF0000 : 0xFFFFFF, actual.rgb(), id);
                assertEquals(6, actual.columns(), id);
                assertEquals(MassStorageDisplayFormat.format(entry, whole, 1_000_000), actual, id);
                assertEquals(0, mirror.massStorage().wholeCount(), "client projection cannot create authoritative inventory: " + id);
            }
            server.massStorage().setMode(MassStorageState.MODE_OVERFLOW | MassStorageState.MODE_SEALED);
            mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
            assertTrue(mirror.massStorageDisplay().sealed(), id);

            var partialRuntime = new org.gt6modern.neoforge.machine.CatalogMassStorageRuntime(1_000_000, () -> {}, () -> true);
            partialRuntime.insert(new ItemStack(Items.IRON_INGOT), false);
            var partial = partialRuntime.save(registries);
            partial.putInt("whole", 0);
            partial.putLong("partial", 1L);
            server.massStorage().load(partial, registries);
            mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
            assertEquals(1L, server.massStorage().partialUnits(), id);
            assertEquals(0, mirror.massStorageDisplay().whole(), id);
            assertFalse(mirror.massStorageDisplay().filterStack().isEmpty(), id);
            assertFalse(mirror.massStorageDisplay().sealed(), id);
            assertEquals("     0", rendered(renderFormat, entry, mirror.massStorageDisplay()).cells(), id);
        }
        assertEquals(60, count);
    }

    @Test
    void actualRendererKeepsFourFrontPlanesAndSyncedCoverVisibilityForEveryStandardMaterial() throws Exception {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var hidden = rendererMethod("hiddenByCover", MachineBlockEntity.class, Direction.class);
        var transform = rendererMethod("transformFace", PoseStack.class, Direction.class, float.class);
        for (var variant : MaterialDrawerMassVariant.all()) {
            if (!variant.standardMassStorage()) continue;
            for (Direction front : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                var server = host(variant.entry(), front);
                var mirror = host(variant.entry(), front);
                assertEquals(front, mirror.getBlockState().getValue(HorizontalDirectionalBlock.FACING));
                assertFalse((boolean) hidden.invoke(null, mirror, front));
                for (String cover : List.of("cover_crafting", "cover_texture_multi_1000", "cover_texture_multi_1028")) {
                    server.installCover(front, Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern(cover)).defaultAttachment());
                    mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
                    assertTrue((boolean) hidden.invoke(null, mirror, front), variant.entry().id() + " " + front + " " + cover);
                    server.removeCover(front);
                }
                server.installCover(front.getOpposite(), Gt6Attachments.REGISTRY.require(
                    AttachmentId.gt6Modern("cover_crafting")).defaultAttachment());
                server.installCover(front, Gt6Attachments.ITEM_FILTER.defaultAttachment());
                mirror.handleUpdateTag(server.getUpdateTag(registries), registries);
                assertFalse((boolean) hidden.invoke(null, mirror, front), "nonfront opaque and front nonopaque covers keep the display");
                assertTrue(mirror.attachments().visibleVisuals(true).containsKey(
                    org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front)));
                for (boolean hasCover : new boolean[]{false, true}) {
                    float depth = MassStorageDisplayFormat.frontDepth(hasCover);
                    var pose = new PoseStack();
                    transform.invoke(null, pose, front, depth);
                    var center = pose.last().pose().transformPosition(new org.joml.Vector3f());
                    assertEquals(0.5F + front.getStepX() * depth, center.x(), 1e-6);
                    assertEquals(0.5F, center.y(), 1e-6);
                    assertEquals(0.5F + front.getStepZ() * depth, center.z(), 1e-6);
                    var normal = pose.last().pose().transformDirection(new org.joml.Vector3f(0, 0, 1));
                    assertEquals(front.getStepX(), normal.x(), 1e-6);
                    assertEquals(0, normal.y(), 1e-6);
                    assertEquals(front.getStepZ(), normal.z(), 1e-6);
                }
            }
        }
    }

    @Test
    void actualRendererKeepsTheEighteenOtherMassStorageFamiliesAndRejectsStandardLookalikes() throws Exception {
        var renderFormat = rendererMethod("formatFor", MachineCatalogEntry.class, MassStorageDisplayState.class);
        int count = 0;
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.handles(entry)
                    || MaterialDrawerMassVariant.forEntry(entry).filter(MaterialDrawerMassVariant::standardMassStorage).isPresent()) continue;
            count++;
            int tail = Integer.parseInt(entry.id().path().substring(entry.id().path().lastIndexOf('/') + 1));
            int capacity = org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.capacityFor(entry);
            for (int whole : new int[]{0, capacity - 1, capacity}) {
                var display = new MassStorageDisplayState(new ItemStack(Items.DIAMOND), whole, false);
                assertEquals(fmt(tail, whole, capacity), rendered(renderFormat, entry, display), entry.id().toString());
            }
        }
        assertEquals(18, count);
        var canonical = MachineCatalog.loadDefault().get(NamespacedId.parse("gt6modern:machine/storage_item/6001")).orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> MassStorageDisplayFormat.format(
            copiedIdentity(canonical, NamespacedId.parse("other:machine/storage_item/6001"), canonical.sourceLine()), 1, 1_000_000));
        assertThrows(IllegalArgumentException.class, () -> MassStorageDisplayFormat.format(
            copiedIdentity(canonical, canonical.id(), 140), 1, 1_000_000));
        assertThrows(IllegalArgumentException.class, () -> MassStorageDisplayFormat.format((MachineCatalogEntry) null, 0, 1_000_000));
        for (int invalid : new int[]{6000, 6060, 60001, 4000185, 4001}) {
            assertThrows(IllegalArgumentException.class, () -> fmt(invalid, 1, 1_000_000), "tail=" + invalid);
        }
    }

    private static MachineBlockEntity host(MachineCatalogEntry entry, Direction facing) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
        var state = block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
        return (MachineBlockEntity) ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, state);
    }

    private static Method rendererMethod(String name, Class<?>... parameters) throws Exception {
        var method = MassStorageRenderer.class.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static MassStorageDisplayFormat.Display rendered(Method method, MachineCatalogEntry entry,
            MassStorageDisplayState display) throws Exception {
        return (MassStorageDisplayFormat.Display) method.invoke(null, entry, display);
    }

    private static net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket displayPacket(
            MachineBlockEntity server, RegistryAccess registries) {
        // Unhosted unit fixture: use the real packet codec rather than create(), which needs Level.
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
        try {
            BlockPos.STREAM_CODEC.encode(buffer, server.getBlockPos());
            net.minecraft.network.codec.ByteBufCodecs.registry(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE)
                .encode(buffer, server.getType());
            net.minecraft.network.codec.ByteBufCodecs.TRUSTED_COMPOUND_TAG.encode(buffer, server.getUpdateTag(registries));
            var packet = net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer);
            assertEquals(server.getBlockPos(), packet.getPos());
            assertEquals(server.getType(), packet.getType());
            return packet;
        } finally { buffer.release(); }
    }

    private static MachineCatalogEntry copiedIdentity(MachineCatalogEntry e, NamespacedId id, int sourceLine) {
        return new MachineCatalogEntry(id, e.family(), e.legacyClass(), e.legacyId(), e.creativeTabId(),
            e.localisedName(), e.categoryName(), e.materialExpression(), e.materialId(), e.texture(), e.recipeMap(),
            e.recipeMapId(), e.energyAccepted(), e.energyEmitted(), e.energyAcceptedSides(), e.input(), e.output(),
            e.capacity(), e.efficiency(), e.invSideIn(), e.invSideOut(), e.invSideAutoIn(), e.invSideAutoOut(),
            e.tankSideIn(), e.tankSideOut(), e.tankSideAutoIn(), e.tankSideAutoOut(), e.tankCapacity(), e.parallel(),
            e.parallelDuration(), e.hidden(), e.hardness(), e.resistance(), e.fuelmap(), e.designs(), e.flammability(),
            e.outputSu(), e.resolution(), e.sourcePath(), sourceLine);
    }

}
