// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyEndpointPersistenceGameTests {

    private static final BlockPos SUPPORT = new BlockPos(3, 1, 3);
    private static final BlockPos POS = SUPPORT.above();

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void passiveCellRealLootAndPlacementPreserveCharge(GameTestHelper helper) {
        int[] ids = {14000, 14701};
        for (int id : ids) {
            var catalog = MachineCatalog.loadDefault();
            MachineCatalogEntry entry = catalog.getByLegacyId(id).getFirst();
            Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            require(block instanceof PassiveBatteryBlock, "passive block expected for " + id);
            long capacity = PassiveBatteryBlockEntity.paramsFor(entry).capacity();
            if (id == 14000) {
                require(capacity == 16000L, "14000 catalog capacity 16000");
            } else if (id == 14701) {
                require(capacity == 3200000L, "14701 catalog capacity 3200000");
            }
            long[] charges = {0L, capacity / 2};
            for (long charge : charges) {
                helper.setBlock(SUPPORT, Blocks.STONE);
                BlockState state = block.defaultBlockState();
                helper.setBlock(POS, state);
                var be = helper.getBlockEntity(POS);
                require(be instanceof PassiveBatteryBlockEntity, "passive BE expected for " + id);
                PassiveBatteryBlockEntity battery = (PassiveBatteryBlockEntity) be;
                battery.applyPlacedCharge(charge);
                require(battery.capacity() == capacity, "catalog capacity for " + id);
                require(battery.energyStored() == Math.min(charge, capacity),
                    "charge stored before loot for " + id + "/" + charge);

                for (int cycle = 0; cycle < 2; cycle++) {
                    // read fresh state + BE from world before each loot
                    state = helper.getBlockState(POS);
                    var lootBe = helper.getBlockEntity(POS);
                    require(lootBe instanceof PassiveBatteryBlockEntity, "loot BE expected for " + id);
                    battery = (PassiveBatteryBlockEntity) lootBe;

                    List<ItemStack> drops = block.getDrops(state, helper.getLevel(), helper.absolutePos(POS), battery);
                    require(drops.size() == 1, "exactly one passive drop for " + id + "/" + charge);
                    ItemStack dropped = drops.getFirst();
                    require(dropped.getCount() == 1, "drop count 1 for " + id);
                    require(dropped.is(block.asItem()), "drop is own blockitem for " + id);
                    BatteryItemEnergy energy = dropped.get(Gt6DataComponents.BATTERY_ENERGY.get());
                    require(energy != null, "drop carries battery component for " + id);
                    require(energy.stored() == charge, "drop stored for " + id + "/" + charge);
                    require(energy.capacity() == capacity, "drop capacity for " + id + "/" + charge);

                    // clear world before placing again
                    helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);

                    placeBlockItem(helper, block, dropped);

                    BlockPos placed = SUPPORT.above();
                    require(helper.getBlockState(placed).is(block), "placed passive block for " + id);
                    var placedBe = helper.getBlockEntity(placed);
                    require(placedBe instanceof PassiveBatteryBlockEntity, "placed passive BE for " + id);
                    PassiveBatteryBlockEntity placedBattery = (PassiveBatteryBlockEntity) placedBe;
                    require(placedBattery.energyStored() == charge, "placed stored for " + id + "/" + charge);
                    require(placedBattery.capacity() == capacity, "placed capacity for " + id + "/" + charge);

                    // retain placed block after each cycle; only clear after both cycles
                    if (cycle == 1) {
                        helper.getLevel().setBlock(helper.absolutePos(placed), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        // fresh 14701 with no carried component must place full
        var catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.getByLegacyId(14701).getFirst();
        Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
        long capacity = PassiveBatteryBlockEntity.paramsFor(entry).capacity();
        helper.setBlock(SUPPORT, Blocks.STONE);
        ItemStack fresh = new ItemStack(block);
        require(fresh.get(Gt6DataComponents.BATTERY_ENERGY.get()) == null,
            "fresh passive item carries no component");
        placeBlockItem(helper, block, fresh);
        BlockPos placed = SUPPORT.above();
        require(helper.getBlockState(placed).is(block), "fresh passive placed block");
        var placedBe = helper.getBlockEntity(placed);
        require(placedBe instanceof PassiveBatteryBlockEntity, "fresh passive placed BE");
        PassiveBatteryBlockEntity placedBattery = (PassiveBatteryBlockEntity) placedBe;
        require(placedBattery.energyStored() == capacity, "fresh 14701 placed full");
        require(placedBattery.capacity() == capacity, "fresh 14701 placed capacity");
        helper.getLevel().setBlock(helper.absolutePos(placed), Blocks.AIR.defaultBlockState(), 3);

        // forged carrier of 14701 with over-capacity energy must clamp on placement
        helper.setBlock(SUPPORT, Blocks.STONE);
        ItemStack forged = new ItemStack(block);
        forged.set(Gt6DataComponents.BATTERY_ENERGY.get(),
            new BatteryItemEnergy(capacity + 5, Long.MAX_VALUE));
        placeBlockItem(helper, block, forged);
        BlockPos forgedPlaced = SUPPORT.above();
        require(helper.getBlockState(forgedPlaced).is(block), "forged passive placed block");
        var forgedBe = helper.getBlockEntity(forgedPlaced);
        require(forgedBe instanceof PassiveBatteryBlockEntity, "forged passive placed BE");
        PassiveBatteryBlockEntity forgedBattery = (PassiveBatteryBlockEntity) forgedBe;
        require(forgedBattery.energyStored() == capacity, "forged placed energy clamped to capacity");
        require(forgedBattery.capacity() == capacity, "forged placed capacity unchanged");
        helper.getLevel().setBlock(helper.absolutePos(forgedPlaced), Blocks.AIR.defaultBlockState(), 3);

        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void smallAndLargeBoxesEjectAllSlotsExactlyOnce(GameTestHelper helper) {
        int[] ids = {10080, 10090};
        int[] slotCounts = {4, 16};
        for (int index = 0; index < ids.length; index++) {
            int id = ids[index];
            int slotCount = slotCounts[index];
            var catalog = MachineCatalog.loadDefault();
            MachineCatalogEntry entry = catalog.getByLegacyId(id).getFirst();
            Block block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            require(block instanceof BatteryBoxBlock, "battery box block expected for " + id);

            helper.setBlock(SUPPORT, Blocks.STONE);
            BlockState state = block.defaultBlockState();
            helper.setBlock(POS, state);
            var be = helper.getBlockEntity(POS);
            require(be instanceof BatteryBoxBlockEntity, "battery box BE expected for " + id);
            BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) be;
            IItemHandler handler = box.itemHandler(null);
            require(handler != null, "box handler present for " + id);
            require(handler.getSlots() == slotCount, "box slot count for " + id);

            List<ItemStack> expected = new ArrayList<>();
            for (int slot = 0; slot < slotCount; slot++) {
                ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
                    .get(ResourceLocation.parse("gt6modern:machine/battery_box/14000"))
                    .get());
                stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                    new BatteryItemEnergy(slot + 1, 16_000L));
                stack.set(DataComponents.CUSTOM_NAME, Component.literal("slot-" + id + "-" + slot));
                expected.add(stack.copy());
                ItemStack remainder = handler.insertItem(slot, stack.copy(), false);
                require(remainder.isEmpty(), "box slot accept for " + id + " slot " + slot);
            }

            AABB area = new AABB(helper.absolutePos(POS)).inflate(2.0D);

            // same-block FACING change must not spill slots
            helper.setBlock(POS, state.setValue(BlockStateProperties.FACING, Direction.SOUTH));
            require(helper.getBlockEntity(POS) == box, "FACING change kept BE for " + id);
            require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                "FACING change spilled items for " + id);
            for (int slot = 0; slot < slotCount; slot++) {
                require(ItemStack.isSameItemSameComponents(handler.getStackInSlot(slot), expected.get(slot)),
                    "FACING change lost slot " + slot + " for " + id);
            }

            // real removal must eject every slot exactly once
            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            assertEjectedExactlyOnce(helper, area, expected, slotCount, id);
            require(handler.getStackInSlot(0).isEmpty(), "old box slots cleared for " + id);
            for (int slot = 0; slot < slotCount; slot++) {
                require(handler.getStackInSlot(slot).isEmpty(),
                    "old box slot " + slot + " not empty for " + id);
            }

            // repeat removal must not change world entity counts
            helper.getLevel().setBlock(helper.absolutePos(POS), Blocks.AIR.defaultBlockState(), 3);
            assertEjectedExactlyOnce(helper, area, expected, slotCount, id);

            for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
                entity.discard();
            }
        }

        helper.succeed();
    }

    private static void placeBlockItem(GameTestHelper helper, Block block, ItemStack stack) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos supportAbs = helper.absolutePos(SUPPORT);
        var result = ((BlockItem) block.asItem()).place(new BlockPlaceContext(
            player, InteractionHand.MAIN_HAND, stack,
            new BlockHitResult(Vec3.atCenterOf(supportAbs).add(0, 0.5, 0), Direction.UP, supportAbs, false)));
        require(result.consumesAction(), "block item place consumed action");
    }

    private static void assertEjectedExactlyOnce(GameTestHelper helper, AABB area, List<ItemStack> expected,
        int slotCount, int id) {
        List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        require(entities.size() == slotCount, "ejected entity count for " + id);
        int totalCount = 0;
        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack wanted = expected.get(slot);
            int matches = 0;
            int count = 0;
            for (ItemEntity entity : entities) {
                ItemStack actual = entity.getItem();
                if (ItemStack.isSameItemSameComponents(actual, wanted)) {
                    matches++;
                    count += actual.getCount();
                }
            }
            require(matches == 1, "slot " + slot + " ejected once for " + id);
            require(count == wanted.getCount(), "slot " + slot + " count for " + id);
            totalCount += count;
        }
        require(totalCount == slotCount, "total item count for " + id);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
