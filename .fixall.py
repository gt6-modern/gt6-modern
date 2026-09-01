import io, re

def union_rows(path):
    s = io.open(path, encoding="utf-8", newline="").read()
    res = ""
    n = 0
    while True:
        m = re.search(r"<<<<<<< HEAD\r?\n", s)
        if not m:
            break
        head = s[:m.start()]
        rest = s[m.end():]
        m2 = re.search(r"\r?\n=======\r?\n", rest)
        m3 = re.search(r"\r?\n>>>>>>> origin/main\r?\n", rest)
        assert m2 and m3 and m2.start() < m3.start(), path
        ours = rest[:m2.start()]
        theirs = rest[m2.end():m3.start()]
        if ours and not ours.endswith("\n"):
            ours += "\n"
        res += head + ours + theirs
        s = rest[m3.end():]
        n += 1
    res += s
    lines = res.split("\n")
    out = []
    for l in lines:
        while True:
            idx = l.find("| `", 1)
            if idx > 0:
                out.append(l[:idx]); l = l[idx:]
            else:
                out.append(l); break
    io.open(path, "w", encoding="utf-8", newline="").write("\n".join(out))
    return n, "\n".join(out).count("<<<<<<<")

for p in ["docs/LEGACY_MAPPING.md", "docs/PARITY_MATRIX.md"]:
    print(p, union_rows(p))

# test files: keep both comment sets with calibrated values (verify empirically after build)
p = "neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6BlocksTest.java"
s = io.open(p, encoding="utf-8", newline="").read()
old = ("<<<<<<< HEAD\n"
       "        // the alt-host total from 148 to 188; T127G-MC-TREE-GROWTH adds nine\n"
       "        // dedicated tree saplings on top.\n"
       "        assertEquals(3_294, Gt6Blocks.selfDroppingBlockIds().size());\n"
       "=======\n"
       "        // The 40 review-fix gravel/sand carriers are self-dropping, raising\n"
       "        // the alt-host total from 148 to 188.\n"
       "        // Warm Jasper contributes 18 self-dropping normal/small/alt-host blocks.\n"
       "        assertEquals(3_339, Gt6Blocks.selfDroppingBlockIds().size());\n"
       ">>>>>>> origin/main\n")
new = ("        // the alt-host total from 148 to 188; T127G-MC-TREE-GROWTH adds nine\n"
       "        // dedicated tree saplings on top (3_339 + 9).\n"
       "        assertEquals(3_348, Gt6Blocks.selfDroppingBlockIds().size());\n")
assert old in s, "blocks"
io.open(p, "w", encoding="utf-8", newline="").write(s.replace(old, new))
print("Gt6BlocksTest -> 3_348")

p = "neoforge/src/test/java/org/gt6modern/neoforge/data/GeneratedStarterResourcesTest.java"
s = io.open(p, encoding="utf-8", newline="").read()
m = re.search(r"<<<<<<< HEAD\r?\n(.*?)\r?\n=======\r?\n(.*?)\r?\n>>>>>>> origin/main\r?\n", s, re.S)
merged = ("        // T127G-MC-TREE-GROWTH adds nine dedicated bilingual sapling keys.\n"
          "        // T127G-MC-STONE-INDICATOR-ROCKS adds the material-backed marker key.\n"
          "        // T127G-MC-BEDROCK-FLOOR adds the generated-only large/small block keys.\n")
s = s[:m.start()] + merged + s[m.end():]
s = s.replace("int expected = 6_549 + org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS.size(); // D122 (W-END): +61",
              "int expected = 6_651 + org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS.size(); // +9 sapling keys on 6_642")
assert "<<<<<<<" not in s
io.open(p, "w", encoding="utf-8", newline="").write(s)
print("GeneratedStarterResources -> 6_651 base")

p = "neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java"
s = io.open(p, encoding="utf-8", newline="").read()
m = re.search(r"<<<<<<< HEAD\r?\n(.*?)\r?\n=======\r?\n(.*?)\r?\n>>>>>>> origin/main\r?\n", s, re.S)
s = s[:m.start()] + m.group(2) + s[m.end():]
assert "<<<<<<<" not in s
io.open(p, "w", encoding="utf-8", newline="").write(s)
print("ItemStateAudit -> main side kept (calibrate after build)")
