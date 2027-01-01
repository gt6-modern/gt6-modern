// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleCombat;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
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
import org.gt6modern.neoforge.entity.BumbleDamage;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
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

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void queenStingsUnprotectedSurvivalPlayerOnTopClick(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BumbleBee royal = queenBee();
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL, queenStack(royal));
        be.machineState().inventory().setRoyal(royal);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
        player.setHealth(player.getMaxHealth());
        float before = player.getHealth();

        use(player, absolute, Direction.UP);

        helper.assertTrue(player.containerMenu instanceof BumbliaryMenu,
            "the stinging top click must still open the Bumbliary menu");
        helper.assertTrue(be.machineState().breedingCountDown()
                == BumbliaryLogic.ANGER_COOLDOWN_BASIC,
            "the stinging top click must anger the swarm");
        ServerPlayer directProbe = GameTestPlayers.realPlayer(helper);
        directProbe.setHealth(directProbe.getMaxHealth());
        boolean directSting = be.sting(helper.getLevel(), directProbe);
        ServerPlayer genericProbe = GameTestPlayers.realPlayer(helper);
        genericProbe.setHealth(genericProbe.getMaxHealth());
        boolean genericHurt = genericProbe.hurt(
            helper.getLevel().damageSources().generic(), 1.0F);
        ServerPlayer sourceProbe = GameTestPlayers.realPlayer(helper);
        sourceProbe.setHealth(sourceProbe.getMaxHealth());
        boolean sourceHurt = sourceProbe.hurt(
            BumbleDamage.source(helper.getLevel()), 1.0F);
        int attackDamage = BumbleCombat.attack(queenBee().meta(),
            new BumbleCombat.Target(false, false, false, false, true)).damage();
        helper.assertTrue(player.getHealth() == before - 1.0F,
            "an unprotected survival player must take one base sting damage, health="
                + player.getHealth() + ", royal=" + be.machineState().inventory().royal()
                + ", instabuild=" + player.getAbilities().instabuild
                + ", invulnerable=" + player.getAbilities().invulnerable
                + ", invulnerableTime=" + player.invulnerableTime
                + ", lastDamageSource=" + player.getLastDamageSource()
                + ", directSting=" + directSting + ", directHealth=" + directProbe.getHealth()
                + ", genericHurt=" + genericHurt + ", genericHealth=" + genericProbe.getHealth()
                + ", sourceHurt=" + sourceHurt + ", sourceHealth=" + sourceProbe.getHealth()
                + ", attackDamage=" + attackDamage);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void fullInsectHazmatPreventsQueenSting(GameTestHelper helper) {
        BumbliaryBlockEntity be = placeBumbliary(helper, false);
        BumbleBee royal = queenBee();
        be.inventory().setStackInSlot(BumbliaryInventory.SLOT_ROYAL, queenStack(royal));
        be.machineState().inventory().setRoyal(royal);
        BlockPos absolute = helper.absolutePos(LOCAL_POS);
        ServerPlayer player = GameTestPlayers.realPlayer(helper);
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

    private static void use(ServerPlayer player, BlockPos absolute, Direction side) {
        player.setPos(absolute.getX() + 2.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(absolute.getCenter().add(
                side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5),
                side, absolute, false));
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
