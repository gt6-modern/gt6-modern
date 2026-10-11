// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.transport.energy.ElectricWireState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;


@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04EnergyContactGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_energy_contact";

    private static BlockState bareWireState() {
        Block block = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:transport/electric_wire/28060"));
        return block.defaultBlockState();
    }

    private static BlockState insulatedCableState() {
        Block block = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:transport/electric_cable/28066"));
        return block.defaultBlockState();
    }

    private static BlockState sinkState() {
        Block block = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:machine/battery_box/14000"));
        return block.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST);
    }

    private static CatalogEnergyWireRuntime wireRuntime(GameTestHelper helper, BlockPos relative) {
        var be = helper.getBlockEntity(relative);
        if (!(be instanceof CatalogTransportBlockEntity transport)) {
            throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + relative);
        }
        return transport.energyRuntime();
    }

    private static void injectEuWest(GameTestHelper helper, BlockPos relative, int amount, int packets) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(relative),
                Direction.WEST);
        if (handler == null) {
            throw new GameTestAssertException("No energy handler on WEST face of wire at " + relative);
        }
        var result = handler.receive(new EnergyPacket(
                StarterEnergyTypes.ELECTRICITY, amount, packets), false);
        if (result.acceptedPackets() != packets) {
            throw new GameTestAssertException("Expected acceptedPackets=" + packets
                    + " but got " + result.acceptedPackets());
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void bareTinWireContactDamages(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(3, 3, 3);
        BlockPos sinkPos = new BlockPos(4, 3, 3);

        helper.setBlock(wirePos, bareWireState());
        helper.setBlock(sinkPos, sinkState());

        // Native packet energy WEST, 16 x 1 non-sim.
        injectEuWest(helper, wirePos, 16, 1);

        // Passive battery sink should hold 14 after per-segment loss 2.
        var sinkBe = helper.getBlockEntity(sinkPos);
        if (!(sinkBe instanceof PassiveBatteryBlockEntity battery)) {
            throw new GameTestAssertException("Expected PassiveBatteryBlockEntity sink at " + sinkPos);
        }
        if (battery.energyStored() != 14L) {
            throw new GameTestAssertException("Expected sink energyStored=14 but got " + battery.energyStored());
        }

        // Pig far away, no spontaneous contact.
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        float beforeHealth = pig.getHealth();

        helper.succeedWhen(() -> {
            CatalogEnergyWireRuntime runtime = wireRuntime(helper, wirePos);
            ElectricWireState state = runtime.state();
            if (state.lastWattage() != 14L) {
                throw new GameTestAssertException(
                        "Awaiting real tick lastWattage=14 but got " + state.lastWattage());
            }
            // Production collision callback, bare wire => CONTACT_DAMAGE.
            var level = helper.getLevel();
            BlockPos abs = helper.absolutePos(wirePos);
            BlockState blockState = helper.getBlockState(wirePos);
            blockState.entityInside(level, abs, pig);
            float delta = beforeHealth - pig.getHealth();
            if (delta != 4.0f) {
                throw new GameTestAssertException(
                        "Expected health delta 4 but got " + delta);
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void insulatedCableNoContactDamage(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(3, 3, 3);
        BlockPos sinkPos = new BlockPos(4, 3, 3);

        helper.setBlock(wirePos, insulatedCableState());
        helper.setBlock(sinkPos, sinkState());

        // Precondition: insulated bitflag, no CONTACT_DAMAGE in source catalog.
        CatalogTransportBlockEntity wireEntity =
                (CatalogTransportBlockEntity) helper.getBlockEntity(wirePos);
        if (!wireEntity.definition().hasFlag("INSULATED")) {
            throw new GameTestAssertException("Expected INSULATED flag on wire");
        }
        if (wireEntity.definition().hasFlag("CONTACT_DAMAGE")) {
            throw new GameTestAssertException("Unexpected CONTACT_DAMAGE flag on wire");
        }


        injectEuWest(helper, wirePos, 16, 1);

        var sinkBe = helper.getBlockEntity(sinkPos);
        if (!(sinkBe instanceof PassiveBatteryBlockEntity battery)) {
            throw new GameTestAssertException("Expected PassiveBatteryBlockEntity sink at " + sinkPos);
        }
        if (battery.energyStored() != 15L) {
            throw new GameTestAssertException("Expected sink energyStored=15 but got " + battery.energyStored());
        }

        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        float beforeHealth = pig.getHealth();

        helper.succeedWhen(() -> {
            CatalogEnergyWireRuntime r = wireRuntime(helper, wirePos);
            ElectricWireState s = r.state();
            if (s.lastWattage() != 15L) {
                throw new GameTestAssertException(
                        "Awaiting real tick lastWattage=15 but got " + s.lastWattage());
            }
            var level = helper.getLevel();
            BlockPos abs = helper.absolutePos(wirePos);
            BlockState blockState = helper.getBlockState(wirePos);
            blockState.entityInside(level, abs, pig);
            float delta = beforeHealth - pig.getHealth();
            if (delta != 0.0f) {
                throw new GameTestAssertException(
                        "Insulated cable must deal 0 damage but got " + delta);
            }
        });
    }
}
