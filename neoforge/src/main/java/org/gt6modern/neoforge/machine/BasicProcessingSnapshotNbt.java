// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeId;

/** Strict schema-v1 semantic NBT codec for shared basic-processing progress. */
final class BasicProcessingSnapshotNbt {
    private static final int SCHEMA_VERSION = 1;
    private static final String SCHEMA = "schema_version";
    private static final String PHASE = "phase";
    private static final String RECIPE = "recipe";
    private static final String BATCH = "batch";
    private static final String ITEM_OUTPUTS = "item_outputs";
    private static final String FLUID_OUTPUTS = "fluid_outputs";
    private static final String PROGRESS = "progress";
    private static final String DURATION = "duration";
    private static final String ENERGY_RATE = "energy_rate";
    private static final String MATERIAL = "material";
    private static final String FORM = "form";
    private static final String COUNT = "count";
    private static final String FLUID = "fluid";
    private static final String AMOUNT = "amount_mb";
    private static final MaterialRegistry MATERIALS = StarterMaterials.createRegistry();
    private static final MaterialFormRegistry FORMS = StarterMaterialForms.createRegistry();

    private BasicProcessingSnapshotNbt() {
    }

    static CompoundTag write(BasicProcessingSnapshot snapshot) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA, SCHEMA_VERSION);
        root.putString(PHASE, snapshot.phase().name());
        if (snapshot.phase() == ProcessingPhase.IDLE) {
            return root;
        }
        root.putString(RECIPE, snapshot.selectedRecipeId().orElseThrow().toString());
        root.putInt(BATCH, snapshot.batchCount());
        root.putLong(PROGRESS, snapshot.progressTicks());
        root.putLong(DURATION, snapshot.durationTicks());
        root.putLong(ENERGY_RATE, snapshot.energyUnitsPerTick());
        root.put(ITEM_OUTPUTS, writeItems(snapshot.pendingItemOutputs()));
        root.put(FLUID_OUTPUTS, writeFluids(snapshot.pendingFluidOutputs()));
        return root;
    }

    static BasicProcessingSnapshot read(CompoundTag root) {
        require(root, SCHEMA, Tag.TAG_INT);
        require(root, PHASE, Tag.TAG_STRING);
        if (root.getInt(SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported basic-processing snapshot schema");
        }
        ProcessingPhase phase;
        try {
            phase = ProcessingPhase.valueOf(root.getString(PHASE));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid basic-processing phase", exception);
        }
        if (phase == ProcessingPhase.IDLE) {
            return BasicProcessingSnapshot.idle();
        }
        require(root, RECIPE, Tag.TAG_STRING);
        require(root, BATCH, Tag.TAG_INT);
        require(root, PROGRESS, Tag.TAG_LONG);
        require(root, DURATION, Tag.TAG_LONG);
        require(root, ENERGY_RATE, Tag.TAG_LONG);
        require(root, ITEM_OUTPUTS, Tag.TAG_LIST);
        require(root, FLUID_OUTPUTS, Tag.TAG_LIST);
        return new BasicProcessingSnapshot(
            phase,
            Optional.of(RecipeId.parse(root.getString(RECIPE))),
            root.getInt(BATCH),
            readItems(root.getList(ITEM_OUTPUTS, Tag.TAG_COMPOUND)),
            readFluids(root.getList(FLUID_OUTPUTS, Tag.TAG_COMPOUND)),
            root.getLong(PROGRESS),
            root.getLong(DURATION),
            root.getLong(ENERGY_RATE)
        );
    }

    private static ListTag writeItems(List<MaterialFormStack> outputs) {
        ListTag result = new ListTag();
        for (MaterialFormStack output : outputs) {
            CompoundTag entry = new CompoundTag();
            entry.putString(MATERIAL, output.variant().materialId().toString());
            entry.putString(FORM, output.variant().formId().toString());
            entry.putLong(COUNT, output.itemCount());
            result.add(entry);
        }
        return result;
    }

    private static List<MaterialFormStack> readItems(ListTag entries) {
        List<MaterialFormStack> result = new ArrayList<>(entries.size());
        for (int index = 0; index < entries.size(); index++) {
            CompoundTag entry = entries.getCompound(index);
            require(entry, MATERIAL, Tag.TAG_STRING);
            require(entry, FORM, Tag.TAG_STRING);
            require(entry, COUNT, Tag.TAG_LONG);
            result.add(new MaterialFormStack(
                new MaterialFormVariant(
                    MATERIALS.require(MaterialId.parse(entry.getString(MATERIAL))),
                    FORMS.require(MaterialFormId.parse(entry.getString(FORM)))
                ),
                entry.getLong(COUNT)
            ));
        }
        return List.copyOf(result);
    }

    private static ListTag writeFluids(List<FluidVolume> outputs) {
        ListTag result = new ListTag();
        for (FluidVolume output : outputs) {
            CompoundTag entry = new CompoundTag();
            entry.putString(FLUID, output.fluidId().toString());
            entry.putLong(AMOUNT, output.amountMb());
            result.add(entry);
        }
        return result;
    }

    private static List<FluidVolume> readFluids(ListTag entries) {
        List<FluidVolume> result = new ArrayList<>(entries.size());
        for (int index = 0; index < entries.size(); index++) {
            CompoundTag entry = entries.getCompound(index);
            require(entry, FLUID, Tag.TAG_STRING);
            require(entry, AMOUNT, Tag.TAG_LONG);
            result.add(new FluidVolume(
                FluidId.parse(entry.getString(FLUID)), entry.getLong(AMOUNT)
            ));
        }
        return List.copyOf(result);
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) {
            throw new IllegalArgumentException("Missing basic-processing snapshot field: " + key);
        }
    }
}
