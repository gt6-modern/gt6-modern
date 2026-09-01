import io, re

p = "neoforge/src/test/java/org/gt6modern/neoforge/data/GeneratedStarterResourcesTest.java"
s = io.open(p, encoding="utf-8", newline="").read()
m = re.search(r"<<<<<<< HEAD\r?\n(.*?)\r?\n=======\r?\n(.*?)\r?\n>>>>>>> origin/main\r?\n", s, re.S)
assert m
merged = ("        // T127G-MC-TREE-GROWTH adds nine dedicated bilingual sapling keys.\n"
          "        // T127G-MC-STONE-INDICATOR-ROCKS adds the material-backed marker key.\n"
          "        // T127G-MC-BEDROCK-FLOOR adds the generated-only large/small block keys.\n")
s = s[:m.start()] + merged + s[m.end():]
s = re.sub(r"int expected = 6_\d+ \+ org\.gt6modern\.core\.worldgen\.NetherCrystalCatalog\.MATERIAL_IDS\.size\(\);[^\n]*",
           "int expected = 6_651 + org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS.size(); // +9 sapling keys on 6_642",
           s, count=1)
assert "<<<<<<<" not in s and "6_651" in s
io.open(p, "w", encoding="utf-8", newline="").write(s)
print("GeneratedStarterResources -> 6_651 base")

p = "neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java"
s = io.open(p, encoding="utf-8", newline="").read()
m = re.search(r"<<<<<<< HEAD\r?\n(.*?)\r?\n=======\r?\n(.*?)\r?\n>>>>>>> origin/main\r?\n", s, re.S)
s = s[:m.start()] + m.group(2) + s[m.end():]
assert "<<<<<<<" not in s
io.open(p, "w", encoding="utf-8", newline="").write(s)
print("ItemStateAudit -> main side kept")
