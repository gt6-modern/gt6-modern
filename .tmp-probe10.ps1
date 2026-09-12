Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
$probe = @'
// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TempSizeProbeTest {
    @Test
    void probe() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        System.out.println("SIZE>> " + registry.size());
        StringBuilder sb = new StringBuilder();
        for (String name : new String[] {"sodium", "potassium", "silicon",
            "manganese_dioxide", "lithium_hydroxide", "magnesium_chloride",
            "bischofite", "calcium_sulfate", "sodium_sulfate", "sodium_carbonate"}) {
            sb.append(name).append(": ").append(registry.get(MaterialId.gt6Modern(name)).isPresent()).append("; ");
        }
        System.out.println("PROBE>> " + sb);
        assertTrue(true);
    }
}
'@
Set-Content -Path 'core\src\test\java\org\gt6modern\core\material\TempSizeProbeTest.java' -Value $probe -Encoding UTF8
$out = & .\gradlew.bat :core:test "--tests" "org.gt6modern.core.material.TempSizeProbeTest" --console=plain 2>&1 | Out-Null
$x = [xml]([System.IO.File]::ReadAllText((Get-ChildItem core\build\test-results\test -Filter '*TempSizeProbe*' | Select-Object -First 1).FullName))
$x.testsuite.'system-out'.InnerText
