// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/**
 * Source sifting potion factors. Legacy UT.Entities.pot returns -1 without an effect, pot1 is
 * amplifier + 2 and pot2 is amplifier + 3. The source sifting table adds pot1 (haste) per
 * five-tick advance and completes at 4 * pot2 (fatigue): baseline eight advances, haste I four,
 * fatigue I twelve.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSiftingPotionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void baselineParticipantNeedsEightFiveTickAdvances(GameTestHelper helper) {
        Fixture fixture = placeAndActivate(helper);
        helper.startSequence().thenIdle(30).thenExecute(() ->
            require(retainedInput(helper, fixture.pos) == 1,
                "baseline sifting must need eight five-tick advances, not four")).thenIdle(20)
            .thenExecute(() -> require(collectedDust(fixture) == 3,
                "baseline sifting did not turn one copper pebbles into exactly three dust")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void hasteIUsesPot1FactorTwoAndCompletesInFourAdvances(GameTestHelper helper) {
        Fixture fixture = placeAndActivate(helper);
        fixture.player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 0));
        helper.startSequence().thenIdle(12).thenExecute(() ->
            require(retainedInput(helper, fixture.pos) == 1,
                "haste I must not complete before its fourth five-tick advance")).thenIdle(18)
            .thenExecute(() -> require(collectedDust(fixture) == 3,
                "haste I must use pot1 = amplifier + 2 and finish in four five-tick advances")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90)
    public void fatigueIUsesPot2FactorThreeAndDelaysToTwelveAdvances(GameTestHelper helper) {
        Fixture fixture = placeAndActivate(helper);
        fixture.player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0));
        helper.startSequence().thenIdle(50).thenExecute(() ->
            require(retainedInput(helper, fixture.pos) == 1,
                "fatigue I must use pot2 = amplifier + 3, not completing at eight advances")).thenIdle(30)
            .thenExecute(() -> require(collectedDust(fixture) == 3,
                "fatigue I sifting did not complete after twelve five-tick advances")).thenSucceed();
    }

    private static Fixture placeAndActivate(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32702")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 1));
        Fixture fixture = new Fixture(helper, pos, player);
        use(fixture, Direction.UP, Vec3.atCenterOf(pos).add(0, .5, 0));
        require(player.getMainHandItem().isEmpty(), "source sifting input was not admitted");
        use(fixture, Direction.UP, Vec3.atCenterOf(pos).add(0, .5, 0));
        return fixture;
    }

    private static int retainedInput(GameTestHelper helper, BlockPos pos) {
        var data = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_sifting");
        if (!data.contains("input", Tag.TAG_COMPOUND)) return 0;
        return ItemStack.parse(helper.getLevel().registryAccess(), data.getCompound("input"))
            .orElse(ItemStack.EMPTY).getCount();
    }

    private static int collectedDust(Fixture fixture) {
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(fixture, Direction.EAST, new Vec3(fixture.pos.getX() + 1, fixture.pos.getY() + .5, fixture.pos.getZ() + .5));
        ItemStack expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        return fixture.player.getInventory().items.stream()
            .filter(stack -> ItemStack.isSameItemSameComponents(stack, expected)).mapToInt(ItemStack::getCount).sum();
    }

    private static void use(Fixture fixture, Direction side, Vec3 hit) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(),
            fixture.player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, fixture.pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
