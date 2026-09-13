Set-Location 'E:\src\gt6-modern\.wt\f02'
git add -A
git commit -q -m "fix(p12-f03): correct neoforge count assertions for restored Na/K/Si (PR #235 blocker 1 cont.)

Na/K/Si elemental materials are NOT in GeneratedBulkMaterials (reviewer
verified). Restoring them to SaltFamilyMaterials increases the starter
registry to 255. The texture catalog profiles count is 211+44=255 and the
registration plan + tag resolver counts are 1535+77+8+40=1660."
git log --oneline -1
git push origin agent/agents-steam/p12-f03-chem 2>&1 | Select-Object -Last 2
