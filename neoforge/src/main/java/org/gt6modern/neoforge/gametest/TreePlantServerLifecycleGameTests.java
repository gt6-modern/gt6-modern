// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.*;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Manual normal-server gates. Prepare, issue save-all flush + stop, restart SAME world, then verify. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreePlantServerLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RUBBER = new BlockPos(8200, 200, 8200);
    private static final BlockPos MAPLE = RUBBER.east(32);
    private static final BlockPos BUSH = RUBBER.east(8);
    private static boolean preparedInThisProcess;

    public void normalTerrainSuppliesRealTreeLeavesAndHandCollectibleSticks(GameTestHelper helper) {
        var level = helper.getLevel();
        if (level.getChunkSource().getGenerator() instanceof FlatLevelSource) throw new GameTestAssertException("natural gate requires normal terrain");
        BlockPos leaf = null, stick = null; int trees = 0, bushes = 0, flowers = 0, groundLogs = 0;
        // No setBlock / direct feature call is permitted during this observation scan.
        for (int cx = 80; cx <= 92 && (leaf == null || stick == null); cx++) for (int cz = 80; cz <= 92 && (leaf == null || stick == null); cz++) {
            var chunk = level.getChunk(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int wx = cx * 16 + x, wz = cz * 16 + z;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y >= Math.max(level.getMinBuildHeight(), top - 40); y--) {
                    var pos = new BlockPos(wx, y, wz); var state = level.getBlockState(pos);
                    if (state.getBlock() instanceof Gt6TreeLogBlock) trees++;
                    if (leaf == null && state.getBlock() instanceof Gt6LeavesBlock && !state.getValue(Gt6LeavesBlock.PERSISTENT)) leaf = pos;
                    if (stick == null && state.getBlock() instanceof SurfaceStickBlock) stick = pos;
                    if (state.getBlock() instanceof BushBlock) bushes++;
                    if (state.getBlock() instanceof GlowtusBlock) flowers++;
                    if (state.getBlock() instanceof GroundLogBlock) groundLogs++;
                }
            }
        }
        if (leaf == null || stick == null || trees == 0) throw new GameTestAssertException("normal80..92 window lacked actual GT tree/leaves/stick: trees=" + trees + " leaf=" + leaf + " stick=" + stick);
        var geometryRandom = new java.util.Random(stick.getX() ^ stick.getY() ^ stick.getZ());
        boolean alongZ = geometryRandom.nextInt(1_000_000) < 500_000;
        int expectedX = geometryRandom.nextInt(alongZ ? 15 : 3), expectedZ = geometryRandom.nextInt(alongZ ? 3 : 15);
        var shape = level.getBlockState(stick).getShape(level, stick).bounds();
        if (shape.minX != expectedX / 16.0 || shape.minZ != expectedZ / 16.0
                || shape.getXsize() != (alongZ ? 2 : 14) / 16.0 || shape.getZsize() != (alongZ ? 14 : 2) / 16.0) {
            throw new GameTestAssertException("ordinary worldgen stick failed source coordinate-seeded geometry at " + stick);
        }
        var originalLeaf = level.getBlockState(leaf).getBlock(); var leafArea = new AABB(leaf).inflate(1);
        level.getEntitiesOfClass(ItemEntity.class, leafArea).forEach(ItemEntity::discard);
        level.destroyBlock(leaf, true);
        if (level.getEntitiesOfClass(ItemEntity.class, leafArea).stream().anyMatch(entity -> entity.getItem().is(originalLeaf.asItem()))) throw new GameTestAssertException("natural leaf self-dropped instead of source lottery");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(stick), Direction.UP, stick, false);
        level.getBlockState(stick).useWithoutItem(level, player, hit);
        level.getBlockState(stick).useWithoutItem(level, player, hit);
        if (!level.isEmptyBlock(stick) || player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() != 1) throw new GameTestAssertException("natural stick pickup did not conserve exactly one item");
        com.mojang.logging.LogUtils.getLogger().info("G06_NORMAL_NATURAL_PASS seed={} leaf={} stick={} treeCells={} bushCells={} glowtusCells={} groundLogCells={}", level.getSeed(), leaf, stick, trees, bushes, flowers, groundLogs);
        helper.succeed();
    }

    public void prepareTreeProductsForActualServerRestart(GameTestHelper helper) {
        preparedInThisProcess = true;
        var level = helper.getLevel(); force(helper, true);
        grow(helper, RUBBER, OverworldTrees.Species.RUBBER);
        var rubber = rubber(helper); mature(helper, rubber);
        var face = rubber.getBlockState().getValue(TreeHoleBlock.FACING);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var bag = item("machine/placeable/32736"); player.setItemInHand(InteractionHand.MAIN_HAND, bag);
        var bagPlacement = bag.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(rubber.getBlockPos(), face)));
        grow(helper, MAPLE, OverworldTrees.Species.MAPLE);
        var drill = item("standalone_tool_hand_drill");
        ToolItemStateAdapter.write(drill, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        level.getBlockState(MAPLE.above()).useItemOn(drill, level, player, InteractionHand.MAIN_HAND, hit(MAPLE.above(), Direction.NORTH));
        if (!(level.getBlockEntity(MAPLE.above()) instanceof TreeHoleBlockEntity maple)) throw new GameTestAssertException("restart maple drill failed");
        mature(helper, maple);
        level.setBlock(BUSH.below(), Blocks.DIRT.defaultBlockState(), 3);
        level.setBlock(BUSH, Gt6Blocks.bushBlock().defaultBlockState().setValue(BushBlock.BERRY, BushBerry.BLUEBERRY).setValue(BushBlock.AGE, 3), 3);
        long beforeWorldTime = level.getGameTime();
        int beforeRubberPhase = rubber.cycle().elapsed(), beforeMaplePhase = maple.cycle().elapsed();
        helper.startSequence().thenWaitUntil(() -> {
            // forceChunk loads asynchronously; a present BE alone is not proof its chunk is ticking.
            if (rubber.cycle().elapsed() == beforeRubberPhase || maple.cycle().elapsed() == beforeMaplePhase) {
                throw new GameTestAssertException("waiting for actual forced-chunk BE ticks: rubberPhase="
                    + rubber.cycle().elapsed() + " maplePhase=" + maple.cycle().elapsed()
                    + " worldTicks=" + (level.getGameTime() - beforeWorldTime));
            }
        }).thenIdle(3).thenExecute(() -> {
            var bagPos = rubber.getBlockPos().relative(face);
            var bagEntity = level.getBlockEntity(bagPos);
            int resin = bagEntity instanceof SapBagBlockEntity savedBag
                ? savedBag.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_sap_bag").getInt("resin") : -1;
            if (resin != 1 || rubber.available(face) || !maple.available(Direction.NORTH)) {
                String diagnostic = "restart preparation failed source/bag state: placement=" + bagPlacement
                    + " bagBlock=" + level.getBlockState(bagPos) + " bagBE=" + (bagEntity == null ? "null" : bagEntity.getClass().getSimpleName())
                    + " bagResin=" + resin + " bagLoaded=" + level.hasChunkAt(bagPos)
                    + " bagLevelAttached=" + (bagEntity != null && bagEntity.getLevel() == level)
                    + " rubberPos=" + rubber.getBlockPos() + " rubberFace=" + face
                    + " rubberAvailable=" + rubber.available(face) + " rubberCurrentBE=" + (level.getBlockEntity(rubber.getBlockPos()) == rubber)
                    + " rubberPhase=" + beforeRubberPhase + "->" + rubber.cycle().elapsed()
                    + " rubberSnapshot=" + rubber.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tree_product")
                    + " mapleAvailable=" + maple.available(Direction.NORTH) + " mapleLoaded=" + level.hasChunkAt(MAPLE.above())
                    + " maplePhase=" + beforeMaplePhase + "->" + maple.cycle().elapsed()
                    + " mapleSnapshot=" + maple.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tree_product")
                    + " worldTicks=" + (level.getGameTime() - beforeWorldTime);
                com.mojang.logging.LogUtils.getLogger().error("G06_RESTART_PREP_DIAGNOSTIC {}", diagnostic);
                throw new GameTestAssertException(diagnostic);
            }
            level.getChunkSource().save(true); force(helper, false);
            com.mojang.logging.LogUtils.getLogger().info("G06_RESTART_PREPARED rubber={} bag={} maple={} bush={} resin=1 maple250=ready; now save-all flush, stop and restart same world", rubber.getBlockPos(), bagPos, MAPLE.above(), BUSH);
        }).thenSucceed();
    }

    public void verifyTreeProductsAfterActualServerRestart(GameTestHelper helper) {
        if (preparedInThisProcess) throw new GameTestAssertException("restart verification refuses same-JVM prepare/verify; stop and restart required");
        var level = helper.getLevel(); force(helper, true);
        try {
            var rubber = rubber(helper); var face = rubber.getBlockState().getValue(TreeHoleBlock.FACING);
            var bagPos = rubber.getBlockPos().relative(face);
            if (!(level.getBlockEntity(bagPos) instanceof SapBagBlockEntity bag)
                    || bag.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_sap_bag").getInt("resin") != 1
                    || !level.getBlockState(bagPos).getValue(SapBagBlock.FULL)) throw new GameTestAssertException("restarted bag lost source-collected resin/FULL state");
            if (!(level.getBlockEntity(MAPLE.above()) instanceof TreeHoleBlockEntity maple) || !maple.available(Direction.NORTH)
                    || maple.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tree_product").getInt("remaining") != 250) throw new GameTestAssertException("restarted maple lost250ready sap");
            var bush = level.getBlockState(BUSH);
            if (!(bush.getBlock() instanceof BushBlock) || bush.getValue(BushBlock.BERRY) != BushBerry.BLUEBERRY || bush.getValue(BushBlock.AGE) != 3) throw new GameTestAssertException("restarted bush lost mature berry identity");
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            level.getBlockState(bagPos).useWithoutItem(level, player, hit(bagPos, face));
            level.getBlockState(bagPos).useWithoutItem(level, player, hit(bagPos, face));
            int resin = player.getInventory().items.stream().filter(stack -> stack.is(item("standalone_multi_item_food_12050").getItem())).mapToInt(ItemStack::getCount).sum();
            if (resin != 1) throw new GameTestAssertException("restarted bag harvest duplicated/lost resin");
            level.getBlockState(BUSH).useWithoutItem(level, player, hit(BUSH, Direction.UP));
            int berries = player.getInventory().items.stream().filter(stack -> stack.is(BushBerry.BLUEBERRY.stack(1).getItem())).mapToInt(ItemStack::getCount).sum();
            if (berries < 1 || berries > 2 || level.getBlockState(BUSH).getValue(BushBlock.AGE) != 0) throw new GameTestAssertException("restarted bush harvest lost identity/reset");
            var cup = item("machine/fluid_tank/32739"); player.setItemInHand(InteractionHand.MAIN_HAND, cup);
            var useResult = level.getBlockState(MAPLE.above()).useItemOn(cup, level, player, InteractionHand.MAIN_HAND, hit(MAPLE.above(), Direction.NORTH));
            var handler = player.getMainHandItem().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
            if (handler == null || handler.getFluidInTank(0).getAmount() != 250 || !BuiltInRegistries.FLUID.getKey(handler.getFluidInTank(0).getFluid()).equals(ResourceLocation.parse("gt6modern:maplesap")) || maple.available(Direction.NORTH)) {
                throw new GameTestAssertException("restarted maple cup did not conserve250sap: use=" + useResult
                    + " held=" + player.getMainHandItem() + " handler=" + handler
                    + " fluid=" + (handler == null ? "none" : BuiltInRegistries.FLUID.getKey(handler.getFluidInTank(0).getFluid()))
                    + " amount=" + (handler == null ? -1 : handler.getFluidInTank(0).getAmount())
                    + " mapleSnapshot=" + maple.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tree_product")
                    + " mayBuild=" + player.mayBuild() + " mayInteract=" + level.mayInteract(player, MAPLE.above())
                    + " mayUse=" + player.mayUseItemAt(MAPLE.above(), Direction.NORTH, player.getMainHandItem()));
            }
            com.mojang.logging.LogUtils.getLogger().info("G06_RESTART_VERIFIED bagResin=1 mapleCup=250 blueberry={} repeatNoDuplicate=true", berries);
            helper.succeed();
        } finally { force(helper, false); }
    }
    private static ItemStack item(String path) {
        var result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
        if (result.isEmpty()) throw new GameTestAssertException("missing registered lifecycle fixture item: gt6modern:" + path);
        return result;
    }
    private static BlockHitResult hit(BlockPos pos, Direction face) { return new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false); }
    private static void force(GameTestHelper helper, boolean forced) { for (int x = 512; x <= 514; x++) helper.getLevel().setChunkForced(x, 512, forced); }
    private static void grow(GameTestHelper helper, BlockPos pos, OverworldTrees.Species species) {
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = 0; y < 21; y++) helper.getLevel().setBlock(pos.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        helper.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        var sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(species.saplingBlock()); helper.getLevel().setBlock(pos, sapling.defaultBlockState(), 3);
        var random = RandomSource.create(6);
        for (int stage = 0; stage < 2; stage++) if (!sapling.advanceTree(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), random)) throw new GameTestAssertException("restart fixture growth failed " + species);
    }
    private static TreeHoleBlockEntity rubber(GameTestHelper helper) {
        for (int dy = 1; dy <= 3; dy++) if (helper.getLevel().getBlockEntity(RUBBER.above(dy)) instanceof TreeHoleBlockEntity hole) return hole;
        throw new GameTestAssertException("restart rubber endpoint missing");
    }
    private static void mature(GameTestHelper helper, TreeHoleBlockEntity hole) {
        var face = hole.getBlockState().getValue(TreeHoleBlock.FACING);
        for (int i = 0; i < 60_000 && !hole.available(face); i++) TreeHoleBlockEntity.serverTick(helper.getLevel(), hole.getBlockPos(), hole.getBlockState(), hole);
        if (!hole.available(face)) throw new GameTestAssertException("restart fixture source never regenerated");
    }

    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("ordinary")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("defaultBatch",
                "normalterrainsuppliesrealtreeleavesandhandcollectiblesticks", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 2400, 0L, true, true, 1, 1, false,
                new TreePlantServerLifecycleGameTests()::normalTerrainSuppliesRealTreeLeavesAndHandCollectibleSticks),
            new net.minecraft.gametest.framework.TestFunction("defaultBatch",
                "preparetreeproductsforactualserverrestart", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 400, 0L, true, true, 1, 1, false,
                new TreePlantServerLifecycleGameTests()::prepareTreeProductsForActualServerRestart),
            new net.minecraft.gametest.framework.TestFunction("defaultBatch",
                "verifytreeproductsafteractualserverrestart", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 100, 0L, true, true, 1, 1, false,
                new TreePlantServerLifecycleGameTests()::verifyTreeProductsAfterActualServerRestart));
    }
}
