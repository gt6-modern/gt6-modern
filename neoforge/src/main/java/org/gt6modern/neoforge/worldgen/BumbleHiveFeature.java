// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.worldgen.WorldgenHives;
import org.gt6modern.core.worldgen.WorldgenHives.HiveBiomeCategory;
import org.gt6modern.core.worldgen.WorldgenHives.HiveHost;
import org.gt6modern.core.worldgen.WorldgenHives.HiveSeed;
import org.gt6modern.neoforge.block.BumbleHiveBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Modern adapter for the legacy worldgen hive passes (pinned legacy {@code 3703e403},
 * {@code WorldgenHives}). One attempt per chunk: the Overworld pass first looks for an
 * enclosed stone cave pocket (exactly five opaque neighbours, no adjacent liquid →
 * rock hive) and then walks the surface column for the first solid host and classifies
 * the site by biome category and host block; the Nether pass places into netherrack
 * pockets (species 300) and the End pass into end-stone pockets at 1/3 chunk chance
 * (species 400).
 *
 * <p>Every placed hive is stocked like the legacy {@code placeHive}: one princess and
 * a drone family (count = the offspring gene) of the site species plus the species'
 * comb, all carrying environment-driven random genes. The legacy paint color is a
 * cosmetic of the old paintable multitileentity and is intentionally not persisted
 * (see {@code docs/reference/DECISIONS.md}).</p>
 */
public final class BumbleHiveFeature extends Feature<NoneFeatureConfiguration> {

    static final TagKey<Biome> HIVE_MAGICAL = biomeTag("magical");
    static final TagKey<Biome> HIVE_VOLCANIC = biomeTag("volcanic");
    static final TagKey<Biome> HIVE_SHROOM = biomeTag("shroom");
    static final TagKey<Biome> HIVE_OCEAN_BEACH = biomeTag("ocean_beach");
    static final TagKey<Biome> HIVE_LAKE = biomeTag("lake");
    static final TagKey<Biome> HIVE_JUNGLE = biomeTag("jungle");
    static final TagKey<Biome> HIVE_FROZEN = biomeTag("frozen");

