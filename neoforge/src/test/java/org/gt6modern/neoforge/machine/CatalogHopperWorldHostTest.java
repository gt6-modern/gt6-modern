// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.component.CustomData;

import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;
import org.gt6modern.core.attachment.AttachmentSide;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;

/**
 * Exercises the catalog-hopper machine hosts against the real NeoForge registries and
 * the concrete {@link CatalogHopperRuntime} implementation, without mocking.
 */
class CatalogHopperWorldHostTest {

    private static final ResourceLocation NORMAL_ID =
            ResourceLocation.parse("gt6modern:machine/storage_item/8000190");
    private static final ResourceLocation QUEUE_ID =
            ResourceLocation.parse("gt6modern:machine/storage_item/8200191");

    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogHopperBlock blockFor(final ResourceLocation id) {
        final Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertNotNull(block, "expected registered block for " + id);
        return (CatalogHopperBlock) block;
    }

    private static MachineBlockEntity newHost(final ResourceLocation id) {
        final CatalogHopperBlock block = blockFor(id);
        final BlockState state = block.defaultBlockState();
        final MachineBlockEntity host = (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO, state);
        assertNotNull(host, "newBlockEntity must return a host for " + id);
        return host;
    }

    private static CompoundTag save(final MachineBlockEntity host) {
        final CompoundTag tag = new CompoundTag();
        host.saveAdditional(tag, REGISTRIES);
        return tag;
    }

    private static CatalogHopperRuntime normalRuntime(final MachineBlockEntity host) {
        final CatalogHopperRuntime runtime = host.hopper();
        assertNotNull(runtime, "host must expose a CatalogHopperRuntime");
        return runtime;
    }

    @Test
    void registeredHostsExposeCatalogHopperShapesAndProfiles() {
        for (final ResourceLocation id : List.of(NORMAL_ID, QUEUE_ID)) {
            final CatalogHopperBlock block = blockFor(id);
            assertTrue(block instanceof CatalogHopperBlock,
                    id + " must be a CatalogHopperBlock, was " + block.getClass());

            final BlockState state = block.defaultBlockState();
            assertEquals(Direction.DOWN, state.getValue(CatalogHopperBlock.FACING),
                    id + " must default to facing DOWN");

            final Set<Direction> supported = EnumSet.noneOf(Direction.class);
            for (final Direction direction : Direction.values()) {
                supported.add(direction);
            }
            assertEquals(6, supported.size());
            for (final Direction direction : supported) {
                assertTrue(CatalogHopperBlock.FACING.getPossibleValues().contains(direction),
                        id + " must allow facing " + direction);
            }

            final MachineBlockEntity host = newHost(id);
            assertNull(host.chest(), id + " must not expose a chest runtime");
            assertNull(host.drawer(), id + " must not expose a drawer runtime");
            assertNull(host.locker(), id + " must not expose a locker runtime");
        }

        final MachineBlockEntity normal = newHost(NORMAL_ID);
        final CatalogHopperRuntime normalRuntime = normalRuntime(normal);
        assertEquals(1, normalRuntime.getContainerSize());
        assertFalse(normalRuntime.policy().queue());

        final MachineBlockEntity queue = newHost(QUEUE_ID);
        final CatalogHopperRuntime queueRuntime = normalRuntime(queue);
        assertEquals(2, queueRuntime.getContainerSize());
        assertTrue(queueRuntime.policy().queue());
    }

    @Test
    void roundTripsCompleteHopperContentsThroughSaveAndLoad() {
        final MachineBlockEntity source = newHost(NORMAL_ID);
        final CatalogHopperRuntime runtime = normalRuntime(source);

        final ItemStack diamonds = new ItemStack(Items.DIAMOND, 11);
        diamonds.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("catalog-hopper-test"));
        CompoundTag custom = new CompoundTag();
        custom.putString("marker", "catalog-hopper-test");
        diamonds.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        runtime.setItem(0, diamonds);
        runtime.setMode(7);
        runtime.toggleExactMode();
        assertTrue(runtime.policy().exactMode());

        final ItemStack expectedStack = runtime.getItem(0).copy();
        final CompoundTag expected = save(source);

        final MachineBlockEntity loaded = newHost(NORMAL_ID);
        loaded.loadAdditional(expected.copy(), REGISTRIES);

        final CatalogHopperRuntime loadedRuntime = normalRuntime(loaded);
        final ItemStack actualStack = loadedRuntime.getItem(0);
        assertTrue(ItemStack.isSameItemSameComponents(expectedStack, actualStack), "full stack component comparison");
        assertEquals(11, actualStack.getCount());
        assertEquals(expectedStack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME),
                actualStack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        assertEquals(expectedStack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
                actualStack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
        assertEquals(expected, save(loaded), "complete save tags must match after round-trip");
    }

