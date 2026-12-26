// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class B03ElectricMotorReversalAssetsTest {
    @Test void actualMotorDirectionKeysResolveInCanonicalAndPackagedLocales() throws Exception {
        for(String locale:new String[]{StarterTranslations.EN_US,StarterTranslations.ZH_CN}){
            var catalog=StarterTranslations.catalog(locale);
            try(var stream=getClass().getResourceAsStream("/assets/gt6modern/lang/"+locale+".json")){
                assertNotNull(stream);
                var packaged=JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
                String[] directions={"clockwise","counterclockwise"};
                String[] text=locale.equals(StarterTranslations.ZH_CN)?new String[]{"顺时针","逆时针"}:new String[]{"Clockwise","Counterclockwise"};
                for(int i=0;i<directions.length;i++){
                    String key="message.gt6modern.electric_motor."+directions[i];
                    assertEquals(text[i],catalog.get(key));assertEquals(text[i],packaged.get(key).getAsString());
                    assertEquals(text[i],packaged.get("message.gt6modern.steam_turbine."+directions[i]).getAsString());
                }
            }
        }
    }
}