    public BumbleHiveFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static TagKey<Biome> biomeTag(String path) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "hive_biomes/" + path));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        // RandomSource is not a RandomGenerator on this MC line: seed a plain Random.
        java.util.Random random = new java.util.Random(context.random().nextLong());
        BlockPos origin = context.origin();
        int x = origin.getX() + random.nextInt(16);
        int z = origin.getZ() + random.nextInt(16);
        if (Level.OVERWORLD.equals(level.getLevel().dimension())) {
            boolean placed = placeCavePass(level, random, x, z);
            return placeSurfacePass(level, random, x, z) || placed;
        }
        if (Level.NETHER.equals(level.getLevel().dimension())) {
            // Legacy L105: 16+nextInt(bedrock ? 224 : 96) — ceiling dims reach y 239.
            return placePocket(level, random, x, z, 16, netherMaxY(level, x, z),
                Blocks.NETHERRACK, WorldgenHives.NETHER);
        }
        if (Level.END.equals(level.getLevel().dimension())) {
            if (random.nextInt(3) > 0) return false; // legacy: only 1/3 of chunks
            return placeEnd(level, random, x, z);
        }
        return false;
    }

    // ------------------------------------------------------------------ Overworld

    /**
     * Legacy cave branch (DIM_OVERWORLD L127-140): the full y 8..27 column is
     * scanned and the first enclosed stone pocket holds the rock hive (species 500).
     */
    static boolean placeCavePass(WorldGenLevel level, RandomGenerator random, int x, int z) {
        for (int y = 8; y < 28; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!isCaveHost(level.getBlockState(pos))) continue;
            if (!isEnclosedPocket(level, pos)) continue;
            return stockHive(level, pos, WorldgenHives.CAVE,
                environmentGenes(level, pos, random));
        }
        return false;
    }

    /** Legacy surface branch: first solid contact hosts the site-classified hive. */
    static boolean placeSurfacePass(WorldGenLevel level, RandomGenerator random, int x, int z) {
        // Scan from the surface column top (the legacy branch walks down from
        // the top of the world column); starting 50 blocks below WORLD_SURFACE
        // made the surface classification unreachable.
        int top = Math.min(level.getMaxBuildHeight() - 1,
            level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z));
        int bottom = Math.max(level.getMinBuildHeight() + 1, 3);
        for (int y = top; y >= bottom; y--) {
            BlockPos contact = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(contact);
            if (!state.getFluidState().isEmpty()) return false; // legacy aborts on liquid
            if (!isSurfaceContact(state)) continue;
            return placeBesideContact(level, random, contact);
        }
        return false;
    }

    /**
     * Legacy horizontal-down scan (L148-188): the five sides gate eligibility only —
     * the hive always sits at {@code (x, y-1, z)}, directly below the contact. A
     * water neighbour below/next to the contact short-circuits to the light-blue
     * water hive before any biome category (legacy L155-156).
     */
    static boolean placeBesideContact(WorldGenLevel level, RandomGenerator random,
        BlockPos contact) {
        for (Direction side : List.of(Direction.NORTH, Direction.SOUTH,
            Direction.EAST, Direction.WEST, Direction.DOWN)) {
            BlockState neighbour = level.getBlockState(contact.relative(side).below());
            if (!isPlaceable(neighbour)) continue;
            HiveSeed seed = isWaterHost(neighbour)
                ? WorldgenHives.WATER
                : WorldgenHives.resolveSurface(
                    biomeCategories(level.getBiome(contact)),
                    classifyHost(level.getBlockState(contact)));
            BlockPos target = contact.below();
            return stockHive(level, target, seed, environmentGenes(level, target, random));
        }
        return false;
    }

    /**
     * Legacy L155 water test: still or flowing water ({@code BlockWaterlike}).
     * Same {@code FluidTags.WATER} gate as {@link BumbliaryProduceScan#water}: it
     * covers source and flowing water (and water-like modded fluids), while lava
     * and other fluids fail. Modded water-like fluids are a superset of legacy,
     * which matched only vanilla water.
     */
    static boolean isWaterHost(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    // --------------------------------------------------------------- Nether / End

    /**
     * Legacy nether pick range (L105): with a bedrock ceiling at the top of the
     * build range the draw is 16+nextInt(224) (y 16..239), otherwise 16+nextInt(96)
     * (y 16..111). The upper bound is clamped to the dimension's build height.
     */
    static int netherMaxY(WorldGenLevel level, int x, int z) {
        // The legacy 1.7.10 height probe reads the logical dimension ceiling
        // (y 127 in the Nether), not the build ceiling; probing maxBuildHeight
        // sampled air above the bedrock roof and always saw "no ceiling".
        int logicalCeiling = level.getMinBuildHeight()
            + level.getLevel().dimensionType().logicalHeight() - 1;
        BlockPos top = new BlockPos(x, logicalCeiling, z);
        boolean bedrockCeiling = level.getBlockState(top).is(Blocks.BEDROCK);
        return Math.min(Math.min(bedrockCeiling ? 16 + 224 : 16 + 96,
            logicalCeiling), level.getMaxBuildHeight());
    }

    static boolean placePocket(WorldGenLevel level, RandomGenerator random, int x, int z,
        int minY, int maxYExclusive, Block host, HiveSeed seed) {
        int y = minY + random.nextInt(maxYExclusive - minY);
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos).is(host)) return false;
        if (!isEnclosedPocket(level, pos)) return false;
        return stockHive(level, pos, seed, environmentGenes(level, pos, random));
    }

    /** Legacy End branch: first end-stone pocket between y 16 and 128. */
    static boolean placeEnd(WorldGenLevel level, RandomGenerator random, int x, int z) {
        for (int y = 16; y < 128; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).is(Blocks.END_STONE)) continue;
            if (!isEnclosedPocket(level, pos)) continue;
            return stockHive(level, pos, WorldgenHives.END,
                environmentGenes(level, pos, random));
        }
        return false;
    }

    // ------------------------------------------------------------------ helpers

    /** Legacy enclosed-pocket check: no adjacent liquid, exactly 5 opaque neighbours. */
    static boolean isEnclosedPocket(WorldGenLevel level, BlockPos pos) {
        int opaque = 0;
        for (Direction side : Direction.values()) {
            BlockPos neighbour = pos.relative(side);
            BlockState state = level.getBlockState(neighbour);
            if (!state.getFluidState().isEmpty()) return false;
            if (state.isSolidRender(level, neighbour)) opaque++;
        }
        return opaque == 5;
    }

    /** Legacy surface-contact test: opaque solid, never wood/leaves/ice/glass. */
    static boolean isSurfaceContact(BlockState state) {
        return isSurfaceContact(state, state.is(BlockTags.LOGS),
            state.is(BlockTags.LEAVES), state.is(BlockTags.ICE));
    }

    static boolean isSurfaceContact(BlockState state, boolean log, boolean leaves,
        boolean ice) {
        if (!state.getFluidState().isEmpty() || log || leaves || ice) return false;
        return state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /**
     * Legacy cave-hive host set (WorldgenHives.java:129 {@code Material.rock && WD.opq &&
     * WD.stone}): {@code WD.stone} (WD.java:629-634) accepts vanilla {@code Blocks.stone}
     * meta 0, obsidian and the {@code BlocksGT.stones} rock blocks. The other
     * {@code stoneToNormalOres} keys (netherrack, end stone, sandstone, sand, gravel) never
     * occur in the y 8..27 Overworld scan; the modern deepslate/cobble/mossy variants of a
     * layer are not {@code BlocksGT.stones} members and stay excluded, while the legacy
     * prismarine pair is included.
     */
    static boolean isCaveHost(BlockState state) {
        if (state.is(Blocks.STONE) || state.is(Blocks.OBSIDIAN)) return true;
        for (var entry : Gt6Blocks.stoneLayerBlocks().entrySet()) {
            String path = entry.getKey().getPath();
            if (path.startsWith("deepslate_") || path.startsWith("cobble_")
                || path.startsWith("mossy_")) {
                continue;
            }
            if (state.is(entry.getValue().get())) return true;
        }
        // BlocksGT.PrismarineLight / PrismarineDark are BlocksGT.stones members in legacy
        // (Loader_Rocks.java:121,126) and therefore WD.stone hosts, although the modern
        // worldgen layer loop excludes prismarine (Loader_Worldgen.java:654).
        return state.is(BuiltInRegistries.BLOCK.get(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "prismarine_light")))
            || state.is(BuiltInRegistries.BLOCK.get(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "prismarine_dark")));
    }

    static boolean isPlaceable(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced());
    }

    static List<HiveBiomeCategory> biomeCategories(Holder<Biome> biome) {
        return biomeCategories(biome::is);
    }

    static List<HiveBiomeCategory> biomeCategories(java.util.function.Predicate<TagKey<Biome>> isTag) {
        List<HiveBiomeCategory> categories = new ArrayList<>();
        if (isTag.test(HIVE_MAGICAL)) categories.add(HiveBiomeCategory.MAGICAL);
        if (isTag.test(HIVE_VOLCANIC)) categories.add(HiveBiomeCategory.VOLCANIC);
        if (isTag.test(HIVE_SHROOM)) categories.add(HiveBiomeCategory.SHROOM);
        if (isTag.test(HIVE_OCEAN_BEACH)) categories.add(HiveBiomeCategory.OCEAN_BEACH);
        if (isTag.test(HIVE_LAKE)) categories.add(HiveBiomeCategory.LAKE);
        if (isTag.test(HIVE_JUNGLE)) categories.add(HiveBiomeCategory.JUNGLE);
        if (isTag.test(HIVE_FROZEN)) categories.add(HiveBiomeCategory.FROZEN);
        return categories;
    }

    /** Legacy host-block classification tail (mycelium/red sand/sand/rock/grass/dirt). */
    static HiveHost classifyHost(BlockState state) {
        return classifyHost(state, state.is(BlockTags.BASE_STONE_OVERWORLD));
    }

    static HiveHost classifyHost(BlockState state, boolean baseStone) {
        if (state.is(Blocks.MYCELIUM)) return HiveHost.MYCELIUM;
        if (state.is(Blocks.RED_SAND) || state.is(Blocks.RED_SANDSTONE)) return HiveHost.RED_SAND;
        if (state.is(Blocks.SAND) || state.is(Blocks.SANDSTONE)) return HiveHost.SAND;
        if (state.is(Blocks.GRAVEL) || baseStone) return HiveHost.GRAVEL_OR_ROCK;
        if (state.is(Blocks.GRASS_BLOCK)) return HiveHost.GRASS;
        if (state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.ROOTED_DIRT)) {
            return HiveHost.DIRT;
        }
        return HiveHost.OTHER;
    }

    /** Legacy day/night activity pair chosen per dimension. */
    record DayNight(boolean dayActive, boolean nightActive) {
    }

    /**
     * Legacy {@code placeHive} (WorldgenHives.java:197-202): the Overworld calls the
     * biome overload, where desert/mesa bees are night-active and all others day-active
     * (IItemBumbleBee.java:131); every other dimension feeds the world-clock daytime pair.
     */
    static DayNight dayNightGenes(boolean overworld, boolean worldDaytime, boolean hotDry) {
        if (overworld) return new DayNight(!hotDry, hotDry);
        return new DayNight(worldDaytime, !worldDaytime);
    }

    /** Environment-driven random genes for a stocked hive. */
    static BumbleGenes environmentGenes(WorldGenLevel level, BlockPos pos,
        RandomGenerator random) {
        Holder<Biome> biome = level.getBiome(pos);
        long temperature = Math.max(1, (long) (270 + biome.value().getBaseTemperature() * 20));
        float rainfall = biome.value().getModifiedClimateSettings().downfall();
        boolean hotDry = temperature >= 310 && rainfall < 0.2F; // legacy desert/mesa test
        boolean sky = skyExposed(level.getLevel().dimensionType().hasSkyLight(),
            level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()),
            pos.getY());
        DayNight active = dayNightGenes(Level.OVERWORLD.equals(level.getLevel().dimension()),
            worldDaytime(level.getLevel().getSkyDarken()), hotDry);
        return BumbleGenes.generate(temperature, rainfall, sky,
            active.dayActive(), active.nightActive(), random);
    }

    /**
     * Legacy {@code placeHive} sky test (WorldgenHives.java:198,201):
     * {@code !provider.hasNoSky && getPrecipitationHeight(x,z) <= y + 5}. Modern
     * {@link net.minecraft.world.level.dimension.DimensionType#hasSkyLight()} is the
     * legacy {@code !hasNoSky} flag, and the motion-blocking heightmap returns the first
     * free block above the topmost motion-blocking solid or fluid block, matching the legacy precipitation height.
     * Up to four blocks of cover still count as open sky; a no-sky dimension never does.
     */
    static boolean skyExposed(boolean hasSkyLight, int precipitationHeight, int y) {
        return hasSkyLight && precipitationHeight <= y + 5;
    }

    /**
     * Legacy {@code World.isDaytime()} is the sky-darken threshold. Modern {@code Level.isDay()}
     * adds {@code !dimensionType().hasFixedTime()}, which would flip the fixed-time End from
     * day-active to night-active; reading the sky darken directly keeps the legacy values
     * (Overworld daytime below 4, End 0 = day, Nether 11 = night).
     */
    static boolean worldDaytime(int skyDarken) {
        return skyDarken < 4;
    }

    /**
     * Places the hive block and stocks it like the legacy {@code placeHive}: one
     * princess of the site species, the offspring-gene drone family and the species'
     * comb (count scaled by the workforce gene), all carrying the generated genes.
     */
    static boolean stockHive(WorldGenLevel level, BlockPos pos, HiveSeed seed,
        BumbleGenes genes) {
        if (!level.ensureCanWrite(pos)) return false;
        if (!level.setBlock(pos, Gt6Blocks.BUMBLE_HIVE.get().defaultBlockState(),
            Block.UPDATE_CLIENTS)) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof BumbleHiveBlockEntity hive) {
            hive.inventory().setStackInSlot(0, beeStack(BumbleMeta.PRINCESS, seed.speciesId(), 1, genes));
            hive.inventory().setStackInSlot(1, beeStack(BumbleMeta.DRONE, seed.speciesId(),
                Math.max(1, genes.offspring()), genes));
            hive.inventory().setStackInSlot(2, new net.minecraft.world.item.ItemStack(
                org.gt6modern.neoforge.registration.Gt6BumbleCombs.item(seed.comb()),
                WorldgenHives.combCount(genes.workforce())));
        }
        return true;
    }

    static net.minecraft.world.item.ItemStack beeStack(int caste, int speciesId, int count,
        BumbleGenes genes) {
        BumbleBee bee = new BumbleBee(speciesId, caste, false, genes);
        net.minecraft.world.item.Item item = switch (caste) {
            case BumbleMeta.DRONE -> org.gt6modern.neoforge.registration.Gt6BumbleItems.DRONE.get();
            case BumbleMeta.PRINCESS -> org.gt6modern.neoforge.registration.Gt6BumbleItems.PRINCESS.get();
            case BumbleMeta.QUEEN -> org.gt6modern.neoforge.registration.Gt6BumbleItems.QUEEN.get();
            default -> org.gt6modern.neoforge.registration.Gt6BumbleItems.DEAD.get();
        };
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item, count);
        stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SPECIES.get(),
            bee.speciesId());
        stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SCANNED.get(),
            bee.scanned());
        stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_GENES.get(),
            new org.gt6modern.neoforge.item.bumble.BumbleGeneData(bee.genes()));
        return stack;
    }
}
