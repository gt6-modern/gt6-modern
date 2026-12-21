// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/**
 * Source anvil output conversion must roll {@code outputChances} (units 0..10000, see
 * UniversalProcessingRecipe validation). A focused domain with one recipe proves the
 * deterministic endpoints: a guaranteed output always appears, a zero-chance output never does.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilChanceReviewGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos ANVIL = new BlockPos(3, 1, 3);
    private static final String DOMAIN = "gametest_anvil_chance_endpoints";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerRollsSourceChanceEndpointsDeterministically(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper);
        var player = survivalPlayer(helper, pos);
        installChanceDomain(level.registryAccess());
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_curved", 1), 0.25);
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ring", 1), 0.75);
        require(player.getMainHandItem().isEmpty(), "chance fixture did not fill both physical slots");
        var hammer = hammer();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, level, hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1)) == 1,
            "the 100% chance output must appear exactly once per action");
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1)) == 0,
            "the 0% chance output must never be converted into a real stack");
        require(remainingItems(level, pos) == 0, "the action must consume both physical input slots");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void automaticHammerRollsSourceChanceEndpointsDeterministically(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper);
        var player = survivalPlayer(helper, pos);
        installChanceDomain(level.registryAccess());
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_curved", 1), 0.25);
        insert(player, helper, pos, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ring", 1), 0.75);
        require(player.getMainHandItem().isEmpty(), "automatic chance fixture did not fill both physical slots");
        long spent = ((ToolAnvilBlockEntity) level.getBlockEntity(pos)).hammerAutomatically(1_000_000L);
        require(spent > 0, "the automatic callback must accept the focused chance recipe");
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1)) == 1,
            "the automatic conversion must produce the 100% chance output exactly once");
        require(count(helper, player, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot_double", 1)) == 0,
            "the automatic conversion must never materialize the 0% chance output");
        require(remainingItems(level, pos) == 0, "the automatic action must consume both physical input slots");
        helper.succeed();
    }

    /** Installed only inside test execution; the idempotent duplicate-domain guard keeps reruns safe. */
    private static void installChanceDomain(HolderLookup.Provider registries) {
        try {
            UniversalProcessingRecipeManager.registerReloadingDomain(DOMAIN, provider -> List.of(chanceRecipe()));
        } catch (IllegalArgumentException alreadyInstalled) { }
        // Publish only this fixture, not a global tag generation that resets native projections.
        UniversalProcessingRecipeManager.instance().replaceReloadingDomains(
            Map.of(DOMAIN, List.of(chanceRecipe())), registries);
    }

    private static UniversalProcessingRecipe chanceRecipe() {
        var inputs = List.of(
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("copper"), "plate_curved"), 1),
            new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("copper"), "ring"), 1));
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("gametest/anvil_chance_endpoints"),
            RecipeMapId.gt6Modern("anvil"), inputs, List.of(semanticStack("plate", 1), semanticStack("ingot_double", 1)),
            List.of(10000, 0), List.of(), List.of(), 64,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 64), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    /** copper plate_curved + copper ring matches no production anvil recipe (198 is +EmptySlot, 188 is ring+ring). */
    private static RecipeItemStack semanticStack(String form, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:copper\"");
        return new RecipeItemStack(org.gt6modern.core.content.MaterialFormKeys.formItemId(form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static int remainingItems(net.minecraft.world.level.Level level, BlockPos pos) {
        var saved = level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess());
        return saved.getCompound("gt6modern_tool_anvil").getCompound("inventory")
            .getList("Items", Tag.TAG_COMPOUND).size();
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

    private static void insert(ServerPlayer player, GameTestHelper helper, BlockPos pos, ItemStack stack, double x) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
    }

    private static ItemStack hammer() {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        return stack;
    }

    private static long count(GameTestHelper helper, Player player, ItemStack sample) {
        long total = 0;
        for (var stack : player.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(stack, sample)) total += stack.getCount();
        }
        for (var entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(ANVIL)).inflate(4))) {
            if (ItemStack.isSameItemSameComponents(entity.getItem(), sample)) total += entity.getItem().getCount();
        }
        return total;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
