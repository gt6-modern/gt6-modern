Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
Write-Output '=== runData #2 ==='
$out2 = & .\gradlew.bat :neoforge:runData --console=plain 2>&1
foreach ($e in $out2) {
    $s = [string]$e
    if ($s -match 'HashCache|BUILD') {
        Write-Output ($s.Substring(0, [Math]::Min(180, $s.Length)))
    }
}
Write-Output '=== tests ==='
$out = & .\gradlew.bat :core:test :neoforge:test :localization-tools:test --console=plain 2>&1
foreach ($e in $out) {
    $s = [string]$e
    if ($s -match 'FAILED|BUILD SUCCESS|tests completed') {
        Write-Output ($s.Substring(0, [Math]::Min(150, $s.Length)))
    }
}
Write-Output '=== commit ==='
git add -A
git commit -q -m "fix(H03): add bumble_hive lang key generation (datagen drift fix)

BumbleHiveAssetsProvider generated blockstates/models but the
block.gt6modern.bumble_hive translation key was written directly to
generated lang files instead of adding generation logic. Added the key
to StarterTranslations.addBumbleTranslations so runData preserves it."
git log --oneline -1
