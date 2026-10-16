// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolAnvilRules;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/**
 * Source anvil potion factors. Legacy MultiTileEntityAnvil.java119-124 exhausts work / 5000 *
 * pot1Fatigue and charges ceil(max(10000, ceil(max(1, work) / 4)) * pot1Fatigue / pot1Haste),
 * where pot1 is amplifier + 2 (baseline 1). Mining fatigue I doubles both durability cost and
 * exhaustion; haste I halves the durability cost and leaves exhaustion unchanged.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilPotionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos ANVIL = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void fatigueIDoublesDurabilityCostAndExhaustion(GameTestHelper helper) {
        BlockPos pos = placeAnvil(helper);
        long work = recipeWork(helper.getLevel());
        Result baseline = hammerOnce(helper, pos, null);
        Result fatigued = hammerOnce(helper, pos, new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0));
        require(baseline.durabilityLoss == ToolAnvilRules.actionWork(work, 1, 1),
            "baseline anvil hammer must charge the source action work");
        require(fatigued.durabilityLoss == ToolAnvilRules.actionWork(work, 2, 1),
            "mining fatigue I must double the anvil durability cost (pot1 = amplifier + 2)");
        require(within(fatigued.exhaustion, work / 5000.0F * 2.0F),
            "mining fatigue I must double player exhaustion (work / 5000 * pot1Fatigue)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void hasteIHalvesDurabilityCostWithoutChangingExhaustion(GameTestHelper helper) {
        BlockPos pos = placeAnvil(helper);
        long work = recipeWork(helper.getLevel());
        Result baseline = hammerOnce(helper, pos, null);
        Result hasted = hammerOnce(helper, pos, new MobEffectInstance(MobEffects.DIG_SPEED, 200, 0));
        require(baseline.durabilityLoss == ToolAnvilRules.actionWork(work, 1, 1),
            "baseline anvil hammer must charge the source action work");
        require(hasted.durabilityLoss == ToolAnvilRules.actionWork(work, 1, 2),
            "haste I must halve the anvil durability cost (durability = base * pot1Fatigue / pot1Haste)");
        require(within(hasted.exhaustion, work / 5000.0F),
            "haste must not change player exhaustion (only fatigue multiplies work / 5000)");
        helper.succeed();
    }

    /** Same anvil-map lookup as ToolAnvilBlockEntity.hammer, so the tested work is the real recipe work. */
    private static long recipeWork(Level level) {
        ItemStack ingotDouble = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1);
        var input = new ItemStackRecipeAdapter().toRecipeInput(ingotDouble, level.registryAccess());
        if (input.isEmpty()) throw new GameTestAssertException("copper ingot_double has no recipe input");
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(RecipeMapId.gt6Modern("anvil"),
                List.of(input.get(), RecipeItemStack.emptySlot()), List.of(), Long.MAX_VALUE);
        if (found.isEmpty()) throw new GameTestAssertException("copper ingot_double -> plate anvil recipe missing");
        return ToolWork.total(found.get().recipe().durationTicks(), found.get().recipe().energy().unitsPerTick());
    }

    private static Result hammerOnce(GameTestHelper helper, BlockPos pos, MobEffectInstance effect) {
        Level level = helper.getLevel();
        ServerPlayer player = survivalPlayer(helper, pos);
        if (effect != null) player.addEffect(effect);
        insert(player, helper, pos);
        require(player.getMainHandItem().isEmpty(), "anvil potion fixture did not accept the copper ingot_double");
        long before = durability(level, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer());
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
        long after = durability(level, pos);
        return new Result(before - after, player.getFoodData().getExhaustionLevel());
    }

    private static long durability(Level level, BlockPos pos) {
        return level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess())
            .getCompound("gt6modern_tool_anvil").getLong("durability");
    }

    private static BlockPos placeAnvil(GameTestHelper helper) {
        helper.setBlock(ANVIL, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        return helper.absolutePos(ANVIL);
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper, BlockPos pos) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return player;
    }

    private static void insert(ServerPlayer player, GameTestHelper helper, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .25, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
    }

    private static ItemStack hammer() {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        return stack;
    }

    private static boolean within(float actual, float expected) {
        return Math.abs(actual - expected) < 0.001F;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Result(long durabilityLoss, float exhaustion) { }
}
