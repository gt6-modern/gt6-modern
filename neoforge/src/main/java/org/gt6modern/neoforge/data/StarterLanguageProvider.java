// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import org.gt6modern.core.Gt6ModernCore;

/** Emits one complete starter language catalog through NeoForge datagen. */
public final class StarterLanguageProvider extends LanguageProvider {
    private final String locale;

    public StarterLanguageProvider(PackOutput output, String locale) {
        super(output, Gt6ModernCore.MOD_ID, locale);
        this.locale = locale;
    }

    @Override
    protected void addTranslations() {
        StarterTranslations.catalog(locale).forEach(this::add);
    }
}
