// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class B03ElectricTransformerReversalAssetsTest {
    @Test void exactDirectionFeedbackIsCanonicalAndPackagedInBothLocales() throws Exception {
        for(String locale:new String[]{StarterTranslations.EN_US,StarterTranslations.ZH_CN}) {
            var catalog=StarterTranslations.catalog(locale);
            try(var stream=getClass().getResourceAsStream("/assets/gt6modern/lang/"+locale+".json")) {
                assertNotNull(stream);
                var packed=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
                String[] suffixes={"normal","reversed"};
                String[] values=locale.equals(StarterTranslations.ZH_CN)?new String[]{"正向","反向"}:new String[]{"Normal","Reversed"};
                for(int i=0;i<suffixes.length;i++) {
                    String key="message.gt6modern.electric_transformer."+suffixes[i];
                    assertEquals(values[i],catalog.get(key));
                    assertEquals(values[i],packed.get(key).getAsString());
                }
            }
        }
    }
}
