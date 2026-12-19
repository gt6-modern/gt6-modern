// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class BasicProcessingFluidStorageTest {
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void aggregatesConsumptionAcrossInputTanks() {
        BasicProcessingFluidStorage storage = storage(1_000);
        assertEquals(1_500, storage.inputView().fill(
            new FluidStack(Fluids.WATER, 1_500), IFluidHandler.FluidAction.EXECUTE
        ));

        storage.consumeInputsExact(List.of(new FluidVolume(WATER, 1_200)));

        assertTrue(storage.inputView().getFluidInTank(0).isEmpty());
        assertEquals(300, storage.inputView().getFluidInTank(1).getAmount());
    }

    @Test
    void fillsMultipleOutputsAndFailedPreflightChangesNothing() {
        BasicProcessingFluidStorage storage = storage(100);
        List<FluidVolume> full = List.of(
            new FluidVolume(WATER, 500),
            new FluidVolume(LAVA, 400)
        );
        assertTrue(storage.outputsFit(full));
        storage.insertOutputsExact(full);
        CompoundTag before = storage.save();

        assertFalse(storage.outputsFit(List.of(new FluidVolume(WATER, 1))));
        assertFalse(storage.tryInsertOutputs(List.of(new FluidVolume(WATER, 1))));
        assertEquals(before, storage.save());
    }

    @Test
    void capabilityViewsAreFillOnlyAndDrainOnly() {
        BasicProcessingFluidStorage storage = storage(1_000);
        storage.inputView().fill(
            new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE
        );
        assertTrue(storage.inputView().drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(0, storage.outputView().fill(
            new FluidStack(Fluids.LAVA, 100), IFluidHandler.FluidAction.EXECUTE
        ));

        storage.insertOutputsExact(List.of(new FluidVolume(LAVA, 300)));
        assertEquals(300, storage.outputView().drain(
            new FluidStack(Fluids.LAVA, 400), IFluidHandler.FluidAction.EXECUTE
        ).getAmount());
    }

    @Test
    void numericDrainReturnsTheExactComponentFluidWhenItsTankEmpties() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 900)));
        var output = storage.outputView();
        var identity = output.getFluidInTank(0);
        CompoundTag original = storage.save(REGISTRIES);

        var quote = output.drain(1_000, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(900, quote.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(identity, quote));
        assertEquals(original, storage.save(REGISTRIES));

        var paid = output.drain(1_000, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(900, paid.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(identity, paid));
        assertTrue(output.getFluidInTank(0).isEmpty());
        assertTrue(output.drain(1_000, IFluidHandler.FluidAction.EXECUTE).isEmpty());
    }

    @Test
    void numericDrainCarriesIdentityAcrossTanksWithoutTouchingAnotherFluid() {
        BasicProcessingFluidStorage storage = new BasicProcessingFluidStorage(
            1_000, BasicProcessingFluidStorageTest::toCore,
            volume -> volume.fluidId().equals(WATER)
                ? componentWater("numeric drain", 41, Math.toIntExact(volume.amountMb()))
                : toPlatform(volume),
            () -> { }
        );
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 2_500), new FluidVolume(LAVA, 750)));
        var output = storage.outputView();
        var water = output.getFluidInTank(0);
        var lava = output.getFluidInTank(3);
        CompoundTag original = storage.save(REGISTRIES);

        var quote = output.drain(1_500, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(1_500, quote.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water, quote));
        assertEquals(original, storage.save(REGISTRIES));

        var paid = output.drain(1_500, IFluidHandler.FluidAction.EXECUTE);
        assertEquals(1_500, paid.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(water, paid));
        assertTrue(output.getFluidInTank(0).isEmpty());
        assertEquals(500, output.getFluidInTank(1).getAmount());
        assertEquals(500, output.getFluidInTank(2).getAmount());
        assertEquals(750, output.getFluidInTank(3).getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(lava, output.getFluidInTank(3)));
    }

    @Test
    void nbtRoundTripPreservesEveryTank() {
        BasicProcessingFluidStorage original = storage(1_000);
        original.inputView().fill(
            new FluidStack(Fluids.WATER, 1_500), IFluidHandler.FluidAction.EXECUTE
        );
        original.insertOutputsExact(List.of(
            new FluidVolume(WATER, 1_200),
            new FluidVolume(LAVA, 750)
        ));

        BasicProcessingFluidStorage restored = storage(1_000);
        restored.load(original.save());

        assertEquals(original.save(), restored.save());
        assertEquals(original.semanticInputs(), restored.semanticInputs());
    }

    @Test
    void schemaTwoPreservesRealWaterComponentsAmountsAndEveryTankPosition() {
        BasicProcessingFluidStorage original = componentStorage(1_000);
        assertEquals(1_500, original.inputView().fill(
            componentWater("first input", 1, 1_500), IFluidHandler.FluidAction.EXECUTE
        ));
        assertEquals(1_250, original.inputView().fill(
            componentWater("second input", 2, 1_250), IFluidHandler.FluidAction.EXECUTE
        ));
        assertEquals(1_100, original.inputView().fill(
            componentWater("third input", 3, 1_100), IFluidHandler.FluidAction.EXECUTE
        ));
        original.insertOutputsExact(List.of(new FluidVolume(WATER, 8_500)));
        CompoundTag saved = original.save(REGISTRIES);
        assertEquals(2, saved.getInt("schema_version"));

        BasicProcessingFluidStorage restored = storage(1_000);
        restored.load(saved, REGISTRIES);

        assertTanksEqual(original.inputView(), restored.inputView());
        assertTanksEqual(original.outputView(), restored.outputView());
        assertEquals(500, restored.inputView().getFluidInTank(1).getAmount());
        assertEquals(250, restored.inputView().getFluidInTank(3).getAmount());
        assertEquals(100, restored.inputView().getFluidInTank(5).getAmount());
        assertEquals(500, restored.outputView().getFluidInTank(8).getAmount());
        assertEquals(saved, restored.save(REGISTRIES));
    }

    @Test
    void noArgumentPersistenceKeepsBuiltInComponentsAndEmptyTankPositions() {
        BasicProcessingFluidStorage original = componentStorage(1_000);
        original.inputView().fill(componentWater("input", 7, 350), IFluidHandler.FluidAction.EXECUTE);
        original.insertOutputsExact(List.of(new FluidVolume(WATER, 200)));
        BasicProcessingFluidStorage restored = storage(1_000);
        restored.load(original.save());
        assertTanksEqual(original.inputView(), restored.inputView());
        assertTanksEqual(original.outputView(), restored.outputView());
        assertEquals(original.save(), restored.save());
    }

    @Test
    void loadsSchemaOneAtOriginalTankPositionsAndResavesAsSchemaTwo() {
        CompoundTag legacy = legacySave();
        legacy.getList("inputs", Tag.TAG_COMPOUND).set(2, legacyTank(WATER, 1_000));
        legacy.getList("outputs", Tag.TAG_COMPOUND).set(7, legacyTank(LAVA, 275));
        BasicProcessingFluidStorage restored = storage(1_000);
        restored.load(legacy, REGISTRIES);
        assertTrue(restored.inputView().getFluidInTank(0).isEmpty());
        assertTrue(restored.outputView().getFluidInTank(0).isEmpty());
        assertEquals(1_000, restored.inputView().getFluidInTank(2).getAmount());
        assertEquals(275, restored.outputView().getFluidInTank(7).getAmount());
        assertTrue(restored.inputView().getFluidInTank(2).is(Fluids.WATER));
        assertTrue(restored.outputView().getFluidInTank(7).is(Fluids.LAVA));
        CompoundTag migrated = restored.save(REGISTRIES);
        assertEquals(2, migrated.getInt("schema_version"));
        BasicProcessingFluidStorage second = storage(1_000);
        second.load(migrated, REGISTRIES);
        assertTanksEqual(restored.inputView(), second.inputView());
        assertTanksEqual(restored.outputView(), second.outputView());
    }

    @Test
    void rejectsOverCapacityAndNonpositiveAmountsWithoutChangingEitherBank() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.inputView().fill(componentWater("existing", 4, 250), IFluidHandler.FluidAction.EXECUTE);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 125)));
        for (int amount : new int[] { 0, -1, 1_001 }) {
            CompoundTag invalid = storage.save(REGISTRIES);
            invalid.getList("inputs", Tag.TAG_COMPOUND).getCompound(0).putInt("amount", 800);
            invalid.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).putInt("amount", amount);
            assertRejectedAtomically(storage, invalid);
            CompoundTag legacy = legacySave();
            legacy.getList("inputs", Tag.TAG_COMPOUND).set(0, legacyTank(WATER, 800));
            legacy.getList("outputs", Tag.TAG_COMPOUND).set(8, legacyTank(WATER, amount));
            assertRejectedAtomically(storage, legacy);
        }
    }

    @Test
    void rejectsMalformedAndUnknownComponentPayloadsRatherThanLoadingPlainWater() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.inputView().fill(componentWater("existing", 5, 250), IFluidHandler.FluidAction.EXECUTE);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 125)));
        CompoundTag valid = storage.save(REGISTRIES);
        valid.getList("inputs", Tag.TAG_COMPOUND).getCompound(0).putInt("amount", 800);

        CompoundTag unknownComponent = valid.copy();
        unknownComponent.getList("outputs", Tag.TAG_COMPOUND).getCompound(0)
            .getCompound("components").putString("missing:component", "must not disappear");
        assertRejectedAtomically(storage, unknownComponent);

        CompoundTag malformedData = valid.copy();
        malformedData.getList("outputs", Tag.TAG_COMPOUND).getCompound(0)
            .getCompound("components").putString("minecraft:custom_data", "not a compound");
        assertRejectedAtomically(storage, malformedData);

        CompoundTag malformedName = valid.copy();
        malformedName.getList("outputs", Tag.TAG_COMPOUND).getCompound(0)
            .getCompound("components").put("minecraft:custom_name", new CompoundTag());
        assertRejectedAtomically(storage, malformedName);

        CompoundTag malformedComponents = valid.copy();
        malformedComponents.getList("outputs", Tag.TAG_COMPOUND).getCompound(0)
            .putString("components", "not a component map");
        assertRejectedAtomically(storage, malformedComponents);

        CompoundTag unknownFluid = valid.copy();
        unknownFluid.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).putString("id", "missing:fluid");
        assertRejectedAtomically(storage, unknownFluid);
    }

    @Test
    void rejectsIncompleteOrUnknownSchemasAndMalformedTankLayoutsAtomically() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.inputView().fill(componentWater("existing", 6, 250), IFluidHandler.FluidAction.EXECUTE);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 125)));
        CompoundTag valid = storage.save(REGISTRIES);
        for (int schema : new int[] { 0, 3 }) {
            CompoundTag future = valid.copy();
            future.putInt("schema_version", schema);
            assertRejectedAtomically(storage, future);
        }
        CompoundTag missingSchema = valid.copy();
        missingSchema.remove("schema_version");
        assertRejectedAtomically(storage, missingSchema);

        CompoundTag missingAmount = valid.copy();
        missingAmount.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).remove("amount");
        assertRejectedAtomically(storage, missingAmount);
        CompoundTag wrongAmount = valid.copy();
        wrongAmount.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).putString("amount", "125");
        assertRejectedAtomically(storage, wrongAmount);
        CompoundTag overflowingAmount = valid.copy();
        overflowingAmount.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).putLong("amount", 4_294_967_421L);
        assertRejectedAtomically(storage, overflowingAmount);
        CompoundTag missingFluid = valid.copy();
        missingFluid.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).remove("id");
        assertRejectedAtomically(storage, missingFluid);

        CompoundTag shortBank = valid.copy();
        shortBank.getList("outputs", Tag.TAG_COMPOUND).remove(8);
        assertRejectedAtomically(storage, shortBank);
        CompoundTag wrongListType = valid.copy();
        ListTag strings = new ListTag();
        for (int tank = 0; tank < BasicProcessingFluidStorage.OUTPUT_TANKS; tank++) {
            strings.add(StringTag.valueOf("invalid tank"));
        }
        wrongListType.put("outputs", strings);
        assertRejectedAtomically(storage, wrongListType);

        CompoundTag malformedLegacy = legacySave();
        malformedLegacy.getList("outputs", Tag.TAG_COMPOUND).set(0, legacyTank(WATER, 125));
        malformedLegacy.getList("outputs", Tag.TAG_COMPOUND).getCompound(0).putInt("amount_mb", 125);
        assertRejectedAtomically(storage, malformedLegacy);
        CompoundTag unknownLegacy = legacySave();
        unknownLegacy.getList("outputs", Tag.TAG_COMPOUND).set(0, legacyTank(FluidId.parse("missing:fluid"), 125));
        assertRejectedAtomically(storage, unknownLegacy);
    }

    @Test
    void pumpRollbackRestoresUndeliveredTailToItsOriginalOutputTankIndices() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 2_500)));
        FluidStack identity = storage.outputView().getFluidInTank(0);
        try (FluidTapTransactionalSource source = storage.openPumpOutputSource(storage.outputView(), () -> true)) {
            FluidStack drained = source.drain(identity.copyWithAmount(1_500), IFluidHandler.FluidAction.EXECUTE);
            assertEquals(1_500, drained.getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(identity, drained));
            assertTrue(storage.outputView().getFluidInTank(0).isEmpty());
            assertEquals(500, storage.outputView().getFluidInTank(1).getAmount());
            assertEquals(500, storage.outputView().getFluidInTank(2).getAmount());

            source.restoreExactly(drained.copyWithAmount(900));

            assertEquals(400, storage.outputView().getFluidInTank(0).getAmount());
            assertEquals(1_000, storage.outputView().getFluidInTank(1).getAmount());
            assertEquals(500, storage.outputView().getFluidInTank(2).getAmount());
            for (int tank = 0; tank < 3; tank++) {
                assertTrue(FluidStack.isSameFluidSameComponents(identity, storage.outputView().getFluidInTank(tank)));
            }
            BasicProcessingFluidStorage restored = storage(1_000);
            restored.load(storage.save(REGISTRIES), REGISTRIES);
            assertTanksEqual(storage.outputView(), restored.outputView());
        }
    }

    @Test
    void pumpRollbackRejectsWrongIdentityOverpaymentRepeatedPaymentAndClosedSession() {
        BasicProcessingFluidStorage storage = componentStorage(1_000);
        storage.insertOutputsExact(List.of(new FluidVolume(WATER, 2_500)));
        CompoundTag original = storage.save(REGISTRIES);
        FluidStack identity = storage.outputView().getFluidInTank(0);
        assertEquals(0, storage.outputView().fill(identity, IFluidHandler.FluidAction.EXECUTE));
        FluidTapTransactionalSource source = storage.openPumpOutputSource(storage.outputView(), () -> true);
        assertEquals(0, source.fill(identity, IFluidHandler.FluidAction.EXECUTE));
        assertThrows(IllegalArgumentException.class, () -> source.restoreExactly(identity));
        assertEquals(original, storage.save(REGISTRIES));

        FluidStack drained = source.drain(identity.copyWithAmount(1_500), IFluidHandler.FluidAction.EXECUTE);
        CompoundTag afterDrain = storage.save(REGISTRIES);
        FluidStack wrongIdentity = drained.copyWithAmount(100);
        wrongIdentity.set(DataComponents.CUSTOM_NAME, Component.literal("different identity"));
        assertThrows(IllegalArgumentException.class, () -> source.restoreExactly(wrongIdentity));
        assertEquals(afterDrain, storage.save(REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> source.restoreExactly(drained.copyWithAmount(1_501)));
        assertEquals(afterDrain, storage.save(REGISTRIES));

        source.restoreExactly(drained);
        assertEquals(original, storage.save(REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> source.restoreExactly(drained));
        assertEquals(original, storage.save(REGISTRIES));
        source.close();
        assertThrows(IllegalStateException.class, () -> source.restoreExactly(drained));
        assertThrows(IllegalStateException.class,
            () -> source.drain(identity, IFluidHandler.FluidAction.SIMULATE));
        assertEquals(0, storage.outputView().fill(identity, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(original, storage.save(REGISTRIES));
    }

    private static void assertRejectedAtomically(BasicProcessingFluidStorage storage, CompoundTag invalid) {
        CompoundTag before = storage.save(REGISTRIES);
        assertThrows(IllegalArgumentException.class, () -> storage.load(invalid, REGISTRIES));
        assertEquals(before, storage.save(REGISTRIES));
    }

    private static void assertTanksEqual(IFluidHandler expected, IFluidHandler actual) {
        assertEquals(expected.getTanks(), actual.getTanks());
        for (int tank = 0; tank < expected.getTanks(); tank++) {
            FluidStack original = expected.getFluidInTank(tank);
            FluidStack restored = actual.getFluidInTank(tank);
            assertEquals(original.getAmount(), restored.getAmount(), "tank " + tank);
            assertTrue(FluidStack.isSameFluidSameComponents(original, restored), "tank " + tank);
        }
    }

    private static FluidStack componentWater(String name, int marker, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        CompoundTag data = new CompoundTag();
        data.putInt("marker", marker);
        data.putString("payload", "persisted Pump identity");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    private static BasicProcessingFluidStorage componentStorage(int tankCapacity) {
        return new BasicProcessingFluidStorage(
            tankCapacity, BasicProcessingFluidStorageTest::toCore,
            volume -> componentWater("output", 99, Math.toIntExact(volume.amountMb())), () -> { }
        );
    }

    private static CompoundTag legacySave() {
        CompoundTag root = new CompoundTag();
        root.putInt("schema_version", 1);
        for (String bank : List.of("inputs", "outputs")) {
            ListTag tanks = new ListTag();
            int count = bank.equals("inputs")
                ? BasicProcessingFluidStorage.INPUT_TANKS : BasicProcessingFluidStorage.OUTPUT_TANKS;
            for (int tank = 0; tank < count; tank++) {
                tanks.add(new CompoundTag());
            }
            root.put(bank, tanks);
        }
        return root;
    }

    private static CompoundTag legacyTank(FluidId fluid, long amount) {
        CompoundTag entry = new CompoundTag();
        entry.putString("fluid", fluid.toString());
        entry.putLong("amount_mb", amount);
        return entry;
    }

    private static BasicProcessingFluidStorage storage(int tankCapacity) {
        return new BasicProcessingFluidStorage(
            tankCapacity,
            BasicProcessingFluidStorageTest::toCore,
            BasicProcessingFluidStorageTest::toPlatform,
            new AtomicInteger()::incrementAndGet
        );
    }

    private static Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        FluidId id = stack.getFluid().isSame(Fluids.WATER) ? WATER
            : stack.getFluid().isSame(Fluids.LAVA) ? LAVA : null;
        return id == null ? Optional.empty() : Optional.of(new FluidVolume(id, stack.getAmount()));
    }

    private static FluidStack toPlatform(FluidVolume volume) {
        if (volume.fluidId().equals(WATER)) {
            return new FluidStack(Fluids.WATER, Math.toIntExact(volume.amountMb()));
        }
        if (volume.fluidId().equals(LAVA)) {
            return new FluidStack(Fluids.LAVA, Math.toIntExact(volume.amountMb()));
        }
        throw new IllegalArgumentException("Unsupported test fluid");
    }
}
