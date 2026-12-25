// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S2 acceptance: machines are real side-attachment hosts and their handlers execute the
 * resource-level cover policies.
 *
 * <p>Machine-level assertions use only API that already existed before this slice (installCover /
 * itemHandler / fluidHandler / nativeEnergyHandler / saveAdditional / loadAdditional), so they are
 * genuinely red on the pre-slice implementation. The item payload is seeded directly into the
 * machine's output range and observed through extraction, because the crusher's *admission* only
 * maps a subset of vanilla stacks and would otherwise mask the cover predicate.</p>
 */
class MachineAttachmentHostTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(3, 64, 5);
    private static final ItemStack PAYLOAD = new ItemStack(Items.GOLD_INGOT);

    private static MachineBlockEntity machine() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        return new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
    }

    /** Seeds the output range so extraction can be observed without the admission predicate. */
    private static void seedOutput(MachineBlockEntity entity) {
        entity.basicProcessing().inventory().setStackInSlot(
            BasicProcessingInventory.OUTPUT_START, PAYLOAD.copy());
    }

    /** Whitelist that admits exactly the given stack's item. */
    private static SideAttachment whitelistOf(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return Gt6Attachments.ITEM_FILTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment(),
            AttachmentInteraction.configure(
                new NamespacedId(key.getNamespace(), key.getPath()), 0, 0, false)
        ).attachment();
    }

    /** Blacklist that admits everything except the given stack's item. */
    private static SideAttachment blacklistOf(ItemStack stack) {
        return Gt6Attachments.ITEM_FILTER.interact(
            AttachmentSide.NORTH,
            whitelistOf(stack),
            AttachmentInteraction.use(0, 0, false)
        ).attachment();
    }

    /** A configured, connection-blocking shutter (one use toggles it away from NORMAL). */
    private static SideAttachment blockingShutter() {
        return Gt6Attachments.SHUTTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0, 0, false)
        ).attachment();
    }

    private static final class RecordingItemHandler implements IItemHandler {
        private final List<ItemStack> inserted = new ArrayList<>();

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            inserted.add(stack);
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    }

    @Test
    void policyGatedItemHandlerAppliesTheResourcePredicateBeforeTheDelegate() {
        SideAttachmentComponent component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        component.install(AttachmentSide.NORTH, whitelistOf(new ItemStack(Items.IRON_INGOT)));
        RecordingItemHandler delegate = new RecordingItemHandler();
        PolicyGatedItemHandler gated = new PolicyGatedItemHandler(
            delegate, component, AttachmentSide.NORTH);

        assertEquals(1, gated.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).getCount(),
            "a non-whitelisted stack must be rejected");
        assertTrue(delegate.inserted.isEmpty(),
            "the resource-level predicate must reject the stack before the delegate is consulted");

        assertTrue(gated.insertItem(0, new ItemStack(Items.IRON_INGOT), false).isEmpty(),
            "a whitelisted stack must pass the predicate");
        assertEquals(1, delegate.inserted.size(),
            "the whitelisted stack must reach the delegate");
    }

    @Test
    void itemFilterBlocksExtractionOfTheBlacklistedStackOnARealMachine() {
        MachineBlockEntity baseline = machine();
        seedOutput(baseline);
        assertEquals(1, baseline.itemHandler(Direction.DOWN).extractItem(0, 1, false).getCount(),
            "fixture baseline: without a cover the machine hands the seeded stack out");

        MachineBlockEntity entity = machine();
        seedOutput(entity);
        entity.installCover(Direction.DOWN, blacklistOf(PAYLOAD));
        var handler = entity.itemHandler(Direction.DOWN);
        assertNotNull(handler, "a blacklist cover still admits the coarse gate");
        assertEquals(0, handler.extractItem(0, 1, false).getCount(),
            "the machine handler must consult the cover's resource-level predicate");
    }

    @Test
    void configuredCoverSurvivesSaveReloadAndIsNotCollapsedToEmptyState() {
        MachineBlockEntity original = machine();
        seedOutput(original);
        SideAttachment installed = blacklistOf(PAYLOAD);
        original.installCover(Direction.DOWN, installed);
        CompoundTag tag = new CompoundTag();
        original.saveAdditional(tag, REGISTRIES);

        MachineBlockEntity restored = machine();
        seedOutput(restored);
        restored.loadAdditional(tag, REGISTRIES);

        var restoredCover = restored.attachments().attachment(AttachmentSide.DOWN).orElseThrow();
        assertEquals(installed.configuration(), restoredCover.configuration(),
            "the cover configuration must round-trip through the versioned codec");
        assertEquals(installed.state(), restoredCover.state());

        var handler = restored.itemHandler(Direction.DOWN);
        assertNotNull(handler, "the restored cover must still pass the coarse gate");
        assertEquals(0, handler.extractItem(0, 1, false).getCount(),
            "the blacklist must survive save/reload; the old side+id payload collapsed the cover "
                + "to an empty-state attachment, which gates the face differently");
    }

    @Test
    void connectionBlockingCoverGatesEnergyEvenWhenBasicProcessingIsPresent() {
        MachineBlockEntity entity = machine();
        assertNotNull(entity.basicProcessing(), "the fixture must be a basic-processing machine");
        assertNotNull(entity.nativeEnergyHandler(entity.facing().getOpposite()),
            "baseline: this machine accepts energy on its source rear");
        entity.installCover(entity.facing().getOpposite(), blockingShutter());
        assertNull(entity.nativeEnergyHandler(entity.facing().getOpposite()),
            "the cover policy must be evaluated before the basicProcessing early return");
    }

    @Test
    void handlersRemainTheRawViewsWhileNoCoverIsInstalled() {
        MachineBlockEntity entity = machine();
        assertSame(entity.basicProcessing().inventory().inputView(), entity.itemHandler(Direction.UP));
        assertSame(entity.basicProcessing().inventory().outputView(), entity.itemHandler(Direction.DOWN));
        assertSame(entity.basicProcessing().fluids().inputView(), entity.fluidHandler(Direction.UP));
        assertSame(entity.basicProcessing().fluids().outputView(), entity.fluidHandler(Direction.DOWN));
    }
    @Test
    void dryerFluidFacesUseSourceRelativeInletsTopOutletAndCoverGate() {
        for (int id = 20311; id <= 20314; id++) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(id).getFirst();
                var entity = new MachineBlockEntity(BlockEntityType.FURNACE, POS,
                    Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing), entry);
                var fluids = entity.basicProcessing().fluids();
                assertSame(fluids.inputView(), entity.fluidHandler(null));
                assertSame(fluids.inputView(), entity.fluidHandler(facing.getOpposite()));
                assertSame(fluids.inputView(), entity.fluidHandler(facing.getClockWise()));
                assertSame(fluids.outputView(), entity.fluidHandler(Direction.UP));
                assertNull(entity.fluidHandler(Direction.DOWN));
                assertNull(entity.fluidHandler(facing));
                assertNull(entity.fluidHandler(facing.getCounterClockWise()));
                entity.installCover(Direction.UP, blockingShutter());
                assertNull(entity.fluidHandler(Direction.UP));
                entity.removeCover(Direction.UP);
                assertSame(fluids.outputView(), entity.fluidHandler(Direction.UP));
            }
        }
    }
}