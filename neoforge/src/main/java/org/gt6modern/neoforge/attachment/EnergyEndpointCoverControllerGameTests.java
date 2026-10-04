// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.CoveredEnergyBlockEntity;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * B00 PR370 review comment r4178605545 regression-only coverage: a Cover
 * Controller 1025 installed WITHOUT any Shutter on the UP face of the two
 * dedicated energy endpoints must not inhibit their normal operation, and must
 * never overwrite a manually persisted per-endpoint stopped flag. The controller
 * only feeds the cover host state; the manual {@code stopped} fields save/load
 * independently and require an explicit NBT resume.
 *
 * <p>Both cases are end-to-end: the controller is installed through
 * {@link SideAttachmentInteractions#behaviorForItem} on a real item stack and its
 * {@code defaultAttachment}, the UP redstone signal is produced by a real
 * {@link Blocks#REDSTONE_BLOCK} and observed through synchronous
 * {@code serverTick} so the production {@code refreshAttachmentHostState} path
 * runs.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyEndpointCoverControllerGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final ResourceLocation BATTERY_BOX_ID =
        ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation ENERGY_CONVERTER_ID =
        ResourceLocation.parse("gt6modern:machine/energy_converter/10040");
    private static final ResourceLocation EU_SINK_ID =
        ResourceLocation.parse("gt6modern:machine/battery_box/14000");
    private static final ResourceLocation EU_BATTERY_ID =
        ResourceLocation.parse("gt6modern:machine/battery_box/14010");

    private static final long BOX_BUFFER = 4096L;
    private static final long BOX_PACKET = 8L;
    private static final long CONVERTER_INTAKE = 32L;

    private static final String BOX_DATA = "gt6modern_battery_box";
    private static final String CONVERTER_DATA = "gt6modern_energy_converter";

    /** The endpoint pair under test, with their north-facing passive EU sinks. */
    private record Fixture(
        BatteryBoxBlockEntity box, PassiveBatteryBlockEntity boxSink, BlockPos boxRel,
        EnergyConverterBlockEntity converter, PassiveBatteryBlockEntity converterSink, BlockPos converterRel,
        Gt6EnergyHandler rear
    ) {
    }

    private static ItemStack controllerStack() {
        return new ItemStack(Gt6Items.COVER_CONTROLLER.get());
    }

    /**
     * Asserts that the specialized Cover Controller 1025 item, its catalog
     * standalone representation, the catalog legacy class/identity and the
     * registry all resolve to the same behavior.
     */
    private static void assertControllerMapping() {
        AttachmentCatalogEntry entry = Gt6Attachments.CATALOG
            .get(AttachmentId.gt6Modern("cover_controller"))
            .orElseThrow(() -> new GameTestAssertException("the controller has no catalog entry"));
        if (!entry.legacyClass().equals("CoverControllerCovers")) {
            throw new GameTestAssertException(
                "the controller catalog legacy class was " + entry.legacyClass());
        }
        if (entry.legacyIdentity().isEmpty()
            || !entry.legacyIdentity().get().equals("MultiItemTechnological:1025")) {
            throw new GameTestAssertException(
                "the controller catalog legacy identity was " + entry.legacyIdentity());
        }
        if (entry.itemId().isEmpty()
            || !entry.itemId().get().toString().equals(
                "gt6modern:standalone_multi_item_technological_1025")) {
            throw new GameTestAssertException(
                "the controller catalog item id was " + entry.itemId());
        }

        ResourceLocation standaloneId = ResourceLocation.parse(entry.itemId().get().toString());
        ItemStack standalone = new ItemStack(
            Gt6Items.catalogStandaloneItems().get(standaloneId).get());
        AttachmentBehavior fromStandalone = SideAttachmentInteractions.behaviorForItem(standalone);
        AttachmentBehavior fromControllerItem = SideAttachmentInteractions.behaviorForItem(controllerStack());
        if (fromStandalone != Gt6Attachments.COVER_CONTROLLER
            || fromControllerItem != Gt6Attachments.COVER_CONTROLLER) {
            throw new GameTestAssertException(
                "the controller item and catalog standalone must resolve to the specialized behavior");
        }
        if (!Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("cover_controller"))
            .equals(Gt6Attachments.COVER_CONTROLLER)) {
            throw new GameTestAssertException(
                "the registry must resolve the controller to the specialized behavior");
        }
    }

    /** Installs the Cover Controller 1025 on a host using the item-derived behavior. */
    private static void installController(CoveredEnergyBlockEntity host, AttachmentSide side) {
        AttachmentBehavior behavior = SideAttachmentInteractions.behaviorForItem(controllerStack());
        if (behavior == null) {
            throw new GameTestAssertException("the controller item had no behavior");
        }
        SideAttachment attachment = behavior.defaultAttachment();
        if (attachment == null) {
            throw new GameTestAssertException("the controller behavior had no default attachment");
        }
        host.attachments().install(side, attachment);
    }

    private static Fixture build(GameTestHelper helper) {
        BlockPos boxRel = new BlockPos(2, 1, 3);
        BlockPos converterRel = new BlockPos(4, 1, 3);

        helper.setBlock(boxRel, Gt6Blocks.machineBlocks().get(BATTERY_BOX_ID).get().defaultBlockState());
        helper.setBlock(converterRel, Gt6Blocks.machineBlocks().get(ENERGY_CONVERTER_ID).get().defaultBlockState());
        helper.setBlock(boxRel.north(), Gt6Blocks.machineBlocks().get(EU_SINK_ID).get().defaultBlockState());
        helper.setBlock(converterRel.north(), Gt6Blocks.machineBlocks().get(EU_SINK_ID).get().defaultBlockState());

        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxRel);
        PassiveBatteryBlockEntity boxSink = (PassiveBatteryBlockEntity) helper.getBlockEntity(boxRel.north());
        EnergyConverterBlockEntity converter = (EnergyConverterBlockEntity) helper.getBlockEntity(converterRel);
        PassiveBatteryBlockEntity converterSink = (PassiveBatteryBlockEntity) helper.getBlockEntity(converterRel.north());

        ItemStack battery = new ItemStack(Gt6Blocks.machineBlocks().get(EU_BATTERY_ID).get());
        ItemStack remainder = box.itemHandler(null).insertItem(0, battery, false);
        if (!remainder.isEmpty()) {
            throw new GameTestAssertException("the EU battery did not fit the box slot");
        }

        Gt6EnergyHandler rear = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(converterRel), Direction.SOUTH);
        if (rear == null) {
            throw new GameTestAssertException("the converter exposed no cached rear handler");
        }
        return new Fixture(box, boxSink, boxRel, converter, converterSink, converterRel, rear);
    }

    private static CompoundTag boxData(BatteryBoxBlockEntity box, GameTestHelper helper) {
        CompoundTag saved = box.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag root = saved.getCompound(BOX_DATA);
        if (root.isEmpty()) {
            throw new GameTestAssertException("the battery box saved payload was empty");
        }
        return root;
    }

    private static CompoundTag converterData(EnergyConverterBlockEntity converter, GameTestHelper helper) {
        CompoundTag saved = converter.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag root = saved.getCompound(CONVERTER_DATA);
        if (root.isEmpty()) {
            throw new GameTestAssertException("the converter saved payload was empty");
        }
        return root;
    }

    /** Seeds box buffer + stopped through the endpoint's own saved NBT compound. */
    private static void seedBox(GameTestHelper helper, BatteryBoxBlockEntity box, long energy, boolean stopped) {
        CompoundTag saved = box.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag root = saved.getCompound(BOX_DATA);
        root.putLong("energy", energy);
        root.putBoolean("stopped", stopped);
        box.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    /** Seeds converter buffer + stopped through the endpoint's own saved NBT compound. */
    private static void seedConverter(GameTestHelper helper, EnergyConverterBlockEntity converter,
                                      long storage, boolean stopped) {
        CompoundTag saved = converter.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag root = saved.getCompound(CONVERTER_DATA);
        root.putLong("storage", storage);
        root.putBoolean("stopped", stopped);
        converter.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    /**
     * Explicit manual resume: changes ONLY the stopped boolean in a freshly saved
     * payload and reloads it, retaining every other field and the cover envelope.
     */
    private static void resumeManually(GameTestHelper helper, BatteryBoxBlockEntity box,
                                       EnergyConverterBlockEntity converter) {
        CompoundTag boxSaved = box.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag boxRoot = boxSaved.getCompound(BOX_DATA);
        boxRoot.putBoolean("stopped", false);
        box.loadWithComponents(boxSaved, helper.getLevel().registryAccess());

        CompoundTag converterSaved = converter.saveWithFullMetadata(helper.getLevel().registryAccess());
        CompoundTag converterRoot = converterSaved.getCompound(CONVERTER_DATA);
        converterRoot.putBoolean("stopped", false);
        converter.loadWithComponents(converterSaved, helper.getLevel().registryAccess());
    }

    private static void tickBox(GameTestHelper helper, Fixture fixture) {
        BatteryBoxBlockEntity box = fixture.box();
        BatteryBoxBlockEntity.serverTick(
            helper.getLevel(), box.getBlockPos(), box.getBlockState(), box);
    }

    private static void tickConverter(GameTestHelper helper, Fixture fixture) {
        EnergyConverterBlockEntity converter = fixture.converter();
        EnergyConverterBlockEntity.serverTick(
            helper.getLevel(), converter.getBlockPos(), converter.getBlockState(), converter);
    }

    private static void setPowered(GameTestHelper helper, Fixture fixture, boolean powered) {
        if (powered) {
            helper.setBlock(fixture.boxRel().above(), Blocks.REDSTONE_BLOCK);
            helper.setBlock(fixture.converterRel().above(), Blocks.REDSTONE_BLOCK);
        } else {
            helper.setBlock(fixture.boxRel().above(), Blocks.AIR);
            helper.setBlock(fixture.converterRel().above(), Blocks.AIR);
        }
    }

    private static void assertManualFlags(GameTestHelper helper, Fixture fixture, boolean expected) {
        if (boxData(fixture.box(), helper).getBoolean("stopped") != expected) {
            throw new GameTestAssertException("the box manual stopped flag was not " + expected);
        }
        if (converterData(fixture.converter(), helper).getBoolean("stopped") != expected) {
            throw new GameTestAssertException("the converter manual stopped flag was not " + expected);
        }
    }

    /**
     * Drives the controller host state through the production refresh path by
     * ticking both endpoints synchronously, then asserts the reported host state.
     */
    private static void assertControllerHost(GameTestHelper helper, Fixture fixture, boolean powered) {
        tickBox(helper, fixture);
        tickConverter(helper, fixture);
        boolean expectedStopped = !powered;
        if (fixture.box().attachments().hostState().stopped() != expectedStopped) {
            throw new GameTestAssertException(
                "the box controller host state was " + !expectedStopped + " (powered=" + powered + ")");
        }
        if (fixture.converter().attachments().hostState().stopped() != expectedStopped) {
            throw new GameTestAssertException(
                "the converter controller host state was " + !expectedStopped + " (powered=" + powered + ")");
        }
    }

    /**
     * Drives the exact box/transformer normal-operation deltas once, asserting
     * both manual stopped flags are false before and after.
     */
    private static void assertNormalOperationOnce(GameTestHelper helper, Fixture fixture) {
        assertManualFlags(helper, fixture, false);

        long boxBefore = fixture.box().energyStored();
        long boxSinkBefore = fixture.boxSink().energyStored();
        long boxEmittedBefore = fixture.box().totalEmittedUnits();
        tickBox(helper, fixture);
        if (boxBefore - fixture.box().energyStored() != BOX_PACKET) {
            throw new GameTestAssertException(
                "the box deducted " + (boxBefore - fixture.box().energyStored()) + " instead of " + BOX_PACKET);
        }
        if (fixture.boxSink().energyStored() - boxSinkBefore != BOX_PACKET) {
            throw new GameTestAssertException(
                "the box emitted " + (fixture.boxSink().energyStored() - boxSinkBefore) + " instead of " + BOX_PACKET);
        }
        if (fixture.box().totalEmittedUnits() - boxEmittedBefore != BOX_PACKET) {
            throw new GameTestAssertException(
                "the box totalEmitted delta was " + (fixture.box().totalEmittedUnits() - boxEmittedBefore));
        }

        CompoundTag converterBefore = converterData(fixture.converter(), helper).copy();
        EnergyReception probe = fixture.rear().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, CONVERTER_INTAKE, 1), true);
        if (probe.acceptedPackets() != 1) {
            throw new GameTestAssertException("the converter rejected a simulated intake");
        }
        if (!converterData(fixture.converter(), helper).equals(converterBefore)) {
            throw new GameTestAssertException("a simulated intake mutated the converter payload");
        }
        EnergyReception exec = fixture.rear().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, CONVERTER_INTAKE, 1), false);
        if (exec.acceptedPackets() != 1) {
            throw new GameTestAssertException("the converter rejected a live intake");
        }
        if (fixture.converter().storageEnergy() != converterBefore.getLong("storage") + CONVERTER_INTAKE) {
            throw new GameTestAssertException(
                "the converter stored " + fixture.converter().storageEnergy() + " after a live intake");
        }

        long converterSinkBefore = fixture.converterSink().energyStored();
        long converterEmittedBefore = fixture.converter().totalEmittedUnits();
        tickConverter(helper, fixture);
        if (fixture.converterSink().energyStored() - converterSinkBefore != CONVERTER_INTAKE) {
            throw new GameTestAssertException(
                "the converter emitted " + (fixture.converterSink().energyStored() - converterSinkBefore)
                    + " instead of " + CONVERTER_INTAKE);
        }
        if (fixture.converter().totalEmittedUnits() - converterEmittedBefore != CONVERTER_INTAKE) {
            throw new GameTestAssertException(
                "the converter totalEmitted delta was "
                    + (fixture.converter().totalEmittedUnits() - converterEmittedBefore));
        }
        if (fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("the converter kept " + fixture.converter().storageEnergy());
        }

        assertManualFlags(helper, fixture, false);
    }

    private static void assertManualStoppedIntakeRejected(GameTestHelper helper, Fixture fixture) {
        CompoundTag before = converterData(fixture.converter(), helper).copy();
        EnergyReception probe = fixture.rear().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, CONVERTER_INTAKE, 1), true);
        if (probe.acceptedPackets() != 0) {
            throw new GameTestAssertException("a stopped converter accepted a simulated intake");
        }
        if (!converterData(fixture.converter(), helper).equals(before)) {
            throw new GameTestAssertException("a stopped simulated intake mutated the converter payload");
        }
        EnergyReception exec = fixture.rear().receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, CONVERTER_INTAKE, 1), false);
        if (exec.acceptedPackets() != 0) {
            throw new GameTestAssertException("a stopped converter accepted a live intake");
        }
        if (!converterData(fixture.converter(), helper).equals(before)) {
            throw new GameTestAssertException("a stopped live intake mutated the converter payload");
        }
    }

    // -------------------------------------------------------------------------
    // Case 1: controller WITHOUT a shutter does not inhibit normal operation.
    // -------------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void controllerWithoutShutterDoesNotInhibitNormalOperation(GameTestHelper helper) {
        assertControllerMapping();

        Fixture fixture = build(helper);
        seedBox(helper, fixture.box(), BOX_BUFFER, false);
        seedConverter(helper, fixture.converter(), 0L, false);

        installController(fixture.box(), AttachmentSide.UP);
        installController(fixture.converter(), AttachmentSide.UP);

        // Unpowered controller: host state stops covers but no shutter exists, so
        // normal operation continues exactly and manual flags stay false.
        assertControllerHost(helper, fixture, false);
        assertManualFlags(helper, fixture, false);
        assertNormalOperationOnce(helper, fixture);

        // Powered by a real redstone block: refresh the host state first, then run.
        setPowered(helper, fixture, true);
        assertControllerHost(helper, fixture, true);
        assertManualFlags(helper, fixture, false);
        assertNormalOperationOnce(helper, fixture);

        // Depower again: host state stops covers, manual flags remain false.
        setPowered(helper, fixture, false);
        assertControllerHost(helper, fixture, false);
        assertManualFlags(helper, fixture, false);
        assertNormalOperationOnce(helper, fixture);

        // Remove the controller: host state returns to running, operation continues.
        fixture.box().attachments().remove(AttachmentSide.UP);
        fixture.converter().attachments().remove(AttachmentSide.UP);
        assertManualFlags(helper, fixture, false);
        tickBox(helper, fixture);
        tickConverter(helper, fixture);
        if (fixture.box().attachments().hostState().stopped()
            || fixture.converter().attachments().hostState().stopped()) {
            throw new GameTestAssertException("removing the controller left a host stopped");
        }
        assertManualFlags(helper, fixture, false);
        assertNormalOperationOnce(helper, fixture);

        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Case 2: manually stopped endpoints keep their persisted flags.
    // -------------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void manualStoppedFlagsSurviveControllerSignalsAndRemoval(GameTestHelper helper) {
        assertControllerMapping();

        Fixture fixture = build(helper);
        seedBox(helper, fixture.box(), BOX_BUFFER, true);
        seedConverter(helper, fixture.converter(), CONVERTER_INTAKE, true);

        installController(fixture.box(), AttachmentSide.UP);
        installController(fixture.converter(), AttachmentSide.UP);

        // Unpowered: manual flags true. assertControllerHost ticks both endpoints,
        // so the transformer emits its preloaded 32EU into the sink this first tick,
        // while the manually stopped box never emits.
        assertControllerHost(helper, fixture, false);
        assertManualFlags(helper, fixture, true);
        if (fixture.boxSink().energyStored() != 0) {
            throw new GameTestAssertException(
                "a manually stopped box emitted " + fixture.boxSink().energyStored());
        }
        if (fixture.box().totalEmittedUnits() != 0) {
            throw new GameTestAssertException(
                "a manually stopped box reported totalEmitted " + fixture.box().totalEmittedUnits());
        }
        if (fixture.box().energyStored() != BOX_BUFFER) {
            throw new GameTestAssertException(
                "a manually stopped box changed its buffer to " + fixture.box().energyStored());
        }
        if (fixture.converterSink().energyStored() != CONVERTER_INTAKE) {
            throw new GameTestAssertException(
                "the stopped converter sink held " + fixture.converterSink().energyStored());
        }
        if (fixture.converter().totalEmittedUnits() != CONVERTER_INTAKE) {
            throw new GameTestAssertException(
                "the stopped converter reported totalEmitted " + fixture.converter().totalEmittedUnits());
        }
        if (fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("the stopped converter kept " + fixture.converter().storageEnergy());
        }
        assertManualStoppedIntakeRejected(helper, fixture);

        // Power: host state runs, manual flags stay true, absolute values unchanged.
        setPowered(helper, fixture, true);
        assertControllerHost(helper, fixture, true);
        assertManualFlags(helper, fixture, true);
        if (fixture.boxSink().energyStored() != 0
            || fixture.box().totalEmittedUnits() != 0
            || fixture.box().energyStored() != BOX_BUFFER) {
            throw new GameTestAssertException("the stopped box changed while powered");
        }
        if (fixture.converterSink().energyStored() != CONVERTER_INTAKE
            || fixture.converter().totalEmittedUnits() != CONVERTER_INTAKE
            || fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("the stopped converter changed while powered");
        }
        assertManualStoppedIntakeRejected(helper, fixture);

        // Depower: manual flags stay true, absolute values unchanged.
        setPowered(helper, fixture, false);
        assertControllerHost(helper, fixture, false);
        assertManualFlags(helper, fixture, true);
        if (fixture.boxSink().energyStored() != 0
            || fixture.box().totalEmittedUnits() != 0
            || fixture.box().energyStored() != BOX_BUFFER) {
            throw new GameTestAssertException("the stopped box changed after depowering");
        }
        if (fixture.converterSink().energyStored() != CONVERTER_INTAKE
            || fixture.converter().totalEmittedUnits() != CONVERTER_INTAKE
            || fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("the stopped converter changed after depowering");
        }
        assertManualStoppedIntakeRejected(helper, fixture);

        // Remove the controller: manual flags must not be overwritten, immediately
        // and after a tick. Host state returns to running but the manual stop holds.
        fixture.box().attachments().remove(AttachmentSide.UP);
        fixture.converter().attachments().remove(AttachmentSide.UP);
        assertManualFlags(helper, fixture, true);
        tickBox(helper, fixture);
        tickConverter(helper, fixture);
        if (fixture.box().attachments().hostState().stopped()
            || fixture.converter().attachments().hostState().stopped()) {
            throw new GameTestAssertException("the controller-less host still reported a stopped cover state");
        }
        assertManualFlags(helper, fixture, true);
        if (fixture.boxSink().energyStored() != 0
            || fixture.box().totalEmittedUnits() != 0
            || fixture.box().energyStored() != BOX_BUFFER) {
            throw new GameTestAssertException("the stopped box emitted after controller removal");
        }
        if (fixture.converterSink().energyStored() != CONVERTER_INTAKE
            || fixture.converter().totalEmittedUnits() != CONVERTER_INTAKE
            || fixture.converter().storageEnergy() != 0) {
            throw new GameTestAssertException("the stopped converter changed after controller removal");
        }
        assertManualStoppedIntakeRejected(helper, fixture);

        // Only an explicit endpoint stopped=false round-trip resumes operation.
        resumeManually(helper, fixture.box(), fixture.converter());
        assertManualFlags(helper, fixture, false);
        assertNormalOperationOnce(helper, fixture);

        helper.succeed();
    }
}
