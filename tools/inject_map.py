"""Map the extracted vanilla-category addLoot expressions (inject_extract.tsv)
to modern LootRefs. Output: tools/inject_mapped.tsv line|category|weight|min|max|kind|ref
kind: FORM (material+form), MODERN (standalone item), VANILLA (vanilla item),
      COIN (legacy MTE coin, deferred to S8), UNAVAILABLE.
"""
import json, re, base64

BASE = r"D:\AI\WorkBuddy\GT6\wt\g08s1"

def d(s):
    if s == '-': return '-'
    try: return base64.urlsafe_b64decode(s + '=' * (-len(s) % 4)).decode('utf-8')
    except Exception: return s

# material set from catalog VARIANTS rows
materials = set()
with open(BASE + r"\core\src\main\resources\org\gt6modern\core\content\generated\form-item-block-catalog.tsv", encoding='utf-8') as f:
    f.readline()
    for line in f:
        r = [d(c) for c in line.rstrip('\n').split('\t')]
        if r[0] == 'VARIANTS' and r[1].startswith('gt6modern:'):
            materials.add(r[1].split(':', 1)[1])

il = json.load(open(BASE + r"\tools\il_mapping.json", encoding='utf-8'))

def snake(name):
    # CamelCase -> snake_case with common legacy-run handling
    s = re.sub(r'(?<=[a-z0-9])([A-Z])', r'_\1', name)
    s = re.sub(r'([A-Z]+)([A-Z][a-z])', r'\1_\2', s)
    return s.lower()

FORM_MAP = {
    'ingot': 'ingot', 'plate': 'plate', 'stick': 'stick', 'gemFlawless': 'gem_flawless',
    'toolHeadArrow': 'tool_head_arrow', 'toolHeadShovel': 'tool_head_shovel',
    'toolHeadPickaxe': 'tool_head_pickaxe', 'toolHeadRawPickaxe': 'tool_head_raw_pickaxe',
    'toolHeadSword': 'tool_head_sword', 'toolHeadAxeDouble': 'tool_head_axe_double',
    'gearGtSmall': 'gear_gt_small', 'crateGtDust': 'crate_gt_dust',
    'crateGtIngot': 'crate_gt_ingot', 'crateGtPlate': 'crate_gt_plate',
    'arrowGtWood': 'arrow_gt_wood',
}

# material aliases (legacy MT name -> modern catalog id)
MAT_ALIAS = {}

op_mat = re.compile(r'OP\.([A-Za-z]+)\.mat\(MT\.([A-Za-z_0-9]+)')
coin_mat = re.compile(r'COIN_MAP\.get\(MT\.([A-Za-z_0-9]+)')
il_field = re.compile(r'IL\.([A-Za-z_0-9]+)\.')
block_ref = re.compile(r'ST\.make\(Blocks\.([a-z_]+)')
item_ref = re.compile(r'ST\.make\(Items\.([a-z_]+)')

rows = []
for line in open(BASE + r"\tools\inject_extract.tsv", encoding='utf-8'):
    ln, cat, w, lo, hi, expr = line.rstrip('\n').split('|')
    ln, w, lo, hi = int(ln), int(w), int(lo), int(hi)
    m = op_mat.search(expr)
    if m:
        form = FORM_MAP.get(m.group(1))
        mat = snake(m.group(2))
        if mat in MAT_ALIAS:
            mat = MAT_ALIAS[mat]
        ok = form is not None and mat in materials
        rows.append((ln, cat, w, lo, hi, 'FORM' if ok else 'FORM_MISS', f'{mat or "?"}/{form or m.group(1)}', expr))
        continue
    m = coin_mat.search(expr)
    if m:
        mat = snake(m.group(1))
        rows.append((ln, cat, w, lo, hi, 'COIN', mat, expr))
        continue
    m = il_field.search(expr)
    if m:
        field = m.group(1)
        info = il.get(field)
        if info:
            rows.append((ln, cat, w, lo, hi, 'MODERN', info['cls'] + ':' + str(info['meta']), expr))
        else:
            rows.append((ln, cat, w, lo, hi, 'IL_MISS', field, expr))
        continue
    m = block_ref.search(expr)
    if m:
        rows.append((ln, cat, w, lo, hi, 'VANILLA', m.group(1), expr))
        continue
    m = item_ref.search(expr)
    if m:
        rows.append((ln, cat, w, lo, hi, 'VANILLA', m.group(1), expr))
        continue
    rows.append((ln, cat, w, lo, hi, 'OTHER', '-', expr))

with open(BASE + r"\tools\inject_mapped.tsv", 'w', encoding='utf-8', newline='\n') as f:
    for r in rows:
        f.write('|'.join(str(x) for x in r) + '\n')

from collections import Counter
print(Counter(r[5] for r in rows))
for r in rows:
    if r[5] in ('FORM_MISS', 'IL_MISS', 'OTHER'):
        print(r[5], r[0], r[6], '::', r[7][:70])
for r in rows:
    if r[5] == 'COIN':
        print('COIN', r[0], r[6])
