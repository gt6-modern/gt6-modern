Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
$out = & .\gradlew.bat :core:compileTestJava --console=plain 2>&1
$raw = [string]($out | Out-String)
$matchesFound = [regex]::Matches($raw, '[^\r\n]*\.java:\d+:[^\r\n]*')
foreach ($m in $matchesFound) {
    Write-Output ($m.Value.Substring(0, [Math]::Min(200, $m.Value.Length)))
}
