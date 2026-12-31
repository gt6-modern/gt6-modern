// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item.bumble;

import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;

/**
 * One bumblebee caste container whose ItemStack components select species, scan state
 * and genes (modern translation of the legacy {@code speciesId * 10 + variant} meta
 * space, pinned legacy {@code 3703e403}).
 *
 * <p>Player-visible names resolve to stable per-species translation keys; unresolved or
 * invalid species components fall back to a generic caste name, mirroring the legacy
 * "No Genetic Data" stack state where genes fall back to random outsider-plains values
 * at the usage sites (S3+ consumers).</p>
 */
public class BumbleBeeItem extends Item {
    private final int caste;

    public BumbleBeeItem(int caste, Properties properties) {
        super(properties);
        if (caste != BumbleMeta.DRONE && caste != BumbleMeta.PRINCESS
            && caste != BumbleMeta.QUEEN && caste != BumbleMeta.DEAD) {
            throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        }
        this.caste = caste;
    }

    public int caste() {
        return caste;
    }

    @Override
    public Component getName(ItemStack stack) {
        Integer speciesId = stack.get(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SPECIES.get());
        Boolean scanned = stack.get(org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SCANNED.get());
        if (speciesId != null && BumbleSpeciesCatalog.exists(speciesId)) {
            return Component.translatable(translationKey(speciesId, caste, scanned == Boolean.TRUE));
        }
        return Component.translatable(getDescriptionId());
    }

    /** Stable translation key for a species/caste/scan triple (catalog-validated id). */
    public static String translationKey(int speciesId, int caste, boolean scanned) {
        String path = BumbleSpeciesCatalog.byId(speciesId).orElseThrow().path()
            + "_" + casteTag(caste)
            + (scanned ? "_scanned" : "");
        return "item.gt6modern.bumble." + path;
    }

    private static String casteTag(int caste) {
        return switch (caste) {
            case BumbleMeta.DRONE -> "drone";
            case BumbleMeta.PRINCESS -> "princess";
            case BumbleMeta.QUEEN -> "queen";
            case BumbleMeta.DEAD -> "dead";
            default -> throw new IllegalArgumentException("Unknown bumble caste: " + caste);
        };
    }

    /**
     * Legacy {@code MultiItemBumbles.addAdditionalToolTips} (pinned 3703e403, L502-560):
     * the family flower requirement, the missing-gene notice, the tier, the scan gate and
     * the full gene readout (humidity/temperature, offspring/lifespan, efficiency/aggression,
     * day-night, weather and inside-outside activity).
     */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
        List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Integer speciesId = stack.get(
            org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SPECIES.get());
        if (speciesId == null || !BumbleSpeciesCatalog.exists(speciesId)) return;
        int meta = speciesId + caste;
        lines.add(Component.translatable("tooltip.gt6modern.bumble.requirement",
            Component.translatable(flowerKey(meta))));
        var geneData = stack.get(
            org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_GENES.get());
        if (geneData == null) {
            lines.add(Component.translatable("tooltip.gt6modern.bumble.no_data"));
            lines.add(Component.translatable("tooltip.gt6modern.bumble.no_data_random"));
            return;
        }
        lines.add(Component.translatable("tooltip.gt6modern.bumble.level",
            Integer.toString(BumbleMeta.tier(meta) + 1)));
        Boolean scanned = stack.get(
            org.gt6modern.neoforge.registration.Gt6DataComponents.BUMBLE_SCANNED.get());
        if (scanned != Boolean.TRUE) {
            lines.add(Component.translatable("tooltip.gt6modern.bumble.not_scanned"));
            return;
        }
        BumbleGenes genes = geneData.genes();
        lines.add(Component.translatable("tooltip.gt6modern.bumble.data.humidity_temp",
            Float.toString(genes.humidityMin()), Float.toString(genes.humidityMax()),
            Long.toString(genes.temperatureMin()), Long.toString(genes.temperatureMax())));
        lines.add(Component.translatable("tooltip.gt6modern.bumble.data.offspring_life",
            Integer.toString(genes.offspring()), Integer.toString(genes.lifespan())));
        lines.add(Component.translatable("tooltip.gt6modern.bumble.data.efficiency",
            percent(genes.workforce()), percent(genes.aggressiveness())));
        lines.add(Component.translatable(timeKey(genes.dayActive(), genes.nightActive())));
        lines.add(Component.translatable(weatherKey(genes.rainproof(), genes.stormproof())));
        lines.add(Component.translatable(insideKey(genes.insideActive(), genes.outsideActive())));
    }

    /** Legacy {@code MultiItemBumbles.getFlowerTooltip} (L351-367), clean-install texts. */
    static String flowerKey(int meta) {
        return switch (BumbleMeta.family(meta)) {
            case 1 -> "tooltip.gt6modern.bumble.flower.water";
            case 2 -> "tooltip.gt6modern.bumble.flower.magical";
            case 3, 200 -> "tooltip.gt6modern.bumble.flower.nether";
            case 4, 202 -> "tooltip.gt6modern.bumble.flower.end";
            case 5, 203 -> "tooltip.gt6modern.bumble.flower.stone";
            case 6 -> "tooltip.gt6modern.bumble.flower.cocoa";
            case 7, 201 -> "tooltip.gt6modern.bumble.flower.frozen";
            case 8 -> "tooltip.gt6modern.bumble.flower.shroom";
            case 9, 105 -> "tooltip.gt6modern.bumble.flower.desert";
            case 100 -> "tooltip.gt6modern.bumble.flower.clay";
            case 101 -> "tooltip.gt6modern.bumble.flower.rubber";
            case 103 -> "tooltip.gt6modern.bumble.flower.soul";
            default -> "tooltip.gt6modern.bumble.flower.default";
        };
    }

    private static String timeKey(boolean day, boolean night) {
        if (day && night) return "tooltip.gt6modern.bumble.time.both";
        if (day) return "tooltip.gt6modern.bumble.time.day";
        if (night) return "tooltip.gt6modern.bumble.time.night";
        return "tooltip.gt6modern.bumble.time.neither";
    }

    private static String weatherKey(boolean rainproof, boolean stormproof) {
        if (rainproof && stormproof) return "tooltip.gt6modern.bumble.weather.both";
        if (rainproof) return "tooltip.gt6modern.bumble.weather.rain";
        if (stormproof) return "tooltip.gt6modern.bumble.weather.storm";
        return "tooltip.gt6modern.bumble.weather.none";
    }

    private static String insideKey(boolean inside, boolean outside) {
        if (inside && outside) return "tooltip.gt6modern.bumble.inside.both";
        if (outside) return "tooltip.gt6modern.bumble.inside.outside";
        if (inside) return "tooltip.gt6modern.bumble.inside.inside";
        return "tooltip.gt6modern.bumble.inside.neither";
    }

    /** Legacy {@code LH.percent}: {@code number/100} plus a two-digit hundredth fraction. */
    static String percent(int value) {
        return (value / 100) + "." + String.format(java.util.Locale.ROOT, "%02d", value % 100);
    }
}
