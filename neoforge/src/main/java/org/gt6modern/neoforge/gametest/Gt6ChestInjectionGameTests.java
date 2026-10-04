// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.loot.Gt6VanillaChestLoot;
import org.gt6modern.neoforge.loot.LootRefResolver;

/**
 * Native regression: after resource reload all ten chest injections are part of
 * the production global loot modifier chain. The loaded modifiers are exercised
 * only through {@link CommonHooks#modifyLoot(ResourceLocation, ObjectArrayList,
 * LootContext)}; appended loot must belong to the exact original category with
 * the legacy count band.
 *
 * <p>Note: the loaded modifier mutates and returns the same backing list, so
 * the pre-injection size must be captured before the call and never re-read
 * from the list.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class Gt6ChestInjectionGameTests {

    private static final long SEED = 20261002L;
    private static final ResourceLocation CONTROL_TABLE =
        ResourceLocation.parse("minecraft:chests/shipwreck_treasure");

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allChestInjectionsLoadAndAppendOriginalCategoryLoot(GameTestHelper helper) {
        for (var entry : Gt6VanillaChestLoot.VANILLA_TABLES.entrySet()) {
            String category = entry.getKey();
            ResourceLocation table = ResourceLocation.parse(entry.getValue());
            assertAppendsOriginalCategoryLoot(helper, category, table);
        }
        assertControlTableGetsNoLoot(helper);
        helper.succeed();
    }

    private static void assertAppendsOriginalCategoryLoot(
        GameTestHelper helper, String category, ResourceLocation table) {
        var pool = Gt6VanillaChestLoot.injections(category);
        if (pool.isEmpty()) {
            throw new GameTestAssertException("empty core pool for " + category);
        }

        ItemStack sentinel = new ItemStack(Items.STONE, 3);
        ObjectArrayList<ItemStack> before = new ObjectArrayList<>();
        before.add(sentinel.copy());

        // Capture the baseline size before the modifier may mutate/return the same list.
        final int originalSize = before.size();

        ObjectArrayList<ItemStack> after = CommonHooks.modifyLoot(
            table, before, newContext(helper));

        int appended = after.size() - originalSize;
        if (appended < 1 || appended > 2) {
            throw new GameTestAssertException(
                "expected 1..2 appended stacks for " + category + " but got " + appended);
        }
        assertSentinelConserved(category, after, sentinel);

        for (int i = originalSize; i < after.size(); i++) {
            ItemStack injected = after.get(i);
            if (injected.isEmpty()) {
                throw new GameTestAssertException("empty injected stack for " + category);
            }
            assertMatchesResolvableEntry(category, pool, injected);
        }
    }

    /** The injected stack must equal a resolvable entry of the exact category, count within band. */
    private static void assertMatchesResolvableEntry(
        String category, List<Gt6VanillaChestLoot.Injection> pool, ItemStack injected) {
        for (Gt6VanillaChestLoot.Injection injection : pool) {
            if (!Gt6VanillaChestLoot.resolvable(injection)) {
                continue;
            }
            ItemStack expected = LootRefResolver.resolve(injection.ref());
            if (expected == null) {
                continue;
            }
            if (!ItemStack.isSameItemSameComponents(expected, injected)) {
                continue;
            }
            if (injected.getCount() >= injection.minCount()
                && injected.getCount() <= injection.maxCount()) {
                return;
            }
        }
        throw new GameTestAssertException("injected stack not from resolvable category pool: "
            + category + " => " + injected);
    }

    private static void assertControlTableGetsNoLoot(GameTestHelper helper) {
        ItemStack sentinel = new ItemStack(Items.STONE, 3);
        ObjectArrayList<ItemStack> before = new ObjectArrayList<>();
        before.add(sentinel.copy());

        // Capture the baseline size before the modifier may mutate/return the same list.
        final int originalSize = before.size();

        ObjectArrayList<ItemStack> after = CommonHooks.modifyLoot(
            CONTROL_TABLE, before, newContext(helper));
        if (after.size() != originalSize) {
            throw new GameTestAssertException(
                "non-target table injected loot: " + (after.size() - originalSize));
        }
        assertSentinelConserved("control table", after, sentinel);
    }

    private static void assertSentinelConserved(
        String label, ObjectArrayList<ItemStack> after, ItemStack sentinel) {
        if (after.isEmpty() || !ItemStack.isSameItemSameComponents(after.get(0), sentinel)) {
            throw new GameTestAssertException("sentinel stack was not conserved for " + label);
        }
        if (after.get(0).getCount() != sentinel.getCount()) {
            throw new GameTestAssertException("sentinel count changed for " + label);
        }
    }

    private static LootContext newContext(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(new Vec3(1, 1, 1)))
            .create(LootContextParamSets.CHEST);
        return new LootContext.Builder(params)
            .withOptionalRandomSeed(SEED)
            .create(java.util.Optional.empty());
    }
}
