// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

public final class CoinItemStateCodecs {
    private CoinItemStateCodecs() { }
    private static final Codec<List<Integer>> FACE = Codec.intRange(0, 65535).listOf().validate(rows ->
        rows.size() == 16 ? DataResult.success(rows) : DataResult.error(() -> "Coin face must have exactly sixteen rows"));
    public static final Codec<CoinItemState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.intRange(1, 1).fieldOf("version").forGetter(CoinItemState::schemaVersion),
        Gt6DataComponents.MATERIAL_ID_CODEC.xmap(MaterialId::parse, MaterialId::toString)
            .fieldOf("material").forGetter(CoinItemState::materialId),
        Codec.BOOL.fieldOf("unique").forGetter(CoinItemState::unique),
        FACE.fieldOf("front").forGetter(CoinItemState::frontRows),
        FACE.fieldOf("back").forGetter(CoinItemState::backRows)
    ).apply(instance, CoinItemState::new));
}
