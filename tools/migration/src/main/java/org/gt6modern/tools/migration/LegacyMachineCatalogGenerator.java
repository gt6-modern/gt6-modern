// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gt6modern.core.machine.NativeWoodStorageVariant;

/** Generates the complete T127E GT6 machine and multiblock catalog. */
public final class LegacyMachineCatalogGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String OUTPUT_JSON =
        "migration/generated/machine-catalog.json";
    private static final String SUMMARY_JSON =
        "migration/generated/machine-catalog-summary.json";
    private static final String MACHINE_RESOURCE =
        "core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv";
    private static final String RESOLUTION_FILE =
        "migration/resolutions/006-t127e-machines.json";
    private static final String LEGACY_LOADER =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String LEGACY_WOOD_LOADER =
        "src/main/java/gregapi/load/LoaderWoodDictionary.java";
    private static final int VANILLA_BOOKSHELF_LINE = 181;
    private static final List<String> VANILLA_BOOKSHELF_WOODS =
        List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak");
    private static final List<String> VANILLA_BOOKSHELF_WOOD_SYMBOLS =
        List.of("Oak", "Spruce", "Birch", "Jungle", "Acacia", "DarkOak");
    private static final Pattern A_CLASS_MARKER = Pattern.compile(
        "aClass\\s*=\\s*(MultiTileEntity[A-Za-z0-9_]+)\\.class"
    );
    private static final Pattern A_MAT_MT = Pattern.compile(
        "aMat\\s*=\\s*(MT\\.[A-Za-z0-9_.\\[\\]]+|ANY\\.[A-Za-z0-9_]+|CS\\.[A-Za-z0-9_]+)"
    );
    private static final Pattern A_REGISTRY_ADD = Pattern.compile(
        "aRegistry\\.add\\("
    );
    private static final Pattern NBT_MATERIAL = Pattern.compile(
        "NBT_MATERIAL\\s*,\\s*([A-Za-z0-9_.\\[\\]]+(?:\\([^)]*\\))?)"
    );
    private static final Pattern NBT_TOUCH_STRING = Pattern.compile(
        "NBT_TEXTURE\\s*,\\s*\"([^\"]+)\""
    );
    private static final Pattern NBT_RECIPEMAP = Pattern.compile(
        "NBT_RECIPEMAP\\s*,\\s*RM\\.([A-Za-z0-9_]+)"
    );
    private static final Pattern NBT_ENERGY_ACCEPTED = Pattern.compile(
        "NBT_ENERGY_ACCEPTED\\s*,\\s*TD\\.Energy\\.([A-Za-z_]+)"
    );
    private static final Pattern NBT_ENERGY_EMITTED = Pattern.compile(
        "NBT_ENERGY_EMITTED\\s*,\\s*TD\\.Energy\\.([A-Za-z_]+)"
    );
    private static final Pattern NBT_ENERGY_ACCEPTED_SIDES = Pattern.compile(
        "NBT_ENERGY_ACCEPTED_SIDES\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_INPUT = Pattern.compile(
        "\\bNBT_INPUT\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_OUTPUT = Pattern.compile(
        "\\bNBT_OUTPUT\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_CAPACITY = Pattern.compile(
        "\\bNBT_CAPACITY\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_EFFICIENCY = Pattern.compile(
        "NBT_EFFICIENCY\\s*,\\s*([0-9_]+)"
    );
    private static final Pattern NBT_INV_SIDE = Pattern.compile(
        "NBT_INV_SIDE_(IN|OUT|AUTO_IN|AUTO_OUT)\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_TANK_SIDE = Pattern.compile(
        "NBT_TANK_SIDE_(IN|OUT|AUTO_IN|AUTO_OUT)\\s*,\\s*([^,)]+)"
    );
    private static final Pattern NBT_TANK_CAPACITY = Pattern.compile(
        "NBT_TANK_CAPACITY\\s*,\\s*([0-9_]+)"
    );
    private static final Pattern NBT_PARALLEL = Pattern.compile(
        "NBT_PARALLEL\\s*,\\s*([0-9]+)"
    );
    private static final Pattern NBT_HARDNESS = Pattern.compile(
        "NBT_HARDNESS\\s*,\\s*([0-9.]+F?)"
    );
    private static final Pattern NBT_RESISTANCE = Pattern.compile(
        "NBT_RESISTANCE\\s*,\\s*([0-9.]+F?)"
    );
    private static final Pattern NBT_FUELMAP = Pattern.compile(
        "NBT_FUELMAP\\s*,\\s*FM\\.([A-Za-z0-9_]+)"
    );
    private static final Pattern NBT_DESIGNS = Pattern.compile(
        "NBT_DESIGNS\\s*,\\s*([0-9]+)"
    );
    private static final Pattern NBT_FLAMMABILITY = Pattern.compile(
        "NBT_FLAMMABILITY\\s*,\\s*([0-9]+)"
    );
    private static final Pattern NBT_PIPESIZE = Pattern.compile(
        "NBT_PIPESIZE\\s*,\\s*VMAX\\[\\s*(\\d+)\\s*]"
    );
    private static final Pattern NBT_PIPEBANDWIDTH = Pattern.compile(
        "NBT_PIPEBANDWIDTH\\s*,\\s*([0-9]+)"
    );
    private static final Pattern NBT_DIAMETER = Pattern.compile(
        "NBT_DIAMETER\\s*,\\s*PX_P\\[\\s*(\\d+)\\s*]"
    );
    private static final Pattern NBT_OUTPUT_SU = Pattern.compile(
        "NBT_OUTPUT_SU\\s*,\\s*([0-9_*/A-Za-z]+)"
    );
    private static final Pattern NBT_PARALLEL_DURATION = Pattern.compile(
        "NBT_PARALLEL_DURATION\\s*,\\s*([TF])"
    );
    private static final Pattern NBT_HIDDEN = Pattern.compile(
        "NBT_HIDDEN\\s*,\\s*([TF])"
    );
    private static final Pattern LOOP_HEADER = Pattern.compile(
        "for\\s*\\(int\\s+(\\w+)\\s*=\\s*(-?\\d+)\\s*;\\s*\\1\\s*<\\s*(\\d+)\\s*;\\s*\\1\\+\\+\\)\\s*\\{"
    );
    private static final Pattern NUMERIC_SUM = Pattern.compile("(\\d+)\\+(\\d+)");
    private static final Pattern NUMERIC_DIFFERENCE = Pattern.compile("(\\d+)-(\\d+)");

    /**
     * Issue #354: registration loops whose NBT values are arithmetic expressions over
     * the loop variable collapsed to one representative row per call site. The scan
     * now evaluates the loop variable, but only for the loops pinned here, because
     * every other collapsed loop in the pinned Loader is intentionally represented by
     * a single row whose modern runtime derives the per-iteration variants from block
     * states rather than distinct block identities.
     *
     * <p>Key = 1-based loop header line in the pinned Loader_MultiTileEntities; value
     * = legacy class that must appear in the loop body (drift guard). Each pinned
     * loop keeps its representative (iteration 0) identity stable - the modern
     * side already registers blocks, assets and translations under the historical
     * id-path tails and existing worlds reference them - and adds one evaluated row
     * per remaining iteration.</p>
     */
    private static final Map<Integer, String> PINNED_LOOP_EXPANSIONS = Map.of(
        893, "MultiTileEntityBatteryBox",
        969, "MultiTileEntityCrystalCharger"
    );

    private static boolean isPinnedAxleId(int legacyId) {
        return legacyId >= 24770 && legacyId <= 24893 && legacyId % 10 <= 3;
    }

    private record LoopExpansion(String variable, int first, int limit) {
        /** Substitutes the loop variable with a concrete iteration index. */
        String unroll(String line, int value) {
            return line.replaceAll("\\b" + variable + "\\b", Integer.toString(value));
        }
    }
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyMachineCatalogGenerator() {
    }
    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Generated T127E machine catalog (%s).%n", generated.digest());
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Verified T127E machine catalog (%s).%n", generated.digest());
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = object(root.resolve("migration/generated/legacy-inventory.json"));
        JsonObject materialCatalog = object(root.resolve("migration/generated/material-catalog.json"));
        JsonObject energyCatalog = object(root.resolve("migration/generated/energy-transport-cover-catalog.json"));
        String legacyCommit = text(inventory, "legacyCommit");
        if (!legacyCommit.equals(text(materialCatalog, "legacyCommit"))
            || !legacyCommit.equals(text(energyCatalog, "legacyCommit"))) {
            throw new IllegalArgumentException("T120/T127A/T127D legacy commits differ");
        }
        Path legacyRoot = root.resolve("legacy-reference");
        String loaderSource;
        String woodSource;
        CatalogParameters parameters;
        try (LegacyGitBlobDigests blobDigests = LegacyGitBlobDigests.open(legacyRoot)) {
            loaderSource = new String(
                blobDigests.content(legacyCommit, LEGACY_LOADER), StandardCharsets.UTF_8);
            woodSource = new String(
                blobDigests.content(legacyCommit, LEGACY_WOOD_LOADER), StandardCharsets.UTF_8);
            verifyBottleCrateWoodDictionary(woodSource);
            String woodAliases = new String(blobDigests.content(legacyCommit,
                "src/main/java/gregtech/loaders/a/Loader_Woods.java"), StandardCharsets.UTF_8);
            verifyPinnedNativeWoods(loaderSource, woodSource, woodAliases);
            parameters = CatalogParameters.fromSources(
                new String(blobDigests.content(legacyCommit, "src/main/java/gregapi/data/MT.java"),
                    StandardCharsets.UTF_8),
                new String(blobDigests.content(legacyCommit, "src/main/java/gregapi/data/CS.java"),
                    StandardCharsets.UTF_8));
        }
        verifyPinnedMachineVocabulary(root, loaderSource);
        verifyPinnedVanillaBookshelves(loaderSource, woodSource);

        Map<String, String> materialIds = materialIds(materialCatalog);
        List<String> loaderLines = loaderSource.lines().collect(java.util.stream.Collectors.toList());
        List<MachineInfo> machines = machines(loaderLines, materialIds, parameters);
        if (machines.size() != 2082) {
            throw new IllegalArgumentException("Expected 2082 machine variants, found " + machines.size());
        }
        verifyFamiliesComplete(machines);

        JsonObject catalog = catalogJson(legacyCommit, machines);
        JsonObject summary = summaryJson(legacyCommit, machines);
        JsonObject resolutions = resolutionJson(legacyCommit, inventory, machines);
        Map<String, String> files = new LinkedHashMap<>();
        files.put(OUTPUT_JSON, json(catalog));
        files.put(SUMMARY_JSON, json(summary));
        files.put(MACHINE_RESOURCE, machineTsv(machines));
        files.put(RESOLUTION_FILE, json(resolutions));
        return new GeneratedFiles(files);
    }

    /** Expand only the six vanilla plank identities, never the other 294 wood indices. */
    private static void verifyPinnedVanillaBookshelves(String loaderSource, String woodSource) {
        List<String> loader = loaderSource.lines().toList();
        String registration = loader.get(VANILLA_BOOKSHELF_LINE - 1).replaceAll("\\s+", "");
        if (!registration.startsWith("for(inti=0;i<100;i++)aRegistry.add(\"WoodenBookshelf\","
                + "\"Storage\",i+7000,32751,MultiTileEntityBookShelf.class,0,16,aWooden,")
                || !registration.contains("NBT_TEXTURE,i,")
                || registration.contains("NBT_MATERIAL")) {
            throw new IllegalArgumentException("Pinned vanilla bookshelf registration drifted at line 181");
        }
        List<String> woods = woodSource.lines().toList();
        for (int index = 0; index < VANILLA_BOOKSHELF_WOODS.size(); index++) {
            String plank = woods.get(50 + index).replaceAll("\\s+", "");
            if (!plank.contains("newPlankEntry(ST.make(Blocks.planks,1," + index + "),")
                    || !plank.contains("MT.WOODS." + VANILLA_BOOKSHELF_WOOD_SYMBOLS.get(index)
                        + "," + index + ")")) {
                throw new IllegalArgumentException("Pinned vanilla plank identity drifted at index " + index);
            }
        }
    }

    private static void verifyPinnedNativeWoods(String loaderSource, String woodSource, String woodAliases) {
        List<String> lines = loaderSource.lines().toList();
        for (int sourceLine : List.of(181, 182, 183)) {
            String row = lines.get(sourceLine - 1).replaceAll("\\s+", "");
            int base = sourceLine == 181 ? 7000 : sourceLine == 182 ? 7900 : 7800;
            String texture = sourceLine == 181 ? "i" : sourceLine == 182 ? "i+100" : "i+200";
            if (!row.startsWith("for(inti=0;i<100;i++)aRegistry.add(\"WoodenBookshelf\",\"Storage\",i+" + base
                    + ",32751,MultiTileEntityBookShelf.class,0,16,aWooden,")
                    || !row.contains("NBT_TEXTURE," + texture + ",") || row.contains("NBT_MATERIAL")
                    || !row.contains("\"PPP\",\"sfr\",\"PPP\",'P',PlankData.PLANKS[" + texture + "]")) {
                throw new IllegalArgumentException("Pinned native bookshelf loop drifted: " + sourceLine);
            }
        }
        for (var wood : NativeWoodStorageVariant.values()) {
            String block = wood == NativeWoodStorageVariant.BLUE_SPRUCE ? "Planks2" : "Planks";
            if (wood == NativeWoodStorageVariant.WOOD) {
                if (!woodSource.replaceAll("\\s+", "").contains("newPlankEntry(IL.Plank.get(1),IL.Plank_Slab.get(1),55)")
                        || !woodAliases.replaceAll("\\s+", "").contains("IL.Plank.set(ST.make(BlocksGT.Planks,1,9))")) {
                    throw new IllegalArgumentException("Pinned native default plank alias drifted");
                }
                continue;
            }
            Pattern plank = Pattern.compile("newPlankEntry\\(ST\\.make\\(BlocksGT\\." + block + ",1,"
                + wood.plankVariant() + "\\).*?," + wood.plankIndex() + "[,)]");
            boolean found = woodSource.lines().filter(line -> !line.trim().startsWith("//"))
                .map(line -> line.replaceAll("\\s+", "")).anyMatch(line -> plank.matcher(line).find());
            if (!found) throw new IllegalArgumentException("Pinned native plank identity drifted: " + wood.woodName());
        }
    }

    /** Original representatives plus only the seventeen reviewed GT-owned PlankData indices. */
    private static List<Integer> storageWoodIndices(int line) {
        if (line < 181 || line > 184) return List.of();
        List<Integer> result = new ArrayList<>();
        if (line == 181 || line == 184) for (int i = 0; i < 6; i++) result.add(i);
        if (line == 183) result.add(200); // Preserve the historical foreign Beech shell unchanged.
        for (var wood : NativeWoodStorageVariant.values()) {
            if (line == 184 || wood.bookshelfSourceLine() == line) result.add(wood.plankIndex());
        }
        return List.copyOf(result);
    }

    private static void verifyBottleCrateLoop(String line) {
        String compact = line.replaceAll("\\s+", "");
        for (String required : List.of("for(inti=0;i<300;i++)", "i+8700,32751,MultiTileEntityBottleCrate.class,0,16",
                "NBT_TEXTURE,i", "\"sfr\",\"PGP\",\"BPB\"", "'B',OP.bolt.dat(ANY.Wood)", "'G',OD.itemGlue")) {
            if (!compact.contains(required)) throw new IllegalArgumentException("Pinned Bottle Crate loop drifted: " + required);
        }
    }

    private static void verifyBottleCrateWoodDictionary(String source) {
        List<String> lines = source.lines().toList();
        String[] names = {"Oak", "Spruce", "Birch", "Jungle", "Acacia", "DarkOak"};
        for (int index = 0; index < names.length; index++) {
            String compact = lines.get(50 + index).replaceAll("\\s+", "");
            if (!compact.contains("newPlankEntry(ST.make(Blocks.planks,1," + index + ")")
                    || !compact.contains("MT.WOODS." + names[index] + "," + index + ")")) {
                throw new IllegalArgumentException("Pinned Bottle Crate vanilla plank identity drifted: " + index);
            }
        }
    }

    private static void verifyPinnedMachineVocabulary(Path root, String headline) throws IOException {
        List<String> required = List.of(
            "MultiTileEntityBasicMachine.class",
            "MultiTileEntityGeneratorBrick.class",
            "MultiTileEntityBatteryBoxLarge.class",
            "MultiTileEntityReactorCore1x1.class",
            "MultiTileEntityMultiBlockPart.class",
            "MultiTileEntityTransformerElectric.class",
            "MultiTileEntityEngineSteam.class",
            "MultiTileEntityBoilerTank.class",
            "MultiTileEntityLaserElectric.class",
            "MultiTileEntityDynamoElectric.class"
        );
        String compactHeadline = headline.replaceAll("\\s+", "");
        required.forEach(token -> {
            if (!compactHeadline.contains(token.replaceAll("\\s+", ""))) {
                throw new IllegalArgumentException(
                    "Pinned Loader_MultiTileEntities is missing " + token
                );
            }
        });
    }

    private static void verifyFamiliesComplete(List<MachineInfo> machines) {
        Map<String, String> unmapped = new java.util.TreeMap<>();
        for (MachineInfo info : machines) {
            if (info.family().equals("unknown")) {
                unmapped.put(info.legacyClass(), String.valueOf(info.sourceLine()));
            }
        }
        if (!unmapped.isEmpty()) {
            throw new IllegalArgumentException(
                "Unmapped families: " + unmapped.entrySet().stream()
                    .map(entry -> entry.getKey() + "@" + entry.getValue())
                    .collect(java.util.stream.Collectors.joining(", "))
            );
        }
    }

    private static List<MachineInfo> machines(
        List<String> lines,
        Map<String, String> materialIds,
        CatalogParameters parameters
    ) {
        List<MachineInfo> result = new ArrayList<>();
        Map<Integer, LoopExpansion> loopBodies = pinnedLoopBodies(lines);
        List<MechanicalSafeMaterial> safeMaterials = mechanicalSafeMaterials(lines, materialIds);
        verifyKeyLockedSafeTemplate(lines.get(134));
        verifyMaterialStorageTemplates(lines);
        verifyChestLockerTemplates(lines);
        verifyDrawerMassTemplates(lines);
        verifyHopperTemplates(lines);
        String aClass = "";
        String materialSymbol = "";
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (line.trim().startsWith("//")) continue;
            Matcher cls = A_CLASS_MARKER.matcher(line);
            if (cls.find()) aClass = cls.group(1);
            Matcher mat = A_MAT_MT.matcher(line);
            if (mat.find()) materialSymbol = mat.group(1);
            Matcher add = A_REGISTRY_ADD.matcher(line);
            if (!add.find()) continue;
            boolean vanillaBookshelf = index + 1 == VANILLA_BOOKSHELF_LINE;
            boolean mechanicalSafe = index + 1 == 134;
            boolean keyLockedSafe = index + 1 == 135;
            boolean materialSafe = mechanicalSafe || keyLockedSafe;
            boolean materialBookshelf = index + 1 == 143;
            boolean materialBottleCrate = index + 1 == 144;
            boolean materialStorage = materialBookshelf || materialBottleCrate;
            boolean materialChest = index + 1 == 132;
            boolean reinforcedWoodChest = index + 1 == 133;
            boolean materialLocker = index + 1 == 138;
            boolean chestLocker = materialChest || reinforcedWoodChest || materialLocker;
            boolean materialDrawer = index + 1 == 140;
            boolean standardMassStorage = index + 1 == 141;
            boolean drawerMass = materialDrawer || standardMassStorage;
            boolean ordinaryHopper = index + 1 == 145;
            boolean queueHopper = index + 1 == 146;
            boolean hopper = ordinaryHopper || queueHopper;
            boolean materialProduct = materialSafe || materialStorage || chestLocker || drawerMass || hopper;
            boolean vanillaBottleCrates = index + 1 == 184;
            if (vanillaBottleCrates) verifyBottleCrateLoop(line);
            List<Integer> woodIndices = storageWoodIndices(index + 1);
            boolean woodLoop = !woodIndices.isEmpty();
            LoopExpansion expansion = woodLoop ? new LoopExpansion("i", 0, 300) : loopBodies.get(index);
            int unrollCount = materialProduct ? safeMaterials.size() - 1 : woodLoop ? woodIndices.size() - 1
                : expansion == null ? 0 : expansion.limit() - expansion.first() - 1;
            for (int unrollIndex = 0; unrollIndex <= unrollCount; unrollIndex++) {
                int plankIndex = woodLoop ? woodIndices.get(unrollIndex) : -1;
                var nativeWood = NativeWoodStorageVariant.forPlankIndex(plankIndex).orElse(null);
                int loopValue = woodLoop ? plankIndex - (index + 1 == 182 ? 100 : index + 1 == 183 ? 200 : 0)
                    : expansion == null ? 0 : expansion.first() + unrollIndex;
                String effectiveLine = materialProduct || unrollIndex == 0 ? line
                    : expansion.unroll(line, loopValue);
                Matcher effectiveAdd = A_REGISTRY_ADD.matcher(effectiveLine);
                if (!effectiveAdd.find()) {
                    throw new IllegalArgumentException(
                        "Unrolled registration lost its aRegistry.add marker at line " + (index + 1)
                    );
                }
                List<String> args = arguments(effectiveLine, effectiveAdd.start());
                if (args.size() < 9) {
                    throw new IllegalArgumentException(
                        "Malformed aRegistry.add at line " + (index + 1)
                            + " (only " + args.size() + " args)"
                    );
                }
                String localisedName = stripQuotes(args.get(0));
                String categoryName = args.get(1);
                IdParse idParse = parseId(args.get(2), index + 1);
                int legacyId = materialProduct ? safeMaterials.get(unrollIndex).legacyId()
                    + (materialChest ? -2000 : reinforcedWoodChest ? -1500 : materialLocker ? 5300 : materialDrawer ? 2000 : standardMassStorage ? 4000 : ordinaryHopper ? 6000 : queueHopper ? 6200 : keyLockedSafe ? 1000 : materialBookshelf ? 5100 : materialBottleCrate ? 6600 : 0) : idParse.base();
                boolean dynamicId = !materialProduct && idParse.dynamic();
                int creativeTabId = integer(args.get(3), "creative tab id", index + 1);
                String actualClassArg = args.get(4);
                if (actualClassArg.equals("aClass")) {
                    // pass-through; use the aClass state kept above.
                } else {
                    String compact = actualClassArg.replaceAll("\\s+", "");
                    if (compact.endsWith(".class")) {
                        aClass = compact.substring(0, compact.length() - ".class".length());
                    }
                }
                String legacyClass = aClass;
                String family = familyOf(legacyClass, categoryName, localisedName, effectiveLine, materialSymbol, index + 1);
                if (isPinnedAxleId(legacyId)) {
                    legacyClass = "MultiTileEntityAxle";
                }
                // Keep representative identities/provenance, but resolve their actual first iteration.
                String parameterLine = expansion == null ? effectiveLine
                    : expansion.unroll(line, loopValue);
                String materialExpression = "";
                String materialId = "";
                if (effectiveLine.contains("NBT_MATERIAL")) {
                    Matcher mm = NBT_MATERIAL.matcher(effectiveLine);
                    if (mm.find()) {
                        String token = mm.group(1);
                        String symbol = token.startsWith("aMat") ? materialSymbol : token;
                        materialId = resolveMaterial(materialIds, parameters.materialSymbol(
                            expansion == null ? symbol : expansion.unroll(symbol, loopValue)));
                        materialExpression = symbol;
                    }
                } else if (!materialSymbol.isEmpty()) {
                    materialExpression = materialSymbol;
                    materialId = resolveMaterial(materialIds, parameters.materialSymbol(materialSymbol));
                }
                if (materialProduct) {
                    materialExpression = safeMaterials.get(unrollIndex).materialExpression();
                    materialId = safeMaterials.get(unrollIndex).materialId();
                }
                String texture = matchString(effectiveLine, NBT_TOUCH_STRING, "");
                if (vanillaBookshelf && nativeWood == null) {
                    // No NBT_MATERIAL is set by this source row: its actual default is MT.NULL,
                    // not the Plastic aMat left over from an unrelated earlier registration.
                    materialExpression = "";
                    materialId = "";
                    texture = "minecraft:block/" + VANILLA_BOOKSHELF_WOODS.get(unrollIndex) + "_planks";
                }
                if (vanillaBottleCrates && nativeWood == null) {
                    // No NBT_MATERIAL exists in this loop; never inherit the preceding Plastic box.
                    materialExpression = "";
                    materialId = "";
                    texture = Integer.toString(unrollIndex);
                }
                if (nativeWood != null) {
                    materialExpression = "";
                    materialId = "";
                    texture = nativeWood.texture();
                }
                String recipeMap = matchString(effectiveLine, NBT_RECIPEMAP, "");
                String energyAccepted = matchGroup(effectiveLine, NBT_ENERGY_ACCEPTED, 1, "");
                String energyEmitted = matchGroup(effectiveLine, NBT_ENERGY_EMITTED, 1, "");
                String energyAcceptedSides = matchRaw(effectiveLine, NBT_ENERGY_ACCEPTED_SIDES, "").replaceAll("\\\s", "");
                long input = parameters.energy(matchRaw(parameterLine, NBT_INPUT, ""));
                String outputToken = matchRaw(parameterLine, NBT_OUTPUT, "");
                String output = outputToken.isEmpty() ? "" : Long.toString(parameters.energy(outputToken));
                long capacity = parameters.energy(matchRaw(parameterLine, NBT_CAPACITY, ""));
                long efficiency = matchLong(effectiveLine, NBT_EFFICIENCY, 0L);
                String invSideIn = matchRaw(effectiveLine, invSidePattern(0), "");
                String invSideOut = matchRaw(effectiveLine, invSidePattern(1), "");
                String invSideAutoIn = matchRaw(effectiveLine, invSidePattern(2), "");
                String invSideAutoOut = matchRaw(effectiveLine, invSidePattern(3), "");
                String tankSideIn = matchRaw(effectiveLine, tankSidePattern(0), "");
                String tankSideOut = matchRaw(effectiveLine, tankSidePattern(1), "");
                String tankSideAutoIn = matchRaw(effectiveLine, tankSidePattern(2), "");
                String tankSideAutoOut = matchRaw(effectiveLine, tankSidePattern(3), "");
                long tankCapacity = matchLong(effectiveLine, NBT_TANK_CAPACITY, 0L);
                long parallel = matchLong(effectiveLine, NBT_PARALLEL, 0L);
                String parallelDuration = firstChar(effectiveLine, NBT_PARALLEL_DURATION, "");
                boolean hidden = firstChar(effectiveLine, NBT_HIDDEN, "").equals("T");
                String hardness = matchRaw(effectiveLine, NBT_HARDNESS, "").replace("F", "");
                String resistance = matchRaw(effectiveLine, NBT_RESISTANCE, "").replace("F", "");
                if (materialSafe) {
                    hardness = safeMaterials.get(unrollIndex).hardness();
                    resistance = safeMaterials.get(unrollIndex).resistance();
                }
                if (materialStorage || chestLocker || drawerMass || hopper) {
                    hardness = materialBottleCrate ? "0.5" : safeMaterials.get(unrollIndex).storageHardness();
                    resistance = safeMaterials.get(unrollIndex).storageResistance();
                }
                if (reinforcedWoodChest) {
                    hardness = Float.toString(Float.parseFloat(hardness) / 2);
                    resistance = Float.toString(Float.parseFloat(resistance) / 2);
                }
                String fuelmap = matchString(effectiveLine, NBT_FUELMAP, "");
                String designs = matchRaw(effectiveLine, NBT_DESIGNS, "");
                // Preserve the verified L133 declaration, not its unused value as an effective fire hook.
                String flammability = reinforcedWoodChest ? "aMat.contains(TD.Properties.UNBURNABLE)?0:100"
                    : matchRaw(effectiveLine, NBT_FLAMMABILITY, "");
                String outputSu = matchRaw(effectiveLine, NBT_OUTPUT_SU, "");
                String resolution = resolutionOf(legacyClass);
                String modernBlockId = "gt6modern:machine/" + family + '/' + legacyId
                    + (dynamicId ? '-' + (index + 1) : "");
                if (mechanicalSafe && legacyId == 2000) {
                    modernBlockId = "gt6modern:machine/storage_item/2000179";
                }
                if (keyLockedSafe && legacyId == 3000) {
                    modernBlockId = "gt6modern:machine/storage_item/3000180";
                }
                if (materialStorage && unrollIndex == 0) {
                    modernBlockId = "gt6modern:machine/storage_item/" + (materialBookshelf ? "7100188" : "8600189");
                }
                if (chestLocker && unrollIndex == 0) {
                    modernBlockId = "gt6modern:machine/storage_item/" + (materialChest ? "0177" : reinforcedWoodChest ? "500178" : "7300183");
                }
                if (drawerMass && legacyId == (materialDrawer ? 4000 : 6000)) {
                    modernBlockId = "gt6modern:machine/storage_item/" + (materialDrawer ? "4000185" : "6000186");
                }
                if (hopper && legacyId == (ordinaryHopper ? 8000 : 8200)) {
                    modernBlockId = "gt6modern:machine/storage_item/" + (ordinaryHopper ? "8000190" : "8200191");
                }
                if (vanillaBookshelf && unrollIndex == 0) {
                    modernBlockId = "gt6modern:machine/storage_item/7000226";
                }
                if (nativeWood != null) modernBlockId = nativeWood.id(!vanillaBottleCrates).toString();
                String recipeMapId = recipeMap.isEmpty() ? "" : "gt6modern:recipe_map/" + recipeMap.toLowerCase(Locale.ROOT);

                result.add(new MachineInfo(
                    modernBlockId, family, legacyClass, legacyId, creativeTabId,
                    localisedName, categoryName, materialExpression, materialId,
                    texture, recipeMap, recipeMapId,
                    energyAccepted, energyEmitted, energyAcceptedSides,
                    input, output, capacity, efficiency,
                    invSideIn, invSideOut, invSideAutoIn, invSideAutoOut,
                    tankSideIn, tankSideOut, tankSideAutoIn, tankSideAutoOut,
                    tankCapacity, parallel, parallelDuration, hidden,
                    hardness, resistance, fuelmap, designs, flammability, outputSu,
                    resolution, LEGACY_LOADER, index + 1
                ));
            }
        }
        Map<String, Integer> idCounts = new java.util.HashMap<>();
        for (MachineInfo machine : result) {
            idCounts.merge(machine.modernBlockId(), 1, Integer::sum);
        }
        List<MachineInfo> disambiguated = new ArrayList<>(result.size());
        for (MachineInfo machine : result) {
            if (idCounts.get(machine.modernBlockId()) > 1) {
                disambiguated.add(machine.withBlockIdSuffix("-" + machine.sourceLine()));
            } else {
                disambiguated.add(machine);
            }
        }
        return List.copyOf(disambiguated);
    }

    private record MechanicalSafeMaterial(int legacyId, String materialExpression,
        String materialId, String hardness, String resistance, String storageHardness, String storageResistance) { }

    private static void verifyMaterialStorageTemplates(List<String> lines) {
        String shelf = lines.get(142).replaceAll("\\s+", "");
        String crate = lines.get(143).replaceAll("\\s+", "");
        if (!shelf.contains("7100+aID,32751,MultiTileEntityBookShelf.class,aMat.mToolQuality,16,aMachine,")
                || !shelf.contains("NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance")
                || !shelf.contains("\"PTP\",\"sdh\",\"PTP\"")
                || !crate.contains("8600+aID,32751,MultiTileEntityBottleCrate.class,0,16,aUtilMetal,")
                || !crate.contains("NBT_HARDNESS,0.5F,NBT_RESISTANCE,aResistance")
                || !crate.contains("\"CdC\",\"TCT\"")) {
            throw new IllegalArgumentException("Pinned material storage registrations drifted at lines 143/144");
        }
    }

    private static void verifyChestLockerTemplates(List<String> lines) {
        String chest = lines.get(131).replaceAll("\\s+", "");
        String wood = lines.get(132).replaceAll("\\s+", "");
        String locker = lines.get(137).replaceAll("\\s+", "");
        if (!chest.contains("aID,32745,MultiTileEntityChest.class,0,16,aMetal,")
                || !chest.contains("NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance,NBT_INV_SIZE,54,NBT_TEXTURE,\"metalchest\"")
                || !chest.contains("\"sPw\",\"RSR\",\"PPP\",'P',OP.plate.dat(aMat),'R',OP.ring.dat(aMat),'S',OP.stick.dat(aMat)")
                || !wood.contains("500+aID,32745,MultiTileEntityChest.class,0,16,aWooden,")
                || !wood.contains("NBT_HARDNESS,aHardness/2,NBT_RESISTANCE,aResistance/2,NBT_INV_SIZE,54,NBT_TEXTURE,\"woodchest\",NBT_FLAMMABILITY,aMat.contains(TD.Properties.UNBURNABLE)?0:100")
                || !wood.contains("\"sSw\",\"RCR\",\"SSS\",'C',OD.craftingChest,'R',OP.ring.dat(aMat),'S',OP.stick.dat(aMat)")
                || !locker.contains("7300+aID,32751,MultiTileEntityLocker.class,aMat.mToolQuality,16,aMachine,")
                || !locker.contains("NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance")
                || !locker.contains("\"SdS\",\"LCL\",\"TMT\",'T',OP.screw.dat(aMat),'C',aRegistry.getItem(aID),'M',OP.casingMachine.dat(aMat),'S',OP.stick.dat(aMat),'L',OD.craftingLeather")) {
            throw new IllegalArgumentException("Pinned Chest/Locker registrations drifted at lines 132/133/138");
        }
    }

    private static void verifyKeyLockedSafeTemplate(String line) {
        String source = line.replaceAll("\\s+", "");
        if (!source.contains("3000+aID,2010,MultiTileEntitySafeKeyLocked.class,aMat.mToolQuality,16,aMachine,")
                || !source.contains("NBT_HARDNESS,aHardness*2,NBT_RESISTANCE,aResistance*2,NBT_INV_SIZE,15")
                || !source.contains("\"PGP\",\"OGS\",\"PGP\"")) {
            throw new IllegalArgumentException("Pinned Key Locked Safe registration drifted at line 135");
        }
    }

    private static void verifyHopperTemplates(List<String> lines) {
        for (int index : new int[]{144, 145}) {
            boolean queue = index == 145;
            String source = lines.get(index).replaceAll("\\s+", "");
            if (!source.contains((queue ? "8200" : "8000") + "+aID,8010,"
                    + (queue ? "MultiTileEntityQueueHopper" : "MultiTileEntityHopper") + ".class,0,16,aMachine,")
                    || !source.contains("NBT_MATERIAL,aMat,NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance,NBT_INV_SIZE,Math.max("
                        + (queue ? "2" : "1") + ",aHopperSize))")
                    || !source.endsWith((queue ? "\"PCP\",\"XCX\",\"wXh\"" : "\"PwP\",\"XCX\",\"Xh\"")
                        + ",'P',OP.plate.dat(aMat),'X',OP.plateCurved.dat(aMat),'C',OD.craftingChest);")) {
                throw new IllegalArgumentException("Pinned Hopper registration drifted at line " + (index + 1));
            }
        }
    }

    private static void verifyDrawerMassTemplates(List<String> lines) {
        String drawer = lines.get(139).replaceAll("\\s+", "");
        String mass = lines.get(140).replaceAll("\\s+", "");
        if (!drawer.contains("4000+aID,32751,MultiTileEntityDrawerQuad.class,aMat.mToolQuality,16,aMachine,")
                || !drawer.contains("NBT_MATERIAL,aMat,NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance)")
                || !drawer.endsWith("\"CTC\",\"TdT\",\"CTC\",'T',OP.screw.dat(aMat),'C',aRegistry.getItem(aID));")
                || !mass.contains("6000+aID,32751,MultiTileEntityMassStorageStandard.class,aMat.mToolQuality,16,aMachine,")
                || !mass.contains("NBT_MATERIAL,aMat,NBT_HARDNESS,aHardness,NBT_RESISTANCE,aResistance)")
                || !mass.endsWith("\"TCT\",\"wMd\",\"TCT\",'T',OP.screw.dat(aMat),'C',aRegistry.getItem(aID),'M',OP.casingMachine.dat(aMat));")) {
            throw new IllegalArgumentException("Pinned Drawer/Mass Storage registrations drifted at lines 140/141");
        }
    }

    /** L132/L133/L134/L135/L138/L140/L141/L143/L144 use these 60 calls; remaining products keep their historical templates. */
    private static List<MechanicalSafeMaterial> mechanicalSafeMaterials(
            List<String> lines, Map<String, String> materialIds) {
        String source = lines.get(133).replaceAll("\\s+", "");
        if (!source.contains("2000+aID,2010,MultiTileEntitySafeMechanical.class,aMat.mToolQuality,16,aMachine,")
                || !source.contains("NBT_HARDNESS,aHardness*2,NBT_RESISTANCE,aResistance*2,NBT_INV_SIZE,15")
                || !source.contains("\"PGP\",\"GOS\",\"PGP\"")) {
            throw new IllegalArgumentException("Pinned Mechanical Safe registration drifted at line 134");
        }
        List<MechanicalSafeMaterial> result = new ArrayList<>();
        Set<Integer> ids = new LinkedHashSet<>();
        for (int index = 185; index < 245; index++) {
            String line = lines.get(index).trim();
            if (!line.startsWith("metalset(aRegistry,")) {
                throw new IllegalArgumentException("Pinned safe material call drifted at line " + (index + 1));
            }
            List<String> args = arguments(line, 0);
            if (args.size() != 10) throw new IllegalArgumentException("Invalid metalset call at " + (index + 1));
            int offset = integer(args.get(6), "safe material offset", index + 1);
            String material = args.get(5).trim();
            String materialId = resolveMaterial(materialIds, material);
            if (offset < 0 || offset >= 60 || !ids.add(offset) || materialId.isBlank()) {
                throw new IllegalArgumentException("Invalid or repeated Mechanical Safe material at " + (index + 1));
            }
            int hopperSlots = integer(args.get(9), "hopper source slots", index + 1);
            if (hopperSlots < 1 || hopperSlots > 36) {
                throw new IllegalArgumentException("Invalid Hopper slot count at " + (index + 1));
            }
            float hardness = Float.parseFloat(args.get(7).replace("F", "").trim());
            float resistance = Float.parseFloat(args.get(8).replace("F", "").trim());
            result.add(new MechanicalSafeMaterial(2000 + offset, material, materialId,
                Float.toString(hardness * 2), Float.toString(resistance * 2),
                Float.toString(hardness), Float.toString(resistance)));
        }
        if (ids.size() != 60) throw new IllegalArgumentException("Expected 60 unique Mechanical Safe materials");
        return List.copyOf(result);
    }

    /**
     * Resolves the pinned loop-expansion table (issue #354) against the pinned Loader
     * source. Returns a map from 0-based body-line index to the loop context. Fails
     * loudly when a pinned loop header has drifted, so a legacy-reference repin can
     * never silently drop the expanded identities.
     */
    private static Map<Integer, LoopExpansion> pinnedLoopBodies(List<String> lines) {
        Map<Integer, LoopExpansion> result = new java.util.HashMap<>();
        for (int index = 0; index < lines.size(); index++) {
            String expectedClass = PINNED_LOOP_EXPANSIONS.get(index + 1);
            if (expectedClass == null) continue;
            Matcher header = LOOP_HEADER.matcher(lines.get(index));
            if (!header.find()) {
                throw new IllegalArgumentException(
                    "Pinned expansion loop drifted at Loader line " + (index + 1)
                        + ": expected 'for (int i = 0; i < N; i++) {', found: "
                        + lines.get(index).trim()
                );
            }
            int depth = 0;
            int close = -1;
            for (int scan = index; scan < lines.size() && close < 0; scan++) {
                String scanned = lines.get(scan);
                for (int cursor = 0; cursor < scanned.length(); cursor++) {
                    char value = scanned.charAt(cursor);
                    if (value == '{') depth++;
                    else if (value == '}') depth--;
                }
                if (scan > index && depth <= 0) close = scan;
            }
            if (close < 0) {
                throw new IllegalArgumentException(
                    "Pinned expansion loop at Loader line " + (index + 1) + " is unterminated"
                );
            }
            StringBuilder body = new StringBuilder();
            for (int bodyIndex = index + 1; bodyIndex < close; bodyIndex++) {
                body.append(lines.get(bodyIndex)).append('\n');
            }
            if (!body.toString().contains(expectedClass)) {
                throw new IllegalArgumentException(
                    "Pinned expansion loop at Loader line " + (index + 1)
                        + " no longer registers " + expectedClass
                );
            }
            for (int bodyIndex = index + 1; bodyIndex < close; bodyIndex++) {
                result.put(bodyIndex, new LoopExpansion(
                    header.group(1), Integer.parseInt(header.group(2)),
                    Integer.parseInt(header.group(3))
                ));
            }
        }
        return result;
    }

    /** Maps a legacy machine class to its modern behavior family. */
    private static String familyOf(
        String legacyClass,
        String category,
        String name,
        String line,
        String materialSymbol,
        int sourceLine
    ) {
        String cls = legacyClass;
        if (cls != null && cls.contains(".")) {
            cls = cls.substring(cls.lastIndexOf('.') + 1);
        }
        if (cls == null || cls.isEmpty()) {
            // aClass passed through a helper parameter; fall back to category/name.
            cls = familyByCategory(category, name, line);
        }
        if (cls.isEmpty()) {
            throw new IllegalArgumentException(
                "Unable to determine machine class at line " + sourceLine
            );
        }
        if (cls.startsWith("MultiTileEntityWire") || cls.startsWith("MultiTileEntityPipe")
                || cls.equals("MultiTileEntityAxle")) {
            return "transport";
        }
        if (cls.startsWith("MultiTileEntityWire") || cls.startsWith("MultiTileEntityPipe")
                || cls.equals("MultiTileEntityAxle")) {
            return "transport";
        }
        if (cls.endsWith("ometer") || cls.endsWith("meter")
                || cls.equals("MultiTileEntityGeigerCounter")
                || cls.equals("MultiTileEntityPlayerCounter")
                || cls.equals("MultiTileEntityChronometer")
                || cls.equals("MultiTileEntityWeightometerHeavy")
                || cls.equals("MultiTileEntityWeightometerLight")
                || cls.equals("MultiTileEntityWeightometerMedium")
                || cls.equals("MultiTileEntityWeightometerSuperHeavy")) {
            return "sensor";
        }
        if (cls.startsWith("MultiTileEntityMiniPortal")) return "portal";
        if (cls.startsWith("MultiTileEntityBattery")) return "battery_box";
        if (cls.contains("BathingPot")) return "placeable";
        return switch (cls) {
            case "MultiTileEntityBasicMachine", "MultiTileEntityBasicMachineElectric" -> "basic_processing";
            case "MultiTileEntityBoilerTank" -> "boiler_tank";
            case "MultiTileEntityEngineSteam" -> "steam_engine";
            case "MultiTileEntityGeneratorBrick", "MultiTileEntityGeneratorMetal",
                 "MultiTileEntityGeneratorSolid", "MultiTileEntityGeneratorLiquid",
                 "MultiTileEntityGeneratorGas", "MultiTileEntityGeneratorFluidBed",
                 "MultiTileEntityGeneratorHotFluid", "MultiTileEntitySolarPanelElectric",
                 "MultiTileEntityMagicFieldAbsorber" -> "burning_box_generator";
            case "MultiTileEntityCoolerElectric", "MultiTileEntityDynamoElectric",
                 "MultiTileEntityEngineElectric", "MultiTileEntityEngineRotation",
                 "MultiTileEntityHeaterElectric", "MultiTileEntityMagnetElectric",
                 "MultiTileEntityMotorElectric", "MultiTileEntityMotorLiquid",
                 "MultiTileEntityTransformerElectric", "MultiTileEntityTransformerRotation",
                 "MultiTileEntityLongDistanceTransformer", "MultiTileEntityTurbineSteam" -> "energy_converter";
            case "MultiTileEntityBatteryBox", "MultiTileEntityBatteryBoxLarge",
                 "MultiTileEntityPowerCell", "MultiTileEntityZPM" -> "battery_box";
            case "MultiTileEntityCrystalCharger", "MultiTileEntityCrystalChargerLarge",
                 "MultiTileEntityZPMDechargerEU", "MultiTileEntityZPMDechargerQU" -> "crystal_charger";
            case "MultiTileEntityLaserElectric", "MultiTileEntityLaserAbsorberElectric",
                 "MultiTileEntityQuantumEnergizerLaser" -> "laser_chain";
            case "MultiTileEntityGearBox" -> "gear_box";
            case "MultiTileEntityLargeBoiler", "MultiTileEntityLargeDynamo",
                 "MultiTileEntityLargeTurbineSteam", "MultiTileEntityLargeTurbineGas",
                 "MultiTileEntityLargeHeatExchanger" -> "multiblock_energy";
            case "MultiTileEntityAutoclave", "MultiTileEntityBath", "MultiTileEntityBedrockDrill",
                 "MultiTileEntityCentrifuge", "MultiTileEntityCoagulator", "MultiTileEntityCokeOven",
                 "MultiTileEntityCrucible", "MultiTileEntityCrusher", "MultiTileEntityCryoDistillationTower",
                 "MultiTileEntityDistillationTower", "MultiTileEntityElectrolyzer",
                 "MultiTileEntityFermenter", "MultiTileEntityFusionReactor",
                 "MultiTileEntityAneutronicFusion", "MultiTileEntityImplosionCompressor",
                 "MultiTileEntityLightningRod", "MultiTileEntityLogisticsCore",
                 "MultiTileEntityMatterFabricator", "MultiTileEntityMixer", "MultiTileEntityOven",
                 "MultiTileEntityShredder", "MultiTileEntitySluice", "MultiTileEntitySqueezer",
                 "MultiTileEntityVonDaGraagg" -> "multiblock_processor";
            case "MultiTileEntityTank3x3x3Metal", "MultiTileEntityTank3x3x3Wood",
                 "MultiTileEntityTank5x5x5Metal", "MultiTileEntityTank5x5x5Wood" -> "multiblock_storage";
            case "MultiTileEntityReactorCore", "MultiTileEntityReactorCore1x1",
                 "MultiTileEntityReactorCore2x2", "MultiTileEntityReactorRodAbsorber",
                 "MultiTileEntityReactorRodBase", "MultiTileEntityReactorRodBreeder",
                 "MultiTileEntityReactorRodDepleted", "MultiTileEntityReactorRodModerator",
                 "MultiTileEntityReactorRodNuclear", "MultiTileEntityReactorRodProduct",
                 "MultiTileEntityReactorRodReflector" -> "nuclear_reactor";
            case "MultiTileEntityMultiBlockPart" -> "multiblock_part";
            case "MultiTileEntityAutoToolHammer", "MultiTileEntityAutoToolIgniter" -> "autotool";
            case "MultiTileEntityFaucet", "MultiTileEntityBasin", "MultiTileEntitySmeltery",
                 "MultiTileEntityMold", "MultiTileEntityMoldCoinage", "MultiTileEntityAnvil",
                 "MultiTileEntityGrindStone", "MultiTileEntityMortar", "MultiTileEntityJuicer",
                 "MultiTileEntityAdvancedCraftingTable", "MultiTileEntityChargingCraftingTable",
                 "MultiTileEntityMixingBowl", "MultiTileEntityMixingBowlTable",
                 "MultiTileEntitySiftingTable" -> "tool_machine";
            case "MultiTileEntityPump" -> "fluid_pump";
            case "MultiTileEntityFilter", "MultiTileEntityFilterPrefix",
                 "MultiTileEntityHopper", "MultiTileEntityQueueHopper",
                 "MultiTileEntityMassStorageStandard", "MultiTileEntityMassStorageBox",
                 "MultiTileEntityMassStorageLogistics", "MultiTileEntityMassStorageBarrel",
                 "MultiTileEntitySafeMechanical", "MultiTileEntitySafeKeyLocked",
                 "MultiTileEntityStorageInserter", "MultiTileEntityBottleCrate",
                 "MultiTileEntityDrawerQuad", "MultiTileEntityLocker",
                 "MultiTileEntityLockerCharging", "MultiTileEntityEnderGarbageBin",
                 "MultiTileEntityEnderGarbageDump", "MultiTileEntityChest",
                 "MultiTileEntityBookShelf", "MultiTileEntityLootCrate",
                 "MultiTileEntityLongDistancePipelineItem" -> "storage_item";
            case "MultiTileEntityBarrelMetal", "MultiTileEntityBarrelWood",
                 "MultiTileEntityBarrelPlastic", "MultiTileEntityBarrelLogistics",
                 "MultiTileEntityCell", "MultiTileEntityCup", "MultiTileEntityJug",
                 "MultiTileEntityThermos", "MultiTileEntityMeasuringPot",
                 "MultiTileEntityBarometerGasCylinder",
                 "MultiTileEntityLongDistancePipelineFluid" -> "fluid_tank";
            case "MultiTileEntityBridge", "MultiTileEntityBridgeController",
                 "MultiTileEntityCrossing", "MultiTileEntityExtender",
                 "MultiTileEntityExtenderController", "MultiTileEntityScaffold",
                 "MultiTileEntityCoin", "MultiTileEntityCertificate",
                 "MultiTileEntityCFoam", "MultiTileEntityFluidSpring",
                 "MultiTileEntityBumbleHive", "MultiTileEntityBumbliary",
                 "MultiTileEntityBumbliaryAdvanced", "MultiTileEntityBush",
                 "MultiTileEntityButtonAdvanced", "MultiTileEntityCrank",
                 "MultiTileEntityDynamite", "MultiTileEntityGregOLantern",
                 "MultiTileEntityIngot", "MultiTileEntityPanelAsphalt",
                 "MultiTileEntityPanelCFoam", "MultiTileEntityPanelConcrete",
                 "MultiTileEntityPanelWood", "MultiTileEntityPlantPot",
                 "MultiTileEntityPlate", "MultiTileEntityPlateGem",
                 "MultiTileEntityResinHoleRubber", "MultiTileEntityRock",
                 "MultiTileEntityRockPlaced", "MultiTileEntityRope",
                 "MultiTileEntitySandwich", "MultiTileEntitySapBag",
                 "MultiTileEntitySapHoleMaple", "MultiTileEntitySapHoleRainbowood",
                 "MultiTileEntityScrap", "MultiTileEntityStick",
                 "MultiTileEntityStickPlaced", "MultiTileEntityDustFunnel",
                 "MultiTileEntityFluidCapNozzle", "MultiTileEntityFluidFunnel",
                 "MultiTileEntityFluidNozzle", "MultiTileEntityFluidTap" -> "placeable";
            case "MultiTileEntityHDDSwitch", "MultiTileEntityUSBSwitch" -> "computer";
            case "MultiTileEntityCoolerFlux", "MultiTileEntityDynamoFlux",
                 "MultiTileEntityEngineFlux", "MultiTileEntityHeaterFlux",
                 "MultiTileEntityLaserFlux", "MultiTileEntityMagnetFlux",
                 "MultiTileEntityMotorFlux" -> "flux_compat";
            case "MultiTileEntityLaserBuildcraft" -> "buildcraft_compat";
            default -> "unknown";
        };
    }

    private static String familyByCategory(String category, String name, String line) {
        if (category == null) return "";
        if (category.contains("Basic Machines")) return "basic_processing";
        if (category.contains("Reactors")) return "nuclear_reactor";
        if (category.contains("Multiblock Machines")) {
            if (name != null && (name.contains("Turbine") || name.contains("Dynamo")
                || name.contains("Boiler") || name.contains("Heat Exchanger"))) {
                return "multiblock_energy";
            }
            return "multiblock_part";
        }
        if (category.contains("Battery")) return "battery_box";
        if (category.contains("Crystal Charger")) return "crystal_charger";
        if (category.contains("Lasers")) return "laser_chain";
        if (category.contains("Burning")) return "burning_box_generator";
        if (category.contains("Steam Boiler")) return "boiler_tank";
        if (category.contains("Engines")) return "steam_engine";
        if (category.contains("Sensors")) return "sensor";
        if (category.contains("Fluid Containers")) return "fluid_tank";
        if (category.contains("Storage")) return "storage_item";
        if (category.contains("Molds") || category.contains("Crucibles")
                || category.contains("Smelting")) return "tool_machine";
        if (category.contains("Turbines") || category.contains("Transformers")
                || category.contains("Motors") || category.contains("Heaters")
                || category.contains("Dynamos") || category.contains("Coolers")
                || category.contains("Magnets")) return "energy_converter";
        return "";
    }

    /**
     * Terminal-resolution decision per legacy class.
     *
     * <p>D188: the two external-mod compatibility families are not ported. Their rows
     * stay in the catalogue as migration evidence with the terminal
     * {@code DROP_PENDING} classification (not a TODO, and not a Phase 13 target).</p>
     */
    private static String resolutionOf(String legacyClass) {
        if (legacyClass == null || legacyClass.isEmpty()) return "MIGRATED";
        if (legacyClass.endsWith("Flux")) return "DROP_PENDING";
        if (legacyClass.equals("MultiTileEntityLaserBuildcraft")) return "DROP_PENDING";
        if (legacyClass.startsWith("MultiTileEntityWire")
                || legacyClass.startsWith("MultiTileEntityPipe")
                || legacyClass.equals("MultiTileEntityAxle")) {
            return "MIGRATED";
        }
        return "MIGRATED";
    }

    /** Only the tier arrays and arithmetic forms present in the pinned machine registrations. */
    record CatalogParameters(Map<String, List<String>> materials, Map<String, List<Long>> voltages,
                             long steamPerEu, long rfPerEu) {
        static CatalogParameters fromSources(String materialsSource, String constantsSource) {
            Map<String, List<String>> materials = new LinkedHashMap<>();
            for (String name : List.of("Heat_T", "Kinetic_T", "Electric_T", "Flux_T")) {
                materials.put(name, arrayValues(materialsSource, name));
            }
            Map<String, List<Long>> voltages = new LinkedHashMap<>();
            for (String name : List.of("V", "VMAX", "VREC")) {
                voltages.put(name, arrayValues(constantsSource, name).stream()
                    .map(CatalogParameters::literal).toList());
            }
            return new CatalogParameters(Map.copyOf(materials), Map.copyOf(voltages),
                constant(constantsSource, "STEAM_PER_EU"), constant(constantsSource, "RF_PER_EU"));
        }

        private static List<String> arrayValues(String source, String name) {
            Matcher array = Pattern.compile("\\b" + name + "\\s*=\\s*\\{([^}]+)}").matcher(source);
            if (!array.find()) throw new IllegalArgumentException("Missing pinned array " + name);
            return java.util.Arrays.stream(array.group(1).split(",")).map(String::trim).toList();
        }

        private static long constant(String source, String name) {
            Matcher value = Pattern.compile("\\b" + name + "\\s*=\\s*([0-9_]+)\\s*;").matcher(source);
            if (!value.find()) throw new IllegalArgumentException("Missing pinned constant " + name);
            return literal(value.group(1));
        }

        String materialSymbol(String expression) {
            if (!expression.startsWith("MT.DATA.")) return expression;
            Matcher tier = Pattern.compile("MT\\.DATA\\.(Heat_T|Kinetic_T|Electric_T|Flux_T)\\[(\\d+)]")
                .matcher(expression);
            if (!tier.matches()) throw new IllegalArgumentException("Unresolved material tier " + expression);
            List<String> values = materials.get(tier.group(1));
            int index = Integer.parseInt(tier.group(2));
            if (index >= values.size()) throw new IllegalArgumentException("Material tier out of range " + expression);
            String symbol = values.get(index);
            return symbol.startsWith("ANY.") ? symbol : "MT." + symbol;
        }

        long energy(String expression) {
            String token = expression.replaceAll("\\s+", "");
            if (token.isEmpty()) return 0L; // The registration omits this field; do not invent a runtime default.
            if (token.matches("[0-9_]+[Ll]?")) return literal(token);
            Matcher voltage = Pattern.compile("(V|VMAX|VREC)\\[(\\d+)](?:([*/])([0-9_]+|RF_PER_EU))?")
                .matcher(token);
            if (voltage.matches()) {
                List<Long> values = voltages.get(voltage.group(1));
                int index = Integer.parseInt(voltage.group(2));
                if (index >= values.size()) throw new IllegalArgumentException("Voltage tier out of range " + token);
                long value = values.get(index);
                if (voltage.group(3) == null) return value;
                long factor = voltage.group(4).equals("RF_PER_EU") ? rfPerEu : literal(voltage.group(4));
                return voltage.group(3).equals("*") ? Math.multiplyExact(value, factor) : value / factor;
            }
            Matcher steam = Pattern.compile("([0-9_]+)([*/])STEAM_PER_EU").matcher(token);
            if (steam.matches()) {
                long value = literal(steam.group(1));
                return steam.group(2).equals("*") ? Math.multiplyExact(value, steamPerEu) : value / steamPerEu;
            }
            Matcher capacity = Pattern.compile("([0-9_]+)\\*VREC\\[(\\d+)]").matcher(token);
            if (capacity.matches()) {
                int index = Integer.parseInt(capacity.group(2));
                List<Long> values = voltages.get("VREC");
                if (index >= values.size()) throw new IllegalArgumentException("Voltage tier out of range " + token);
                return Math.multiplyExact(literal(capacity.group(1)), values.get(index));
            }
            throw new IllegalArgumentException("Unsupported pinned machine energy value " + expression);
        }

        private static long literal(String token) {
            return Long.parseLong(token.replace("_", "").replaceAll("[Ll]$", ""));
        }
    }

    private static Map<String, String> materialIds(JsonObject materialCatalog) {
        Map<String, String> result = new LinkedHashMap<>();
        for (JsonElement element : materialCatalog.getAsJsonArray("identities")) {
            JsonObject identity = element.getAsJsonObject();
            String legacy = text(identity, "legacySymbol");
            String symbol = legacy.substring(legacy.lastIndexOf('.') + 1);
            result.put(symbol, text(identity, "modernId"));
        }
        return Map.copyOf(result);
    }

    private static String resolveMaterial(Map<String, String> materialIds, String expression) {
        if (expression == null || expression.isEmpty()) return "";
        // Tier arrays have already been resolved from pinned MT.DATA; keep the existing alias policy.
        String token = expression;
        if (token.startsWith("MT.")) token = token.substring(3);
        else if (token.startsWith("ANY.")) token = token.substring(4);
        else if (token.startsWith("CS.")) token = token.substring(3);
        int bracket = token.indexOf('[');
        if (bracket >= 0) token = token.substring(0, bracket);
        int dot = token.indexOf('.');
        if (dot >= 0) token = token.substring(dot + 1);
        // DATA tiers (Heat_T, Kinetic_T, Electric_T, Steam_T) are families, not concrete materials.
        if (token.equals("DATA") || token.startsWith("Heat_T") || token.startsWith("Kinetic_T")
                || token.startsWith("Electric_T") || token.startsWith("Steam_T")) {
            return "";
        }
        String id = materialIds.get(token);
        return id == null ? "" : id;
    }

    private static String energyEmittedLine(String line) {
        Matcher matcher = NBT_ENERGY_EMITTED.matcher(line);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String stripQuotes(String value) {
        String trimmed = value.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static int integer(String value, String description, int sourceLine) {
        String cleaned = value.replace(" ", "").replace("_", "");
        if (cleaned.matches("[0-9]+")) return Integer.parseInt(cleaned);
        throw new IllegalArgumentException(
            "Non-literal " + description + " at line " + sourceLine + ": " + value
        );
    }

    private static IdParse parseId(String value, int sourceLine) {
        String cleaned = value.replace(" ", "").replace("_", "");
        if (cleaned.matches("[0-9]+")) return new IdParse(Integer.parseInt(cleaned), false);
        Matcher sum = NUMERIC_SUM.matcher(cleaned);
        if (sum.matches()) return new IdParse(
            Integer.parseInt(sum.group(1)) + Integer.parseInt(sum.group(2)), false
        );
        Matcher difference = NUMERIC_DIFFERENCE.matcher(cleaned);
        if (difference.matches()) return new IdParse(
            Integer.parseInt(difference.group(1)) - Integer.parseInt(difference.group(2)), false
        );
        Matcher baseFirst = Pattern.compile("(\\d+)\\+[A-Za-z_]+").matcher(cleaned);
        if (baseFirst.matches()) return new IdParse(Integer.parseInt(baseFirst.group(1)), true);
        Matcher baseLast = Pattern.compile("[A-Za-z_]+\\+(\\d+)").matcher(cleaned);
        if (baseLast.matches()) return new IdParse(Integer.parseInt(baseLast.group(1)), true);
        if (cleaned.matches("[A-Za-z_]+")) return new IdParse(0, true);
        throw new IllegalArgumentException("Unrecognized legacy id at line " + sourceLine + ": " + value);
    }

    private record IdParse(int base, boolean dynamic) {
    }

    private static String matchString(String line, Pattern pattern, String fallback) {
        Matcher matcher = pattern.matcher(line);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    private static String matchGroup(String line, Pattern pattern, int group, String fallback) {
        Matcher matcher = pattern.matcher(line);
        return matcher.find() ? matcher.group(group) : fallback;
    }

    private static String matchRaw(String line, Pattern pattern, String fallback) {
        Matcher matcher = pattern.matcher(line);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    private static long matchLong(String line, Pattern pattern, long fallback) {
        Matcher matcher = pattern.matcher(line);
        if (!matcher.find()) return fallback;
        String value = matcher.group(1).replace("_", "");
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static String firstChar(String line, Pattern pattern, String fallback) {
        Matcher matcher = pattern.matcher(line);
        if (!matcher.find()) return fallback;
        String value = matcher.group(1);
        return value.isEmpty() ? fallback : value.substring(0, 1);
    }

    private static Pattern invSidePattern(int kind) {
        return Pattern.compile(
            "NBT_INV_SIDE_(IN|OUT|AUTO_IN|AUTO_OUT)\\\s*,\\\s*([^,)]+)"
        );
    }

    private static Pattern tankSidePattern(int kind) {
        return Pattern.compile(
            "NBT_TANK_SIDE_(IN|OUT|AUTO_IN|AUTO_OUT)\\\s*,\\\s*([^,)]+)"
        );
    }

    private static List<String> arguments(String line, int markerStart) {
        int open = line.indexOf('(', markerStart);
        int close = closeParen(line, open);
        if (open < 0 || close <= open) {
            throw new IllegalArgumentException("Malformed call: " + line);
        }
        String body = line.substring(open + 1, close);
        List<String> result = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;
        for (int index = 0; index < body.length(); index++) {
            char value = body.charAt(index);
            if (value == '"' && (index == 0 || body.charAt(index - 1) != '\\')) {
                quoted = !quoted;
            }
            if (quoted) continue;
            if (value == '(' || value == '[' || value == '{') depth++;
            else if (value == ')' || value == ']' || value == '}') depth--;
            else if (value == ',' && depth == 0) {
                result.add(body.substring(start, index).trim());
                start = index + 1;
            }
        }
        result.add(body.substring(start).trim());
        return List.copyOf(result);
    }

    private static int closeParen(String line, int open) {
        int depth = 0;
        boolean quoted = false;
        for (int index = open; index < line.length(); index++) {
            char value = line.charAt(index);
            if (value == '"' && (index == 0 || line.charAt(index - 1) != '\\')) {
                quoted = !quoted;
            }
            if (quoted) continue;
            if (value == '(') depth++;
            else if (value == ')') {
                depth--;
                if (depth == 0) return index;
            }
        }
        return -1;
    }

    record MachineInfo(
        String modernBlockId,
        String family,
        String legacyClass,
        int legacyId,
        int creativeTabId,
        String localisedName,
        String categoryName,
        String materialExpression,
        String materialId,
        String texture,
        String recipeMap,
        String recipeMapId,
        String energyAccepted,
        String energyEmitted,
        String energyAcceptedSides,
        long input,
        String output,
        long capacity,
        long efficiency,
        String invSideIn,
        String invSideOut,
        String invSideAutoIn,
        String invSideAutoOut,
        String tankSideIn,
        String tankSideOut,
        String tankSideAutoIn,
        String tankSideAutoOut,
        long tankCapacity,
        long parallel,
        String parallelDuration,
        boolean hidden,
        String hardness,
        String resistance,
        String fuelmap,
        String designs,
        String flammability,
        String outputSu,
        String resolution,
        String sourcePath,
        int sourceLine
    ) {
        MachineInfo withBlockIdSuffix(String suffix) {
            return new MachineInfo(
                modernBlockId + suffix, family, legacyClass, legacyId, creativeTabId,
                localisedName, categoryName, materialExpression, materialId,
                texture, recipeMap, recipeMapId,
                energyAccepted, energyEmitted, energyAcceptedSides,
                input, output, capacity, efficiency,
                invSideIn, invSideOut, invSideAutoIn, invSideAutoOut,
                tankSideIn, tankSideOut, tankSideAutoIn, tankSideAutoOut,
                tankCapacity, parallel, parallelDuration, hidden,
                hardness, resistance, fuelmap, designs, flammability, outputSu,
                resolution, sourcePath, sourceLine
            );
        }
    }

    private static JsonObject catalogJson(String legacyCommit, List<MachineInfo> machines) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        JsonArray definitions = new JsonArray();
        for (MachineInfo machine : machines) {
            definitions.add(GSON.toJsonTree(machine));
        }
        root.add("machineDefinitions", definitions);
        return root;
    }

    private static JsonObject summaryJson(String legacyCommit, List<MachineInfo> machines) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("machineDefinitionCount", machines.size());
        JsonObject families = new JsonObject();
        machines.stream().collect(java.util.stream.Collectors.groupingBy(
            MachineInfo::family, java.util.TreeMap::new, java.util.stream.Collectors.counting()
        )).forEach(families::addProperty);
        root.add("families", families);
        JsonObject resolutions = new JsonObject();
        machines.stream().collect(java.util.stream.Collectors.groupingBy(
            MachineInfo::resolution, java.util.TreeMap::new, java.util.stream.Collectors.counting()
        )).forEach(resolutions::addProperty);
        root.add("resolutions", resolutions);
        long recipeMapped = machines.stream()
            .filter(machine -> !machine.recipeMap().isEmpty()).count();
        root.addProperty("recipeMappedMachineCount", recipeMapped);
        root.addProperty("energyAcceptedMachineCount",
            machines.stream().filter(machine -> !machine.energyAccepted().isEmpty()).count());
        root.addProperty("energyEmittedMachineCount",
            machines.stream().filter(machine -> !machine.energyEmitted().isEmpty()).count());
        return root;
    }

    private static JsonObject resolution(
        String sourceEntryKey,
        String status,
        String target,
        String decision,
        String evidence,
        List<String> tests
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("sourceEntryKey", sourceEntryKey);
        root.addProperty("resolution", status);
        if (target != null && !target.isBlank()) root.addProperty("target", target);
        if (decision != null && !decision.isBlank()) root.addProperty("decision", decision);
        root.addProperty("evidence", evidence);
        if (tests != null && !tests.isEmpty()) root.add("testEvidence", GSON.toJsonTree(tests));
        return root;
    }

    private static JsonObject resolutionJson(
        String legacyCommit,
        JsonObject inventory,
        List<MachineInfo> machines
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", 1);
        root.addProperty("batchId", "t127e-machines");
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("reviewStatus", "APPROVED_FOR_COVERAGE");
        Map<Integer, MachineInfo> byLine = new java.util.HashMap<>();
        Map<String, MachineInfo> byClass = new java.util.HashMap<>();
        for (MachineInfo machine : machines) {
            // First row per source line wins: for the issue #354 unrolled loops the
            // representative (iteration 0) row keeps representing the registration,
            // exactly as before the unrolling.
            byLine.putIfAbsent(machine.sourceLine(), machine);
            byClass.putIfAbsent(machine.legacyClass(), machine);
        }
        JsonArray entries = new JsonArray();

        JsonArray registrations = inventory.getAsJsonObject("categories")
            .getAsJsonArray("multitile_registrations");
        for (JsonElement element : registrations) {
            JsonObject candidate = element.getAsJsonObject();
            String key = text(candidate, "entryKey");
            int line = candidate.getAsJsonObject("source").get("line").getAsInt();
            MachineInfo machine = byLine.get(line);
            if (machine == null) {
                throw new IllegalArgumentException(
                    "No machine catalog entry for registration line " + line
                );
            }
            if (machine.family().equals("transport")) {
                continue;
            }
            entries.add(resolution(key, machine.resolution(), machine.modernBlockId(),
                machine.resolution().equals("DROP_PENDING") ? "D188" : "",
                "Machine variant " + machine.localisedName() + " (legacy class "
                    + machine.legacyClass() + ", id " + machine.legacyId()
                    + ") is represented by the data-driven machine catalog under family "
                    + machine.family() + " with deterministic side/energy/recipe parameters.",
                List.of("LegacyMachineCatalogGeneratorTest", "CompleteMachineCatalogTest")));
        }

        JsonArray machineClasses = inventory.getAsJsonObject("categories")
            .getAsJsonArray("machines");
        for (JsonElement element : machineClasses) {
            JsonObject candidate = element.getAsJsonObject();
            String key = text(candidate, "entryKey");
            String legacyId = text(candidate, "legacyId");
            String simple = legacyId.contains(".")
                ? legacyId.substring(legacyId.lastIndexOf('.') + 1) : legacyId;
            MachineInfo machine = byClass.get(simple);
            if (machine == null) {
                entries.add(resolution(key, "MODERN_REPLACEMENT", "gt6modern:machine_catalog", "D074",
                    "Abstract/GUI/helper machine class " + simple
                        + " is represented by the modern machine catalog family runtime"
                        + (legacyId.contains("GUI") ? " and menu/screen abstractions" : "")
                        + " rather than a concrete block identity.",
                    List.of("LegacyMachineCatalogGeneratorTest", "CompleteMachineCatalogTest")));
                continue;
            }
            if (machine.family().equals("transport")) {
                entries.add(resolution(key, "MIGRATED", machine.modernBlockId(), "",
                    "Machine class " + simple + " registration is expanded in the complete"
                        + " transport catalog.",
                    List.of("LegacyMachineCatalogGeneratorTest", "CompleteTransportCatalogTest")));
                continue;
            }
            entries.add(resolution(key, machine.resolution(), machine.modernBlockId(),
                machine.resolution().equals("DROP_PENDING") ? "D188" : "",
                "Machine class " + simple + " is represented by the data-driven machine catalog"
                    + " under family " + machine.family() + " with deterministic"
                    + " side/energy/recipe parameters.",
                List.of("LegacyMachineCatalogGeneratorTest", "CompleteMachineCatalogTest")));
        }

        JsonArray energyTransport = inventory.getAsJsonObject("categories")
            .getAsJsonArray("energy_transport");
        for (JsonElement element : energyTransport) {
            JsonObject candidate = element.getAsJsonObject();
            String key = text(candidate, "entryKey");
            String legacyId = text(candidate, "legacyId");
            String simple = legacyId.contains(".")
                ? legacyId.substring(legacyId.lastIndexOf('.') + 1) : legacyId;
            MachineInfo machine = byClass.get(simple);
            if (machine == null) {
                if (simple.startsWith("ITileEntity")) {
                    continue; // interfaces stay under T127D batch 005
                }
                if ((simple.startsWith("TileEntityBase") && !simple.contains("Connector"))
                        || simple.equals("MultiTileEntityGeneratorSolid")
                        || simple.equals("MultiTileEntityReactorCore")) {
                    entries.add(resolution(key, "MODERN_REPLACEMENT",
                        "gt6modern:machine_catalog", "D074",
                        "Abstract energy base class " + simple + " is represented by the"
                            + " modern machine catalog family runtimes rather than a concrete"
                            + " block identity.",
                        List.of("LegacyMachineCatalogGeneratorTest", "CompleteMachineCatalogTest")));
                } else if (simple.equals("MultiTileEntityWireBundledElectric")) {
                    entries.add(resolution(key, "MIGRATED",
                        "gt6modern:complete_transport_catalog", "",
                        "Bundled electric wire identity is expanded in the complete"
                            + " transport catalog.",
                        List.of("LegacyMachineCatalogGeneratorTest", "CompleteTransportCatalogTest")));
                }
                continue;
            }
            if (machine.family().equals("transport")
                    || machine.family().equals("flux_compat")) {
                continue; // transport and Flux identities stay under T127D batch 005
            }
            entries.add(resolution(key, machine.resolution(), machine.modernBlockId(),
                machine.resolution().equals("DROP_PENDING") ? "D188" : "",
                "Machine class " + simple + " is now represented by the T127E machine catalog"
                    + " under family " + machine.family() + " with concrete world behavior.",
                List.of("LegacyMachineCatalogGeneratorTest", "CompleteMachineCatalogTest")));
        }

        List<JsonElement> sorted = new ArrayList<>(entries.asList());
        sorted.sort(Comparator.comparing(value -> text(value.getAsJsonObject(), "sourceEntryKey")));
        JsonArray ordered = new JsonArray();
        sorted.forEach(ordered::add);
        root.add("entries", ordered);
        return root;
    }

    private static String machineTsv(List<MachineInfo> values) {
        StringBuilder output = new StringBuilder("schemaVersion\t1\n");
        for (MachineInfo value : values) {
            row(output, value.modernBlockId(), value.family(), value.legacyClass(),
                Integer.toString(value.legacyId()), Integer.toString(value.creativeTabId()),
                value.localisedName(), value.categoryName(), value.materialExpression(),
                value.materialId(), value.texture(), value.recipeMap(), value.recipeMapId(),
                value.energyAccepted(), value.energyEmitted(), value.energyAcceptedSides(),
                Long.toString(value.input()), value.output(), Long.toString(value.capacity()),
                Long.toString(value.efficiency()), value.invSideIn(), value.invSideOut(),
                value.invSideAutoIn(), value.invSideAutoOut(), value.tankSideIn(),
                value.tankSideOut(), value.tankSideAutoIn(), value.tankSideAutoOut(),
                Long.toString(value.tankCapacity()), Long.toString(value.parallel()),
                value.parallelDuration(), Boolean.toString(value.hidden()),
                value.hardness(), value.resistance(), value.fuelmap(), value.designs(),
                value.flammability(), value.outputSu(), value.resolution(),
                value.sourcePath(), Integer.toString(value.sourceLine()));
        }
        return output.toString();
    }

    private static void row(StringBuilder output, String... fields) {
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) output.append('\t');
            output.append(encode(fields[index]));
        }
        output.append('\n');
    }

    private static String encode(String value) {
        if (value == null || value.isEmpty()) return "-";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
            value.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String json(JsonObject value) {
        return GSON.toJson(value) + "\n";
    }

    private static JsonObject object(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing text property " + key);
        }
        return value.getAsString();
    }

    record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = Map.copyOf(files);
        }

        String digest() {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                    digest.update(entry.getKey().getBytes(StandardCharsets.UTF_8));
                    digest.update((byte) 0);
                    digest.update(entry.getValue().getBytes(StandardCharsets.UTF_8));
                });
                return java.util.HexFormat.of().formatHex(digest.digest());
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException(exception);
            }
        }

        void writeTo(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path target = root.resolve(entry.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
            }
        }

        void verifyAgainst(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path target = root.resolve(entry.getKey());
                if (!Files.exists(target)) {
                    throw new IllegalStateException("Missing generated file " + entry.getKey());
                }
                String actual = Files.readString(target, StandardCharsets.UTF_8);
                if (!actual.equals(entry.getValue())) {
                    throw new IllegalStateException("Generated file is stale: " + entry.getKey());
                }
            }
        }
    }

    private record Cli(String operation, Path repoRoot) {
        private static Cli parse(String[] args) {
            if (args.length != 3 || (!args[0].equals("generate") && !args[0].equals("verify"))
                    || !args[1].equals("--repo-root")) {
                throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
            }
            return new Cli(args[0], Path.of(args[2]).toAbsolutePath().normalize());
        }
    }
}
