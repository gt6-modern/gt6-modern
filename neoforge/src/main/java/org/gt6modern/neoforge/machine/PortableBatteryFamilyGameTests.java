// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 PR370: native regressions for the portable battery family across the
 * EU and LU hosts.
 *
 * <p>Both tests drive real registered capability lookups and the real save/load
 * path; no mocks, reflection or global time mutation.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PortableBatteryFamilyGameTests {

    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String DATA = "gt6modern_battery_box";

    private static final ResourceLocation EU_HOST_RL =
        ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation LU_HOST_RL =
        ResourceLocation.parse("gt6modern:machine/crystal_charger/101301015");
    private static final ResourceLocation EU_PASSIVE_RL =
        ResourceLocation.parse("gt6modern:machine/battery_box/14000");
    private static final ResourceLocation LU_PASSIVE_RL =
        ResourceLocation.parse("gt6modern:machine/battery_box/14500");

    private static final EnergyTypeId EU_FAMILY = StarterEnergyTypes.ELECTRICITY;
    private static final EnergyTypeId LU_FAMILY = StarterEnergyTypes.LIGHT;

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void realPassiveDropsKeepFamilyAndTransfer(GameTestHelper helper) {
        Block euHostBlock = block(EU_HOST_RL);
        Block luHostBlock = block(LU_HOST_RL);
        Block euPassiveBlock = block(EU_PASSIVE_RL);
        Block luPassiveBlock = block(LU_PASSIVE_RL);

        BlockPos euHostPos = new BlockPos(2, 1, 2);
        BlockPos luHostPos = new BlockPos(5, 1, 2);
        BlockPos euPassivePos = new BlockPos(2, 1, 5);
        BlockPos luPassivePos = new BlockPos(5, 1, 5);

        helper.setBlock(euHostPos, euHostBlock.defaultBlockState());
        helper.setBlock(luHostPos, luHostBlock.defaultBlockState());
        BatteryBoxBlockEntity euHost = requireBox(helper, euHostPos, "EU host");
        BatteryBoxBlockEntity luHost = requireBox(helper, luHostPos, "LU host");

        // Real loot out of the actual charged world BEs at the passive cells.
        helper.setBlock(euPassivePos, euPassiveBlock.defaultBlockState());
        helper.setBlock(luPassivePos, luPassiveBlock.defaultBlockState());
        BlockEntity euPassiveRaw = helper.getBlockEntity(euPassivePos);
        BlockEntity luPassiveRaw = helper.getBlockEntity(luPassivePos);
        require(euPassiveRaw instanceof PassiveBatteryBlockEntity, "EU passive BE expected");
        require(luPassiveRaw instanceof PassiveBatteryBlockEntity, "LU passive BE expected");
        PassiveBatteryBlockEntity euPassive = (PassiveBatteryBlockEntity) euPassiveRaw;
        PassiveBatteryBlockEntity luPassive = (PassiveBatteryBlockEntity) luPassiveRaw;
        euPassive.applyPlacedCharge(1000L);
        luPassive.applyPlacedCharge(1000L);

        var euDrops = euPassiveBlock.getDrops(helper.getBlockState(euPassivePos),
            helper.getLevel(), helper.absolutePos(euPassivePos), euPassive);
        var luDrops = luPassiveBlock.getDrops(helper.getBlockState(luPassivePos),
            helper.getLevel(), helper.absolutePos(luPassivePos), luPassive);
        require(euDrops.size() == 1, "EU passive drop count 1");
        require(luDrops.size() == 1, "LU passive drop count 1");
        ItemStack euCell = euDrops.getFirst();
        ItemStack luCell = luDrops.getFirst();
        require(euCell.is(euPassiveBlock.asItem()), "EU drop is own blockitem");
        require(luCell.is(luPassiveBlock.asItem()), "LU drop is own blockitem");
        require(Objects.equals(componentStored(euCell), 1000L), "EU drop stored 1000");
        require(Objects.equals(componentStored(luCell), 1000L), "LU drop stored 1000");

        // No live emission from the passive world cells.
        helper.getLevel().setBlock(helper.absolutePos(euPassivePos),
            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        helper.getLevel().setBlock(helper.absolutePos(luPassivePos),
            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);

        // Real registered ItemHandler capability on host(UP).
        IItemHandler euUp = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(euHostPos), Direction.UP);
        IItemHandler luUp = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(luHostPos), Direction.UP);
        require(euUp != null, "EU host UP item handler present");
        require(luUp != null, "LU host UP item handler present");

        // A foreign-family dropped cell must be rejected simulation+execution,
        // and the original stays exactly 1000.
        int euCount = euCell.getCount();
        int luCount = luCell.getCount();
        require(euUp.insertItem(0, luCell, true).getCount() == luCount,
            "EU UP rejects LU cell in simulation");
        require(luUp.insertItem(0, euCell, true).getCount() == euCount,
            "LU UP rejects EU cell in simulation");
        require(euUp.insertItem(0, luCell, false).getCount() == luCount,
            "EU UP rejects LU cell in execution");
        require(luUp.insertItem(0, euCell, false).getCount() == euCount,
            "LU UP rejects EU cell in execution");
        require(euCell.getCount() == euCount, "EU foreign rejection kept original count");
        require(luCell.getCount() == luCount, "LU foreign rejection kept original count");
        require(euUp.getStackInSlot(0).isEmpty(), "EU slot empty after foreign rejection");
        require(luUp.getStackInSlot(0).isEmpty(), "LU slot empty after foreign rejection");

        // A component-only redstone carrier must be rejected by both hosts.
        ItemStack euRedstone = redstoneCarrier();
        ItemStack luRedstone = redstoneCarrier();
        require(euUp.insertItem(0, euRedstone, true).getCount() == 1,
            "EU UP rejects component-only redstone in simulation");
        require(luUp.insertItem(0, luRedstone, true).getCount() == 1,
            "LU UP rejects component-only redstone in simulation");
        require(euUp.insertItem(0, euRedstone, false).getCount() == 1,
            "EU UP rejects component-only redstone in execution");
        require(luUp.insertItem(0, luRedstone, false).getCount() == 1,
            "LU UP rejects component-only redstone in execution");
        require(euUp.getStackInSlot(0).isEmpty(),
            "EU slot empty after component-only redstone rejection");
        require(luUp.getStackInSlot(0).isEmpty(),
            "LU slot empty after component-only redstone rejection");
        require(Objects.equals(componentStored(euCell), 1000L),
            "EU foreign rejection kept original 1000");
        require(Objects.equals(componentStored(luCell), 1000L),
            "LU foreign rejection kept original 1000");

        // The correct drop is admitted.
        ItemStack euOffer = euCell.copy();
        ItemStack luOffer = luCell.copy();
        require(euUp.insertItem(0, euOffer, true).isEmpty(),
            "EU UP admits own cell in simulation");
        require(luUp.insertItem(0, luOffer, true).isEmpty(),
            "LU UP admits own cell in simulation");
        require(euUp.insertItem(0, euOffer, false).isEmpty(),
            "EU UP admits own cell in execution");
        require(luUp.insertItem(0, luOffer, false).isEmpty(),
            "LU UP admits own cell in execution");
        require(euUp.getStackInSlot(0).is(euPassiveBlock.asItem()),
            "EU slot holds own cell");
        require(luUp.getStackInSlot(0).is(luPassiveBlock.asItem()),
            "LU slot holds own cell");

        // Persist + reload the host once; leave runtime for at least one scan.
        HolderLookup.Provider access = helper.getLevel().registryAccess();
        euHost.loadWithComponents(euHost.saveWithoutMetadata(access), access);
        luHost.loadWithComponents(luHost.saveWithoutMetadata(access), access);

        helper.startSequence()
            .thenIdle(21)
            .thenExecute(() -> {
                IItemHandler euSlot = euHost.itemHandler(null);
                IItemHandler luSlot = luHost.itemHandler(null);
                require(euSlot != null, "EU host slot handler after reload");
                require(luSlot != null, "LU host slot handler after reload");

                ItemStack euStored = euSlot.getStackInSlot(0);
                ItemStack luStored = luSlot.getStackInSlot(0);
                require(euStored.is(euPassiveBlock.asItem()),
                    "EU slot identity retained after save");
                require(luStored.is(luPassiveBlock.asItem()),
                    "LU slot identity retained after save");

                long euSlotEnergy = componentStored(euStored);
                long luSlotEnergy = componentStored(luStored);
                require(euSlotEnergy < 1000L, "EU same-family slot charge decreased");
                require(luSlotEnergy < 1000L, "LU same-family slot charge decreased");
                require(euSlotEnergy + euHost.energyStored() == 1000L,
                    "EU exact conservation slot+host==1000");
                require(luSlotEnergy + luHost.energyStored() == 1000L,
                    "LU exact conservation slot+host==1000");
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void persistedIncompatibleCellsCannotChargeDrainOrGrantBudget(GameTestHelper helper) {
        Block euHostBlock = block(EU_HOST_RL);
        Block luHostBlock = block(LU_HOST_RL);
        Block euPassiveBlock = block(EU_PASSIVE_RL);
        Block luPassiveBlock = block(LU_PASSIVE_RL);

        // Coordinates and host types per band: EU,LU / EU,LU.
        BlockPos[] positions = {
            new BlockPos(2, 1, 2), new BlockPos(5, 1, 2),
            new BlockPos(2, 1, 5), new BlockPos(5, 1, 5)
        };
        Block[] hostBlocks = {euHostBlock, luHostBlock, euHostBlock, luHostBlock};
        EnergyTypeId[] correctFamilies = {EU_FAMILY, LU_FAMILY, EU_FAMILY, LU_FAMILY};
        EnergyTypeId[] foreignFamilies = {LU_FAMILY, EU_FAMILY, LU_FAMILY, EU_FAMILY};
        Block[] foreignBlocks = {luPassiveBlock, euPassiveBlock, luPassiveBlock, euPassiveBlock};
        long[] initialEnergy = {0L, 0L, 8000L, 8000L};
        String[] labels = {"drain EU", "drain LU", "charge EU", "charge LU"};

        BatteryBoxBlockEntity[] boxes = new BatteryBoxBlockEntity[4];
        for (int i = 0; i < 4; i++) {
            helper.setBlock(positions[i], hostBlocks[i].defaultBlockState());
            boxes[i] = requireBox(helper, positions[i], labels[i]);
        }

        HolderLookup.Provider access = helper.getLevel().registryAccess();
        ItemStack[] foreignSnapshot = new ItemStack[4];
        ItemStack[] redstoneSnapshot = new ItemStack[4];

        for (int i = 0; i < 4; i++) {
            ItemStack foreign = new ItemStack(foreignBlocks[i].asItem());
            foreign.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                new BatteryItemEnergy(500L, 32000L));
            ItemStack redstone = redstoneCarrier();
            CompoundTag saved = boxes[i].saveWithoutMetadata(access);
            CompoundTag data = saved.getCompound(DATA);
            ListTag slots = data.getList("slots", Tag.TAG_COMPOUND);
            slots.set(0, foreign.save(access));
            slots.set(1, redstone.save(access));
            data.put("slots", slots);
            data.putLong("energy", initialEnergy[i]);
            data.putBoolean("stopped", true);
            saved.put(DATA, data);
            boxes[i].loadWithComponents(saved, access);

            require(boxes[i].energyStored() == initialEnergy[i],
                labels[i] + " persisted buffer restored");
            IItemHandler loadedHandler = boxes[i].itemHandler(null);
            require(loadedHandler != null, labels[i] + " loaded slot handler present");
            require(ItemStack.isSameItemSameComponents(
                loadedHandler.getStackInSlot(0), foreign),
                labels[i] + " persisted foreign slot restored");
            require(ItemStack.isSameItemSameComponents(
                loadedHandler.getStackInSlot(1), redstone),
                labels[i] + " persisted redstone slot restored");
            require(loadedHandler.getStackInSlot(0).getCount() == 1,
                labels[i] + " persisted foreign slot count 1");
            require(loadedHandler.getStackInSlot(1).getCount() == 1,
                labels[i] + " persisted redstone slot count 1");

            IItemHandler handler = boxes[i].itemHandler(null);
            foreignSnapshot[i] = handler.getStackInSlot(0).copy();
            redstoneSnapshot[i] = handler.getStackInSlot(1).copy();
        }

        long[] initialBuffers = new long[4];
        for (int i = 0; i < 4; i++) {
            initialBuffers[i] = boxes[i].energyStored();
        }

        helper.startSequence()
            .thenIdle(21)
            .thenExecute(() -> {
                for (int i = 0; i < 4; i++) {
                    BatteryBoxBlockEntity box = boxes[i];
                    String label = labels[i];
                    IItemHandler handler = box.itemHandler(null);
                    require(handler != null, label + " slot handler present");
                    require(ItemStack.isSameItemSameComponents(
                        handler.getStackInSlot(0), foreignSnapshot[i]),
                        label + " foreign slot unchanged after ticking");
                    require(ItemStack.isSameItemSameComponents(
                        handler.getStackInSlot(1), redstoneSnapshot[i]),
                        label + " redstone slot unchanged after ticking");
                    require(box.energyStored() == initialBuffers[i],
                        label + " buffer unchanged");

                    // Native SOUTH receive of the correct family must be rejected (budget 0).
                    Gt6EnergyHandler south = helper.getLevel().getCapability(
                        Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        helper.absolutePos(positions[i]), Direction.SOUTH);
                    require(south != null, label + " native rear handler present");
                    require(south.receive(
                        new EnergyPacket(correctFamilies[i], 8L, 1L), true).acceptedPackets() == 0L,
                        label + " no chargeable count");
                    require(south.receive(
                        new EnergyPacket(foreignFamilies[i], 8L, 1L), true).acceptedPackets() == 0L,
                        label + " foreign family rejected");

                    // Extract the incompatible cell: original preserved untouched.
                    ItemStack extracted = handler.extractItem(0, 1, false);
                    require(ItemStack.isSameItemSameComponents(extracted, foreignSnapshot[i]),
                        label + " extract preserves identity/components");
                    long before = componentStored(foreignSnapshot[i]);
                    long after = componentStored(extracted);
                    require(before == 500L && after == 500L,
                        label + " extracted stored preserved");
                    require(foreignSnapshot[i].getCount() == extracted.getCount(),
                        label + " extracted count preserved");
                }
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void availableBufferBoundsMultiCellEmission(GameTestHelper helper) {
        Block euHostBlock = block(EU_HOST_RL);
        Block euPassiveBlock = block(EU_PASSIVE_RL);

        BlockPos sourcePos = new BlockPos(3, 1, 3);
        BlockPos receiverPos = new BlockPos(3, 1, 2);
        helper.setBlock(sourcePos, euHostBlock.defaultBlockState());
        helper.setBlock(receiverPos, euPassiveBlock.defaultBlockState());
        BatteryBoxBlockEntity source = requireBox(helper, sourcePos, "EU source");
        require(sourcePos.north().equals(receiverPos),
            "receiver is sourcePos.north()");

        BlockEntity receiverRaw = helper.getBlockEntity(receiverPos);
        require(receiverRaw instanceof PassiveBatteryBlockEntity, "passive receiver BE expected");
        PassiveBatteryBlockEntity receiver = (PassiveBatteryBlockEntity) receiverRaw;
        require(receiver.energyStored() == 0L, "fresh receiver starts empty");

        IItemHandler handler = source.itemHandler(null);
        require(handler != null, "source slot handler present");
        for (int i = 0; i < 4; i++) {
            ItemStack cell = new ItemStack(euPassiveBlock);
            require(handler.insertItem(i, cell, false).isEmpty(),
                "empty passive cell admitted at slot " + i);
        }

        HolderLookup.Provider access = helper.getLevel().registryAccess();
        CompoundTag saved = source.saveWithoutMetadata(access);
        CompoundTag data = saved.getCompound(DATA);
        data.putLong("energy", 8L);
        saved.put(DATA, data);
        source.loadWithComponents(saved, access);
        require(source.energyStored() == 8L, "source buffer restored to 8");

        var state = helper.getBlockState(sourcePos);
        BatteryBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(sourcePos), state, source);
        require(receiver.energyStored() == 8L, "receiver charged by 8 only");
        require(source.energyStored() == 0L, "source drained to 0");
        require(source.totalEmittedUnits() == 8L, "total emitted 8");
        for (int i = 0; i < 4; i++) {
            require(componentStored(handler.getStackInSlot(i)) <= 0L,
                "empty cell " + i + " has no charge");
        }

        saved = source.saveWithoutMetadata(access);
        data = saved.getCompound(DATA);
        data.putLong("energy", 32L);
        saved.put(DATA, data);
        source.loadWithComponents(saved, access);
        require(source.energyStored() == 32L, "source buffer restored to 32");
        require(source.totalEmittedUnits() == 8L, "total emitted preserved at 8");

        BatteryBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(sourcePos), state, source);
        require(receiver.energyStored() == 40L, "receiver charged to 40 by full 4 packets");
        require(source.energyStored() == 0L, "source drained to 0 on full output");
        require(source.totalEmittedUnits() == 40L, "total emitted 40");

        saved = source.saveWithoutMetadata(access);
        source.loadWithComponents(saved, access);
        require(source.energyStored() == 0L, "persisted buffer non-negative");
        require(source.totalEmittedUnits() == 40L, "persisted total 40");
        IItemHandler reloaded = source.itemHandler(null);
        require(reloaded != null, "reloaded slot handler present");
        for (int i = 0; i < 4; i++) {
            require(reloaded.getStackInSlot(i).getCount() == 1,
                "reloaded cell " + i + " count 1");
        }

        helper.succeed();
    }

    private static Block block(ResourceLocation id) {
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        require(block != null, "block " + id + " present");
        return block;
    }

    private static ItemStack redstoneCarrier() {
        ItemStack redstone = new ItemStack(
            net.minecraft.core.registries.BuiltInRegistries.ITEM
                .get(ResourceLocation.parse("minecraft:redstone")));
        redstone.set(Gt6DataComponents.BATTERY_ENERGY.get(),
            new BatteryItemEnergy(500L, 32000L));
        return redstone;
    }

    private static long componentStored(ItemStack stack) {
        BatteryItemEnergy energy = stack.get(Gt6DataComponents.BATTERY_ENERGY.get());
        return energy == null ? -1L : energy.stored();
    }

    private static BatteryBoxBlockEntity requireBox(GameTestHelper helper, BlockPos rel, String label) {
        BlockEntity be = helper.getBlockEntity(rel);
        require(be instanceof BatteryBoxBlockEntity, label + " BE expected");
        return (BatteryBoxBlockEntity) be;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
