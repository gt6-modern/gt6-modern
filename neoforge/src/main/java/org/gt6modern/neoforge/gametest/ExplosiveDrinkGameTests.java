// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ExplosiveDrinkGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void paidGrenadeJuiceReallyExplodesAndKillsEvenCreativeButShortServingDoesNeither(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(2, 32, 2));
        var probe = new ExplosionProbe(level);
        var placed = new java.util.ArrayList<BlockPos>();
        NeoForge.EVENT_BUS.register(probe);
        try {
            for (var mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
                var player = helper.makeMockPlayer(mode);
                player.setPos(Vec3.atCenterOf(center));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 4));
                var shortServing = drink(249);
                player.setItemInHand(InteractionHand.MAIN_HAND, shortServing);
                int before = probe.detonations;
                shortServing.finishUsingItem(level, player);
                require(player.isAlive() && probe.detonations == before, "Unpaid short serving triggered explosion or damage");
                require(FluidUtil.getFluidHandler(shortServing).orElseThrow().getFluidInTank(0).getAmount() == 249,
                    "Short serving was consumed");
                for (var side : Direction.values()) {
                    var pos = center.relative(side);
                    require(level.getBlockState(pos).isAir(), "Explosion fixture would overwrite non-air");
                    placed.add(pos);
                    level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                }
                var full = drink(250);
                player.setItemInHand(InteractionHand.MAIN_HAND, full);
                require(full.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "Grenade drink did not start");
                full.finishUsingItem(level, player);
                require(probe.detonations == before + 1, "Paid grenade juice caused no real world explosion");
                require(!player.isAlive(), "Source exploded damage failed to kill " + mode);
                require(FluidUtil.getFluidHandler(full).orElseThrow().getFluidInTank(0).isEmpty(), "Explosive effect was not paid by250mB");
                boolean destroyedGlass = false;
                for (var side : Direction.values()) {
                    var pos = center.relative(side);
                    destroyedGlass |= !level.getBlockState(pos).is(Blocks.GLASS);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                require(destroyedGlass, "Grenade explosion did not interact with actual world blocks");
                placed.clear();
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(probe);
            for (var pos : placed) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }
    public static final class ExplosionProbe {
        private final Level level;
        int detonations;
        ExplosionProbe(Level level) { this.level = level; }
        @SubscribeEvent public void onDetonate(ExplosionEvent.Detonate event) {
            if (event.getLevel() == level) detonations++;
        }
    }
    private static ItemStack drink(int amount) {
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32740")).get());
        var fluid = Gt6Fluids.catalog().resolveLegacyName("potion.cavejohnsonsgrenadejuice").orElseThrow().id();
        require(FluidUtil.getFluidHandler(stack).orElseThrow().fill(new FluidStack(Gt6Fluids.source(fluid).get(), amount),
            IFluidHandler.FluidAction.EXECUTE) == amount, "Grenade fluid fixture rejected");
        return stack;
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
