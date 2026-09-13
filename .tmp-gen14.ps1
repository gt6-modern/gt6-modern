Set-Location 'E:\src\gt6-modern\.wt\f02'
$env:GRADLE_USER_HOME = 'E:\src\gt6-modern\.gradle-ci-home'
$env:_JAVA_OPTIONS = '-Djava.io.tmpdir=E:\src\gt6-modern\.wt\f02\.tmp'
$out = & .\gradlew.bat :migration-tools:generateReviewedContent --console=plain 2>&1
foreach ($e in $out) {
    $s = [string]$e
    if ($s -match 'Generated|FAILED|BUILD|Exception|error') {
        Write-Output ($s.Substring(0, [Math]::Min(200, $s.Length)))
    }
}
