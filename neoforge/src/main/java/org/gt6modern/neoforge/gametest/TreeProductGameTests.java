// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.block.TreeHoleBlock;
import org.gt6modern.neoforge.block.TreeHoleBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real growth entry point; never seeds products or fabricated tree-hole state. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeProductGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /** Catches the current plain-log substitution at the rubber resin-hole slot. */
    @GameTest(template = EMPTY_TEMPLATE)
    public void grownRubberProvidesARealRegeneratingHarvestEndpoint(GameTestHelper helper) {
        BlockPos base = new BlockPos(3, 2, 3);
        Gt6SaplingBlock sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(
            OverworldTrees.Species.RUBBER.saplingBlock()
        );
        // The reused transport template is not a tall-tree clearance fixture.
        // Prepare only this tree's 5x12x5 canopy envelope before placing its sapling.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 11; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    helper.setBlock(base.offset(dx, dy, dz), Blocks.AIR);
                }
            }
        }
        helper.setBlock(base.below(), Blocks.DIRT);
        helper.setBlock(base, sapling);
        RandomSource random = RandomSource.create(6L);
        for (int trigger = 0; trigger < 2; trigger++) {
            if (!sapling.advanceTree(
                    helper.getLevel(), helper.absolutePos(base),
                    helper.getBlockState(base), random)) {
                throw new GameTestAssertException(
                    "cleared rubber sapling rejected growth trigger " + trigger
                        + " from " + helper.getBlockState(base)
                );
            }
        }
        // BlockTreeSaplingAB.grow 91-101: exactly one eligible trunk slot,
        // beginning at base+1, can carry the regenerating resin-hole entity.
        int endpoints = 0;
        BlockPos endpoint = null;
        for (int dy = 1; dy <= 3; dy++) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(base.above(dy))) != null) {
                endpoints++;
                endpoint = base.above(dy);
            }
        }
        if (endpoints != 1) {
            throw new GameTestAssertException(
                "grown rubber cannot supply resin: expected one regenerating tree-hole endpoint, got "
                    + endpoints
            );
        }
        var absolute = helper.absolutePos(endpoint);
        var source = (TreeHoleBlockEntity) helper.getLevel().getBlockEntity(absolute);
        Direction face = helper.getBlockState(endpoint).getValue(TreeHoleBlock.FACING);
        // Advance the actual production ticker on the grown tree. No resin or ready state is injected.
        for (int tick = 0; tick < 60_000 && !source.available(face); tick++) {
            TreeHoleBlockEntity.serverTick(helper.getLevel(), absolute,
                helper.getLevel().getBlockState(absolute), source);
        }
        if (!source.available(face)) throw new GameTestAssertException("healthy grown rubber never regenerated resin");
        for (int tick = 0; tick < 137; tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), absolute,
            helper.getLevel().getBlockState(absolute), source);
        if (source.cycle().elapsed() != 137) throw new GameTestAssertException("loaded ready source did not retain its running timer");
        var saved = source.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(absolute);
        var entity = new TreeHoleBlockEntity(absolute, helper.getLevel().getBlockState(absolute));
        entity.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.getLevel().setBlockEntity(entity);
        if (!entity.available(face)) throw new GameTestAssertException("save/recreated block entity lost regenerated product");
        if (entity.cycle().elapsed() != 0) throw new GameTestAssertException(
            "new tree-hole instance restored transient legacy timer: expected0 got" + entity.cycle().elapsed());
        var malformed = saved.copy(); malformed.getCompound("gt6modern_tree_product").putInt("remaining", 251);
        entity.loadWithComponents(malformed, helper.getLevel().registryAccess());
        if (!entity.available(face)) throw new GameTestAssertException("malformed snapshot replaced valid ready state");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
        helper.getLevel().getBlockState(absolute).useWithoutItem(helper.getLevel(), player,
            new BlockHitResult(Vec3.atCenterOf(absolute), face.getOpposite(), absolute, false));
        if (!entity.available(face)) throw new GameTestAssertException("wrong-face hand use consumed resin");
        player.getAbilities().mayBuild = false;
        helper.getLevel().getBlockState(absolute).useWithoutItem(helper.getLevel(), player, hit);
        if (!entity.available(face)) throw new GameTestAssertException("denied player consumed resin");
        player.getAbilities().mayBuild = true;
        helper.getLevel().getBlockState(absolute).useWithoutItem(helper.getLevel(), player, hit);
        int resin = player.getInventory().items.stream().filter(stack -> stack.is(entity.resinItem().getItem()))
            .mapToInt(stack -> stack.getCount()).sum();
        if (resin != 1 || entity.available(face)) throw new GameTestAssertException("rubber harvest did not give exactly one resin and consume readiness");
        helper.getLevel().getBlockState(absolute).useWithoutItem(helper.getLevel(), player, hit);
        if (player.getInventory().items.stream().filter(stack -> stack.is(entity.resinItem().getItem()))
                .mapToInt(stack -> stack.getCount()).sum() != 1) {
            throw new GameTestAssertException("repeat click duplicated resin");
        }
        helper.getLevel().destroyBlock(absolute.above(), false);
        for (int tick = 0; tick < 60_000; tick++) TreeHoleBlockEntity.serverTick(helper.getLevel(), absolute,
            helper.getLevel().getBlockState(absolute), entity);
        if (entity.available(face)) throw new GameTestAssertException("cut trunk regenerated resin without healthy tree");
        helper.succeed();
    }
}
