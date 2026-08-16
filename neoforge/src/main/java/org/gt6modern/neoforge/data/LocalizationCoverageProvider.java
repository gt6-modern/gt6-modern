// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;

/** Emits machine-readable completeness metadata for the first-class zh_cn catalog. */
public final class LocalizationCoverageProvider implements DataProvider {
    private final PackOutput output;

    public LocalizationCoverageProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Map<String, String> canonical = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> translated = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        Set<String> missing = new TreeSet<>(canonical.keySet());
        missing.removeAll(translated.keySet());
        Set<String> extra = new TreeSet<>(translated.keySet());
        extra.removeAll(canonical.keySet());

        JsonObject report = new JsonObject();
        report.addProperty("schema", 1);
        report.addProperty("canonical_locale", StarterTranslations.EN_US);
        report.addProperty("locale", StarterTranslations.ZH_CN);
        report.addProperty("canonical_keys", canonical.size());
        report.addProperty("translated_keys", translated.size());
        report.add("missing_keys", stringArray(missing));
        report.add("extra_keys", stringArray(extra));

        Path target = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("lang")
            .resolve("coverage")
            .resolve(StarterTranslations.ZH_CN + ".json");
        return DataProvider.saveStable(cache, report, target);
    }

    @Override
    public String getName() {
        return "Localization coverage: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonArray stringArray(Set<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }
}
