"""Extract the GT6 Loader_Loot addLoot(ChestGenHooks.<VANILLA>, ...) injection entries.

Produces tools/inject_extract.tsv: line|category|weight|min|max|raw_expr
Only vanilla ChestGenHooks categories (the GAP-7 injection half); the gt.* tables
were already ported in S3.
"""
import re

SRC = r"D:\AI\WorkBuddy\GT6\gt6-modern\legacy-reference\src\main\java\gregtech\loaders\c\Loader_Loot.java"

VANILLA = {
    'BONUS_CHEST', 'DUNGEON_CHEST', 'MINESHAFT_CORRIDOR', 'STRONGHOLD_LIBRARY',
    'STRONGHOLD_CROSSING', 'STRONGHOLD_CORRIDOR', 'PYRAMID_DESERT_CHEST',
    'PYRAMID_JUNGLE_CHEST', 'PYRAMID_JUNGLE_DISPENSER', 'VILLAGE_BLACKSMITH',
}

line_re = re.compile(
    r'^\s*addLoot\(ChestGenHooks\.([A-Z_]+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*(.+?)\)\s*;\s*$')

rows = []
for i, line in enumerate(open(SRC, encoding='utf-8', errors='replace'), 1):
    m = line_re.match(line)
    if not m:
        continue
    cat, w, lo, hi, expr = m.groups()
    if cat not in VANILLA:
        continue
    rows.append((i, cat, int(w), int(lo), int(hi), expr.strip()))

with open(r"D:\AI\WorkBuddy\GT6\wt\g08s1\tools\inject_extract.tsv", 'w', encoding='utf-8', newline='\n') as f:
    for r in rows:
        f.write('|'.join(str(x) for x in r) + '\n')

from collections import Counter
print(len(rows), 'entries')
print(Counter(r[1] for r in rows))
# expression shapes
shape = Counter()
for r in rows:
    e = r[5]
    if e.startswith('OP.'):
        shape['OP.' + e.split('.')[1]] += 1
    elif e.startswith('IL.'):
        shape['IL'] += 1
    elif 'COIN_MAP' in e:
        shape['COIN'] += 1
    elif e.startswith('ST.make(Blocks.'):
        shape['BLOCK'] += 1
    elif e.startswith('ST.make(Items.'):
        shape['ITEM'] += 1
    else:
        shape['OTHER:' + e[:40]] += 1
for k, v in shape.most_common():
    print(v, k)
