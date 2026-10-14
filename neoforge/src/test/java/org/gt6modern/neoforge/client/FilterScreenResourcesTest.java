// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.HashMap;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.neoforge.data.StarterTranslations;
import javax.imageio.ImageIO;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import org.gt6modern.neoforge.machine.FilterMenu;
import org.junit.jupiter.api.Test;

class FilterScreenResourcesTest {
    @Test
    void pinnedNonLogoBackgroundsKeepExactBytesAndLowercasePaths() throws Exception {
        assertEquals("gt6modern:textures/gui/machines/filter.png", FilterScreen.GRID_TEXTURE.toString());
        assertEquals("gt6modern:textures/gui/machines/filter_prefix.png", FilterScreen.PREFIX_TEXTURE.toString());
        for (var entry : Map.of(
            "filter.png", "9bd3bb6903a2c8b3b86a53eb76ffdbb143ac402dc8c3647e11a58a9a0a1728d9",
            "filter_prefix.png", "71abb855f0ce8454131319377afd3c944ccf41f44e8651f506cd77b9f54c5203").entrySet()) {
            byte[] modern;
            try (var stream = getClass().getResourceAsStream(
                "/assets/gt6modern/textures/gui/machines/" + entry.getKey())) {
                assertNotNull(stream);
                modern = stream.readAllBytes();
            }
            assertEquals(entry.getValue(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(modern)));
            var image = ImageIO.read(new ByteArrayInputStream(modern));
            assertEquals(256, image.getWidth());
            assertEquals(256, image.getHeight());
            Path source = repositoryRoot().resolve("legacy-reference/src/main/resources/assets/gregtech/textures/gui/machines/")
                .resolve(entry.getKey().equals("filter.png") ? "Filter.png" : "FilterPrefix.png");
            if (Files.isRegularFile(source)) assertArrayEquals(Files.readAllBytes(source), modern);
        }
    }

    @Test
    void fluidDisplayUsesActualIdentityRatherThanTheBucketCarrier() {
        ItemStack display = marked("FLUID", "minecraft:lava", "");
        assertTrue(display.is(Items.BUCKET));
        var actual = FilterScreen.displayFluid(display).orElseThrow();
        assertSame(Fluids.LAVA, actual.getFluid());
        assertEquals(1000, actual.getAmount());
        assertEquals("gui.gt6modern.filter.rule.fluid", FilterScreen.ruleKey(display));
        assertTrue(FilterScreen.displayFluid(marked("FLUID", "invalid fluid ID", "")).isEmpty());
        assertTrue(FilterScreen.displayFluid(marked("FLUID", "test:unregistered_fluid", "")).isEmpty());
        assertTrue(FilterScreen.displayFluid(marked("EXACT", "minecraft:lava", "")).isEmpty());
    }

    @Test
    void modesAndPrefixAreReadOnlyPresentationMetadata() {
        for (String mode : new String[] {"EXACT", "RELAXED", "WILDCARD", "FLUID", "PREFIX"}) {
            ItemStack display = marked(mode, "minecraft:water", "plate");
            var before = display.copy();
            assertEquals("gui.gt6modern.filter.rule." + mode.toLowerCase(java.util.Locale.ROOT),
                FilterScreen.ruleKey(display));
            assertEquals("plate", FilterScreen.marker(display).getString("prefix"));
            FilterScreen.marker(display).putString("prefix", "forged");
            assertTrue(ItemStack.matches(before, display));
        }
        assertEquals("gui.gt6modern.filter.rule.empty", FilterScreen.ruleKey(ItemStack.EMPTY));
        assertEquals("gui.gt6modern.filter.rule.empty", FilterScreen.ruleKey(marked("UNKNOWN", "", "")));
    }

