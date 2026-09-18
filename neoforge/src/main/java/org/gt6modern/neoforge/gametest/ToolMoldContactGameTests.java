// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldContactGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualMixedHazmatEquipmentProtectsMoldContactButMissingChestDoesNot(GameTestHelper helper) {
        String[] families = {"heat", "frost"};
        long[] temperatures = {1360, 250};
        var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        String[] parts = {"head", "chest", "legs", "boots"};
        for (int family = 0; family < families.length; family++) {
            var relative = new BlockPos(2 + family, 1, 3);
            var mold = filled(helper, relative, temperatures[family]);
            var pig = helper.spawn(EntityType.PIG, relative.above());
            for (int part = 0; part < parts.length; part++) {
                String kind = part % 2 == 0 ? families[family] : "universal";
                var equipment = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    ResourceLocation.parse("gt6modern:standalone_armor_hazmat_" + kind + "_" + parts[part])));
                if (equipment.isEmpty()) throw new GameTestAssertException("actual hazmat equipment fixture missing");
                pig.setItemSlot(slots[part], equipment);
            }
            float before = pig.getHealth();
            mold.getBlockState().entityInside(helper.getLevel(), mold.getBlockPos(), pig);
            if (pig.getHealth() != before) throw new GameTestAssertException("actual mold contact ignored mixed " + families[family] + "/universal protection");
            pig.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
            mold.getBlockState().entityInside(helper.getLevel(), mold.getBlockPos(), pig);
            if (pig.getHealth() >= before) throw new GameTestAssertException("incomplete protective set incorrectly blocked mold contact");
        }
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void contactUsesStrict320And260KelvinThresholds(GameTestHelper helper) {
        long[] temperatures = {320, 321, 260, 259};
        float[] damages = {0, 1, 0, 1};
        for (int index = 0; index < temperatures.length; index++) {
            var relative = new BlockPos(1 + index, 1, 3);
            var mold = filled(helper, relative, temperatures[index]);
            var pig = helper.spawn(EntityType.PIG, relative.above());
            float health = pig.getHealth();
            mold.getBlockState().entityInside(helper.getLevel(), mold.getBlockPos(), pig);
            if (pig.getHealth() != health - damages[index])
                throw new GameTestAssertException("actual vessel contact lost strict temperature threshold at " + temperatures[index]);
        }
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void hotContactDealsAtMostFiveAndFireResistancePreventsIt(GameTestHelper helper) {
        var relative = new BlockPos(3, 1, 3);
        var mold = filled(helper, relative, 1360);
        var ordinary = helper.spawn(EntityType.PIG, relative.above());
        float before = ordinary.getHealth();
        mold.getBlockState().entityInside(helper.getLevel(), mold.getBlockPos(), ordinary);
        if (ordinary.getHealth() != before - 5) throw new GameTestAssertException("real hot contact did not apply five-point cap");
        var protectedPig = helper.spawn(EntityType.PIG, relative.above());
        protectedPig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100));
        float protectedHealth = protectedPig.getHealth();
        mold.getBlockState().entityInside(helper.getLevel(), mold.getBlockPos(), protectedPig);
        if (protectedPig.getHealth() != protectedHealth) throw new GameTestAssertException("fire resistance failed source heat immunity");
        helper.succeed();
    }
    private static ToolMoldBlockEntity filled(GameTestHelper helper, BlockPos relative, long kelvin) {
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1755")).get().defaultBlockState());
        var mold = (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        if (mold.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(9, 1)), kelvin, Direction.UP, false) != 5837832000L)
            throw new GameTestAssertException("contact cast prerequisite failed");
        return mold;
    }
}
