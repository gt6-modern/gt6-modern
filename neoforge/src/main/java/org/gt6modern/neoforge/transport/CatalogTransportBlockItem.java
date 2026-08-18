// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.neoforge.item.MaterialFormItem;

/** One stable registry item for one expanded legacy transport definition. */
public final class CatalogTransportBlockItem extends BlockItem {
    private final TransportCatalogEntry definition;

    public CatalogTransportBlockItem(CatalogTransportBlock block, Properties properties) {
        super(block, properties);
        definition = Objects.requireNonNull(block.definition(), "definition");
    }

    public TransportCatalogEntry definition() { return definition; }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(
            "transport.gt6modern." + definition.kind().name().toLowerCase(java.util.Locale.ROOT),
            Component.translatable(MaterialFormItem.materialTranslationKey(definition.materialId())),
            definition.variant()
        );
    }
}
