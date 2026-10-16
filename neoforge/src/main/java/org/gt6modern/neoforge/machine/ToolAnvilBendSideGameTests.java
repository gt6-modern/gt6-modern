// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/**
 * Legacy MultiTileEntityAnvil.java99-129 hammer map selection: UP uses the normal Anvil map,
 * along-axis horizontal sides use the perpendicular hit coordinate (strict: exactly .5 is Big),
 * perpendicular sides select Small/Big from facing+side pairs (WEST+NORTH, EAST+SOUTH,
 * NORTH+WEST, SOUTH+EAST are Small), and a player DOWN hammer hit is never accepted. Same
 * copper plate input must therefore produce different outputs per clicked geometry.
 * Empty-hand side split and top accept/return regressions live in ToolAnvilSplitGameTests and
 * ToolAnvilGameTests; the automatic null-player path must take the side-aware route with the
 * target face = auto tool facing.getOpposite() and center (.5,.5,.5) coordinates.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilBendSideGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos ANVIL = new BlockPos(3, 1, 3);
    private static final BlockPos AUTO_HAMMER = ANVIL.south();

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerAlongAxisSideQuarterHitsBendSmallIntoFoil(GameTestHelper helper) {
        var pos = placeAnvil(helper, Direction.NORTH);
        var player = survivalPlayer(helper, pos);
        long expected = 0;
        // Front/along-axis faces; small-side perpendicular coordinate per facing.
        Direction[] facings = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
        for (Direction facing : facings) {
            resetFacing(helper, pos, facing);
            insert(player, helper, pos, smallCoordinate(facing));
            hitSide(player, helper, pos, facing, faceOffset(facing, smallCoordinate(facing)));
            expected += 2;
            require(count(helper, player, foil(), pos) == expected,
                facing + " along-axis small-side hit must bend plate into foil x2");
            require(count(helper, player, curved(), pos) == 0,
                facing + " along-axis small-side hit must not produce the big-map output");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerAlongAxisSideThreeQuarterAndCenterHitsBendBigIntoCurved(GameTestHelper helper) {
        var pos = placeAnvil(helper, Direction.NORTH);
        var player = survivalPlayer(helper, pos);
        long expected = 0;
        // WEST back face hitZ .75; EAST back face hitZ .25; NORTH back face exactly .5 (strict boundary);
        // SOUTH back face exactly .5. All Big.
        record Round(Direction facing, Direction face, double along) {}
        var rounds = java.util.List.of(
            new Round(Direction.WEST, Direction.EAST, .75),
            new Round(Direction.EAST, Direction.WEST, .25),
            new Round(Direction.NORTH, Direction.SOUTH, .5),
            new Round(Direction.SOUTH, Direction.NORTH, .5));
        for (Round round : rounds) {
            resetFacing(helper, pos, round.facing());
            insert(player, helper, pos, 0.25);
            hitSide(player, helper, pos, round.face(), faceOffset(round.face(), round.along()));
            expected += 1;
            require(count(helper, player, curved(), pos) == expected,
                round.facing() + " along-axis big-side hit must bend plate into plate_curved");
            require(count(helper, player, foil(), pos) == 0,
                round.facing() + " along-axis big-side hit must not produce the small-map output");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerPerpendicularSidePairsSelectSmallOrBig(GameTestHelper helper) {
        var pos = placeAnvil(helper, Direction.NORTH);
        var player = survivalPlayer(helper, pos);
        long foilExpected = 0;
        long curvedExpected = 0;
        record Round(Direction facing, Direction face, boolean small) {}
        var rounds = java.util.List.of(
            new Round(Direction.WEST, Direction.NORTH, true),
            new Round(Direction.EAST, Direction.SOUTH, true),
            new Round(Direction.NORTH, Direction.WEST, true),
            new Round(Direction.SOUTH, Direction.EAST, true),
            new Round(Direction.WEST, Direction.SOUTH, false),
            new Round(Direction.NORTH, Direction.EAST, false));
        for (Round round : rounds) {
            resetFacing(helper, pos, round.facing());
            insert(player, helper, pos, 0.25);
            hitSide(player, helper, pos, round.face(), faceOffset(round.face(), .5));
            if (round.small()) {
                foilExpected += 2;
                require(count(helper, player, foil(), pos) == foilExpected,
                    round.facing() + " + " + round.face() + " perpendicular pair must bend small into foil x2");
            } else {
                curvedExpected += 1;
                require(count(helper, player, curved(), pos) == curvedExpected,
                    round.facing() + " + " + round.face() + " perpendicular pair must bend big into plate_curved");
            }
        }
        require(count(helper, player, curved(), pos) == curvedExpected
            && count(helper, player, foil(), pos) == foilExpected,
            "perpendicular side selection must stay consistent with the facing+side pairs");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerTopHitKeepsNormalAnvilMapForSamePlate(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper, Direction.NORTH);
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, 0.25);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer());
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5),
                Direction.UP, pos, false));
        require(count(helper, player, casing(), pos) == 1,
            "the same plate under a top hammer hit must follow the normal anvil map into casing_small");
        require(count(helper, player, foil(), pos) == 0 && count(helper, player, curved(), pos) == 0,
            "top hits must never route into the bend maps");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void manualHammerDownHitNeverBendsAndConservesThePlate(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper, Direction.NORTH);
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, 0.25);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer());
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .5, pos.getY(), pos.getZ() + .5),
                Direction.DOWN, pos, false));
        require(count(helper, player, foil(), pos) == 0 && count(helper, player, curved(), pos) == 0,
            "a player DOWN hammer hit must never run a bend map");
        // Retrieve whatever conserved plate remains (slot or split remainder) via empty-hand top hit.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .25, pos.getY() + 1, pos.getZ() + .5),
                Direction.UP, pos, false));
        require(count(helper, player, plate(), pos) == 1,
            "the DOWN hit must conserve the plate instead of consuming it on any map");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void automaticHammerTickBendsBigOnCenterHitOfFacingOppositeSide(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = placeAnvil(helper, Direction.NORTH);
        helper.setBlock(AUTO_HAMMER, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/autotool/15001")));
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, 0.25);
        require(player.getMainHandItem().isEmpty(), "automatic side fixture did not accept the copper plate");
        var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(AUTO_HAMMER), Direction.SOUTH);
        require(energy != null, "automatic hammer rear KU capability missing");
        var positive = energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 8, 1), false);
        require(positive.acceptedPackets() == 1 && !positive.overcharged() && positive.storedUnits() == 8,
            "automatic hammer did not store its source-sized positive pull stroke");
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -8, 1), false).acceptedPackets() == 1,
            "automatic hammer rejected its negative return stroke");
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            // Facing NORTH anvil struck from the SOUTH side with center (.5,.5,.5): along-axis,
            // hitX == .5 is strictly Big -> plate_curved, never the normal-map casing_small.
            require(count(helper, player, curved(), pos) == 1,
                "the automatic tick must bend big on the facing-opposite center hit");
            require(count(helper, player, foil(), pos) == 0,
                "the automatic center hit must not route into the small map");
            require(count(helper, player, casing(), pos) == 0,
                "the automatic side-aware path must not fall back to the normal anvil map");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void automaticHammerTickBelowAnvilStrikingDownUsesNormalMap(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos anvilRelative = new BlockPos(3, 2, 3);
        BlockPos hammerRelative = anvilRelative.below();
        helper.setBlock(anvilRelative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")).defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        helper.setBlock(hammerRelative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/autotool/15001")).defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.UP));
        var pos = helper.absolutePos(anvilRelative);
        var player = survivalPlayer(helper, pos);
        insert(player, helper, pos, 0.25);
        require(player.getMainHandItem().isEmpty(), "automatic below-anvil fixture did not accept the copper plate");
        var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(hammerRelative), Direction.DOWN);
        require(energy != null, "automatic hammer rear KU capability missing");
        var positive = energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 8, 1), false);
        require(positive.acceptedPackets() == 1 && !positive.overcharged() && positive.storedUnits() == 8,
            "automatic hammer did not store its source-sized positive pull stroke");
        require(energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -8, 1), false).acceptedPackets() == 1,
            "automatic hammer rejected its negative return stroke");
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(count(helper, player, casing(), pos) == 1,
                "a below-anvil DOWN strike must use the normal map into casing_small");
            require(count(helper, player, foil(), pos) == 0 && count(helper, player, curved(), pos) == 0,
                "the vertical automatic strike must not route into either bend map");
        }).thenSucceed();
    }

    /** Legacy along-axis small coordinate: WEST hitZ&lt;.5, EAST hitZ&gt;.5, NORTH hitX&lt;.5, SOUTH hitX&gt;.5. */
    private static double smallCoordinate(Direction facing) {
        return switch (facing) {
            case WEST, NORTH -> .25;
            case EAST, SOUTH -> .75;
            default -> throw new IllegalArgumentException(facing.name());
        };
    }

    private static Vec3 faceOffset(Direction face, double along) {
        return switch (face) {
            case WEST, EAST -> new Vec3(face == Direction.WEST ? 0d : 1d, .5, along);
            case NORTH, SOUTH -> new Vec3(along, .5, face == Direction.NORTH ? 0d : 1d);
            default -> throw new IllegalArgumentException(face.name());
        };
    }

    private static void hitSide(ServerPlayer player, GameTestHelper helper, BlockPos pos,
                                Direction face, Vec3 offset) {
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer());
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z),
                face, pos, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static BlockPos placeAnvil(GameTestHelper helper, Direction facing) {
        helper.setBlock(ANVIL, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")).defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, facing));
        return helper.absolutePos(ANVIL);
    }

    private static void resetFacing(GameTestHelper helper, BlockPos absolutePos, Direction facing) {
        var level = helper.getLevel();
        level.setBlock(absolutePos, level.getBlockState(absolutePos)
            .setValue(HorizontalDirectionalBlock.FACING, facing), 3);
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper, BlockPos pos) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return player;
    }

    private static void insert(ServerPlayer player, GameTestHelper helper, BlockPos pos, double x) {
        player.setItemInHand(InteractionHand.MAIN_HAND, plate().copy());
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

    private static ItemStack plate() { return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 1); }
    private static ItemStack foil() { return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "foil", 1); }
    private static ItemStack curved() { return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_curved", 1); }
    private static ItemStack casing() { return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "casing_small", 1); }

    private static long count(GameTestHelper helper, Player player, ItemStack sample, BlockPos anvil) {
        long total = 0;
        for (var stack : player.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(stack, sample)) total += stack.getCount();
        }
        for (var entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(anvil).inflate(2))) {
            if (ItemStack.isSameItemSameComponents(entity.getItem(), sample)) total += entity.getItem().getCount();
        }
        return total;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
