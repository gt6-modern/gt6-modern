// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CustomGearboxInteractionsTest {
    @Test void onlyRealCanonicalToolsAndTheSourceHandTachometerSelectActions() {
        for (String[] pair : List.of(new String[]{"wrench", "wrench"}, new String[]{"monkey_wrench", "monkeywrench"},
                new String[]{"softhammer", "softhammer"}, new String[]{"magnifying_glass", "magnifyingglass"})) {
            var held = item("gt6modern:standalone_tool_" + pair[0]);
            assertNull(CustomGearboxInteractions.action(held));
            var state = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
                100_000, 0, 0, 0, 0, pair[0]);
            ToolItemStateAdapter.write(held, state);
            assertEquals(pair[1], CustomGearboxInteractions.action(held));
            var impostor = new ItemStack(Items.STICK); ToolItemStateAdapter.write(impostor, state);
            assertNull(CustomGearboxInteractions.action(impostor));
        }
        var tachometer = item("gt6modern:standalone_multi_item_random_tools_10004");
        assertEquals("tachometer", CustomGearboxInteractions.action(tachometer));
        assertTrue(ToolItemStateAdapter.read(tachometer).isEmpty(), "standalone diagnostic is not a forged ToolItemState");
        assertNull(CustomGearboxInteractions.action(ItemStack.EMPTY));
        assertNull(CustomGearboxInteractions.action(item("gt6modern:machine/sensor/31019")));
    }

    @Test void everyConfigurationAndFaceTogglesOnlyItsSourceAxisBits() {
        for (int config = 0; config < 256; config++) for (Direction side : Direction.values()) {
            int axis = switch (side) { case WEST, EAST -> 1; case DOWN, UP -> 2; case NORTH, SOUTH -> 3; };
            int result = CustomGearboxInteractions.toggleAxis(config, side);
            assertEquals(config & 63, result & 63);
            assertEquals((config >>> 6) == axis ? 0 : axis, result >>> 6);
            assertEquals(result, CustomGearboxInteractions.toggleAxis(config, side.getOpposite()));
        }
    }

    @Test void thirteenGearMaterialsRequireLargeGearAndTheirActualMaterialNotForgingOrAnySteelEquivalence() {
        String[] materials = {"brass", "arsenic_copper", "arsenic_bronze", "wood_treated", "bronze", "steel", "titanium",
            "tungstensteel", "iridium", "titanium_iridium", "trinitanium", "trinaquadalloy", "adamantium"};
        for (int index = 0; index < 13; index++) {
            var host = owner(24779 + index * 10);
            for (String material : materials) assertEquals(materials[index].equals(material),
                CustomGearboxInteractions.compatibleGear(host, part(material, "gear_gt")));
            assertFalse(CustomGearboxInteractions.compatibleGear(host, part(materials[index], "plate")));
            assertFalse(CustomGearboxInteractions.compatibleGear(host, new ItemStack(item("gt6modern:form_gear_gt").getItem())));
            assertFalse(CustomGearboxInteractions.compatibleGear(host, ItemStack.EMPTY));
        }
        assertFalse(CustomGearboxInteractions.compatibleGear(owner(24809), part("wood", "gear_gt")),
            "setAllToTheOutputOf(Wood) is not mToThis");
        for (String material : List.of("knightmetal", "meteoric_steel")) {
            assertFalse(CustomGearboxInteractions.compatibleGear(owner(24829), part(material, "gear_gt")),
                "ANY.Steel assembly casing membership is not concrete Steel gear re-registration");
        }
    }

    @Test void detachedOwnerRejectsDiagnosticAndPaidEditsWithoutMutatingHeldItemOrConfiguration() {
        var host = owner(24779);
        host.configure(4 | 64);
        var tool = item("gt6modern:standalone_tool_wrench");
        ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100_000, 123, 0, 0, 0, "wrench"));
        for (ItemStack held : List.of(tool, item("gt6modern:standalone_multi_item_random_tools_10004"))) {
            var before = held.copy();
            assertEquals(ItemInteractionResult.FAIL, CustomGearboxInteractions.use(host, held, null, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0.5, 0.5, 0), Direction.NORTH, BlockPos.ZERO, false)));
            assertTrue(ItemStack.matches(before, held));
            assertEquals(68, host.configuration());
        }
    }
    private static CustomGearboxBlockEntity owner(int id) {
        var block = (CustomGearboxBlock) Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/gear_box/" + id)).get();
        return new CustomGearboxBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    private static ItemStack part(String material, String form) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static ItemStack item(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertNotSame(Items.AIR, item, id); return new ItemStack(item);
    }
}
