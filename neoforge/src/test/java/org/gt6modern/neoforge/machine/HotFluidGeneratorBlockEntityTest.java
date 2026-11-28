// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.HotFluidGeneratorDefinition;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.*;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class HotFluidGeneratorBlockEntityTest {
    static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    static HotFluidGeneratorBlockEntity owner(int id) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/" + id)).get();
        return new HotFluidGeneratorBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
    static HotFluidGeneratorBlockEntity load(int id, CompoundTag data) {
        return assertInstanceOf(HotFluidGeneratorBlockEntity.class,
            BlockEntity.loadStatic(BlockPos.ZERO, owner(id).getBlockState(), data, REGISTRIES));
    }
    @Test void allTiersKeepPaidHeatAndByproductWithoutMachineSwitchSemantics() {
        for (var definition : HotFluidGeneratorDefinition.all()) {
            var original = owner(definition.legacyId());
            original.generator.fill(new FluidVolume(FluidId.parse("minecraft:lava"), definition.inputCapacity()), false);
            original.generator.tick();
            var before = original.state(); original.setMachineOn(false);
            assertFalse(original.supportsMachineControl()); assertEquals(before, original.state());
            var fresh = load(definition.legacyId(), original.saveWithFullMetadata(REGISTRIES));
            assertFalse(fresh.hasUnreadableState()); assertEquals(before, fresh.state());
            assertEquals(original.generator.tick(), fresh.generator.tick());
            assertEquals(original.state(), fresh.state());
        }
    }
    @Test void genericFreeHeatIsRetainedAsLegacyDataWithoutBecomingPaidHeat() {
        var fixture = owner(9103);
        fixture.attachments().install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        var old = new CompoundTag(); old.putInt("schema_version", 2);
        old.putString("machine_id", "gt6modern:machine/burning_box_generator/9103");
        old.put("covers", fixture.attachments().savePersistent());
        old.put("energy", PacketEnergyNbt.write(new PacketEnergySnapshot(1, StarterEnergyTypes.HEAT, 73, 1)));
        old.putString("unknown_old_field", "retain this");
        var raw = new CompoundTag(); raw.putString("id", "gt6modern:machine_burning_box_generator");
        raw.put("gt6modern_machine", old);
        var fresh = load(9103, raw); assertFalse(fresh.hasUnreadableState());
        assertEquals(0, fresh.state().energy()); assertNull(fresh.state().input());
        assertEquals(fixture.attachments().savePersistent(), fresh.attachments().savePersistent());
        var saved = fresh.saveWithFullMetadata(REGISTRIES);
        assertEquals(old, saved.getCompound("gt6modern_hot_fluid_generator").getCompound("legacy_shell"));
        assertEquals(saved, load(9103, saved).saveWithFullMetadata(REGISTRIES));
    }
    @Test void unreadableStatesAndPaidCoversRemainOpaque() {
        var good = owner(9103).saveWithFullMetadata(REGISTRIES);
        for (String fault : new String[]{"schema", "identity", "energy", "covers", "cover_schema"}) {
            var raw = good.copy(); var state = raw.getCompound("gt6modern_hot_fluid_generator");
            switch (fault) {
                case "schema" -> state.putInt("schema", 9);
                case "identity" -> state.putString("machine_id", "foreign");
                case "energy" -> state.putLong("energy", -1);
                case "covers" -> raw.getCompound("gt6modern_energy_covers").getCompound("covers").putString("sides", "opaque");
                case "cover_schema" -> raw.getCompound("gt6modern_energy_covers").putInt("schema_version", 9);
            }
            var fresh = load(9103, raw); assertTrue(fresh.hasUnreadableState(), fault);
            assertEquals(raw, fresh.saveWithFullMetadata(REGISTRIES));
            fresh.loadWithComponents(new CompoundTag(), REGISTRIES); assertTrue(fresh.hasUnreadableState());
        }
    }
    @Test void outputAbovePlatformIntRangeAndLegacyCoverListsKeepTheirMeaning() {
        var original = owner(9103);
        original.generator.replaceTank(1, new FluidVolume(FluidId.gt6Modern("ic2pahoehoelava"), (long)Integer.MAX_VALUE + 20));
        var saved = original.saveWithFullMetadata(REGISTRIES);
        assertEquals(original.state(), load(9103, saved).state());

        var old = new CompoundTag();
        old.putInt("schema_version", 1);
        old.putString("machine_id", "gt6modern:machine/burning_box_generator/9103");
        old.put("energy", PacketEnergyNbt.write(new PacketEnergySnapshot(1, StarterEnergyTypes.HEAT, 0, 0)));
        var covers = new ListTag();
        var cover = new CompoundTag();
        cover.putString("side", "north");
        cover.putString("id", Gt6Attachments.REDSTONE_EMITTER.id().toString());
        covers.add(cover);
        old.put("covers", covers);
        var raw = new CompoundTag();
        raw.putString("id", "gt6modern:machine_burning_box_generator");
        raw.put("gt6modern_machine", old);
        var fresh = load(9103, raw);
        assertFalse(fresh.hasUnreadableState());
        assertTrue(fresh.attachments().attachment(AttachmentSide.NORTH).isPresent());
        covers.add(cover.copy());
        var malformed = load(9103, raw);
        assertTrue(malformed.hasUnreadableState());
        assertEquals(old, malformed.saveWithFullMetadata(REGISTRIES).getCompound("gt6modern_machine"));
    }
    @Test void unrepresentableFluidIsQuarantinedButKnownNonfuelStillClearsBySourceRule() {
        var good = owner(9103).saveWithFullMetadata(REGISTRIES);
        for (int index = 0; index < 2; index++) {
            var raw = good.copy();
            var tank = new CompoundTag();
            tank.putString("fluid", "missingmod:unavailable_hot_fluid");
            tank.putLong("amount", index == 0 ? 10 : (long)Integer.MAX_VALUE + 20);
            raw.getCompound("gt6modern_hot_fluid_generator").put("tank" + index, tank);
            var fresh = load(9103, raw);
            assertTrue(fresh.hasUnreadableState());
            assertEquals(raw, fresh.saveWithFullMetadata(REGISTRIES));
        }
        var changedFuel = owner(9103);
        changedFuel.generator.replaceTank(0, new FluidVolume(StarterFluids.WATER, 10));
        var fresh = load(9103, changedFuel.saveWithFullMetadata(REGISTRIES));
        assertFalse(fresh.hasUnreadableState());
        assertEquals(10, fresh.state().input().amountMb());
        assertEquals(10, fresh.generator.tick().discardedInput());
        assertNull(fresh.state().input());
    }
}
