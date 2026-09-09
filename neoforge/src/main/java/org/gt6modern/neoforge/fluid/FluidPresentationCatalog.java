// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;

/** Visual-only projection of the pinned GT6 fluid source; owns no fluid semantics. */
final class FluidPresentationCatalog {
    static final String RESOURCE =
        "/org/gt6modern/neoforge/fluid/generated/fluid-presentation.tsv";

    private final Map<FluidId, Entry> entries;

    private FluidPresentationCatalog(Map<FluidId, Entry> entries) {
        this.entries = Map.copyOf(entries);
    }

    static FluidPresentationCatalog loadDefault() {
        var input = FluidPresentationCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing fluid presentation catalog: " + RESOURCE);
        LinkedHashMap<FluidId, Entry> entries = new LinkedHashMap<>();
        try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported fluid presentation catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 7 || !fields[0].equals("fluid")) {
                    throw new IllegalStateException("Malformed fluid presentation row");
                }
                FluidId id = FluidId.parse(decode(fields[1]));
                Entry entry = new Entry(
                    id,
                    Kind.valueOf(decode(fields[2])),
                    decode(fields[3]),
                    decode(fields[4]),
                    decode(fields[5]),
                    Integer.parseUnsignedInt(decode(fields[6]), 16)
                );
                if (entries.putIfAbsent(id, entry) != null) {
                    throw new IllegalStateException("Duplicate fluid presentation: " + id);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read fluid presentation catalog", exception);
        }
        Set<FluidId> expected = CompleteFluidCatalog.loadDefault().entries().stream()
            .map(entry -> entry.id()).collect(Collectors.toUnmodifiableSet());
        if (!entries.keySet().equals(expected)) {
            throw new IllegalStateException(
                "Fluid presentation IDs differ from complete fluid catalog: expected "
                    + expected.size() + ", got " + entries.size()
            );
        }
        return new FluidPresentationCatalog(entries);
    }

    Resolved require(FluidId id) {
        Entry entry = entries.get(id);
        if (entry == null) throw new IllegalArgumentException("Unknown fluid presentation: " + id);
        return entry.resolve();
    }

    int size() {
        return entries.size();
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    enum Kind { MATERIAL, EXPLICIT }

    private record Entry(
        FluidId id,
        Kind kind,
        String materialId,
        String phase,
        String texture,
        int tint
    ) {
        private Resolved resolve() {
            if (kind == Kind.EXPLICIT) {
                return new Resolved(ResourceLocation.parse(texture), tint);
            }
            var appearance = CompleteMaterialAppearance.fluidAppearance(
                MaterialId.parse(materialId), FluidPhase.valueOf(phase)
            );
            String family = texture.isBlank() ? appearance.textureSet() : texture;
            String form = switch (FluidPhase.valueOf(phase)) {
                case GAS -> "gas";
                case PLASMA -> "plasma";
                default -> "molten";
            };
            ResourceLocation sprite = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                "block/material_family/" + family.toLowerCase(java.util.Locale.ROOT) + "/" + form
            );
            return new Resolved(sprite, 0xFF000000 | appearance.argb() & 0x00FFFFFF);
        }
    }

    record Resolved(ResourceLocation texture, int tint) {
    }
}
