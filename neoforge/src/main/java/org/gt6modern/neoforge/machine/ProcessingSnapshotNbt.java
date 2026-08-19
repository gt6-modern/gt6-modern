// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingStateSnapshot;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeId;

/** Strict semantic NBT codec for the active processing snapshot. */
final class ProcessingSnapshotNbt {
    private static final String PHASE = "phase";
    private static final String RECIPE = "recipe";
    private static final String PROGRESS = "progress";
    private static final String DURATION = "duration";
    private static final String OUTPUTS = "outputs";
    private static final String MATERIAL = "material";
    private static final String FORM = "form";
    private static final String COUNT = "count";

    private static final MaterialRegistry MATERIALS = StarterMaterials.createRegistry();
    private static final MaterialFormRegistry FORMS = StarterMaterialForms.createRegistry();

    private ProcessingSnapshotNbt() {
    }

    static CompoundTag write(ProcessingStateSnapshot snapshot) {
        CompoundTag tag = new CompoundTag();
        tag.putString(PHASE, snapshot.phase().name());
        if (snapshot.phase() == ProcessingPhase.IDLE) {
            return tag;
        }

        tag.putString(RECIPE, snapshot.selectedRecipeId().orElseThrow().toString());
        tag.putLong(PROGRESS, snapshot.progressTicks());
        tag.putLong(DURATION, snapshot.durationTicks());
        ListTag outputs = new ListTag();
        for (MaterialFormStack output : snapshot.pendingOutputs()) {
            CompoundTag entry = new CompoundTag();
            entry.putString(MATERIAL, output.variant().materialId().toString());
            entry.putString(FORM, output.variant().formId().toString());
            entry.putLong(COUNT, output.itemCount());
            outputs.add(entry);
        }
        tag.put(OUTPUTS, outputs);
        return tag;
    }

    static ProcessingStateSnapshot read(CompoundTag tag) {
        ProcessingPhase phase;
        try {
            phase = ProcessingPhase.valueOf(requireString(tag, PHASE));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid persisted processing phase", exception);
        }
        if (phase == ProcessingPhase.IDLE) {
            return ProcessingStateSnapshot.idle();
        }

        RecipeId recipe = RecipeId.parse(requireString(tag, RECIPE));
        long progress = requireLong(tag, PROGRESS);
        long duration = requireLong(tag, DURATION);
        ListTag outputTags = tag.getList(OUTPUTS, Tag.TAG_COMPOUND);
        if (outputTags.isEmpty()) {
            throw new IllegalArgumentException("Active processing state has no persisted outputs");
        }
        List<MaterialFormStack> outputs = new ArrayList<>(outputTags.size());
        for (int index = 0; index < outputTags.size(); index++) {
            CompoundTag outputTag = outputTags.getCompound(index);
            MaterialId materialId = MaterialId.parse(requireString(outputTag, MATERIAL));
            MaterialFormId formId = MaterialFormId.parse(requireString(outputTag, FORM));
            outputs.add(new MaterialFormStack(
                new MaterialFormVariant(
                    MATERIALS.require(materialId),
                    FORMS.require(formId)
                ),
                requireLong(outputTag, COUNT)
            ));
        }
        return new ProcessingStateSnapshot(
            phase,
            Optional.of(recipe),
            outputs,
            progress,
            duration
        );
    }

    private static String requireString(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) {
            throw new IllegalArgumentException("Missing persisted string: " + key);
        }
        return tag.getString(key);
    }

    private static long requireLong(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Missing persisted long: " + key);
        }
        return tag.getLong(key);
    }
}
