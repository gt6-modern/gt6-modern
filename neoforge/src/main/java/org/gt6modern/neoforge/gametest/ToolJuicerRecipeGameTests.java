// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.machine.ToolJuicerBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Uses F05's real startup domain; no test recipe/provider registration is allowed here. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolJuicerRecipeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final RecipeMapId MAP = RecipeMapId.parse("gt6modern:juicer");

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void startupCodRecipeProducesActualFishDustAndOilWithExactFatigueAndOutputThreshold(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 3));
        float fatigue = player.getFoodData().getExhaustionLevel();
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(player.getMainHandItem().getCount() == 2 && fishDust(player.getInventory().items) == 1,
            "real F05 cod recipe failed to consume one physical hand item and award fish_raw dust");
        var fluid = juicer.fluidHandler().getFluidInTank(0);
        require(fluid.getAmount() == 1000 && BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString().equals("gt6modern:fish_oil"),
            "Food413 Juicer output must be actual fish_oil 1000 mB");
        require(Math.abs(player.getFoodData().getExhaustionLevel() - fatigue - .0512F) < .00001F,
            "Juicer fatigue did not use source 16 KU * 32 ticks / 10000");
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(juicer.fluidHandler().getFluidInTank(0).getAmount() == 2000 && fishDust(player.getInventory().items) == 2,
            "stored1000/output1000 must still pass source max(1000,1+output) threshold");
        var before = juicer.snapshot();
        float blockedFatigue = player.getFoodData().getExhaustionLevel();
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(juicer.snapshot().equals(before) && player.getMainHandItem().getCount() == 1
            && fishDust(player.getInventory().items) == 2 && player.getFoodData().getExhaustionLevel() == blockedFatigue,
            "blocked third batch consumed input, awarded output or charged fatigue");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void offhandSourceRecipeDropsActualByproductWhenMainInventoryIsFull(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++)
            player.getInventory().items.set(slot, new ItemStack(Items.COBBLESTONE, 64));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.COD, 2));
        use(helper, juicer, player, InteractionHand.OFF_HAND);
        require(player.getOffhandItem().is(Items.COD) && player.getOffhandItem().getCount() == 1,
            "Juicer consumed the wrong physical hand slot");
        require(player.getInventory().items.stream().allMatch(stack -> stack.is(Items.COBBLESTONE) && stack.getCount() == 64),
            "Juicer rewrote full main inventory while consuming offhand");
        long dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3))
            .stream().map(ItemEntity::getItem).filter(ToolJuicerRecipeGameTests::isFishDust).mapToLong(ItemStack::getCount).sum();
        require(dropped == 1 && juicer.fluidHandler().getFluidInTank(0).getAmount() == 1000,
            "source ST.give overflow did not yield exactly one dropped fish dust alongside oil");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void actualRecipeOutputPersistsWithoutRepeatingInputOrProductAndUpdatesDisplayedFluid(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD));
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        var saved = juicer.saveWithoutMetadata(helper.getLevel().registryAccess());
        var restored = new ToolJuicerBlockEntity(juicer.getBlockPos(), juicer.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(restored.snapshot().equals(juicer.snapshot()) && fishDust(player.getInventory().items) == 1,
            "restoring a completed Juicer batch changed its products");
        var displayed = juicer.getModelData().get(ToolJuicerBlockEntity.DISPLAY_FLUID);
        require(displayed != null && displayed.orElseThrow().toString().equals("gt6modern:fish_oil"),
            "real recipe output did not become the model's displayed fluid");
        juicer.fluidHandler().drain(1000, FluidAction.EXECUTE);
        var empty = juicer.getModelData().get(ToolJuicerBlockEntity.DISPLAY_FLUID);
        require(empty != null && empty.isEmpty() && fishDust(player.getInventory().items) == 1,
            "draining real output left stale display or repeated the item reward");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void creativeJuicingStillConsumesSourceIngredientButDoesNotChargeExhaustion(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 2));
        float before = player.getFoodData().getExhaustionLevel();
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(player.getMainHandItem().is(Items.COD) && player.getMainHandItem().getCount() == 1
            && fishDust(player.getInventory().items) == 1 && juicer.fluidHandler().getFluidInTank(0).getAmount() == 1000,
            "Juicer introduced creative input exemption absent from source isRecipeInputEqual(true)");
        require(player.getFoodData().getExhaustionLevel() == before, "creative player was charged source fatigue");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void miningFatigueMultipliesTheSourceManualExhaustion(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
            net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 200, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD));
        float before = player.getFoodData().getExhaustionLevel();
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(fishDust(player.getInventory().items) == 1
            && Math.abs(player.getFoodData().getExhaustionLevel() - before - .1024F) < .00001F,
            "UT.Entities.exhaust/pot1Fatique did not double work exhaustion under Mining Fatigue I");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void fakePlayerCannotRunTheSourceHandOnlyJuicer(GameTestHelper helper) {
        requireSourceRecipe(helper);
        var juicer = place(helper);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
            new com.mojang.authlib.GameProfile(java.util.UUID.fromString("6a534111-e6c6-4f82-bca8-941fe610f908"), "JuicerTest"));
        require(player instanceof net.neoforged.neoforge.common.util.FakePlayer,
            "negative player fixture is not actually a FakePlayer");
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD));
        use(helper, juicer, player, InteractionHand.MAIN_HAND);
        require(player.getMainHandItem().is(Items.COD) && player.getMainHandItem().getCount() == 1
            && juicer.fluidHandler().getFluidInTank(0).isEmpty(),
            "Juicer ignored source UT.Entities.isPlayer fake-player exclusion");
        helper.succeed();
    }

    private static net.minecraft.server.level.ServerPlayer realPlayer(GameTestHelper helper) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        require(!(player instanceof net.neoforged.neoforge.common.util.FakePlayer),
            "positive Juicer fixture must be ServerPlayer and must not be FakePlayer");
        return player;
    }
    private static void requireSourceRecipe(GameTestHelper helper) {
        var input = new ItemStackRecipeAdapter().toRecipeInput(new ItemStack(Items.COD), helper.getLevel().registryAccess()).orElseThrow();
        var found = UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess())
            .findManual(MAP, List.of(input), List.of(), 32);
        require(found.isPresent() && found.get().recipe().id().toString().equals("gt6modern:juicer/f05_fish_cod"),
            "F05 real startup Juicer domain is absent; do not substitute a test-only recipe");
    }
    private static ToolJuicerBlockEntity place(GameTestHelper helper) {
        var relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32722")));
        var entity = helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        require(entity instanceof ToolJuicerBlockEntity, "Juicer still uses a generic block entity");
        return (ToolJuicerBlockEntity) entity;
    }
    private static void use(GameTestHelper helper, ToolJuicerBlockEntity juicer,
            net.minecraft.server.level.ServerPlayer player, InteractionHand hand) {
        var pos = juicer.getBlockPos();
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(hand), hand,
            new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.8, .25, .8), Direction.UP, pos, false));
    }
    private static boolean isFishDust(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("gt6modern:form_dust")
            && "gt6modern:fish_raw".equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()));
    }
    private static int fishDust(List<ItemStack> inventory) { return inventory.stream().filter(ToolJuicerRecipeGameTests::isFishDust).mapToInt(ItemStack::getCount).sum(); }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
