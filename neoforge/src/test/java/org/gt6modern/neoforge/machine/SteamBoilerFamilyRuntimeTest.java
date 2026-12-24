// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.SteamBoiler;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SteamBoilerFamilyRuntimeTest {
    static IntStream identities() {
        return IntStream.concat(IntStream.rangeClosed(1200, 1212), IntStream.rangeClosed(1250, 1262));
    }
    static IntStream newIdentities() { return identities().filter(id -> id != 1202); }

    @ParameterizedTest @MethodSource("identities")
    void allHostsExposeAnyFaceHeatAndBottomHorizontalWaterWithoutDrain(int id) {
        var host = machine(id);
        var boiler = host.survivalSteam().boiler;
        assertEquals(id, boiler.legacyId());
        for (Direction side : Direction.values()) {
            assertNull(host.itemHandler(side));
            var heat = host.nativeEnergyHandler(side);
            assertNotNull(heat);
            assertEquals(StarterEnergyTypes.HEAT, heat.energyType());
            assertEquals(0, heat.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 1, 80), false).acceptedPackets());
            var before = boiler.snapshot();
            assertEquals(1, heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 80, 1), true).acceptedPackets());
            assertEquals(before, boiler.snapshot());
            assertEquals(1, heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 80, 1), false).acceptedPackets());
            var fluid = host.fluidHandler(side);
            if (side == Direction.UP) { assertNull(fluid); continue; }
            assertNotNull(fluid);
            assertEquals(1, fluid.getTanks());
            assertEquals(4000, fluid.getTankCapacity(0));
            assertEquals(0, fluid.fill(new FluidStack(Fluids.LAVA, 100), FluidAction.EXECUTE));
            assertEquals(0, fluid.fill(new FluidStack(Gt6Fluids.STEAM.get(), 100), FluidAction.EXECUTE));
            assertEquals(100, fluid.fill(new FluidStack(Fluids.WATER, 100), FluidAction.SIMULATE));
            assertEquals(before.water(), boiler.snapshot().water());
            assertEquals(100, fluid.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE));
            assertTrue(fluid.drain(100, FluidAction.EXECUTE).isEmpty());
            assertTrue(fluid.drain(new FluidStack(Fluids.WATER, 100), FluidAction.SIMULATE).isEmpty());
        }
        assertEquals(500, boiler.snapshot().water());
        assertEquals(480, boiler.snapshot().heat());
        boiler.tick(false);
        assertEquals(494, boiler.snapshot().water());
        assertEquals(960, boiler.snapshot().steam());
        assertEquals(0, boiler.snapshot().heat());
        assertEquals(0, host.fluidHandler(Direction.DOWN).fill(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 1), FluidAction.EXECUTE));
    }

    @ParameterizedTest @MethodSource("identities")
    void stateIdentityAndPaidCoversSurviveTwoColdLoads(int id) {
        var host = machine(id);
        host.attachments().install(AttachmentSide.EAST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        host.fluidHandler(Direction.DOWN).fill(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 1200), FluidAction.EXECUTE);
        host.nativeEnergyHandler(Direction.DOWN).receive(new EnergyPacket(StarterEnergyTypes.HEAT, 80, 3), false);
        host.survivalSteam().boiler.tick(false);
        var saved = save(host);
        var steam = saved.getCompound("gt6modern_machine").getCompound("survival_steam");
        assertEquals(id == 1202 ? 2 : 3, steam.getInt("schema"));
        assertEquals(id == 1202 ? "boiler_bronze" : "boiler_family", steam.getString("kind"));
        assertEquals(id != 1202, steam.contains("legacy_id"));
        if (id != 1202) assertEquals(id, steam.getInt("legacy_id"));
        var first = machine(id); first.loadAdditional(saved, registries());
        var second = machine(id); second.loadAdditional(save(first), registries());
        assertFalse(second.hasUnreadableSurvivalSteamState());
        assertEquals(host.survivalSteam().boiler.snapshot(), second.survivalSteam().boiler.snapshot());
        assertEquals(host.attachments().attachment(AttachmentSide.EAST), second.attachments().attachment(AttachmentSide.EAST));
        assertEquals(saved.get("gt6modern_machine"), save(second).get("gt6modern_machine"));
    }

    @ParameterizedTest @MethodSource("newIdentities")
    void onlyValidatedEmptyGenericEnergyMigratesAndKeepsCovers(int id) {
        for (int schema : new int[]{1, 2}) {
            var source = machine(id);
            source.attachments().install(AttachmentSide.EAST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            var generic = generic(source);
            generic.getCompound("gt6modern_machine").putInt("schema_version", schema);
            var host = machine(id);
            host.loadAdditional(generic, registries());
            assertFalse(host.hasUnreadableSurvivalSteamState());
            assertEquals(new SteamBoiler(id).snapshot(), host.survivalSteam().boiler.snapshot());
            assertTrue(host.attachments().attachment(AttachmentSide.EAST).isPresent());
            var upgraded = save(host).getCompound("gt6modern_machine");
            assertFalse(upgraded.contains("energy"));
            assertEquals(id, upgraded.getCompound("survival_steam").getInt("legacy_id"));
            var again = machine(id); again.loadAdditional(save(host), registries());
            assertFalse(again.hasUnreadableSurvivalSteamState());
            assertTrue(again.attachments().attachment(AttachmentSide.EAST).isPresent());
        }
    }

    @ParameterizedTest @MethodSource("newIdentities")
    void nonemptyOrMalformedGenericDataIsRetainedAndCachedHandlersStayBlocked(int id) {
        for (String damage : new String[]{"nonempty", "missing_energy", "wrong_type", "wrong_family", "future", "sign", "identity", "covers"}) {
            var source = machine(id);
            source.attachments().install(AttachmentSide.EAST, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            var bad = generic(source);
            var machine = bad.getCompound("gt6modern_machine");
            machine.putString("unknown_extension", "retain this raw record");
            var energy = machine.getCompound("energy");
            switch (damage) {
                case "nonempty" -> { energy.putLong("stored_units", 100); energy.putInt("last_sign", 1); }
                case "missing_energy" -> machine.remove("energy");
                case "wrong_type" -> energy.putString("stored_units", "paid but unreadable");
                case "wrong_family" -> {
                    var original = source.energyState().emittedType();
                    var foreign = original.equals(StarterEnergyTypes.HEAT)
                        ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.HEAT;
                    assertNotEquals(original, foreign);
                    energy.putString("energy_type", foreign.toString());
                }
                case "future" -> energy.putInt("schema_version", 99);
                case "sign" -> energy.putInt("last_sign", 1);
                case "identity" -> machine.putString("machine_id", "gt6modern:foreign");
                case "covers" -> machine.putString("covers", "paid but unreadable");
            }
            assertRetainedAndRecoverable(id, bad);
        }
    }

    @ParameterizedTest @MethodSource("newIdentities")
    void variantIdentityAndOwnBoundsRejectBadStateWithoutMutation(int id) {
        var host = machine(id);
        host.survivalSteam().boiler.fillWater(100, false, false);
        for (String damage : new String[]{"identity", "missing_identity", "too_large", "old_kind", "old_schema", "boolean", "outer_identity"}) {
            var bad = save(host);
            var envelope = bad.getCompound("gt6modern_machine");
            var steam = envelope.getCompound("survival_steam");
            switch (damage) {
                case "identity" -> steam.putInt("legacy_id", id == 1262 ? 1200 : 1262);
                case "missing_identity" -> steam.remove("legacy_id");
                case "too_large" -> steam.putLong("steam", host.survivalSteam().boiler.capacity()
                    + Math.min(4000, host.survivalSteam().boiler.conversionLimit()) * 160L + 1);
                case "old_kind" -> steam.putString("kind", "boiler_bronze");
                case "old_schema" -> steam.putInt("schema", 2);
                case "boolean" -> steam.putByte("distilled", (byte)2);
                case "outer_identity" -> envelope.putString("machine_id", "gt6modern:machine/boiler_tank/1202");
            }
            assertRetainedAndRecoverable(id, bad);
        }
    }

    @ParameterizedTest @MethodSource("identities")
    void rejectedCoversDoNotPartiallyCommitNewBoilerState(int id) {
        var source = machine(id);
        source.survivalSteam().boiler.fillWater(2000, false, false);
        var bad = save(source);
        bad.getCompound("gt6modern_machine").putString("covers", "unreadable paid cover");
        assertRetainedAndRecoverable(id, bad);
    }

    @ParameterizedTest @MethodSource("identities")
    void collisionAndFeedbackUseRealVariantCapacityWithoutChangingBronzeText(int id) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(id).getFirst();
        var block = assertInstanceOf(MachineBlock.class, org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
            .get(net.minecraft.resources.ResourceLocation.parse(entry.id().toString())).get());
        assertEquals(new AABB(2d/16, 2d/16, 2d/16, 14d/16, 14d/16, 14d/16), block.getCollisionShape(
            block.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()).bounds());
        var boiler = new SteamBoiler(id);
        boiler.fillWater(1000, false, false);
        var status = assertInstanceOf(TranslatableContents.class, MachineBlock.boilerStatus(boiler).getContents());
        assertEquals(id == 1202 ? "message.gt6modern.boiler_bronze.status" : "message.gt6modern.boiler_family.status", status.getKey());
        assertArrayEquals(id == 1202 ? new Object[]{1000, 0L} : new Object[]{1000, 0L, boiler.capacity()}, status.getArgs());
    }

    @Test void familyTranslationsKeepBronzeInstructionsAndParameterizeActualCapacity() {
        var english = org.gt6modern.neoforge.data.StarterTranslations.catalog("en_us");
        var chinese = org.gt6modern.neoforge.data.StarterTranslations.catalog("zh_cn");
        for (var catalog : java.util.List.of(english, chinese)) {
            assertTrue(catalog.get("message.gt6modern.boiler_bronze.status").contains("480000"));
            assertTrue(catalog.get("message.gt6modern.boiler_bronze.status").contains("460000"));
            String family = catalog.get("message.gt6modern.boiler_family.status");
            assertNotNull(family);
            for (String placeholder : new String[]{"%1$s", "%2$s", "%3$s"}) assertTrue(family.contains(placeholder));
            assertFalse(family.contains("480000"));
            assertTrue(String.format(family, 1000, 320000, 1280000).contains("1280000"));
        }
    }

    @Test void bronzeKindsSchemasAndSnapshotConstructorStayCompatible() {
        for (int schema : new int[]{1, 2}) {
            var host = machine(1202);
            host.survivalSteam().boiler.restore(new SteamBoiler.Snapshot(1, 80, 1, false, 509920, 10000, 128));
            var old = save(host);
            old.getCompound("gt6modern_machine").getCompound("survival_steam").putInt("schema", schema);
            var restored = machine(1202); restored.loadAdditional(old, registries());
            assertFalse(restored.hasUnreadableSurvivalSteamState());
            assertEquals(host.survivalSteam().boiler.snapshot(), restored.survivalSteam().boiler.snapshot());
        }
        assertRetainedAndRecoverable(1202, generic(machine(1202)));
    }

    private static void assertRetainedAndRecoverable(int id, CompoundTag bad) {
        for (boolean alreadyLoaded : new boolean[]{false, true}) {
            var host = machine(id);
            if (alreadyLoaded) host.survivalSteam().boiler.fillWater(800, true, false);
            var before = host.survivalSteam().boiler.snapshot();
            var staleWater = host.fluidHandler(Direction.DOWN);
            var staleHeat = host.nativeEnergyHandler(Direction.DOWN);
            host.loadAdditional(bad, registries());
            host.loadAdditional(new CompoundTag(), registries());
            assertTrue(host.hasUnreadableSurvivalSteamState(), () -> "malformed fixture accepted: " + bad);
            assertEquals(before, host.survivalSteam().boiler.snapshot());
            assertNull(host.fluidHandler(Direction.DOWN));
            assertNull(host.nativeEnergyHandler(Direction.DOWN));
            assertEquals(0, staleWater.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE));
            assertTrue(staleWater.getFluidInTank(0).isEmpty());
            assertEquals(0, staleHeat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 80, 1), false).acceptedPackets());
            assertEquals(bad.get("gt6modern_machine"), save(host).get("gt6modern_machine"));
            var cold = machine(id); cold.loadAdditional(save(host), registries());
            assertEquals(bad.get("gt6modern_machine"), save(cold).get("gt6modern_machine"));
            var clean = save(machine(id));
            clean.getCompound("gt6modern_machine").remove("covers");
            host.loadAdditional(clean, registries());
            assertFalse(host.hasUnreadableSurvivalSteamState());
            assertEquals(new SteamBoiler(id).snapshot(), host.survivalSteam().boiler.snapshot());
            assertTrue(host.attachments().attachment(AttachmentSide.EAST).isEmpty());
            assertEquals(100, host.fluidHandler(Direction.DOWN).fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE));
        }
    }

    private static CompoundTag generic(MachineBlockEntity host) {
        var saved = save(host);
        var envelope = saved.getCompound("gt6modern_machine");
        envelope.remove("survival_steam");
        envelope.put("energy", PacketEnergyNbt.write(new PacketEnergySnapshot(1, host.energyState().emittedType(), 0, 0)));
        return saved;
    }
    private static CompoundTag save(MachineBlockEntity host) {
        var saved = new CompoundTag(); host.saveAdditional(saved, registries()); return saved;
    }
    private static RegistryAccess registries() { return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY); }
    private static MachineBlockEntity machine(int id) {
        return new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO, Blocks.FURNACE.defaultBlockState(),
            MachineCatalog.loadDefault().getByLegacyId(id).getFirst());
    }
}
