// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.machine.MortarBlock;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/**
 * Pinned MultiTileEntityMortar.java:54-176 and Loader_MultiTileEntities.java:2179-2183.
 * These tests use the real five registry entries and F04 batch-017 recipe publisher.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMortarFamilyGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] IDS = {32735, 32094, 32075, 32076, 32089};
    private static final Map<Integer, String> PESTLE_TEXTURES = Map.of(
        32735, "gt6modern:block/legacy/machines/tools/mortar/colored/pestle_steel",
        32094, "gt6modern:block/legacy/machines/tools/mortar/colored/pestle_netherite",
        32075, "gt6modern:block/legacy/machines/tools/mortar/colored/pestle_sapphire",
        32076, "gt6modern:block/legacy/machines/tools/mortar/colored/pestle_diamond",
        32089, "gt6modern:block/legacy/machines/tools/mortar/colored/pestle_amethyst"
    );

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void allFiveRegisteredMortarsProcessTheRealSourceRecipeAndKeepSourceShapes(GameTestHelper helper) {
        requireSourceRecipe(helper);
        BlockPos relative = new BlockPos(3, 1, 3);
        for (int id : IDS) {
            BlockPos pos = place(helper, relative, id);
            var state = helper.getLevel().getBlockState(pos);
            VoxelShape selected = state.getShape(helper.getLevel(), pos);
            var bounds = selected.bounds();
            require(close(bounds.minX, .125) && close(bounds.maxX, .875)
                    && close(bounds.minY, 0) && close(bounds.maxY, .375)
                    && close(bounds.minZ, .125) && close(bounds.maxZ, .875),
                "Mortar " + id + " lost the source 2..14 by 0..6 selected bounds");
            assertSourceCollision(state.getCollisionShape(helper.getLevel(), pos), id);

            ServerPlayer player = realPlayer(helper);
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GRAVEL, 2));
            use(helper, pos, player, InteractionHand.MAIN_HAND, .75, .75, Direction.UP);
            require(player.getMainHandItem().is(Items.GRAVEL)
                    && player.getMainHandItem().getCount() == 1
                    && player.getInventory().countItem(Items.FLINT) == 1,
                "registered Mortar " + id + " did not execute F04 batch-017 gravel-to-flint");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void topRecipeCornerUsesInclusiveSourceCoordinatesButSidesStillCraft(GameTestHelper helper) {
        requireSourceRecipe(helper);
        BlockPos pos = place(helper, new BlockPos(3, 1, 3), 32735);
        ServerPlayer player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GRAVEL, 4));
        use(helper, pos, player, InteractionHand.MAIN_HAND, .25, .25, Direction.UP);
        require(player.getMainHandItem().getCount() == 4 && player.getInventory().countItem(Items.FLINT) == 0,
            "source inclusive top 4/16 by 4/16 recipe-view corner executed a recipe");

        use(helper, pos, player, InteractionHand.MAIN_HAND, .2501, .25, Direction.UP);
        require(player.getMainHandItem().getCount() == 3 && player.getInventory().countItem(Items.FLINT) == 1,
            "x just beyond the source recipe-view boundary did not execute the held recipe");

        use(helper, pos, player, InteractionHand.MAIN_HAND, .25, .2501, Direction.UP);
        require(player.getMainHandItem().getCount() == 2 && player.getInventory().countItem(Items.FLINT) == 2,
            "z just beyond the source recipe-view boundary did not execute the held recipe");

        use(helper, pos, player, InteractionHand.MAIN_HAND, .25, .25, Direction.NORTH);
        require(player.getMainHandItem().getCount() == 1 && player.getInventory().countItem(Items.FLINT) == 3,
            "side activation was incorrectly treated as the top recipe-view corner");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void failedRecipeConsumesInteractionWithoutMutatingHeldItemOrWorldAndFakePlayerIsRejected(
            GameTestHelper helper) {
        requireSourceRecipe(helper);
        BlockPos relative = new BlockPos(3, 1, 3);
        BlockPos pos = place(helper, relative, 32735);
        helper.setBlock(relative.above(), Blocks.AIR);
        ServerPlayer player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 2));
        use(helper, pos, player, InteractionHand.MAIN_HAND, .75, .75, Direction.UP);
        require(player.getMainHandItem().is(Items.DIRT) && player.getMainHandItem().getCount() == 2
                && helper.getLevel().getBlockState(pos.above()).isAir(),
            "unmatched held item mutated or fell through into block placement");

        FakePlayer fake = FakePlayerFactory.get(helper.getLevel(), new GameProfile(
            UUID.fromString("f0a1da9c-bb86-4df4-a261-b657d95e0225"), "MortarTest"));
        fake.getInventory().clearContent();
        fake.setGameMode(GameType.SURVIVAL);
        fake.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GRAVEL, 2));
        use(helper, pos, fake, InteractionHand.MAIN_HAND, .75, .75, Direction.UP);
        require(fake.getMainHandItem().is(Items.GRAVEL) && fake.getMainHandItem().getCount() == 2
                && fake.getInventory().countItem(Items.FLINT) == 0,
            "Mortar ignored source UT.Entities.isPlayer FakePlayer exclusion");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void successfulRecipeChargesAbsoluteTotalWorkDividedBy250(GameTestHelper helper) {
        requireSourceRecipe(helper);
        BlockPos pos = place(helper, new BlockPos(3, 1, 3), 32735);
        ServerPlayer player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GRAVEL));
        float before = player.getFoodData().getExhaustionLevel();
        use(helper, pos, player, InteractionHand.MAIN_HAND, .75, .75, Direction.UP);
        require(player.getInventory().countItem(Items.FLINT) == 1
                && close(player.getFoodData().getExhaustionLevel() - before, 512.0F / 250.0F),
            "Mortar did not charge abs(16 * 32) / 250 source exhaustion");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void fullMainInventoryDropsOutputWhileOffhandInputAndInventoryStayConserved(GameTestHelper helper) {
        requireSourceRecipe(helper);
        BlockPos pos = place(helper, new BlockPos(3, 1, 3), 32735);
        ServerPlayer player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GRAVEL, 2));
        use(helper, pos, player, InteractionHand.OFF_HAND, .75, .75, Direction.UP);
        require(player.getOffhandItem().is(Items.GRAVEL) && player.getOffhandItem().getCount() == 1,
            "Mortar did not consume exactly one physical offhand input");
        require(player.getInventory().items.stream().allMatch(
                stack -> stack.is(Items.COBBLESTONE) && stack.getCount() == 64),
            "Mortar rewrote a full main inventory while consuming offhand");
        long dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3))
            .stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.FLINT))
            .mapToLong(ItemStack::getCount).sum();
        require(dropped == 1, "source ST.give overflow did not drop exactly one flint");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void generatedFamilyModelsRetainSevenSourcePassesAndFiveMaterialStyles(GameTestHelper helper) {
        try {
            Class<?> assets = Class.forName("org.gt6modern.neoforge.data.MortarBlockAssets");
            Method supports = assets.getDeclaredMethod("supports", MachineCatalogEntry.class);
            Method blockModel = assets.getDeclaredMethod("blockModel", MachineCatalogEntry.class);
            supports.setAccessible(true);
            blockModel.setAccessible(true);
            for (int id : IDS) {
                MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(id).stream()
                    .filter(candidate -> candidate.legacyClass().equals("MultiTileEntityMortar"))
                    .findFirst().orElseThrow();
                require(Boolean.TRUE.equals(supports.invoke(null, entry)),
                    "Mortar asset helper did not claim source id " + id);
                JsonObject model = (JsonObject) blockModel.invoke(null, entry);
                JsonArray elements = model.getAsJsonArray("elements");
                require(elements != null && elements.size() == 7,
                    "Mortar " + id + " model did not retain seven source render passes");
                assertElement(elements, 0, 2, 0, 2, 4, 6, 14);
                assertElement(elements, 1, 2, 0, 2, 14, 6, 4);
                assertElement(elements, 2, 12, 0, 2, 14, 6, 14);
                assertElement(elements, 3, 2, 0, 12, 14, 6, 14);
                assertElement(elements, 4, 2, 0, 2, 14, 1, 14);
                assertElement(elements, 5, 6, 0, 6, 10, 9, 10);
                assertElement(elements, 6, 2, 0, 2, 4, 6.016, 4);
                require(PESTLE_TEXTURES.get(id).equals(
                        model.getAsJsonObject("textures").get("pestle").getAsString()),
                    "Mortar " + id + " lost its fixed source design material style");
            }
        } catch (ReflectiveOperationException failure) {
            throw new GameTestAssertException("Mortar family asset implementation is absent: " + failure);
        }
        helper.succeed();
    }

    private static void requireSourceRecipe(GameTestHelper helper) {
        var input = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.GRAVEL), helper.getLevel().registryAccess()).orElseThrow();
        var found = UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess())
            .findManual(StarterRecipeMaps.MORTAR, List.of(input), List.of(), 32);
        require(found.isPresent() && found.get().recipe().durationTicks() == 32
                && found.get().recipe().energy().unitsPerTick() == 16,
            "F04 batch-017 gravel-to-flint Mortar recipe is absent");
    }

    private static BlockPos place(GameTestHelper helper, BlockPos relative, int id) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
            "gt6modern:machine/tool_machine/" + id));
        require(block instanceof MortarBlock,
            "source Mortar registry id " + id + " does not use MortarBlock");
        helper.setBlock(relative, block.defaultBlockState());
        return helper.absolutePos(relative);
    }

    private static ServerPlayer realPlayer(GameTestHelper helper) {
        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        require(!(player instanceof FakePlayer),
            "positive Mortar fixture must be a ServerPlayer and not a FakePlayer");
        player.getInventory().clearContent();
        return player;
    }

    private static void use(GameTestHelper helper, BlockPos pos, ServerPlayer player,
            InteractionHand hand, double x, double z, Direction side) {
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(hand), hand,
            new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + .375, pos.getZ() + z),
                side, pos, false));
    }

    private static void assertSourceCollision(VoxelShape collision, int id) {
        var bounds = collision.bounds();
        require(close(bounds.minX, .125) && close(bounds.maxX, .875)
                && close(bounds.minY, 0) && close(bounds.maxY, .375)
                && close(bounds.minZ, .125) && close(bounds.maxZ, .875),
            "Mortar " + id + " collision bounds differ from source");
        require(occupied(collision, .20, .20, .50) && occupied(collision, .80, .20, .50)
                && occupied(collision, .50, .20, .20) && occupied(collision, .50, .20, .80),
            "Mortar " + id + " lost one of the four source wall collision boxes");
        require(occupied(collision, .50, .03, .50) && !occupied(collision, .50, .20, .50),
            "Mortar " + id + " lost the source 1/16 floor or hollow center");
    }

    private static boolean occupied(VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> x > box.minX && x < box.maxX
            && y > box.minY && y < box.maxY && z > box.minZ && z < box.maxZ);
    }

    private static void assertElement(JsonArray elements, int index,
            double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        JsonObject element = elements.get(index).getAsJsonObject();
        JsonArray from = element.getAsJsonArray("from");
        JsonArray to = element.getAsJsonArray("to");
        require(vectorEquals(from, fromX, fromY, fromZ) && vectorEquals(to, toX, toY, toZ),
            "Mortar render pass " + index + " differs from the pinned source box");
    }

    private static boolean vectorEquals(JsonArray vector, double x, double y, double z) {
        return vector != null && vector.size() == 3
            && close(vector.get(0).getAsDouble(), x)
            && close(vector.get(1).getAsDouble(), y)
            && close(vector.get(2).getAsDouble(), z);
    }

    private static boolean close(double left, double right) {
        return Math.abs(left - right) < 0.00001;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