    @Test
    void rejectsMalformedNestedModeAndForeignEnvelopeAtomically() {
        final MachineBlockEntity host = newHost(NORMAL_ID);
        final CatalogHopperRuntime runtime = normalRuntime(host);
        runtime.setItem(0, new ItemStack(Items.STONE, 5));
        runtime.setMode(9);

        final CompoundTag baseline = save(host);
        final CompoundTag baselineRuntime = runtime.save(REGISTRIES);

        final CompoundTag malformed = baseline.copy();
        malformed.getCompound("gt6modern_machine")
                .getCompound("catalog_hopper")
                .putInt("mode", 999);
        host.loadAdditional(malformed, REGISTRIES);
        assertEquals(malformed, save(host), "rejected mode must retain the complete incoming raw owner");
        assertTrue(host.hasUnreadableB04StorageSnapshot());
        assertEquals(baselineRuntime, runtime.save(REGISTRIES), "malformed mode must not mutate the cached runtime");
        host.loadAdditional(baseline, REGISTRIES);
        assertFalse(host.hasUnreadableB04StorageSnapshot());
        assertEquals(baseline, save(host), "supported snapshot must recover after malformed mode");

        final CompoundTag foreign = baseline.copy();
        foreign.getCompound("gt6modern_machine").putString("machine_id", "other:thing");
        host.loadAdditional(foreign, REGISTRIES);
        assertEquals(foreign, save(host), "foreign identity must retain the complete incoming raw owner");
        assertTrue(host.hasUnreadableB04StorageSnapshot());
        assertEquals(baselineRuntime, runtime.save(REGISTRIES), "foreign identity must not mutate the cached runtime");
        host.loadAdditional(baseline, REGISTRIES);
        assertFalse(host.hasUnreadableB04StorageSnapshot());
        assertEquals(baseline, save(host), "supported snapshot must recover after foreign identity");

        assertEquals(9, runtime.getMode());
        assertEquals(Items.STONE, runtime.getItem(0).getItem());
        assertEquals(5, runtime.getItem(0).getCount());
    }

    @Test
    void writesConfigOnlyPortableStackAndAppliesToFreshHost() {
        final MachineBlockEntity source = newHost(NORMAL_ID);
        final CatalogHopperRuntime sourceRuntime = normalRuntime(source);
        sourceRuntime.setItem(0, new ItemStack(Items.DIAMOND, 11));
        sourceRuntime.setMode(7);
        sourceRuntime.toggleExactMode();
        assertTrue(sourceRuntime.policy().exactMode());

        final ItemStack portable = new ItemStack(blockFor(NORMAL_ID));
        source.writeHopperSettingsToItem(portable, REGISTRIES);

        final CustomData data = portable.get(DataComponents.BLOCK_ENTITY_DATA);
        assertNotNull(data, "portable stack must carry custom data");
        final CompoundTag dataTag = data.copyTag();
        assertNotNull(dataTag);
        final CompoundTag envelope = dataTag.getCompound("gt6modern_machine");
        assertFalse(envelope.isEmpty(), "portable stack must carry the machine envelope");
        final CompoundTag nested = envelope.getCompound("catalog_hopper");
        assertEquals(1, nested.getInt("schema_version"));
        assertEquals(7, nested.getInt("mode"));
        assertTrue(nested.getBoolean("exact"));
        assertTrue(nested.getList("Items", Tag.TAG_COMPOUND).isEmpty(),
                "config-only payload must not include items");

        assertEquals(11, sourceRuntime.getItem(0).getCount(),
                "source inventory must remain untouched");

        final MachineBlockEntity target = newHost(NORMAL_ID);
        data.loadInto(target, REGISTRIES);

        final CatalogHopperRuntime targetRuntime = normalRuntime(target);
        assertEquals(7, targetRuntime.getMode());
        assertTrue(targetRuntime.policy().exactMode());
        assertTrue(targetRuntime.getItem(0).isEmpty(), "target inventory must start empty");
    }

    @Test
    void detachedHostRejectsAutomationAndOnlyUpForAttachment() {
        final MachineBlockEntity host = newHost(NORMAL_ID);
        final CatalogHopperRuntime runtime = normalRuntime(host);
        runtime.setItem(0, new ItemStack(Items.DIAMOND, 1));

        assertNull(host.getLevel(), "detached host must have null Level");

        assertEquals(1, runtime.itemHandler(null).getSlots(),
                "normal shape must keep 1 slot exposed for automation");

        final List<net.neoforged.neoforge.items.IItemHandler> handlers = List.of(
                runtime.itemHandler(Direction.DOWN),
                runtime.itemHandler(Direction.UP),
                runtime.itemHandler(Direction.NORTH),
                runtime.itemHandler(Direction.SOUTH),
                runtime.itemHandler(Direction.WEST),
                runtime.itemHandler(Direction.EAST));

        for (final net.neoforged.neoforge.items.IItemHandler handler : handlers) {
            assertTrue(handler.insertItem(0, new ItemStack(Items.DIAMOND, 1), false)
                    .getCount() == 1, "insert must be rejected by detached host");
            assertTrue(handler.extractItem(0, 1, false).isEmpty(),
                    "extract must yield empty on detached host");
            assertTrue(handler.getStackInSlot(0).isEmpty(),
                    "detached host must not expose the stored stack");
        }

        final net.neoforged.neoforge.items.IItemHandler nullHandler = runtime.itemHandler(null);
        assertTrue(nullHandler.insertItem(0, new ItemStack(Items.DIAMOND, 1), false)
                .getCount() == 1, "null-side insert must be rejected");
        assertTrue(nullHandler.extractItem(0, 1, false).isEmpty(),
                "null-side extract must be empty");
        assertTrue(nullHandler.getStackInSlot(0).isEmpty(),
                "null-side read must be empty");

        assertEquals(1, runtime.getItem(0).getCount(),
                "physical runtime inventory must be unchanged");

        for (final AttachmentSide side : AttachmentSide.values()) {
            final boolean expected = side == AttachmentSide.UP;
            assertEquals(expected, host.canInstallAttachment(side),
                    "attachment side " + side + " permission mismatch");
        }
    }
}
