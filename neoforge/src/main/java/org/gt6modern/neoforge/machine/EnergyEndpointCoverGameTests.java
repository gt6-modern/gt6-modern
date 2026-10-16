// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyEndpointCoverGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final ResourceLocation BATTERY =
        ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation CHARGER =
        ResourceLocation.parse("gt6modern:machine/crystal_charger/101301015");
    private static final ResourceLocation CONVERTER =
        ResourceLocation.parse("gt6modern:machine/energy_converter/10040");
    private static final ResourceLocation PASSIVE =
        ResourceLocation.parse("gt6modern:machine/battery_box/14500");

    private static final BlockPos HOST = new BlockPos(3, 1, 3);
    private static final BlockPos SECOND = new BlockPos(3, 1, 2);
    private static final BlockPos THIRD = new BlockPos(3, 1, 4);
    private static final long BATTERY_CAPACITY = 32000L;

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void hostRequirementsMatchEndpointFamilies(GameTestHelper helper) {
        place(helper, HOST, BATTERY);
        place(helper, SECOND, CHARGER);
        place(helper, THIRD, CONVERTER);

        BlockEntity battery = helper.getBlockEntity(HOST);
        BlockEntity charger = helper.getBlockEntity(SECOND);
        BlockEntity converter = helper.getBlockEntity(THIRD);

        requireHost(battery).assertRequirements(helper, true, "battery box");
        requireHost(charger).assertRequirements(helper, true, "crystal charger");
        requireHost(converter).assertRequirements(helper, false, "energy converter");

        BlockPos passivePos = new BlockPos(1, 1, 1);
        place(helper, passivePos, PASSIVE);
        BlockEntity passive = helper.getBlockEntity(passivePos);
        helper.assertTrue(!(passive instanceof SideAttachmentHost),
            "passive 14500 cell must not be a SideAttachmentHost");
        helper.succeed();
    }

    private static HostChecks requireHost(BlockEntity blockEntity) {
        if (!(blockEntity instanceof SideAttachmentHost host)) {
            throw new AssertionError("expected a SideAttachmentHost, got " + blockEntity);
        }
        return new HostChecks(host);
    }

    private record HostChecks(SideAttachmentHost host) {
        void assertRequirements(GameTestHelper helper, boolean supportsItem, String label) {
            helper.assertTrue(host.supportsAttachment(AttachmentHostRequirement.ITEM) == supportsItem,
                label + " ITEM requirement mismatch");
            helper.assertTrue(host.supportsAttachment(AttachmentHostRequirement.ANY_TICKING),
                label + " must support ANY_TICKING");
            helper.assertTrue(host.supportsAttachment(AttachmentHostRequirement.RUNNING_STATE),
                label + " must support RUNNING_STATE");
            helper.assertTrue(!host.supportsAttachment(AttachmentHostRequirement.FLUID),
                label + " must not support FLUID");
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void itemFilterLifecycleThroughBatteryBoxBlock(GameTestHelper helper) {
        place(helper, HOST, BATTERY);
        var battery = (BatteryBoxBlockEntity) helper.getBlockEntity(HOST);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = battery.getBlockPos();

        for (Direction candidate : Direction.values()) {
            IItemHandler raw = battery.itemHandler(candidate);
            helper.assertTrue(raw != null, "no raw inventory on " + candidate);
        }
        helper.assertTrue(battery.itemHandler(null) != null, "null-direction raw bypass missing");

        ItemStack coverStack = new ItemStack(Gt6Items.ITEM_FILTER_COVER.get());
        ItemInteractionResult installed = useItemOn(helper, absolute, Direction.UP, player, coverStack);
        helper.assertTrue(installed.consumesAction(), "item filter cover was not installed");
        helper.assertTrue(coverStack.isEmpty(), "cover stack not consumed after install");

        SideAttachmentComponent component = battery.attachments();
        AttachmentSide up = AttachmentDirections.attachmentSide(Direction.UP);
        helper.assertTrue(component.attachment(up).isPresent(), "cover not present after install");

        useItemOn(helper, absolute, Direction.UP, player, new ItemStack(Items.IRON_INGOT));

        IItemHandler insert = battery.itemHandler(Direction.UP);
        helper.assertTrue(insert != null, "no UP item handler");

        ItemStack charged = chargedBattery(0L);

        // Denied: battery is denied by whitelisted iron filter.
        helper.assertTrue(insert.insertItem(0, charged.copy(), true).getCount() == 1,
            "denied battery insert simulation must return remainder 1");
        helper.assertTrue(insert.insertItem(0, charged.copy(), false).getCount() == 1,
            "denied battery insert execute must return remainder 1");
        helper.assertTrue(battery.itemHandler(null).getStackInSlot(0).isEmpty(),
            "denied battery insert mutated slot 0");

        // Reconfigure the filter to the same real battery identity used by the fixture;
        // the battery becomes allowed.
        useItemOn(helper, absolute, Direction.UP, player, charged.copy());
        helper.assertTrue(insert.insertItem(1, charged.copy(), true).isEmpty(),
            "allowed battery insert simulation must empty remainder");
        helper.assertTrue(battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "allowed battery insert simulation mutated slot 1");
        insert.insertItem(1, charged.copy(), false);
        helper.assertTrue(!battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "allowed battery insert execute did not land in slot 1");
        helper.assertTrue(insert.extractItem(1, 1, true).getCount() == 1,
            "simulate extraction must return the battery");
        helper.assertTrue(!battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "simulate extraction mutated slot 1");
        helper.assertTrue(insert.extractItem(1, 1, false).getCount() == 1,
            "execute extraction must return the battery");
        helper.assertTrue(battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "execute extraction did not empty slot 1");

        // Seed raw battery again via null bypass, then reconfigure to iron.
        battery.itemHandler(null).insertItem(1, charged.copy(), false);
        helper.assertTrue(!battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "raw seed of battery failed");
        useItemOn(helper, absolute, Direction.UP, player, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(insert.extractItem(1, 1, true).isEmpty(),
            "denied simulate extraction must return empty");
        helper.assertTrue(insert.extractItem(1, 1, false).isEmpty(),
            "denied execute extraction must return empty");
        helper.assertTrue(!battery.itemHandler(null).getStackInSlot(1).isEmpty(),
            "denied extraction modified slot 1");

        // Shift-remove cover through the block; returns to player inventory.
        player.setShiftKeyDown(true);
        useWithoutItem(helper, absolute, Direction.UP, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(component.attachment(up).isEmpty(),
            "cover still present after shift removal");
        helper.assertTrue(countInInventory(player, Gt6Items.ITEM_FILTER_COVER.get()) == 1,
            "removed item filter cover missing from player inventory");
        helper.assertTrue(battery.itemHandler(Direction.UP).extractItem(1, 1, true).getCount() == 1,
            "extraction must be restored after cover removal");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void persistenceAndLegacyMigrationOnBothHosts(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();

        persistRoundTrip(helper, registries, BATTERY);
        persistRoundTrip(helper, registries, CONVERTER);

        legacyConfiguredPayload(helper, BATTERY);
        legacySideIdDefaults(helper, BATTERY);
        legacyMalformedPayloadsKeepBaseline(helper, BATTERY);
        legacyDuplicateSidesKeepBaseline(helper, BATTERY);
        legacyEmptyListClears(helper, BATTERY);
        helper.succeed();
    }

    private void persistRoundTrip(GameTestHelper helper, HolderLookup.Provider registries,
                                  ResourceLocation blockKey) {
        CoveredEnergyBlockEntity host = newInstance(blockKey);
        SideAttachmentComponent component = host.attachments();
        component.install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal", "7"))
            .withConfiguration(org.gt6modern.core.attachment.AttachmentFields.of("strong", "1")));
        component.install(AttachmentSide.SOUTH, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        component.refreshHostState(s -> 0);
        CompoundTag expectedPersistent = component.savePersistent();
        boolean expectedStopped = component.hostState().stopped();

        CompoundTag saved = host.saveWithoutMetadata(registries);

        CoveredEnergyBlockEntity fresh = newInstance(blockKey);
        fresh.loadWithComponents(saved, registries);
        helper.assertTrue(fresh.attachments().savePersistent().equals(expectedPersistent),
            "persistent payload mismatch across save/load for " + blockKey);
        helper.assertTrue(fresh.attachments().hostState().stopped() == expectedStopped,
            "host state lost across save/load for " + blockKey);

        CompoundTag update = fresh.getUpdateTag(registries);
        helper.assertTrue(!update.contains("gt6modern_battery_box"),
            "update tag leaked energy instance payload");
        helper.assertTrue(!update.contains("gt6modern_energy_converter"),
            "update tag leaked converter instance payload");
        helper.assertTrue(update.contains("gt6modern_cover_visuals", Tag.TAG_COMPOUND),
            "update tag missing cover visuals envelope");

        CoveredEnergyBlockEntity client = newInstance(blockKey);
        client.handleUpdateTag(update, registries);
        helper.assertTrue(
            client.attachments().visibleVisuals(true).equals(fresh.attachments().currentVisuals()),
            "client visible visuals diverged for " + blockKey);
    }

    private CoveredEnergyBlockEntity newInstance(ResourceLocation blockKey) {
        Block block = Gt6Blocks.machineBlocks().get(blockKey).get();
        var state = block.defaultBlockState();
        if (blockKey.equals(CONVERTER)) {
            return new EnergyConverterBlockEntity(BlockPos.ZERO, state);
        }
        return new BatteryBoxBlockEntity(BlockPos.ZERO, state);
    }

    private void legacyConfiguredPayload(GameTestHelper helper, ResourceLocation blockKey) {
        CoveredEnergyBlockEntity source = newInstance(blockKey);
        SideAttachmentComponent sourceComponent = source.attachments();
        sourceComponent.install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal", "7"))
            .withConfiguration(org.gt6modern.core.attachment.AttachmentFields.of("strong", "1")));
        sourceComponent.install(AttachmentSide.SOUTH, Gt6Attachments.SHUTTER.defaultAttachment());
        CompoundTag coverPayload = sourceComponent.savePersistent();

        CompoundTag machine = new CompoundTag();
        machine.put("covers", coverPayload);

        CoveredEnergyBlockEntity target = newInstance(blockKey);
        target.loadLegacyCovers(machine);
        helper.assertTrue(target.attachments().attachment(AttachmentSide.NORTH).isPresent()
                && target.attachments().attachment(AttachmentSide.SOUTH).isPresent(),
            "configured legacy compound payload was not migrated");
        helper.assertTrue(target.attachments().attachment(AttachmentSide.NORTH).orElseThrow()
                .equals(sourceComponent.attachment(AttachmentSide.NORTH).orElseThrow()),
            "configured legacy payload lost cover configuration");
    }

    private void legacySideIdDefaults(GameTestHelper helper, ResourceLocation blockKey) {
        CoveredEnergyBlockEntity host = newInstance(blockKey);
        host.attachments().install(AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment());

        ListTag list = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("side", AttachmentSide.SOUTH.serializedName());
        entry.putString("id", Gt6Attachments.SHUTTER.id().toString());
        list.add(entry);
        CompoundTag machine = new CompoundTag();
        machine.put("covers", list);

        host.loadLegacyCovers(machine);
        helper.assertTrue(host.attachments().attachment(AttachmentSide.SOUTH).isPresent(),
            "legacy side+id list was not migrated");
        helper.assertTrue(host.attachments().attachment(AttachmentSide.SOUTH).orElseThrow()
                .equals(Gt6Attachments.SHUTTER.defaultAttachment()),
            "legacy side+id migration did not use registry default attachment");
        helper.assertTrue(host.attachments().attachment(AttachmentSide.NORTH).isEmpty(),
            "legacy side+id migration kept the previous attachment set");
    }

    private void legacyMalformedPayloadsKeepBaseline(GameTestHelper helper,
                                                     ResourceLocation blockKey) {
        CoveredEnergyBlockEntity host = newInstance(blockKey);
        SideAttachment baseline = Gt6Attachments.ITEM_FILTER.defaultAttachment();
        host.attachments().install(AttachmentSide.NORTH, baseline);

        var unknown = new CompoundTag();
        var unknownEnvelope = new CompoundTag();
        unknownEnvelope.putInt("schema_version", 999);
        unknownEnvelope.putString("machine_id", "gt6modern:unknown");
        unknownEnvelope.put("covers", host.attachments().savePersistent());
        unknown.put("gt6modern_energy_covers", unknownEnvelope);
        host.loadWithComponents(unknown, helper.getLevel().registryAccess());
        assertBaseline(helper, host, baseline, "unknown schema");

        var wrongId = new CompoundTag();
        var wrongEnvelope = new CompoundTag();
        wrongEnvelope.putInt("schema_version", 1);
        wrongEnvelope.putString("machine_id", "gt6modern:not_this_machine");
        wrongEnvelope.put("covers", host.attachments().savePersistent());
        wrongId.put("gt6modern_energy_covers", wrongEnvelope);
        host.loadWithComponents(wrongId, helper.getLevel().registryAccess());
        assertBaseline(helper, host, baseline, "wrong machine id");

        var wrongType = new CompoundTag();
        wrongType.putString("gt6modern_energy_covers", "not-a-compound");
        host.loadWithComponents(wrongType, helper.getLevel().registryAccess());
        assertBaseline(helper, host, baseline, "wrong envelope type");
    }

    private void legacyDuplicateSidesKeepBaseline(GameTestHelper helper,
                                                  ResourceLocation blockKey) {
        CoveredEnergyBlockEntity host = newInstance(blockKey);
        SideAttachment baseline = Gt6Attachments.SHUTTER.defaultAttachment();
        host.attachments().install(AttachmentSide.NORTH, baseline);

        ListTag list = new ListTag();
        for (int i = 0; i < 2; i++) {
            CompoundTag entry = new CompoundTag();
            entry.putString("side", AttachmentSide.SOUTH.serializedName());
            entry.putString("id", Gt6Attachments.ITEM_FILTER.id().toString());
            list.add(entry);
        }
        CompoundTag machine = new CompoundTag();
        machine.put("covers", list);

        host.loadLegacyCovers(machine);
        assertBaseline(helper, host, baseline, "duplicate legacy side");
    }

    private void legacyEmptyListClears(GameTestHelper helper, ResourceLocation blockKey) {
        CoveredEnergyBlockEntity host = newInstance(blockKey);
        host.attachments().install(AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment());

        CompoundTag machine = new CompoundTag();
        machine.put("covers", new ListTag());
        host.loadLegacyCovers(machine);
        for (AttachmentSide side : AttachmentSide.values()) {
            helper.assertTrue(host.attachments().attachment(side).isEmpty(),
                "empty legacy list must clear attachments, still present on " + side);
        }
    }

    private static void assertBaseline(GameTestHelper helper, CoveredEnergyBlockEntity host,
                                       SideAttachment baseline, String label) {
        helper.assertTrue(host.attachments().attachment(AttachmentSide.NORTH).isPresent(),
            label + ": baseline attachment was lost");
        helper.assertTrue(host.attachments().attachment(AttachmentSide.NORTH).orElseThrow()
                .equals(baseline), label + ": baseline attachment payload changed");
        for (AttachmentSide side : AttachmentSide.values()) {
            if (side == AttachmentSide.NORTH) continue;
            helper.assertTrue(host.attachments().attachment(side).isEmpty(),
                label + ": unexpected attachment on " + side);
        }
    }

    private static void place(GameTestHelper helper, BlockPos pos, ResourceLocation key) {
        Block block = Gt6Blocks.machineBlocks().get(key).get();
        helper.setBlock(pos, block.defaultBlockState());
    }

    private static ItemStack chargedBattery(long stored) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
            new BatteryItemEnergy(stored, BATTERY_CAPACITY));
        return stack;
    }

    private static int countInInventory(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (candidate.is(item)) {
                total += candidate.getCount();
            }
        }
        return total;
    }

    private static ItemInteractionResult useItemOn(
        GameTestHelper helper,
        BlockPos absolute,
        Direction face,
        Player player,
        ItemStack stack
    ) {
        var level = helper.getLevel();
        BlockHitResult hit = new BlockHitResult(
            Vec3.atCenterOf(absolute).add(
                face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D),
            face,
            absolute,
            false
        );
        Block block = level.getBlockState(absolute).getBlock();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return ((BatteryBoxBlock) block).useItemOn(stack, level.getBlockState(absolute),
            level, absolute, player, InteractionHand.MAIN_HAND, hit);
    }

    private static net.minecraft.world.InteractionResult useWithoutItem(
        GameTestHelper helper,
        BlockPos absolute,
        Direction face,
        Player player
    ) {
        var level = helper.getLevel();
        BlockHitResult hit = new BlockHitResult(
            Vec3.atCenterOf(absolute).add(
                face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D),
            face,
            absolute,
            false
        );
        Block block = level.getBlockState(absolute).getBlock();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return ((BatteryBoxBlock) block).useWithoutItem(level.getBlockState(absolute),
            level, absolute, player, hit);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void craftingOldRecordAndChargedBatterySurviveTwoFreshEnergyOwners(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var original = (BatteryBoxBlockEntity) newInstance(BATTERY);
        var battery = chargedBattery(1234);
        helper.assertTrue(original.itemHandler(null).insertItem(1, battery.copy(), false).isEmpty(), "nonempty battery fixture");
        var crafting = new SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
        original.attachments().install(AttachmentSide.NORTH, crafting);
        original.attachments().install(AttachmentSide.SOUTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var expected = original.attachments().savePersistent();
        var saved = original.saveWithoutMetadata(registries);
        for (int generation = 0; generation < 2; generation++) {
            var fresh = (BatteryBoxBlockEntity) newInstance(BATTERY); fresh.loadWithComponents(saved, registries);
            helper.assertTrue(expected.equals(fresh.attachments().savePersistent()), "exact old crafting/other cover payload on fresh energy owner");
            helper.assertTrue(ItemStack.matches(battery, fresh.itemHandler(null).getStackInSlot(1)), "charged component-bearing battery preserved");
            saved = fresh.saveWithoutMetadata(registries);
        }
        helper.succeed();
    }
}