    @Test
    void everyValidPrefixUsesAnExistingParameterizedFormKeyWithoutLeakingSemanticIds() {
        Language previous = Language.getInstance();
        try {
            var forms = CompleteContentCatalog.loadDefault().activeForms();
            assertEquals(326, forms.size());
            for (String locale : new String[] {"en_us", "zh_cn"}) {
                Map<String, String> catalog = StarterTranslations.catalog(locale);
                Language.inject(new CatalogLanguage(catalog));
                for (var form : forms) {
                    assertTrue(catalog.containsKey("form.gt6modern." + form.path()), form.path());
                    String label = FilterScreen.prefixStatus(form.path()).getString();
                    assertFalse(label.contains("form.gt6modern."), form.path());
                    assertFalse(label.contains("gui.gt6modern."), form.path());
                    assertFalse(label.contains("%1$s"), form.path());
                    assertFalse(label.contains("%s"), form.path());
                    assertFalse(label.isBlank());
                }
                for (String invalid : new String[] {"", "unknown_prefix", "Plate", "../plate", "plate%1$s", "minecraft:plate"}) {
                    assertEquals(Component.translatable("gui.gt6modern.filter.prefix_unset").getString(),
                        FilterScreen.prefixStatus(invalid).getString());
                }
            }
        } finally { Language.inject(previous); }
    }

    @Test
    void theSamePrefixComponentFollowsLanguageAndResourcePackChangesWithoutChangingState() {
        Language previous = Language.getInstance();
        ItemStack display = marked("PREFIX", "", "plate_curved");
        ItemStack before = display.copy();
        Component plate = FilterScreen.prefixStatus(FilterScreen.marker(display).getString("prefix"));
        Component pipe = FilterScreen.prefixStatus("pipe_medium");
        try {
            Language.inject(new CatalogLanguage(StarterTranslations.catalog("en_us")));
            assertEquals("Selected prefix: Curved Any material Plate", plate.getString());
            assertEquals("Selected prefix: Medium Any material Pipe", pipe.getString());
            Language.inject(new CatalogLanguage(StarterTranslations.catalog("zh_cn")));
            assertEquals("已选前缀：任意材料·弯曲板", plate.getString());
            assertEquals("已选前缀：任意材料·中型管道", pipe.getString());
            Map<String, String> pack = new HashMap<>(StarterTranslations.catalog("en_us"));
            pack.put("gui.gt6modern.filter.prefix", "Prefix [%1$s]");
            pack.put("gui.gt6modern.filter.any_material", "All materials");
            pack.put("form.gt6modern.plate_curved", "Plate (%1$s), 100%%");
            pack.put("form.gt6modern.pipe_medium", "Material-independent pipes");
            Language.inject(new CatalogLanguage(pack));
            assertEquals("Prefix [Plate (All materials), 100%]", plate.getString());
            assertEquals("Prefix [Material-independent pipes]", pipe.getString());
            assertTrue(ItemStack.matches(before, display));
            assertEquals("plate_curved", FilterScreen.marker(display).getString("prefix"));
        } finally { Language.inject(previous); }
    }

    private static final class CatalogLanguage extends Language {
        private final Map<String, String> values;
        private CatalogLanguage(Map<String, String> values) { this.values = Map.copyOf(values); }
        @Override public String getOrDefault(String key, String fallback) { return values.getOrDefault(key, fallback); }
        @Override public boolean has(String key) { return values.containsKey(key); }
        @Override public boolean isDefaultRightToLeft() { return false; }
        @Override public FormattedCharSequence getVisualOrder(FormattedText text) {
            return FormattedCharSequence.forward(text.getString(), Style.EMPTY);
        }
    }

    private static ItemStack marked(String mode, String fluid, String prefix) {
        ItemStack display = new ItemStack(Items.BUCKET);
        CompoundTag marker = new CompoundTag();
        marker.putString("mode", mode);
        marker.putString("fluid", fluid);
        marker.putString("prefix", prefix);
        CompoundTag data = new CompoundTag();
        data.put(FilterMenu.DISPLAY_TAG, marker);
        display.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return display;
    }

    private static Path repositoryRoot() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.isRegularFile(path.resolve("settings.gradle"))) path = path.getParent();
        if (path == null) throw new IllegalStateException("Missing repository root");
        return path;
    }
}
