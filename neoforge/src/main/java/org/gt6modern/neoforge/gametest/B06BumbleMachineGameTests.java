// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.core.bee.BumbliaryLogic;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.block.BumblelyzerBlock;
import org.gt6modern.neoforge.block.BumblelyzerBlockEntity;
import org.gt6modern.neoforge.block.BumblelyzerMenu;
import org.gt6modern.neoforge.block.BumblelyzerVisualState;
import org.gt6modern.neoforge.block.BumbliaryBlockEntity;
import org.gt6modern.neoforge.block.BumbliaryInventoryAdapter;
import org.gt6modern.neoforge.block.BumbliaryMenu;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BumbleCombs;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * B06 real-ServerLevel interaction regressions for the bee machines: Bumbliary only
 * responds to top clicks (and angers the swarm on the normal menu path), Bumblelyzer's
 * GUI opens on any side and its contents drop through the player harvest path, and the
 * registered block-entity ticker drives a placed Bumblelyzer without manual serverTick.
 * Uses the shared {@code b06} GameTest namespace/template.
 */
@GameTestHolder("b06")
@PrefixGameTestTemplate(false)
public final class B06BumbleMachineGameTests {
    private static final String TEMPLATE = "bumblelyzer_state_arena";
    private static final BlockPos LOCAL_POS = new BlockPos(3, 1, 3);
    private static final EnergyTypeId ELECTRICITY =
        EnergyTypeId.parse("gt6modern:electricity");
    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 100, 2400,
        true, true, true, true, true, true);

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void bumbliaryOnlyTopClickOpensMenuAndAngersSwarm(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);

        long countdownBeforeNonTop = be.machineState().breedingCountDown();
        use(player, absolute, Direction.NORTH);
        helper.assertTrue(!(player.containerMenu instanceof BumbliaryMenu),
            "a non-top Bumbliary click must not open the machine menu");
        helper.assertTrue(be.machineState().breedingCountDown() == countdownBeforeNonTop,
            "a non-top Bumbliary click must not anger the swarm");

        use(player, absolute, Direction.UP);
        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "a survival top click must open the Bumbliary menu");
        BumbliaryMenu menu = (BumbliaryMenu) player.containerMenu;
        helper.assertTrue(!menu.scoop(), "a survival player must get the normal menu");
        helper.assertTrue(menu.breedingCountDown() == BumbliaryLogic.ANGER_COOLDOWN_BASIC,
            "top click must reset the basic anger cooldown, got " + menu.breedingCountDown());
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "opening the Bumbliary menu replaced the block entity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void advancedBumbliaryUsesAdvancedAngerCooldown(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, true);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        use(player, absolute, Direction.UP);
        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "advanced Bumbliary top click must open its menu");
        BumbliaryMenu menu = (BumbliaryMenu) player.containerMenu;
        helper.assertTrue(menu.breedingCountDown() == BumbliaryLogic.ANGER_COOLDOWN_ADVANCED,
            "advanced Bumbliary must use the advanced anger cooldown, got "
                + menu.breedingCountDown());
        helper.assertTrue(be.advanced(), "advanced Bumbliary block entity lost its tier");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void queenStingsUnprotectedSurvivalPlayerOnTopClick(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        // Newly placed ServerPlayers carry vanilla's 60-tick spawn invulnerability;
        // wait it out so the top-click sting exercises real survival damage.
        helper.runAfterDelay(65, () -> {
            seedSemanticRoyal(be);
            player.setHealth(player.getMaxHealth());
            float before = player.getHealth();

            use(player, absolute, Direction.UP);

            helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
                "the stinging top click must still open the Bumbliary menu");
            helper.assertTrue(be.machineState().breedingCountDown()
                    == BumbliaryLogic.ANGER_COOLDOWN_BASIC,
                "the stinging top click must anger the swarm");
            helper.assertTrue(player.getHealth() == before - 1.0F,
                "an unprotected survival player must take one base sting damage, health="
                    + player.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void fullInsectHazmatPreventsQueenSting(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        helper.runAfterDelay(65, () -> {
            seedSemanticRoyal(be);
            player.setHealth(player.getMaxHealth());
            float before = player.getHealth();
            equipHazmat(player, "insect");

            use(player, absolute, Direction.UP);

            helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
                "the protected top click must still open the Bumbliary menu");
            helper.assertTrue(be.machineState().breedingCountDown()
                    == BumbliaryLogic.ANGER_COOLDOWN_BASIC,
                "the protected top click must still anger the swarm");
            helper.assertTrue(player.getHealth() == before,
                "full insect hazmat must prevent the queen sting, health=" + player.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void bumblelyzerOpensMenuAndDropsContentsOnBreak(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLELYZERS.get(0).get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumblelyzerBlockEntity be)) {
            throw new GameTestAssertException("Bumblelyzer BlockEntity missing");
        }
        ItemStack bees = bee(false);
        bees.setCount(3);
        ItemStack plates = plate();
        plates.setCount(2);
        be.inventory().setStackInSlot(BumblelyzerMenu.SLOT_BEE, bees);
        be.inventory().setStackInSlot(BumblelyzerMenu.SLOT_PLATE, plates);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);

        use(player, absolute, Direction.NORTH);
        helper.assertTrue(player.containerMenu instanceof BumblelyzerMenu,
            "Bumblelyzer must open its menu on a side click");
        player.closeContainer();
        helper.assertTrue(player.gameMode.destroyBlock(absolute),
            "a survival player must be able to break the Bumblelyzer");
        helper.assertTrue(helper.getLevel().getBlockState(absolute).isAir(),
            "Bumblelyzer block remained after a player break");

        int beeDrops = 0;
        int plateDrops = 0;
        Item beeItem = Gt6BumbleItems.DRONE.get();
        Item plateItem = plates.getItem();
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
            new AABB(absolute).inflate(3))) {
            if (entity.getItem().is(beeItem)) beeDrops += entity.getItem().getCount();
            if (entity.getItem().is(plateItem)) plateDrops += entity.getItem().getCount();
        }
        helper.assertTrue(beeDrops == 3 && plateDrops == 2,
            "break drops mismatch: bees=" + beeDrops + ", plates=" + plateDrops);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void thermometerReadsBumbliaryOnAnySideWithoutOpeningMenu(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        GameTestPlayers.RealPlayer real = GameTestPlayers.realPlayerWithChannel(helper);
        ServerPlayer player = real.player();
        EmbeddedChannel channel = real.channel();
        ItemStack thermometer = catalogTool("standalone_multi_item_random_tools_10000");
        long countdownBefore = be.machineState().breedingCountDown();

        drainChatPackets(channel);
        InteractionResult north = useWithItem(player, absolute, Direction.NORTH, thermometer);
        helper.assertTrue(north.consumesAction(),
            "a Bumbliary thermometer click on a side must consume the action");
        helper.assertTrue(!(player.containerMenu instanceof BumbliaryMenu),
            "a thermometer side reading must not open the Bumbliary menu");
        assertThermometerReading(helper, channel, be.sampledTemperature(), be.sampledHumidity(),
            "Bumbliary NORTH thermometer");

        InteractionResult up = useWithItem(player, absolute, Direction.UP, thermometer);
        helper.assertTrue(up.consumesAction(),
            "a Bumbliary thermometer click on the top must consume the action");
        helper.assertTrue(!(player.containerMenu instanceof BumbliaryMenu),
            "a thermometer top reading must not open the Bumbliary menu");
        assertThermometerReading(helper, channel, be.sampledTemperature(), be.sampledHumidity(),
            "Bumbliary UP thermometer");
        helper.assertTrue(be.machineState().breedingCountDown() == countdownBefore,
            "a thermometer reading must not anger the swarm");
        helper.assertTrue(player.getMainHandItem().getCount() == 1,
            "the thermometer must not be consumed by the reading");
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "the thermometer reading replaced the Bumbliary block entity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void capabilityLookupMatchesBumbliaryAutomationContract(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        be.inventory().setStackInSlot(BumbliaryInventory.COMB_SLOTS[0],
            new ItemStack(Gt6BumbleCombs.item(BumbleComb.HONEY), 2));
        be.inventory().setStackInSlot(BumbliaryInventory.DEAD_SLOTS[0],
            queenStack(new BumbleBee(20, BumbleMeta.DEAD, false, GENES)));

        for (Direction side : Direction.values()) {
            IItemHandler provider = helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, absolute, side);
            helper.assertTrue(provider != null,
                "Bumbliary item capability missing on " + side);
            helper.assertTrue(provider.getSlots() == BumbliaryInventory.DEAD_SLOTS.length,
                "basic Bumbliary capability must expose only the dead slots, got "
                    + provider.getSlots());
        }
        IItemHandler unsided = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, null);
        helper.assertTrue(unsided != null,
            "Bumbliary item capability missing for an unsided lookup");

        IItemHandler north = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, Direction.NORTH);
        helper.assertTrue(north != null, "Bumbliary NORTH capability missing");
        helper.assertTrue(north.getStackInSlot(0).is(Gt6BumbleItems.DEAD.get()),
            "the capability must see the stored dead bee at automation slot 0");
        ItemStack offered = new ItemStack(Gt6BumbleItems.DRONE.get());
        helper.assertTrue(north.insertItem(0, offered.copy(), false).getCount() == offered.getCount(),
            "Bumbliary automation must refuse inserts through the capability");
        helper.assertTrue(north.extractItem(0, 1, false).is(Gt6BumbleItems.DEAD.get()),
            "Bumbliary automation must extract the dead bee through the capability");
        helper.assertTrue(be.inventory().getStackInSlot(BumbliaryInventory.DEAD_SLOTS[0]).isEmpty(),
            "the capability extraction must clear the inventory dead slot");
        helper.assertTrue(be.inventory().getStackInSlot(BumbliaryInventory.COMB_SLOTS[0])
                .is(Gt6BumbleCombs.item(BumbleComb.HONEY)),
            "the basic Bumbliary capability must not expose comb slots");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void capabilityLookupExposesBumblelyzerSidedInventoryViews(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLELYZERS.get(0).get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumblelyzerBlockEntity be)) {
            throw new GameTestAssertException("Bumblelyzer BlockEntity missing");
        }
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        Direction facing = helper.getLevel().getBlockState(absolute)
            .getValue(HorizontalDirectionalBlock.FACING);
        IItemHandler up = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, Direction.UP);
        IItemHandler down = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, Direction.DOWN);
        IItemHandler left = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, facing.getClockWise());
        IItemHandler right = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, facing.getCounterClockWise());
        IItemHandler unsided = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, null);
        helper.assertTrue(up != null && down != null && left != null && right != null,
            "Bumblelyzer must expose item capabilities on UP/DOWN and both facing-relative sides");
        helper.assertTrue(unsided != null,
            "Bumblelyzer must keep the unsided raw inventory capability");
        helper.assertTrue(helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, absolute, facing) == null,
            "Bumblelyzer front face must expose no item capability");
        helper.assertTrue(helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, absolute, facing.getOpposite()) == null,
            "Bumblelyzer back face must expose no item capability");

        ItemStack drone = new ItemStack(Gt6BumbleItems.DRONE.get());
        helper.assertTrue(up.insertItem(BumblelyzerMenu.SLOT_BEE, drone.copy(), false).isEmpty(),
            "UP must accept a bee through the capability");
        helper.assertTrue(be.inventory().getStackInSlot(BumblelyzerMenu.SLOT_BEE).getCount() == 1,
            "the UP capability insert must reach slot 0");
        helper.assertTrue(up.extractItem(BumblelyzerMenu.SLOT_BEE, 1, false).isEmpty(),
            "the UP input view must refuse extraction");
        helper.assertTrue(up.insertItem(BumblelyzerMenu.SLOT_BEE,
                new ItemStack(Items.COBBLESTONE), false).getCount() == 1,
            "the UP input view must keep the bee slot identity gate");
        helper.assertTrue(left.insertItem(BumblelyzerMenu.SLOT_BEE, drone.copy(), false).isEmpty(),
            "the facing-relative LEFT side must accept a bee through the capability");
        helper.assertTrue(be.inventory().getStackInSlot(BumblelyzerMenu.SLOT_BEE).getCount() == 2,
            "the LEFT capability insert must stack into slot 0");
        helper.assertTrue(up.getSlots() == 2 && left.getSlots() == 2
                && down.getSlots() == 1 && right.getSlots() == 1,
            "Bumblelyzer input views expose two slots and output views expose one");
        helper.assertTrue(left.extractItem(BumblelyzerMenu.SLOT_BEE, 1, false).isEmpty(),
            "the input view must refuse extraction");

        be.inventory().setStackInSlot(BumblelyzerMenu.SLOT_OUTPUT,
            new ItemStack(Gt6BumbleItems.DRONE.get(), 2));
        helper.assertTrue(down.extractItem(0, 1, false).getCount() == 1,
            "DOWN must extract one bee through the capability");
        helper.assertTrue(right.extractItem(0, 1, false).getCount() == 1,
            "the facing-relative RIGHT output view must extract the second output bee");
        helper.assertTrue(be.inventory().getStackInSlot(BumblelyzerMenu.SLOT_OUTPUT).isEmpty(),
            "capability extraction must clear the output slot");
        helper.assertTrue(unsided.getStackInSlot(BumblelyzerMenu.SLOT_BEE).getCount() == 2,
            "the unsided capability must see the raw inventory input stack");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void scoopOpensScoopMenuOnBumbliaryTopOnly(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        ItemStack scoop = catalogTool("standalone_tool_scoop");
        long countdownBefore = be.machineState().breedingCountDown();

        InteractionResult north = useWithItem(player, absolute, Direction.NORTH, scoop);
        helper.assertTrue(!north.consumesAction(),
            "a non-top scoop click must not consume the action");
        helper.assertTrue(!(player.containerMenu instanceof BumbliaryMenu),
            "a non-top scoop click must not open the scoop menu");
        helper.assertTrue(be.machineState().breedingCountDown() == countdownBefore,
            "a non-top scoop click must not anger the swarm");

        InteractionResult up = useWithItem(player, absolute, Direction.UP, scoop);
        helper.assertTrue(up.consumesAction(),
            "a survival top scoop click must consume the action");
        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "a survival top scoop click must open the Bumbliary scoop menu");
        BumbliaryMenu menu = (BumbliaryMenu) player.containerMenu;
        helper.assertTrue(menu.scoop(), "the scoop tool must open the scoop variant");
        helper.assertTrue(menu.breedingCountDown() == BumbliaryLogic.ANGER_COOLDOWN_BASIC,
            "a survival scoop click must anger the swarm, got " + menu.breedingCountDown());
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "the scoop menu replaced the Bumbliary block entity");
        helper.assertTrue(player.getMainHandItem().getCount() == 1,
            "the scoop must not be consumed by a refused or successful click");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void creativeTopClickOpensScoopMenuWithoutAnger(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(player.isCreative(), "test player must be creative for the scoop branch");
        long countdownBefore = be.machineState().breedingCountDown();

        InteractionResult emptyHand = use(player, absolute, Direction.UP);
        helper.assertTrue(emptyHand.consumesAction(),
            "a creative empty-hand top click must consume the action");
        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "a creative top click must open the Bumbliary menu");
        BumbliaryMenu menu = (BumbliaryMenu) player.containerMenu;
        helper.assertTrue(menu.scoop(), "a creative top click must open the scoop variant");
        helper.assertTrue(be.machineState().breedingCountDown() == countdownBefore,
            "a creative top click must not anger the swarm");
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "a creative top click replaced the Bumbliary block entity");

        player.closeContainer();
        ItemStack scoop = catalogTool("standalone_tool_scoop");
        InteractionResult scoopClick = useWithItem(player, absolute, Direction.UP, scoop);
        helper.assertTrue(scoopClick.consumesAction(),
            "a creative top scoop click must consume the action");
        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "a creative top scoop click must open the Bumbliary scoop menu");
        BumbliaryMenu scoopMenu = (BumbliaryMenu) player.containerMenu;
        helper.assertTrue(scoopMenu.scoop(),
            "a creative top scoop click must open the scoop variant");
        helper.assertTrue(scoopMenu.breedingCountDown() == countdownBefore,
            "a creative top scoop click must not anger the swarm");
        helper.assertTrue(player.getMainHandItem().getCount() == 1,
            "a creative scoop click must not consume the scoop");
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "a creative scoop click replaced the Bumbliary block entity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void thermometerReadsHiveWithoutReplacingIt(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLE_HIVE.get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof
            org.gt6modern.neoforge.block.BumbleHiveBlockEntity be)) {
            throw new GameTestAssertException("BumbleHive BlockEntity missing");
        }
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        GameTestPlayers.RealPlayer real = GameTestPlayers.realPlayerWithChannel(helper);
        ServerPlayer player = real.player();
        EmbeddedChannel channel = real.channel();
        ItemStack thermometer = catalogTool("standalone_multi_item_random_tools_10000");
        Biome biome = helper.getLevel().getBiome(absolute).value();
        long expectedKelvin = Math.max(1L, (long) (270 + biome.getBaseTemperature() * 20));
        float expectedHumidity = biome.getModifiedClimateSettings().downfall();

        drainChatPackets(channel);
        InteractionResult north = useWithItem(player, absolute, Direction.NORTH, thermometer);
        helper.assertTrue(north.consumesAction(),
            "a hive thermometer click on a side must consume the action");
        assertThermometerReading(helper, channel, expectedKelvin, expectedHumidity,
            "hive NORTH thermometer");

        InteractionResult up = useWithItem(player, absolute, Direction.UP, thermometer);
        helper.assertTrue(up.consumesAction(),
            "a hive thermometer click on the top must consume the action");
        assertThermometerReading(helper, channel, expectedKelvin, expectedHumidity,
            "hive UP thermometer");
        helper.assertTrue(helper.getLevel().getBlockState(absolute).is(Gt6Blocks.BUMBLE_HIVE.get()),
            "a hive thermometer reading must not replace the hive block");
        helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
            "a hive thermometer reading replaced the hive block entity");
        helper.assertTrue(!(player.containerMenu instanceof BumbliaryMenu),
            "a hive thermometer reading must not open the Bumbliary menu");
        helper.assertTrue(player.getMainHandItem().getCount() == 1,
            "the thermometer must not be consumed by the hive reading");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void registeredTickerDrivesPlacedBumblelyzer(GameTestHelper helper) {
        helper.setBlock(LOCAL_POS, Gt6Blocks.BUMBLELYZERS.get(0).get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumblelyzerBlockEntity be)) {
            throw new GameTestAssertException("Bumblelyzer BlockEntity missing");
        }
        fillScanningInputs(be);
        charge(be, 1024);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getLevel().getBlockEntity(absolute) == be,
                "ticking replaced the Bumblelyzer block entity");
            helper.assertTrue(be.inventory().getStackInSlot(BumblelyzerMenu.SLOT_BEE).isEmpty(),
                "registered ticker did not consume the queued bee");
            helper.assertTrue(be.energyBuffer().storedUnits() < 1024,
                "registered ticker did not consume energy");
            BumblelyzerVisualState state = helper.getLevel().getBlockState(absolute)
                .getValue(BumblelyzerBlock.VISUAL_STATE);
            helper.assertTrue(state == BumblelyzerVisualState.ACTIVE,
                "registered ticker did not advance the visual state, got " + state);
            helper.succeed();
        });
    }

    private static BumbliaryBlockEntity placeBumbliary(GameTestHelper helper, boolean advanced) {
        helper.setBlock(LOCAL_POS, (advanced ? Gt6Blocks.BUMBLIARY_ADVANCED : Gt6Blocks.BUMBLIARY).get());
        if (!(helper.getBlockEntity(LOCAL_POS) instanceof BumbliaryBlockEntity be)) {
            throw new GameTestAssertException("Bumbliary BlockEntity missing");
        }
        return be;
    }

    private static InteractionResult use(ServerPlayer player, BlockPos absolute, Direction side) {
        player.setPos(absolute.getX() + 2.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        return player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(absolute.getCenter().add(
                side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5),
                side, absolute, false));
    }

    private static InteractionResult useWithItem(ServerPlayer player, BlockPos absolute, Direction side,
        ItemStack stack) {
        player.setPos(absolute.getX() + 2.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player.gameMode.useItemOn(player, player.serverLevel(), stack,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(absolute.getCenter().add(
                side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5),
                side, absolute, false));
    }

    private static List<ClientboundSystemChatPacket> drainChatPackets(EmbeddedChannel channel) {
        List<ClientboundSystemChatPacket> chats = new ArrayList<>();
        Object outbound;
        while ((outbound = channel.readOutbound()) != null) {
            if (outbound instanceof ClientboundSystemChatPacket chat) {
                chats.add(chat);
            }
        }
        return chats;
    }

    private static void assertThermometerReading(GameTestHelper helper, EmbeddedChannel channel,
        long kelvin, float humidity, String context) {
        List<ClientboundSystemChatPacket> chats = drainChatPackets(channel);
        helper.assertTrue(chats.size() == 1,
            context + " must send exactly one system chat packet, got " + chats.size());
        ClientboundSystemChatPacket chat = chats.get(0);
        helper.assertTrue(!chat.overlay(),
            context + " reading must use chat, not the action bar");
        helper.assertTrue(chat.content().getContents() instanceof TranslatableContents,
            context + " must send the thermometer translation");
        TranslatableContents contents = (TranslatableContents) chat.content().getContents();
        helper.assertTrue("message.gt6modern.bumble.thermometer".equals(contents.getKey()),
            context + " used wrong translation key " + contents.getKey());
        Object[] args = contents.getArgs();
        helper.assertTrue(args.length == 2
                && Long.toString(kelvin).equals(args[0])
                && Float.toString(humidity).equals(args[1]),
            context + " sent wrong args " + java.util.Arrays.toString(args)
                + ", expected [" + kelvin + ", " + humidity + "]");
    }

    private static ItemStack catalogTool(String path) {
        return new ItemStack(Gt6Items.catalogStandaloneItems().get(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path)).get());
    }

    private static void fillScanningInputs(BumblelyzerBlockEntity be) {
        be.inventory().setStackInSlot(BumblelyzerMenu.SLOT_BEE, bee(false));
        be.inventory().setStackInSlot(BumblelyzerMenu.SLOT_PLATE, plate());
        be.tank().fill(
            new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("honey")).get(), 1000),
            IFluidHandler.FluidAction.EXECUTE);
    }

    private static ItemStack bee(boolean scanned) {
        ItemStack stack = new ItemStack(Gt6BumbleItems.DRONE.get());
        stack.set(Gt6DataComponents.BUMBLE_SPECIES.get(),
            BumbleSpeciesCatalog.all().get(0).id());
        stack.set(Gt6DataComponents.BUMBLE_SCANNED.get(), scanned);
        return stack;
    }

    private static BumbleBee queenBee() {
        return new BumbleBee(0, BumbleMeta.QUEEN, false, GENES);
    }

    private static void seedSemanticRoyal(BumbliaryBlockEntity be) {
        BumbleBee royal = queenBee();
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL, queenStack(royal));
        be.machineState().inventory().setRoyal(royal);
    }

    private static ItemStack queenStack(BumbleBee royal) {
        return new BumbliaryInventoryAdapter(new ItemStackHandler(36), new Random())
            .stack(royal, 1);
    }

    private static void equipHazmat(ServerPlayer player, String family) {
        player.setItemSlot(EquipmentSlot.HEAD, armor(family, "head"));
        player.setItemSlot(EquipmentSlot.CHEST, armor(family, "chest"));
        player.setItemSlot(EquipmentSlot.LEGS, armor(family, "legs"));
        player.setItemSlot(EquipmentSlot.FEET, armor(family, "boots"));
    }

    private static ItemStack armor(String family, String part) {
        return new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,
                "standalone_armor_hazmat_" + family + "_" + part)));
    }

    private static ItemStack plate() {
        Item item = Gt6Items.catalogFormItems().get(ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "form_plate_tiny")).get();
        ItemStack stack = new ItemStack(item);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:paper");
        return stack;
    }

    private static void charge(BumblelyzerBlockEntity be, long units) {
        be.energyBuffer().receive(new EnergyPacket(ELECTRICITY,
            be.maximumInputUnits(), units / be.maximumInputUnits()), false);
    }
}
