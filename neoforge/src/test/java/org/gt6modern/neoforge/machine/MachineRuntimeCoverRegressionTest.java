// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

/**
 * PR370 narrow regression: resource-level cover gating against the real runtimes of the
 * burning box, boiler, bedrock drill and a formed multiblock storage controller, plus the
 * coarse shutter / raw-identity behavior of their uncovered faces.
 */
class MachineRuntimeCoverRegressionTest {

    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(3, 64, 5);
    private static final Direction FRONT = Direction.NORTH;

    // ---- fixtures -------------------------------------------------------

    private static MachineBlockEntity machineOfLegacyId(int legacyId) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
        return new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
    }

    /** 1102: solid burning box, item-capable only. */
    private static MachineBlockEntity burningBox() {
        return machineOfLegacyId(1102);
    }

    /** 1202: steam boiler, fluid-capable only. */
    private static MachineBlockEntity boiler() {
        return machineOfLegacyId(1202);
    }

    /** 17999: the bedrock drill carries its own item and fluid runtimes. */
    private static MachineBlockEntity drill() {
        return machineOfLegacyId(17999);
    }

    /** A formed multiblock storage controller exposing the shared hatch inventory. */
    private static MachineBlockEntity formedController() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().ofFamily(
            org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_STORAGE).stream().findFirst()
            .orElseThrow();
        MachineBlockEntity be = new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
        be.attachMultiblockControllerForTest(StarterMultiblockStructures.cokeOven());
        be.recheckMultiblock(perfect());
        return be;
    }

    private static MultiblockFormationCheck.Probe perfect() {
        return (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.AIR
            ? MultiblockFormationResult.Material.AIR
            : MultiblockFormationResult.Material.MATCHING_PART;
    }

    // ---- cover helpers --------------------------------------------------

    private static SideAttachment itemWhitelistOf(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return Gt6Attachments.ITEM_FILTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment(),
            AttachmentInteraction.configure(
                new NamespacedId(key.getNamespace(), key.getPath()), 0, 0, false)
        ).attachment();
    }

    private static SideAttachment fluidWhitelistOf(FluidStack stack) {
        var key = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return Gt6Attachments.FLUID_FILTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.FLUID_FILTER.defaultAttachment(),
            AttachmentInteraction.configure(
                new NamespacedId(key.getNamespace(), key.getPath()), 0, 0, false)
        ).attachment();
    }

    private static SideAttachment blockingShutter() {
        return Gt6Attachments.SHUTTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0, 0, false)
        ).attachment();
    }

    // ---- 1) item routes against the real runtimes -----------------------

    @Test
    void burningBoxItemResourceGatingRejectsThenAllowsCoal() {
        MachineBlockEntity entity = burningBox();
        // cover admits only iron, so valid coal is denied at the resource level.
        entity.installCover(Direction.UP, itemWhitelistOf(new ItemStack(Items.IRON_INGOT)));
        var handler = entity.itemHandler(Direction.UP);
        assertNotNull(handler, "a configured whitelist must still pass the coarse gate");

        ItemStack denied = handler.insertItem(0, new ItemStack(Items.COAL, 4), false);
        assertEquals(4, denied.getCount(), "coal must be denied while only iron is whitelisted");
        assertEquals(0, entity.itemHandler(null).getStackInSlot(0).getCount(),
            "a denied insert must leave the burning box inventory unchanged");

        // replace the cover with one that admits coal and prove the real transfer.
        entity.removeCover(Direction.UP);
        entity.installCover(Direction.UP, itemWhitelistOf(new ItemStack(Items.COAL)));
        ItemStack accepted = entity.itemHandler(Direction.UP)
            .insertItem(0, new ItemStack(Items.COAL, 4), false);
        assertTrue(accepted.isEmpty(), "whitelisted coal must now be accepted");
        assertEquals(4, entity.itemHandler(null).getStackInSlot(0).getCount(),
            "the accepted coal must genuinely reach the burning box inventory");

        ItemStack simulated = entity.itemHandler(Direction.UP)
            .insertItem(0, new ItemStack(Items.COAL, 2), true);
        assertTrue(simulated.isEmpty(), "a simulated whitelisted insert reports success");
        assertEquals(4, entity.itemHandler(null).getStackInSlot(0).getCount(),
            "a simulated insert must not modify the burning box inventory");
    }

    @Test
    void formedControllerItemResourceGatingRejectsGoldThenAllowsIron() {
        MachineBlockEntity entity = formedController();
        entity.installCover(Direction.UP, itemWhitelistOf(new ItemStack(Items.IRON_INGOT)));
        var handler = entity.itemHandler(Direction.UP);
        assertNotNull(handler, "a configured whitelist must still pass the coarse gate");

        ItemStack denied = handler.insertItem(0, new ItemStack(Items.GOLD_INGOT, 1), false);
        assertEquals(1, denied.getCount(), "gold must be denied while only iron is whitelisted");
        assertEquals(0, entity.itemHandler(null).getStackInSlot(0).getCount(),
            "a denied insert must leave the shared controller inventory untouched");

        ItemStack accepted = handler.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false);
        assertTrue(accepted.isEmpty(), "whitelisted iron must reach the shared hatch input");
        assertEquals(3, entity.itemHandler(null).getStackInSlot(0).getCount(),
            "the accepted iron must genuinely reach the shared inventory");

        ItemStack simulated = handler.insertItem(1, new ItemStack(Items.IRON_INGOT, 2), true);
        assertTrue(simulated.isEmpty(), "a simulated whitelisted insert reports success");
        assertEquals(0, entity.itemHandler(null).getStackInSlot(1).getCount(),
            "a simulated insert must not modify the shared inventory");
    }

    @Test
    void drillSeededOutputExtractionRejectsThenAllowsDiamond() {
        MachineBlockEntity entity = drill();
        var runtime = entity.bedrockDrill();
        assertNotNull(runtime, "the drill fixture must carry its runtime");

        CompoundTag tag = runtime.save(REGISTRIES);
        tag.put("output", new ItemStack(Items.DIAMOND, 3).save(REGISTRIES));
        runtime.load(tag, REGISTRIES);
        assertEquals(3, runtime.outputStack().getCount(),
            "the seeded output must round-trip through save/load");

        // cover admits only iron, so the valid diamond output is denied.
        entity.installCover(Direction.DOWN, itemWhitelistOf(new ItemStack(Items.IRON_INGOT)));
        var deniedHandler = entity.itemHandler(Direction.DOWN);
        assertNotNull(deniedHandler, "a configured whitelist must still pass the coarse gate");
        assertEquals(0, deniedHandler.extractItem(0, 3, false).getCount(),
            "the diamond output must be denied while only iron is whitelisted");
        assertEquals(0, deniedHandler.extractItem(0, 3, true).getCount(),
            "a simulated deny must report zero available");
        assertEquals(3, runtime.outputStack().getCount(),
            "a denied extraction must leave the drill output untouched");

        // replace the cover with one that admits diamond and prove real extraction.
        entity.removeCover(Direction.DOWN);
        entity.installCover(Direction.DOWN, itemWhitelistOf(new ItemStack(Items.DIAMOND)));
        var handler = entity.itemHandler(Direction.DOWN);
        assertEquals(3, handler.extractItem(0, 3, true).getCount(),
            "a simulated whitelisted extraction reports the available count");
        assertEquals(3, runtime.outputStack().getCount(),
            "the simulated extraction must not alter the drill output");
        assertEquals(2, handler.extractItem(0, 2, false).getCount(),
            "the whitelisted diamond output must really extract");
        assertEquals(1, runtime.outputStack().getCount(),
            "the executed extraction must decrease the drill output");
    }

    // ---- 2) fluid routes against the real runtimes ----------------------

    @Test
    void boilerFluidResourceGatingRejectsThenAllowsWater() {
        MachineBlockEntity entity = boiler();
        FluidStack water = new FluidStack(Fluids.WATER, 250);
        // cover admits only distilled water, so normal water is denied.
        entity.installCover(FRONT,
            fluidWhitelistOf(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 250)));
        var handler = entity.fluidHandler(FRONT);
        assertNotNull(handler, "a configured whitelist must still pass the coarse gate");

        int denied = handler.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE);
        assertEquals(0, denied, "normal water must be denied while only distilled water is whitelisted");
        assertEquals(0, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "a denied fill must leave the boiler tank unchanged");

        // replace the cover with one that admits water and prove the real fill.
        entity.removeCover(FRONT);
        entity.installCover(FRONT, fluidWhitelistOf(water));
        assertEquals(250, entity.fluidHandler(FRONT)
            .fill(water.copy(), IFluidHandler.FluidAction.EXECUTE),
            "whitelisted water must reach the boiler tank");
        assertEquals(250, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "the accepted water must genuinely reach the boiler tank");

        int simulated = entity.fluidHandler(FRONT)
            .fill(water.copy(), IFluidHandler.FluidAction.SIMULATE);
        assertEquals(250, simulated, "a simulated whitelisted fill reports the accepted amount");
        assertEquals(250, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "a simulated fill must not modify the boiler tank");
    }

    @Test
    void drillLubricantFillAndDrainAreResourceGated() {
        MachineBlockEntity entity = drill();
        var runtime = entity.bedrockDrill();
        assertNotNull(runtime);
        net.minecraft.world.level.material.Fluid lubricant =
            BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT);

        CompoundTag seed = runtime.save(REGISTRIES);
        seed.putInt("lubricant", 1000);
        runtime.load(seed, REGISTRIES);

        // cover admits only water, so the valid lubricant is denied for both fill and drain.
        entity.installCover(FRONT, fluidWhitelistOf(new FluidStack(Fluids.WATER, 1000)));
        var deniedHandler = entity.fluidHandler(FRONT);
        assertNotNull(deniedHandler, "a configured whitelist must still pass the coarse gate");
        assertEquals(0, deniedHandler.fill(new FluidStack(lubricant, 500),
            IFluidHandler.FluidAction.EXECUTE), "lubricant fill must be denied under a water whitelist");
        assertEquals(0, deniedHandler.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount(),
            "lubricant drain must be denied under a water whitelist");
        assertEquals(0, deniedHandler.drain(new FluidStack(lubricant, 500),
            IFluidHandler.FluidAction.EXECUTE).getAmount(),
            "typed lubricant drain must be denied under a water whitelist");
        assertEquals(1000, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "a denied fill or drain must leave the seeded drill tank at 1000");

        // replace the cover with one that admits lubricant and prove the real operations.
        entity.removeCover(FRONT);
        entity.installCover(FRONT, fluidWhitelistOf(new FluidStack(lubricant, 1000)));
        var handler = entity.fluidHandler(FRONT);
        assertEquals(500, handler.fill(new FluidStack(lubricant, 500),
            IFluidHandler.FluidAction.SIMULATE),
            "a simulated whitelisted fill reports the accepted amount");
        assertEquals(1000, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "the simulated fill must not alter the drill tank");
        assertEquals(500, handler.fill(new FluidStack(lubricant, 500),
            IFluidHandler.FluidAction.EXECUTE), "whitelisted lubricant must reach the drill tank");
        assertEquals(1500, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "the executed fill must increase the drill tank");

        FluidStack simulatedDrain = handler.drain(100, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(100, simulatedDrain.getAmount(), "a simulated drain reports the available amount");
        assertEquals(1500, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "the simulated drain must not alter the drill tank");

        FluidStack typedDrain = handler.drain(new FluidStack(lubricant, 200),
            IFluidHandler.FluidAction.EXECUTE);
        assertEquals(200, typedDrain.getAmount(), "the whitelisted lubricant must really drain");
        assertEquals(1300, entity.fluidHandler(null).getFluidInTank(0).getAmount(),
            "the executed drain must decrease the drill tank");
    }

    // ---- 3) coarse gating and raw identity ------------------------------

    @Test
    void shuttersCloseSidedRoutesAndNullProbeKeepsRawIdentity() {
        MachineBlockEntity box = burningBox();
        var boxRaw = box.itemHandler(null);
        assertSame(boxRaw, box.itemHandler(Direction.UP),
            "without a cover the uncovered item face is the raw runtime identity");
        box.installCover(Direction.UP, blockingShutter());
        assertNull(box.itemHandler(Direction.UP), "a blocking shutter must close the item path");
        assertSame(boxRaw, box.itemHandler(null), "the null probe must keep the raw identity");

        MachineBlockEntity steam = boiler();
        var boilerRaw = steam.fluidHandler(null);
        assertSame(boilerRaw, steam.fluidHandler(FRONT),
            "without a cover the uncovered fluid face is the raw runtime identity");
        steam.installCover(FRONT, blockingShutter());
        assertNull(steam.fluidHandler(FRONT), "a blocking shutter must close the fluid path");
        assertSame(boilerRaw, steam.fluidHandler(null), "the null probe must keep the raw identity");

        MachineBlockEntity drill = drill();
        var drillItemRaw = drill.itemHandler(null);
        assertSame(drillItemRaw, drill.itemHandler(Direction.DOWN),
            "the uncovered drill item face hands out the raw runtime identity");
        var drillFluidRaw = drill.fluidHandler(null);
        assertSame(drillFluidRaw, drill.fluidHandler(FRONT),
            "the uncovered drill fluid face hands out the raw runtime identity");
        drill.installCover(Direction.DOWN, blockingShutter());
        drill.installCover(FRONT, blockingShutter());
        assertNull(drill.itemHandler(Direction.DOWN), "a blocking shutter must close the drill item path");
        assertNull(drill.fluidHandler(FRONT), "a blocking shutter must close the drill fluid path");
        assertSame(drillItemRaw, drill.itemHandler(null), "the null probe must keep the raw drill item identity");
        assertSame(drillFluidRaw, drill.fluidHandler(null), "the null probe must keep the raw drill fluid identity");

        MachineBlockEntity controller = formedController();
        var controllerRaw = controller.itemHandler(null);
        assertSame(controllerRaw, controller.itemHandler(Direction.UP),
            "the uncovered controller item face hands out the raw shared inventory identity");
        controller.installCover(Direction.UP, blockingShutter());
        assertNull(controller.itemHandler(Direction.UP),
            "a blocking shutter must close the controller item path");
        assertSame(controllerRaw, controller.itemHandler(null),
            "the null probe must keep the raw controller identity");
    }

    // ---- 4) steam capability advertising + preserved block faces --------

    @Test
    void burningBoxAdvertisesItemOnlyAndPreservesFluidFaceBlock() {
        MachineBlockEntity box = burningBox();
        assertTrue(box.supportsAttachment(
            org.gt6modern.core.attachment.AttachmentHostRequirement.ITEM),
            "1102 must advertise ITEM so item covers are accepted");
        assertTrue(!box.supportsAttachment(
            org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID),
            "1102 must not advertise FLUID");
        assertNull(box.fluidHandler(Direction.UP),
            "with or without a cover the burning box keeps no fluid face");
        assertNull(box.itemHandler(Direction.NORTH),
            "the burning box must keep its blocked item face");
        box.installCover(Direction.NORTH, itemWhitelistOf(new ItemStack(Items.COAL)));
        assertNull(box.itemHandler(Direction.NORTH),
            "the burning box must keep its blocked item face after a valid filter is installed");
    }

    @Test
    void steamBoilerAdvertisesFluidOnlyAndPreservesItemFaceBlock() {
        MachineBlockEntity steam = boiler();
        assertTrue(steam.supportsAttachment(
            org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID),
            "1202 must advertise FLUID so fluid covers are accepted");
        assertTrue(!steam.supportsAttachment(
            org.gt6modern.core.attachment.AttachmentHostRequirement.ITEM),
            "1202 must not advertise ITEM");
        assertNull(steam.itemHandler(Direction.UP),
            "with or without a cover the boiler keeps no item face");
        assertNull(steam.fluidHandler(Direction.UP),
            "the boiler must keep its blocked fluid face");
        steam.installCover(Direction.UP, fluidWhitelistOf(new FluidStack(Fluids.WATER, 250)));
        assertNull(steam.fluidHandler(Direction.UP),
            "the boiler must keep its blocked fluid face after a valid filter is installed");
    }

}
