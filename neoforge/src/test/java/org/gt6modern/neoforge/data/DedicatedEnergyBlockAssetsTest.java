// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.BatteryBoxBlock;
import org.gt6modern.neoforge.machine.EnergyConverterBlock;
import org.gt6modern.neoforge.machine.PassiveBatteryBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DedicatedEnergyBlockAssetsTest {
    @TempDir Path output;

    @BeforeAll
    static void bootstrap() {
        Bootstrap.bootStrap();
    }

    private static final List<String> FACINGS =
        List.of("north", "south", "west", "east", "up", "down");

    private JsonObject readState(String namespace, String path) throws Exception {
        Path file = output.resolve("assets").resolve(namespace).resolve("blockstates").resolve(path + ".json");
        assertTrue(Files.exists(file), "Missing generated blockstate " + file);
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private void assertModelResolves(String path, String model) throws Exception {
        String prefix = "gt6modern:block/";
        assertTrue(model.startsWith(prefix), "Model reference " + model + " for " + path + " has unexpected namespace");
        Path file = output.resolve("assets/gt6modern/models/block").resolve(model.substring(prefix.length()) + ".json");
        assertTrue(Files.exists(file), "Model reference " + model + " for " + path + " does not resolve to " + file);
    }

    private void assertSixFacingOnly(String path, JsonObject state) throws Exception {
        JsonObject variants = state.getAsJsonObject("variants");
        assertEquals(6, variants.size(), path + " must have exactly six facing variants");
        for (String facing : FACINGS) {
            assertTrue(variants.has("facing=" + facing), path + " missing facing=" + facing);
        }
        for (String key : variants.keySet()) {
            assertFalse(key.contains("machine_state"), path + " must not contain machine_state: " + key);
        }
        for (String facing : FACINGS) {
            assertModelResolves(path, variants.getAsJsonObject("facing=" + facing).get("model").getAsString());
        }
        assertEquals(180, variants.getAsJsonObject("facing=south").get("y").getAsInt(), path);
        assertEquals(270, variants.getAsJsonObject("facing=west").get("y").getAsInt(), path);
        assertEquals(90, variants.getAsJsonObject("facing=east").get("y").getAsInt(), path);
        assertEquals(270, variants.getAsJsonObject("facing=up").get("x").getAsInt(), path);
        assertEquals(90, variants.getAsJsonObject("facing=down").get("x").getAsInt(), path);
        assertFalse(variants.getAsJsonObject("facing=north").has("y"), path);
        assertFalse(variants.getAsJsonObject("facing=north").has("x"), path);
    }

    private static void assertHostFacingOnly(Block block) {
        for (var prop : block.getStateDefinition().getProperties()) {
            assertEquals(BlockStateProperties.FACING, prop,
                block.getClass().getSimpleName() + " exposes unexpected property " + prop.getName());
        }
        assertEquals(6, block.getStateDefinition().getPossibleStates().size(),
            block.getClass().getSimpleName() + " should have six possible states");
    }

    private static void assertHostMatchesVariants(Block block, JsonObject state) {
        var variants = state.getAsJsonObject("variants");
        for (BlockState bs : block.getStateDefinition().getPossibleStates()) {
            Direction facing = bs.getValue(BlockStateProperties.FACING);
            assertTrue(variants.has("facing=" + facing.getName()),
                block.getClass().getSimpleName() + " actual state " + facing + " lacks a generated variant");
        }
    }

    private static Block registeredBlock(MachineCatalogEntry entry) {
        ResourceLocation id = ResourceLocation.parse(entry.id().toString());
        var supplier = Gt6Blocks.machineBlocks().get(id);
        assertNotNull(supplier, "No registered block for catalog entry " + id);
        Block block = supplier.get();
        assertNotNull(block, "Registered block supplier returned null for " + id);
        return block;
    }

    @Test void batteryBoxesAndConvertersUseSixRotatedFacingVariants() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();

        int batteryBoxCount = 0;
        var zpmDechargerIds = new java.util.HashSet<Integer>();
        int converterCount = 0;
        var quantumConverterIds = new java.util.HashSet<Integer>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (Gt6Blocks.isTreeHole(entry) || Gt6Blocks.isSapBag(entry)) continue;
            if (!Gt6Blocks.ownsItsCatalogShell(entry)) continue; // D188 / #496, #485
            Block host = registeredBlock(entry);
            if (host instanceof BatteryBoxBlock) {
                batteryBoxCount++;
                if (org.gt6modern.neoforge.machine.BatteryBoxBlockEntity.isZpmDecharger(entry)) {
                    assertTrue(zpmDechargerIds.add(entry.legacyId()), "duplicate ZPM decharger ID");
                }
            } else if (host instanceof EnergyConverterBlock) {
                converterCount++;
                if (entry.legacyClass().equals("MultiTileEntityQuantumEnergizerLaser")) {
                    assertTrue(quantumConverterIds.add(entry.legacyId()), "duplicate quantum converter ID");
                }
            } else {
                continue;
            }
            String path = entry.id().path();
            JsonObject state = readState(entry.id().namespace(), path);
            assertHostFacingOnly(host);
            assertSixFacingOnly(path, state);
            assertHostMatchesVariants(host, state);
        }
        assertEquals(42, batteryBoxCount, "batterybox/crystalcharger/ZPM decharger catalog identity count");
        assertEquals(java.util.Set.of(11170, 11171), zpmDechargerIds, "exact dedicated ZPM decharger identities");
        assertTrue(converterCount > 0, "expected at least one packet converter identity");
        assertEquals(java.util.Set.of(10121, 10122, 10123, 10124, 10125), quantumConverterIds,
            "exact dedicated quantum converter identities");
    }

    @Test void passiveBatteriesUseUnrotatedDefaultVariant() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();

        int passiveCount = 0;
        var portableIvCellIds = new java.util.HashSet<Integer>();
        var zpmDepositIds = new java.util.HashSet<Integer>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (Gt6Blocks.isTreeHole(entry) || Gt6Blocks.isSapBag(entry)) continue;
            if (!Gt6Blocks.ownsItsCatalogShell(entry)) continue; // D188 / #496, #485
            Block host = registeredBlock(entry);
            if (!(host instanceof PassiveBatteryBlock)) continue;
            passiveCount++;
            if (entry.legacyClass().equals("MultiTileEntityAneutronicFusion")) {
                assertTrue(portableIvCellIds.add(entry.legacyId()), "duplicate IV portable cell ID");
            }
            if (entry.legacyClass().equals("MultiTileEntityZPM")) {
                assertTrue(zpmDepositIds.add(entry.legacyId()), "duplicate ZPM deposit ID");
            }
            String path = entry.id().path();
            assertHostFacingOnly(host);

            JsonObject state = readState(entry.id().namespace(), path);
            JsonObject variants = state.getAsJsonObject("variants");
            assertEquals(1, variants.size(), path + " passive battery must emit exactly one default variant");
            assertTrue(variants.has(""), path + " passive battery default variant key must be empty");
            JsonObject variant = variants.getAsJsonObject("");
            assertFalse(variant.has("x"), path + " passive battery default variant must not rotate x");
            assertFalse(variant.has("y"), path + " passive battery default variant must not rotate y");
            String model = variant.get("model").getAsString();
            assertEquals("gt6modern:block/" + path, model, path + " passive battery model id drift");
            assertModelResolves(path, model);

            Path modelFile = output.resolve("assets/gt6modern/models/block").resolve(path + ".json");
            assertTrue(Files.exists(modelFile), "Missing generated model " + modelFile);
            JsonObject generated = JsonParser.parseString(Files.readString(modelFile)).getAsJsonObject();
            assertEquals("minecraft:block/cube_bottom_top", generated.get("parent").getAsString(),
                path + " passive battery model parent drift");
            JsonObject textures = generated.getAsJsonObject("textures");
            assertTrue(textures.get("top").getAsString().endsWith("/top"),
                path + " passive battery top texture must end with /top");
            assertTrue(textures.get("bottom").getAsString().endsWith("/bottom"),
                path + " passive battery bottom texture must end with /bottom");
            assertTrue(textures.get("side").getAsString().endsWith("/sides"),
                path + " passive battery side texture must end with /sides");
        }
        // Two already-registered portable IV cells now have the dedicated passive runtime.
        assertEquals(java.util.Set.of(14600, 14601), portableIvCellIds, "exact new passive cell identities");
        assertEquals(java.util.Set.of(14999), zpmDepositIds, "exact inert ZPM deposit identity");
        assertEquals(42, passiveCount, "passive battery/cell/deposit catalog identity count");
    }

    @Test void electromagnetUsesSixFacingsAndBasicOutputUnchanged() throws Exception {
        new MachineBlockAssetsProvider(new PackOutput(output)).run(CachedOutput.NO_CACHE).join();

        int magnetCount = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (Gt6Blocks.isTreeHole(entry) || Gt6Blocks.isSapBag(entry)) continue;
            if (!Gt6Blocks.ownsItsCatalogShell(entry)) continue; // D188 / #496, #485
            if (!entry.legacyClass().equals("MultiTileEntityMagnetElectric")) continue;
            magnetCount++;
            assertTrue(entry.legacyId() >= 10031 && entry.legacyId() <= 10035);
            String path = entry.id().path();
            var host = registeredBlock(entry);
            var state = readState(entry.id().namespace(), path);
            assertInstanceOf(EnergyConverterBlock.class, host);
            assertHostFacingOnly(host);
            assertSixFacingOnly(path, state);
            assertHostMatchesVariants(host, state);
            // Existing source activity artwork remains generated for future presentation.
            assertModelResolves(path, "gt6modern:block/" + path + "_active");
        }
        assertEquals(5, magnetCount, "dedicated electromagnet catalog identity count");

        MachineCatalogEntry basic = null;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.legacyId() == 20001) { basic = entry; break; }
        }
        assertNotNull(basic, "basic-processing legacy id 20001 must exist in catalog");
        String basicPath = basic.id().path();
        JsonObject basicState = readState(basic.id().namespace(), basicPath);
        ResourceLocation basicId = ResourceLocation.fromNamespaceAndPath(basic.id().namespace(), basicPath);
        assertEquals(MachineBlockAssetsProvider.facingMachineStateBlockstateJson(basicId), basicState,
            "basic-processing 20001 state shape drift");
        for (String key : basicState.getAsJsonObject("variants").keySet()) {
            assertTrue(key.startsWith("facing=") && key.contains("machine_state="),
                "20001 variant key unexpected: " + key);
        }
    }
}
