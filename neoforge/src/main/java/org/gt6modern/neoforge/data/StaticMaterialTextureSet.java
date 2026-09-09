// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

/** All 41 pinned TextureSet.java item/block material shape families. */
public enum StaticMaterialTextureSet {
    BRICK("brick"),
    CUBE("cube"),
    CUBE_SHINY("cube_shiny"),
    DIAMOND("diamond"),
    DULL("dull"),
    EMERALD("emerald"),
    FIERY("fiery"),
    FINE("fine"),
    FLINT("flint"),
    FLUID("fluid"),
    FOOD("food"),
    GAS("gas"),
    GEM_HORIZONTAL("gem_horizontal"),
    GEM_VERTICAL("gem_vertical"),
    GLASS("glass"),
    HEX("hex"),
    LAPIS("lapis"),
    LEAF("leaf"),
    LIGNITE("lignite"),
    MAGNETIC("magnetic"),
    NETHERSTAR("netherstar"),
    NONE("none"),
    OPAL("opal"),
    PAPER("paper"),
    PLASMA("plasma"),
    POWDER("powder"),
    PRISMARINE("prismarine"),
    QUARTZ("quartz"),
    RAD("rad"),
    REDSTONE("redstone"),
    ROUGH("rough"),
    RUBBER("rubber"),
    RUBY("ruby"),
    SAND("sand"),
    SHARDS("shards"),
    SPACE("space"),
    STONE("stone"),
    WOOD("wood"),
    METALLIC("metallic"),
    COPPER("copper"),
    SHINY("shiny");

    private final String path;

    StaticMaterialTextureSet(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
