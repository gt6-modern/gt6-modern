Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
Write-Output '=== full tests ==='
$out = & .\gradlew.bat :core:test :neoforge:test :localization-tools:test --console=plain 2>&1
foreach ($e in $out) {
    $s = [string]$e
    if ($s -match 'FAILED|BUILD SUCCESS|tests completed') {
        Write-Output ($s.Substring(0, [Math]::Min(150, $s.Length)))
    }
}
Write-Output '=== runData #1 ==='
& .\gradlew.bat :neoforge:runData --console=plain 2>&1 | ForEach-Object { $s=[string]$_; if ($s -match 'HashCache') { Write-Output $s } }
Write-Output '=== runData #2 ==='
& .\gradlew.bat :neoforge:runData --console=plain 2>&1 | ForEach-Object { $s=[string]$_; if ($s -match 'HashCache') { Write-Output $s } }
Write-Output '=== git add + commit ==='
git add -A
git commit -q -m "feat(p12-f03): batch-010 mixer hydration + salt-family registrations (t101)

- SaltFamilyMaterials: 7 salt compounds registered (sodium/potassium/silicon
  excluded as GeneratedBulkMaterials already covers them)
- Stone DUST_FORMS tag + generator generalized mixer/drying channels
- StarterMaterialTextureCatalog METALLIC fallback + zh_cn names
- HAND_WRITTEN_CORE_MATERIALS extended for reviewed batch-010 stacks
- batch-010-mixer-hydration.json: 16 generalized mixer rows (4 salt types
  x 4 water family members) per legacy Loader_Recipes_Chem.java L42-L45
- batch-009 sluice-juice Centrifuge row also regenerated (was in earlier
  working tree state)

Gates: full tests green; datagen double written:0."
git log --oneline -1
git push origin agent/agents-steam/p12-f03-chem 2>&1 | Select-Object -Last 2
