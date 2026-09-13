Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
Write-Output '=== tests ==='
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
