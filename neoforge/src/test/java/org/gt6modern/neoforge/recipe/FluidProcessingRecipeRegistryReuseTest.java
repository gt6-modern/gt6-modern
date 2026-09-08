// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.lang.reflect.Field;
import java.util.AbstractList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.core.registry.DomainRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

@Isolated("Temporarily observes the default catalog's entry traversal")
class FluidProcessingRecipeRegistryReuseTest {
    private static final ResourceLocation BRONZE_ID =
        ResourceLocation.parse("gt6modern:mixer/molten_bronze");
    private static final FluidId CUSTOM_ID = FluidId.parse("test:custom_tin");

    @Test
    void repeatedDefaultDecodesDoNotTraverseTheFullCatalogAgain() throws Exception {
        JsonElement json = bronzeJson();
        assertEquals(
            StarterFluidProcessingRecipes.MOLTEN_BRONZE,
            FluidProcessingRecipeJson.decode(BRONZE_ID, json)
        );
        CompleteFluidCatalog catalog = CompleteFluidCatalog.loadDefault();
        List<FluidCatalogEntry> original = catalog.entries();
        CountingEntries observed = new CountingEntries(original);
        Field entries = CompleteFluidCatalog.class.getDeclaredField("entries");
        entries.setAccessible(true);
        try {
            entries.set(catalog, observed);
            // Calibrate against a real rebuild, preserving every actual catalog entry.
            catalog.registry();
            assertEquals(original.size(), observed.reads);
            observed.reads = 0;

            for (int i = 0; i < 3; i++) {
                assertEquals(
                    StarterFluidProcessingRecipes.MOLTEN_BRONZE,
                    FluidProcessingRecipeJson.decode(BRONZE_ID, json)
                );
            }
            assertEquals(0, observed.reads, "Repeated default decodes rebuilt the fluid registry");
        } finally {
            entries.set(catalog, original);
        }
    }

    @Test
    void externalRegistryMutationCannotPolluteLaterDefaultDecodes() {
        FluidProcessingRecipeJson.decode(BRONZE_ID, bronzeJson());
        CompleteFluidCatalog catalog = CompleteFluidCatalog.loadDefault();
        DomainRegistry<FluidId, FluidDefinition> external = catalog.registry();
        DomainRegistry<FluidId, FluidDefinition> independent = catalog.registry();
        assertNotSame(external, independent);

        external.register(customTin(external));
        assertTrue(independent.get(CUSTOM_ID).isEmpty());
        assertTrue(catalog.registry().get(CUSTOM_ID).isEmpty());

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> FluidProcessingRecipeJson.decode(BRONZE_ID, customTinJson())
        );
        assertTrue(failure.getMessage().contains(BRONZE_ID.toString()));
        assertTrue(failure.getMessage().contains(CUSTOM_ID.toString()));
        assertEquals(
            StarterFluidProcessingRecipes.MOLTEN_BRONZE,
            FluidProcessingRecipeJson.decode(BRONZE_ID, bronzeJson())
        );
    }

    @Test
    void explicitCustomRegistryIsUsedOnlyForThatDecode() {
        DomainRegistry<FluidId, FluidDefinition> custom =
            CompleteFluidCatalog.loadDefault().registry();
        custom.register(customTin(custom));

        var decoded = FluidProcessingRecipeJson.decode(BRONZE_ID, customTinJson(), custom);
        assertEquals(CUSTOM_ID, decoded.fluidInputs().get(1).fluidId());
        assertEquals(1, decoded.fluidInputs().get(1).amountMb());
        assertThrows(
            IllegalArgumentException.class,
            () -> FluidProcessingRecipeJson.decode(BRONZE_ID, customTinJson())
        );
    }

    @Test
    void explicitRegistryDoesNotFallBackToDefaultFluids() {
        FluidProcessingRecipeJson.decode(BRONZE_ID, bronzeJson());
        DomainRegistry<FluidId, FluidDefinition> empty = new DomainRegistry<>(FluidDefinition::id);

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> FluidProcessingRecipeJson.decode(BRONZE_ID, bronzeJson(), empty)
        );
        assertTrue(failure.getMessage().contains("molten_copper"));
    }

    private static FluidDefinition customTin(DomainRegistry<FluidId, FluidDefinition> registry) {
        FluidDefinition tin = registry.require(StarterFluids.MOLTEN_TIN);
        return new FluidDefinition(
            CUSTOM_ID, tin.phase(), tin.temperatureKelvin(), tin.color(), tin.tags(), tin.legacyNames()
        );
    }

    private static JsonElement customTinJson() {
        return JsonParser.parseString(
            bronzeJson().toString().replace("gt6modern:molten_tin", CUSTOM_ID.toString())
        );
    }

    private static JsonElement bronzeJson() {
        return JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:mixer",
              "selector": 2,
              "fluid_inputs": [
                {"fluid": "gt6modern:molten_copper", "amount_mb": 3},
                {"fluid": "gt6modern:molten_tin", "amount_mb": 1}
              ],
              "fluid_outputs": [
                {"fluid": "gt6modern:molten_bronze", "amount_mb": 4}
              ],
              "duration_ticks": 4,
              "energy_type": "gt6modern:kinetic_rotation",
              "energy_units_per_tick": 16
            }
            """);
    }

    private static final class CountingEntries extends AbstractList<FluidCatalogEntry> {
        private final List<FluidCatalogEntry> delegate;
        private int reads;

        private CountingEntries(List<FluidCatalogEntry> delegate) {
            this.delegate = delegate;
        }

        @Override
        public FluidCatalogEntry get(int index) {
            reads++;
            return delegate.get(index);
        }

        @Override
        public int size() {
            return delegate.size();
        }
    }
}
