// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Alternative source inputs are real registered physical stacks, not an earned raw-material route. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperEmitterSensorAlternativeAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 480)
    public void upperCompactEmitterSensorActualAlternateSourcePayments(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        String[] materials = {"aluminium","stainless_steel","chromium","titanium"};
        int[] quad = {28403,28703,29003,29253};
        int[] single = {28400,28700,29000,29250};
        int[] insulated = {28416,28716,29016,29266};
        var circuit = registered("standalone_multi_item_technological_30306");
        for (int i = 0; i < 4; i++) {
            var plate = form(materials[i],"plate_curved");
            var phase = switch (i) {
                case 0 -> form("milky_quartz","gem");
                case 1 -> form("aquamarine","gem");
                case 2 -> new ItemStack(Items.ENDER_PEARL);
                case 3 -> new ItemStack(Items.ENDER_EYE);
                default -> throw new IllegalStateException();
            };
            var bare = registered("transport/electric_wire/"+quad[i]);
            var cable = registered("transport/electric_cable/"+insulated[i]);
            var emitter = List.of(bare,plate,circuit,cable,phase,plate,circuit,cable,bare);
            var sensor = List.of(plate,ItemStack.EMPTY,phase,plate,registered("transport/electric_wire/"+single[i]),
                ItemStack.EMPTY,circuit,plate,plate);
            require(emitter.stream().allMatch(s -> s.getCount()==1), "physical alternate Emitter fixture missing");
            require(sensor.stream().filter(s -> !s.isEmpty()).count()==7
                && sensor.stream().allMatch(s -> s.isEmpty() || s.getCount()==1), "physical alternate Sensor fixture missing");
            require(!take(actor,menu,"standalone_multi_item_technological_"+(12122+i),emitter,Map.of()).isEmpty(),
                "alternate Emitter actual payment failed");
            require(!take(actor,menu,"standalone_multi_item_technological_"+(12142+i),sensor,Map.of()).isEmpty(),
                "alternate Sensor actual payment failed");
            System.out.println("B02_UPPER_EMITTER_SENSOR_ALTERNATE emitter="+(12122+i)+" sensor="+(12142+i)
                +" quad="+quad[i]+" single="+single[i]+" insulated="+insulated[i]
                +" phase="+BuiltInRegistries.ITEM.getKey(phase.getItem())+" circuit=30306"
                +" emitterPartsPaid=9 sensorPartsPaid=7 requiredEmptySlots=1,5 repeatFreeTake=false");
        }
        actor.closeContainer();
        System.out.println("B02_UPPER_EMITTER_SENSOR_ALTERNATE_SUMMARY actualPaid=8 suppliedRawInputs=true upstreamEarned=false");
        helper.succeed();
    }

    private static ItemStack registered(String path) {
        var id = ResourceLocation.parse("gt6modern:"+path);
        var item = BuiltInRegistries.ITEM.get(id);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(id), "physical input missing "+id);
        return new ItemStack(item);
    }
}
