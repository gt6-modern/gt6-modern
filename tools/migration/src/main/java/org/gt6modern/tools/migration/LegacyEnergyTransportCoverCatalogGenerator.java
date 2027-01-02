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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Generates the complete T127D GT6 energy, transport and cover catalogs. */
public final class LegacyEnergyTransportCoverCatalogGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String OUTPUT_JSON =
        "migration/generated/energy-transport-cover-catalog.json";
    private static final String SUMMARY_JSON =
        "migration/generated/energy-transport-cover-catalog-summary.json";
    private static final String ENERGY_RESOURCE =
        "core/src/main/resources/org/gt6modern/core/energy/generated/energy-family-catalog.tsv";
    private static final String TRANSPORT_RESOURCE =
        "core/src/main/resources/org/gt6modern/core/transport/generated/transport-catalog.tsv";
    private static final String ATTACHMENT_RESOURCE =
        "core/src/main/resources/org/gt6modern/core/attachment/generated/attachment-catalog.tsv";
    private static final String RESOLUTION_FILE =
        "migration/resolutions/005-t127d-energy-transport-covers.json";
    private static final String LEGACY_LOADER =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final long[] VMAX = {
        16, 64, 256, 1_024, 4_096, 16_384, 65_536, 262_144,
        1_048_576, 4_194_304, 16_777_216, 67_108_864, 268_435_456,
        1_073_741_824, 4_294_967_296L, 17_179_869_184L
    };
    private static final long[] V = {
        8, 32, 128, 512, 2_048, 8_192, 32_768, 131_072,
        524_288, 2_097_152, 8_388_608, 33_554_432, 134_217_728,
        536_870_912, 2_147_483_648L, 8_589_934_592L
    };
    private static final Pattern MATERIAL_ASSIGNMENT = Pattern.compile(
        "aMat\\s*=\\s*MT\\.([A-Za-z0-9_]+)"
    );
    private static final Pattern AXLE_ID = Pattern.compile(
        "\\\"Axles and Gearboxes\\\"\\s*,\\s*(\\d+)"
    );
    private static final Pattern NBT_SPEED = Pattern.compile(
        "NBT_PIPESIZE\\s*,\\s*VMAX\\[\\s*(\\d+)\\s*]"
    );
    private static final Pattern NBT_BANDWIDTH = Pattern.compile(
        "NBT_PIPEBANDWIDTH\\s*,\\s*(\\d+)"
    );
    private static final Pattern NBT_DIAMETER = Pattern.compile(
        "NBT_DIAMETER\\s*,\\s*PX_P\\[\\s*(\\d+)\\s*]"
    );
    private static final Pattern COVER_CONSTRUCTOR = Pattern.compile(
        "new\\s+(Cover[A-Za-z0-9_]+)\\s*\\("
    );
    private static final Pattern COVER_SINGLETON = Pattern.compile(
        "(Cover[A-Za-z0-9_]+)\\.INSTANCE"
    );
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyEnergyTransportCoverCatalogGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Generated T127D catalogs (%s).%n", generated.digest());
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Verified T127D catalogs (%s).%n", generated.digest());
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = object(root.resolve("migration/generated/legacy-inventory.json"));
        JsonObject materialCatalog = object(root.resolve("migration/generated/material-catalog.json"));
        JsonObject contentCatalog = object(root.resolve(
            "migration/generated/form-item-block-catalog.json"
        ));
        String legacyCommit = text(inventory, "legacyCommit");
        if (!legacyCommit.equals(text(materialCatalog, "legacyCommit"))) {
            throw new IllegalArgumentException("T120 and T127A legacy commits differ");
        }
        verifyPinnedEnergyVocabulary(root);

        Map<String, String> materialIds = materialIds(materialCatalog);
        Map<String, Long> materialMeltingPoints =
            LegacyFluidCatalogGenerator.resolvedMaterialMeltingPoints(materialCatalog);
        List<String> loaderLines = Files.readAllLines(
            root.resolve("legacy-reference").resolve(LEGACY_LOADER),
            StandardCharsets.UTF_8
        );
        List<EnergyInfo> energies = energies();
        List<TransportInfo> transports = transports(
            loaderLines, materialIds, materialMeltingPoints
        );
        List<AttachmentInfo> attachments = attachments(
            inventory.getAsJsonObject("categories").getAsJsonArray("covers"),
            contentCatalog.getAsJsonArray("standaloneItems")
        );

        JsonObject catalog = catalogJson(legacyCommit, energies, transports, attachments);
        JsonObject summary = summaryJson(legacyCommit, energies, transports, attachments);
        JsonObject resolutions = resolutionJson(legacyCommit, inventory);
        Map<String, String> files = new LinkedHashMap<>();
        files.put(OUTPUT_JSON, json(catalog));
        files.put(SUMMARY_JSON, json(summary));
        files.put(ENERGY_RESOURCE, energyTsv(energies));
        files.put(TRANSPORT_RESOURCE, transportTsv(transports));
        files.put(ATTACHMENT_RESOURCE, attachmentTsv(attachments));
        files.put(RESOLUTION_FILE, json(resolutions));
        return new GeneratedFiles(files);
    }

    private static void verifyPinnedEnergyVocabulary(Path root) throws IOException {
        String td = Files.readString(
            root.resolve("legacy-reference/src/main/java/gregapi/data/TD.java"),
            StandardCharsets.UTF_8
        );
        List<String> required = List.of(
            "ENERGY.ELECTRICITY", "ENERGY.KINETIC_ROTATION", "ENERGY.KINETIC_PUSH",
            "ENERGY.HEAT", "ENERGY.CRYO", "ENERGY.VIS_IGNIS", "ENERGY.LIGHT", "ENERGY.QUANTUM", "ALL_NEGATIVE_ALLOWED", "ALL_EXPLODING",
            "ALL_ALTERNATING", "ALL_SIZE_IRRELEVANT"
        );
        required.forEach(token -> {
            if (!td.contains(token)) {
                throw new IllegalArgumentException("Pinned TD energy vocabulary is missing " + token);
            }
        });
    }

    private static List<EnergyInfo> energies() {
        return List.of(
            new EnergyInfo(
                "gt6modern:cryo", "CU", "IRRELEVANT", "COLD",
                false, true, false, false, false, 108
            ),
            new EnergyInfo(
                "gt6modern:electricity", "EU", "VOLTAGE", "AMPERAGE",
                true, false, false, true, false, 137
            ),
            new EnergyInfo(
                "gt6modern:light", "LU", "BEAM_STRENGTH", "FREQUENCY",
                false, false, false, true, false, 116
            ),
            new EnergyInfo(
                "gt6modern:qu", "QU", "IRRELEVANT", "QUANTUM_ENERGY",
                true, true, false, true, false, 140
            ),
            new EnergyInfo(
                "gt6modern:kinetic_rotation", "RU", "ROTATION_SPEED", "POWER",
                true, false, false, true, true, 147
            ),
            new EnergyInfo(
                "gt6modern:kinetic_push", "KU", "PUSH_PULL", "POWER",
                true, false, true, true, true, 160
            ),
            new EnergyInfo(
                "gt6modern:heat", "HU", "IRRELEVANT", "HEAT",
                false, true, false, true, false, 170
            ),
            new EnergyInfo(
                "gt6modern:vis_ignis", "VIS_IGNIS", "IRRELEVANT", "MILLI_VIS",
                false, true, false, false, false, 186
            )
        );
    }

    private static Map<String, String> materialIds(JsonObject materialCatalog) {
        Map<String, String> result = new HashMap<>();
        for (JsonElement element : materialCatalog.getAsJsonArray("identities")) {
            JsonObject identity = element.getAsJsonObject();
            String legacy = text(identity, "legacySymbol");
            String symbol = legacy.substring(legacy.lastIndexOf('.') + 1);
            result.put(symbol, text(identity, "modernId"));
        }
        return result;
    }

    private static List<TransportInfo> transports(
        List<String> loaderLines,
        Map<String, String> materialIds,
        Map<String, Long> materialMeltingPoints
    ) {
        List<TransportInfo> result = new ArrayList<>();
        addAxles(result, loaderLines, materialIds);
        addHelperFamilies(result, loaderLines, materialIds, materialMeltingPoints);
        addRedstoneWires(result, loaderLines, materialIds);
        addFixedWires(result);
        result.sort(Comparator.comparing(TransportInfo::id));
        Set<String> ids = new LinkedHashSet<>();
        Set<Integer> legacyIds = new LinkedHashSet<>();
        for (TransportInfo info : result) {
            if (!ids.add(info.id())) throw new IllegalArgumentException("Duplicate transport ID " + info.id());
            if (!legacyIds.add(info.legacyNumericId())) {
                throw new IllegalArgumentException("Duplicate legacy transport ID " + info.legacyNumericId());
            }
        }
        return List.copyOf(result);
    }

    private static void addAxles(
        List<TransportInfo> result,
        List<String> lines,
        Map<String, String> materialIds
    ) {
        String material = "";
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            Matcher assignment = MATERIAL_ASSIGNMENT.matcher(line);
            if (assignment.find()) material = assignment.group(1);
            if (!line.contains("Axle\"") || !line.contains("NBT_PIPEBANDWIDTH")) continue;
            int legacyId = integer(AXLE_ID, line, "axle legacy ID");
            int tier = integer(NBT_SPEED, line, "axle speed tier");
            long bandwidth = integer(NBT_BANDWIDTH, line, "axle bandwidth");
            int diameter = integer(NBT_DIAMETER, line, "axle diameter");
            String size = line.contains("Small ") ? "small"
                : line.contains("Medium ") ? "medium"
                : line.contains("Large ") ? "large" : "huge";
            result.add(new TransportInfo(
                transportId("rotational_axle", legacyId), "ROTATIONAL_AXLE",
                requireMaterial(materialIds, material), legacyId, size,
                VMAX[tier], bandwidth, 0, 0, 0, 1, 0, diameter,
                Set.of(), LEGACY_LOADER, index + 1
            ));
        }
    }

    private static void addHelperFamilies(
        List<TransportInfo> result,
        List<String> lines,
        Map<String, String> materialIds,
        Map<String, Long> materialMeltingPoints
    ) {
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index).trim();
            if (line.startsWith("MultiTileEntityWireElectric.addElectricWires(")) {
                List<String> args = arguments(line);
                int base = Math.toIntExact(number(args.get(0)));
                long voltage = number(args.get(2));
                long amperage = number(args.get(3));
                long wireLoss = number(args.get(4));
                long cableLoss = number(args.get(5));
                String material = requireMaterial(materialIds, materialSymbol(args.get(12)));
                for (int conductors = 1; conductors <= 16; conductors++) {
                    result.add(new TransportInfo(
                        transportId("electric_wire", base + conductors - 1), "ELECTRIC_WIRE",
                        material, base + conductors - 1, "wire_gt" + two(conductors),
                        voltage, Math.multiplyExact(amperage, conductors), wireLoss,
                        0, 0, 1, 0, wireDiameter(conductors),
                        flags(args.get(6), "CONTACT_DAMAGE"), LEGACY_LOADER, index + 1
                    ));
                }
                int[] cableCounts = {1, 2, 4, 8, 12};
                int[] offsets = {16, 17, 19, 23, 27};
                int[] diameters = {4, 6, 8, 12, 16};
                for (int variant = 0; variant < cableCounts.length; variant++) {
                    int conductors = cableCounts[variant];
                    result.add(new TransportInfo(
                        transportId("electric_cable", base + offsets[variant]), "ELECTRIC_CABLE",
                        material, base + offsets[variant], "cable_gt" + two(conductors),
                        voltage, Math.multiplyExact(amperage, conductors), cableLoss,
                        0, 0, 1, 0, diameters[variant],
                        cableFlags(args.get(7)), LEGACY_LOADER, index + 1
                    ));
                }
            } else if (line.startsWith("MultiTileEntityPipeItem.addItemPipes(")) {
                List<String> args = arguments(line);
                int base = Math.toIntExact(number(args.get(0)));
                long step = number(args.get(2));
                long slots = number(args.get(3));
                String material = requireMaterial(materialIds, materialSymbol(args.get(9)));
                String[] names = {"medium", "large", "huge", "restrictive_medium", "restrictive_large", "restrictive_huge"};
                int[] offsets = {2, 3, 4, 5, 6, 7};
                int[] diameters = {8, 12, 16, 8, 12, 16};
                long[] costs = {step, step / 2, step / 4, step * 100, step * 50, step * 25};
                long[] capacities = {slots, slots * 2, slots * 4, slots, slots * 2, slots * 4};
                for (int variant = 0; variant < names.length; variant++) {
                    result.add(new TransportInfo(
                        transportId("item_pipe", base + offsets[variant]), "ITEM_PIPE",
                        material, base + offsets[variant], names[variant],
                        0, 0, 0, capacities[variant], costs[variant], 1, 0,
                        diameters[variant], flags(args.get(5), "BLOCKING"), LEGACY_LOADER, index + 1
                    ));
                }
            } else if (line.startsWith("MultiTileEntityPipeFluid.addFluidPipes(")) {
                List<String> args = arguments(line);
                int base = Math.toIntExact(number(args.get(0)));
                long baseCapacity = number(args.get(2));
                String materialSymbol = materialSymbol(args.get(args.size() - 1));
                String material = requireMaterial(materialIds, materialSymbol);
                String temperatureExpression = args.size() == 16
                    ? args.get(14).trim()
                    : "(" + materialSymbol + ".melting_point*1.25)";
                long temperature = literalOrZero(temperatureExpression);
                Set<String> proofFlags = new LinkedHashSet<>();
                addFlag(proofFlags, args.get(3), "GAS_PROOF");
                addFlag(proofFlags, args.get(4), "ACID_PROOF");
                addFlag(proofFlags, args.get(5), "PLASMA_PROOF");
                addFlag(proofFlags, args.get(6), "MAGIC_PROOF");
                addFlag(proofFlags, args.get(7), "CONTACT_DAMAGE");
                addFlag(proofFlags, args.get(8), "FLAMMABLE");
                addFlag(proofFlags, args.get(10), "BLOCKING");
                if (temperature == 0) {
                    Long meltingPoint = materialMeltingPoints.get(material);
                    if (meltingPoint == null) {
                        throw new IllegalArgumentException(
                            "Missing resolved melting point for fluid-pipe material " + material
                        );
                    }
                    temperature = Math.floorDiv(Math.multiplyExact(meltingPoint, 5), 4);
                    proofFlags.add("TEMPERATURE_FROM_MATERIAL");
                }
                String[] names = {"tiny", "small", "medium", "large", "huge", "quadruple", "nonuple"};
                int[] diameters = {4, 6, 8, 12, 16, 16, 16};
                long[] multipliers = {1, 2, 6, 12, 24, 6, 2};
                int[] tankCounts = {1, 1, 1, 1, 1, 4, 9};
                for (int variant = 0; variant < names.length; variant++) {
                    Set<String> withExpression = new LinkedHashSet<>(proofFlags);
                    withExpression.add("MAX_TEMP=" + temperatureExpression.replace('\t', ' '));
                    result.add(new TransportInfo(
                        transportId("fluid_pipe", base + variant), "FLUID_PIPE",
                        material, base + variant, names[variant],
                        0, 0, 0, Math.multiplyExact(baseCapacity, multipliers[variant]),
                        0, tankCounts[variant], temperature, diameters[variant],
                        Set.copyOf(withExpression), LEGACY_LOADER, index + 1
                    ));
                }
            }
        }
    }

    private static void addRedstoneWires(
        List<TransportInfo> result,
        List<String> lines,
        Map<String, String> materialIds
    ) {
        String material = "";
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            Matcher assignment = MATERIAL_ASSIGNMENT.matcher(line);
            if (assignment.find()) material = assignment.group(1);
            if (!line.contains("MultiTileEntityWireRedstone")) continue;
            Matcher idMatcher = Pattern.compile("\\\"Redstone Wires\\\"\\s*,\\s*(\\d+)").matcher(line);
            if (!idMatcher.find()) continue;
            int legacyId = Integer.parseInt(idMatcher.group(1));
            int divisor = line.contains("MAX_RANGE / 64") ? 64 : 16;
            int diameter = integer(NBT_DIAMETER, line, "redstone wire diameter");
            boolean insulated = line.contains("WireRedstoneInsulated");
            result.add(new TransportInfo(
                transportId("redstone_wire", legacyId), "REDSTONE_WIRE",
                requireMaterial(materialIds, material), legacyId,
                insulated ? "insulated_cable" : line.contains("Wirelamp") ? "wire_lamp" : "wire",
                0, 0, 0, 0, 512 / divisor, 1, 0, diameter,
                insulated ? Set.of("INSULATED") : Set.of(), LEGACY_LOADER, index + 1
            ));
        }
    }

    private static void addFixedWires(List<TransportInfo> result) {
        result.add(new TransportInfo(
            transportId("laser_wire", 24900), "LASER_WIRE", "gt6modern:null",
            24900, "fiber", 0, 0, 0, 0, 0, 1, 0, 6,
            Set.of("NO_CONTACT_DAMAGE"), LEGACY_LOADER, 1815
        ));
        result.add(new TransportInfo(
            transportId("logistics_wire", 24901), "LOGISTICS_WIRE", "gt6modern:null",
            24901, "logic", 0, 0, 0, 0, 0, 1, 0, 6,
            Set.of("NO_CONTACT_DAMAGE"), LEGACY_LOADER, 1819
        ));
    }

    private static List<AttachmentInfo> attachments(
        JsonArray coverCandidates,
        JsonArray standaloneItems
    ) {
        Map<String, JsonObject> classCandidates = new HashMap<>();
        for (JsonElement element : coverCandidates) {
            JsonObject candidate = element.getAsJsonObject();
            if (text(candidate, "kind").equals("cover-class")) {
                classCandidates.put(text(candidate, "legacyId"), candidate);
            }
        }
        Map<String, Integer> classCounts = new HashMap<>();
        List<AttachmentDraft> drafts = new ArrayList<>();
        for (JsonElement element : standaloneItems) {
            JsonObject item = element.getAsJsonObject();
            String evidence = text(item.getAsJsonObject("source"), "evidence");
            Matcher constructor = COVER_CONSTRUCTOR.matcher(evidence);
            Matcher singleton = COVER_SINGLETON.matcher(evidence);
            String legacyClass;
            String parameter;
            if (constructor.find()) {
                legacyClass = constructor.group(1);
                parameter = constructorArguments(evidence, constructor.end() - 1);
            } else if (singleton.find()) {
                legacyClass = singleton.group(1);
                parameter = "";
            } else {
                continue;
            }
            if (!classCandidates.containsKey(legacyClass)) {
                throw new IllegalArgumentException("Cover item references uninventoried class " + legacyClass);
            }
            classCounts.compute(legacyClass, (ignored, count) -> count == null ? 1 : count + 1);
            drafts.add(new AttachmentDraft(item, legacyClass, parameter));
        }

        List<AttachmentInfo> result = new ArrayList<>();
        Set<String> representedClasses = new LinkedHashSet<>();
        for (AttachmentDraft draft : drafts) {
            JsonObject item = draft.item();
            String legacyIdentity = text(item, "legacyIdentity");
            String legacyClass = draft.legacyClass();
            representedClasses.add(legacyClass);
            String suffix = classCounts.get(legacyClass) > 1
                ? "_" + legacyIdentity.substring(legacyIdentity.lastIndexOf(':') + 1)
                : "";
            String id = specialAttachmentId(legacyClass);
            if (id.isEmpty()) id = "gt6modern:" + snake(legacyClass) + suffix;
            result.add(new AttachmentInfo(
                id, legacyClass, attachmentKind(legacyClass), hostRequirement(legacyClass),
                text(item, "registryId"), legacyIdentity, draft.parameter(),
                parameterValue(draft.parameter(), legacyIdentity),
                text(item, "sourceEntryKey"), item.getAsJsonObject("source").get("line").getAsInt()
            ));
        }

        for (Map.Entry<String, JsonObject> entry : classCandidates.entrySet()) {
            if (representedClasses.contains(entry.getKey())) continue;
            JsonObject candidate = entry.getValue();
            JsonObject source = candidate.getAsJsonObject("source");
            result.add(new AttachmentInfo(
                "gt6modern:" + snake(entry.getKey()), entry.getKey(),
                attachmentKind(entry.getKey()), hostRequirement(entry.getKey()),
                "", "", "", 0, text(candidate, "entryKey"), source.get("line").getAsInt()
            ));
        }
        result.sort(Comparator.comparing(AttachmentInfo::id));
        Set<String> ids = new LinkedHashSet<>();
        Set<String> itemIds = new LinkedHashSet<>();
        for (AttachmentInfo info : result) {
            if (!ids.add(info.id())) throw new IllegalArgumentException("Duplicate attachment ID " + info.id());
            if (!info.itemId().isBlank() && !itemIds.add(info.itemId())) {
                throw new IllegalArgumentException("Duplicate attachment item " + info.itemId());
            }
        }
        return List.copyOf(result);
    }

    private static String specialAttachmentId(String legacyClass) {
        return switch (legacyClass) {
            case "CoverRedstoneEmitter" -> "gt6modern:redstone_emitter_cover";
            case "CoverFilterItem" -> "gt6modern:item_filter_cover";
            case "CoverFilterFluid" -> "gt6modern:fluid_filter_cover";
            case "CoverControllerCovers" -> "gt6modern:cover_controller";
            case "CoverShutter" -> "gt6modern:shutter_cover";
            default -> "";
        };
    }

    private static String attachmentKind(String legacyClass) {
        if (legacyClass.startsWith("CoverController")) return "CONTROLLER";
        if (legacyClass.startsWith("CoverDetector")) return "BOOLEAN_SENSOR";
        if (legacyClass.startsWith("CoverScale")) return "SCALE_SENSOR";
        if (legacyClass.startsWith("CoverSelector")) return "SELECTOR";
        if (legacyClass.startsWith("CoverLogisticsDisplay")) return "LOGISTICS_DISPLAY";
        if (legacyClass.startsWith("CoverLogistics")) return "LOGISTICS_BUS";
        return switch (legacyClass) {
            case "CoverPump" -> "FLUID_MOVER";
            case "CoverConveyor", "CoverRetrieverItem", "CoverRobotArm" -> "ITEM_MOVER";
            case "CoverFilterFluid", "CoverFilterItem" -> "FILTER";
            case "CoverRedstoneEmitter", "CoverRedstoneRepeater", "CoverRedstoneTorch",
                "CoverRedstoneConductorIN", "CoverRedstoneConductorOUT" -> "REDSTONE";
            case "CoverShutter", "CoverPressureValve" -> "GATE";
            case "CoverDrain", "CoverVent" -> "WORLD_FLUID";
            case "CoverCrafting" -> "CRAFTING";
            case "CoverDisplayEnergy" -> "DISPLAY";
            default -> "DECORATIVE";
        };
    }

    private static String hostRequirement(String legacyClass) {
        if (legacyClass.equals("CoverPump") || legacyClass.equals("CoverFilterFluid")
                || legacyClass.equals("CoverPressureValve") || legacyClass.equals("CoverDrain")
                || legacyClass.equals("CoverVent")) return "FLUID";
        if (legacyClass.equals("CoverConveyor") || legacyClass.equals("CoverRobotArm")
                || legacyClass.equals("CoverFilterItem")) return "ITEM";
        if (legacyClass.equals("CoverRetrieverItem")) return "ITEM_PIPE";
        if (legacyClass.startsWith("CoverLogistics")) return "LOGISTICS";
        if (legacyClass.startsWith("CoverController")) return "RUNNING_STATE";
        if (legacyClass.startsWith("CoverSelector")) return "SWITCHABLE_MODE";
        if (legacyClass.equals("CoverRedstoneTorch")
                || legacyClass.equals("CoverRedstoneRepeater")) return "REDSTONE_WIRE";
        if (legacyClass.startsWith("CoverScaleEnergy") || legacyClass.equals("CoverDisplayEnergy")) {
            return "ENERGY_CAPACITOR";
        }
        if (legacyClass.startsWith("CoverScaleProgress")) return "PROGRESS";
        if (legacyClass.startsWith("CoverDetectorRunning")) return "RUNNING_STATE";
        return "ANY_TICKING";
    }

    private static long parameterValue(String expression, String legacyIdentity) {
        if (expression.isBlank()) return 0;
        int legacyId = Integer.parseInt(legacyIdentity.substring(legacyIdentity.lastIndexOf(':') + 1));
        if (expression.equals("250<<(2*i)")) return 250L << (2 * (legacyId - 12020));
        if (expression.equals("512>>i")) {
            int base = legacyId >= 12080 ? 12080 : 12040;
            return Math.max(1, 512 >> (legacyId - base));
        }
        return literalOrZero(expression);
    }

    private static String constructorArguments(String expression, int openingParenthesis) {
        int depth = 0;
        boolean quoted = false;
        for (int index = openingParenthesis; index < expression.length(); index++) {
            char current = expression.charAt(index);
            if (current == '"' && (index == 0 || expression.charAt(index - 1) != '\\')) {
                quoted = !quoted;
            }
            if (quoted) continue;
            if (current == '(') depth++;
            if (current == ')' && --depth == 0) {
                return expression.substring(openingParenthesis + 1, index).trim();
            }
        }
        throw new IllegalArgumentException("Unclosed cover constructor: " + expression);
    }

    private static JsonObject catalogJson(
        String legacyCommit,
        List<EnergyInfo> energies,
        List<TransportInfo> transports,
        List<AttachmentInfo> attachments
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.add("energyFamilies", GSON.toJsonTree(energies));
        JsonArray transportDefinitions = new JsonArray();
        for (TransportInfo transport : transports) {
            JsonObject definition = GSON.toJsonTree(transport).getAsJsonObject();
            definition.add("flags", GSON.toJsonTree(transport.flags().stream().sorted().toList()));
            transportDefinitions.add(definition);
        }
        root.add("transportDefinitions", transportDefinitions);
        root.add("attachmentDefinitions", GSON.toJsonTree(attachments));
        return root;
    }

    private static JsonObject summaryJson(
        String legacyCommit,
        List<EnergyInfo> energies,
        List<TransportInfo> transports,
        List<AttachmentInfo> attachments
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("energyFamilyCount", energies.size());
        root.addProperty("transportDefinitionCount", transports.size());
        JsonObject transportKinds = new JsonObject();
        transports.stream().collect(java.util.stream.Collectors.groupingBy(
            TransportInfo::kind, java.util.TreeMap::new, java.util.stream.Collectors.counting()
        )).forEach(transportKinds::addProperty);
        root.add("transportKinds", transportKinds);
        root.addProperty("attachmentDefinitionCount", attachments.size());
        root.addProperty(
            "itemBackedAttachmentCount",
            attachments.stream().filter(value -> !value.itemId().isBlank()).count()
        );
        JsonObject attachmentKinds = new JsonObject();
        attachments.stream().collect(java.util.stream.Collectors.groupingBy(
            AttachmentInfo::kind, java.util.TreeMap::new, java.util.stream.Collectors.counting()
        )).forEach(attachmentKinds::addProperty);
        root.add("attachmentKinds", attachmentKinds);
        return root;
    }

    private static JsonObject resolutionJson(String legacyCommit, JsonObject inventory) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", 1);
        root.addProperty("batchId", "t127d-energy-transport-covers");
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("reviewStatus", "APPROVED_FOR_COVERAGE");
        JsonArray entries = new JsonArray();
        JsonObject categories = inventory.getAsJsonObject("categories");
        for (JsonElement element : categories.getAsJsonArray("covers")) {
            JsonObject candidate = element.getAsJsonObject();
            entries.add(resolution(
                text(candidate, "entryKey"), "MIGRATED",
                "gt6modern:complete_attachment_catalog", "",
                "The concrete/abstract cover hook or registration is represented by the complete data-driven attachment catalog and its deterministic runtime evaluation.",
                List.of("LegacyEnergyTransportCoverCatalogGeneratorTest", "CompleteAttachmentCatalogTest")
            ));
        }
        for (JsonElement element : categories.getAsJsonArray("energy_transport")) {
            JsonObject candidate = element.getAsJsonObject();
            String key = text(candidate, "entryKey");
            String legacyId = text(candidate, "legacyId");
            if (legacyId.equals("EnergyCompat")) {
                entries.add(resolution(
                    key, "PHASE_13_COMPAT", "", "D073",
                    "The class exists only to bridge foreign IC2/RF/BuildCraft-style APIs; native GT6 packets remain independent and the foreign bridge is isolated to Phase 13.",
                    List.of()
                ));
            } else if (isUnportedFluxSymbol(legacyId)) {
                // D188: the seven Redstone-Flux converters (and their shared CoFH
                // interface) are not ported; their catalogue identity is evidence only.
                entries.add(resolution(
                    key, "DROP_PENDING", "", "D188",
                    "The class exists only to bridge the CoFH Redstone Flux API, which does not exist on 1.21.1. D188 records it as deliberately not ported; no modern runtime, block entity or energy protocol is attached.",
                    List.of()
                ));
            } else if (isCompleteTransportSymbol(legacyId) || legacyId.startsWith("ITileEntity")) {
                entries.add(resolution(
                    key, "MIGRATED", "gt6modern:energy_transport_boundary", "",
                    "The native packet/connector contract is represented by family-qualified packet handlers, bounded conductor state and the complete transport catalog without legacy numeric identity.",
                    List.of("PacketEnergyBufferTest", "EnergyConductorTest", "CompleteTransportCatalogTest")
                ));
            } else {
                // Machine-bearing energy classes are resolved by T127E (batch 006) once their
                // concrete machine catalog exists; T127D itself no longer emits PARTIALLY_MIGRATED
                // entries for them to avoid duplicate T120 source keys across batches.
            }
        }
        for (JsonElement element : categories.getAsJsonArray("multitile_registrations")) {
            JsonObject candidate = element.getAsJsonObject();
            String label = text(candidate, "label");
            String evidence = text(candidate.getAsJsonObject("source"), "evidence");
            if (label.matches(".*(Axle|Laser Fiber Wire|Logistics Wire| Wire| Cable|Wirelamp)$")
                    && (evidence.contains("Axle") || evidence.contains("Wire"))) {
                entries.add(resolution(
                    text(candidate, "entryKey"), "MIGRATED",
                    "gt6modern:complete_transport_catalog", "",
                    "The exact direct connector registration is expanded into a stable catalog definition with its material, limits, geometry and pinned source line.",
                    List.of("LegacyEnergyTransportCoverCatalogGeneratorTest", "CompleteTransportCatalogTest")
                ));
            }
        }
        List<JsonElement> sorted = new ArrayList<>(entries.asList());
        sorted.sort(Comparator.comparing(value -> text(value.getAsJsonObject(), "sourceEntryKey")));
        JsonArray ordered = new JsonArray();
        sorted.forEach(ordered::add);
        root.add("entries", ordered);
        return root;
    }

    /**
     * D188: the seven Redstone-Flux converter classes and the shared CoFH interface.
     * Only these are dropped from batch 005; {@code EnergyCompat} keeps its own
     * recorded Phase 13 isolation entry and unrelated symbols are untouched.
     */
    private static boolean isUnportedFluxSymbol(String legacyId) {
        return legacyId.equals("ITileEntityEnergyFluxHandler")
            || legacyId.equals("MultiTileEntityCoolerFlux")
            || legacyId.equals("MultiTileEntityDynamoFlux")
            || legacyId.equals("MultiTileEntityEngineFlux")
            || legacyId.equals("MultiTileEntityHeaterFlux")
            || legacyId.equals("MultiTileEntityLaserFlux")
            || legacyId.equals("MultiTileEntityMagnetFlux")
            || legacyId.equals("MultiTileEntityMotorFlux");
    }

    private static boolean isCompleteTransportSymbol(String legacyId) {
        return legacyId.contains("Connector") || legacyId.contains("Axle")
            || legacyId.contains("PipeFluid") || legacyId.contains("PipeItem")
            || legacyId.contains("WireElectric") || legacyId.contains("WireLaser")
            || legacyId.contains("WireLogistics") || legacyId.contains("WireRedstone");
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
        if (!target.isBlank()) root.addProperty("target", target);
        if (!decision.isBlank()) root.addProperty("decision", decision);
        root.addProperty("evidence", evidence);
        if (!tests.isEmpty()) root.add("testEvidence", GSON.toJsonTree(tests));
        return root;
    }

    private static String energyTsv(List<EnergyInfo> values) {
        StringBuilder output = new StringBuilder("schemaVersion\t1\n");
        for (EnergyInfo value : values) {
            row(output, value.id(), value.symbol(), value.sizeMeaning(), value.amountMeaning(),
                Boolean.toString(value.negativeAllowed()), Boolean.toString(value.sizeIrrelevant()),
                Boolean.toString(value.alternating()), Boolean.toString(value.exploding()),
                Boolean.toString(value.kinetic()), Integer.toString(value.sourceLine()));
        }
        return output.toString();
    }

    private static String transportTsv(List<TransportInfo> values) {
        StringBuilder output = new StringBuilder("schemaVersion\t1\n");
        for (TransportInfo value : values) {
            row(output, value.id(), value.kind(), value.materialId(),
                Integer.toString(value.legacyNumericId()), value.variant(),
                Long.toString(value.maximumPacketSize()), Long.toString(value.bandwidth()),
                Long.toString(value.lossPerMeter()), Long.toString(value.capacity()),
                Long.toString(value.routeCost()), Integer.toString(value.channelCount()),
                Long.toString(value.maximumTemperature()), Integer.toString(value.diameterSixteenths()),
                String.join("\u001f", value.flags().stream().sorted().toList()),
                value.sourcePath(), Integer.toString(value.sourceLine()));
        }
        return output.toString();
    }

    private static String attachmentTsv(List<AttachmentInfo> values) {
        StringBuilder output = new StringBuilder("schemaVersion\t1\n");
        for (AttachmentInfo value : values) {
            row(output, value.id(), value.legacyClass(), value.kind(), value.hostRequirement(),
                value.itemId(), value.legacyItemIdentity(), value.parameterExpression(),
                Long.toString(value.parameterValue()), value.sourceEntryKey(),
                Integer.toString(value.sourceLine()));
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
        if (value.isEmpty()) return "-";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
            value.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static List<String> arguments(String line) {
        int open = line.indexOf('(');
        int close = line.lastIndexOf(')');
        if (open < 0 || close <= open) throw new IllegalArgumentException("Malformed call: " + line);
        String body = line.substring(open + 1, close);
        List<String> result = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;
        for (int index = 0; index < body.length(); index++) {
            char value = body.charAt(index);
            if (value == '"' && (index == 0 || body.charAt(index - 1) != '\\')) quoted = !quoted;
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

    private static long number(String expression) {
        String value = expression.replace(" ", "").replace("L", "");
        Matcher indexed = Pattern.compile("(VMAX|V)\\[(\\d+)](?:\\*(\\d+))?").matcher(value);
        if (indexed.matches()) {
            long base = indexed.group(1).equals("VMAX")
                ? VMAX[Integer.parseInt(indexed.group(2))]
                : V[Integer.parseInt(indexed.group(2))];
            return indexed.group(3) == null ? base : Math.multiplyExact(base, Long.parseLong(indexed.group(3)));
        }
        int divide = value.indexOf('/');
        if (divide > 0) return number(value.substring(0, divide)) / number(value.substring(divide + 1));
        int multiply = value.indexOf('*');
        if (multiply > 0) return Math.multiplyExact(number(value.substring(0, multiply)), number(value.substring(multiply + 1)));
        return Long.parseLong(value);
    }

    private static long literalOrZero(String expression) {
        try {
            String cleaned = expression.replace("(long)", "").replace("(", "").replace(")", "");
            return number(cleaned);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    private static String materialSymbol(String expression) {
        int marker = expression.lastIndexOf("MT.");
        if (marker < 0) throw new IllegalArgumentException("Expected MT material: " + expression);
        return expression.substring(marker + 3).replaceAll("[^A-Za-z0-9_].*", "");
    }

    private static String requireMaterial(Map<String, String> materials, String symbol) {
        String id = materials.get(symbol);
        if (id == null) throw new IllegalArgumentException("Unknown material symbol " + symbol);
        return id;
    }

    private static int integer(Pattern pattern, String line, String description) {
        Matcher matcher = pattern.matcher(line);
        if (!matcher.find()) throw new IllegalArgumentException("Missing " + description + ": " + line);
        return Integer.parseInt(matcher.group(1));
    }

    private static int wireDiameter(int conductors) {
        return new int[] {0, 2, 3, 4, 6, 7, 7, 8, 8, 9, 10, 11, 12, 13, 14, 15, 16}[conductors];
    }

    private static Set<String> flags(String expression, String... enabledFlags) {
        if (!expression.trim().equals("T")) return Set.of();
        return Set.of(enabledFlags);
    }

    private static Set<String> cableFlags(String contactDamageExpression) {
        Set<String> result = new LinkedHashSet<>();
        result.add("INSULATED");
        addFlag(result, contactDamageExpression, "CONTACT_DAMAGE");
        return Set.copyOf(result);
    }

    private static void addFlag(Set<String> flags, String expression, String flag) {
        if (expression.trim().equals("T")) flags.add(flag);
    }

    private static String transportId(String family, int legacyId) {
        return "gt6modern:transport/" + family + '/' + legacyId;
    }

    private static String two(int value) {
        return String.format(Locale.ROOT, "%02d", value);
    }

    private static String snake(String value) {
        return value.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
            .replaceAll("([A-Z]+)([A-Z][a-z])", "$1_$2")
            .replaceAll("[^A-Za-z0-9]+", "_")
            .replaceAll("^_+|_+$", "")
            .toLowerCase(Locale.ROOT);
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

    private static String json(JsonObject value) {
        return GSON.toJson(value) + "\n";
    }

    private record EnergyInfo(
        String id,
        String symbol,
        String sizeMeaning,
        String amountMeaning,
        boolean negativeAllowed,
        boolean sizeIrrelevant,
        boolean alternating,
        boolean exploding,
        boolean kinetic,
        int sourceLine
    ) {
    }

    private record TransportInfo(
        String id,
        String kind,
        String materialId,
        int legacyNumericId,
        String variant,
        long maximumPacketSize,
        long bandwidth,
        long lossPerMeter,
        long capacity,
        long routeCost,
        int channelCount,
        long maximumTemperature,
        int diameterSixteenths,
        Set<String> flags,
        String sourcePath,
        int sourceLine
    ) {
    }

    private record AttachmentDraft(JsonObject item, String legacyClass, String parameter) {
    }

    private record AttachmentInfo(
        String id,
        String legacyClass,
        String kind,
        String hostRequirement,
        String itemId,
        String legacyItemIdentity,
        String parameterExpression,
        long parameterValue,
        String sourceEntryKey,
        int sourceLine
    ) {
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
                if (!Files.exists(target)) throw new IllegalStateException("Missing generated file " + entry.getKey());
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
