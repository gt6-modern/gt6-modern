#!/usr/bin/env node
// SPDX-License-Identifier: AGPL-3.0-or-later
// T127H-VISUAL: derive the visual-family census from the datagen output.
// Families cluster generated blockstates by their referenced model
// structure (model parent / variant cardinality), the same signal a
// screenshot representative has to exercise. Writes a deterministic
// manifest JSON (families, representative ids, member counts, structure).
'use strict';
const fs = require('fs');
const path = require('path');

const repo = path.resolve(__dirname, '..');
const bsDir = path.join(repo, 'neoforge/src/generated/resources/assets/gt6modern/blockstates');
const modelDir = path.join(repo, 'neoforge/src/generated/resources/assets/gt6modern/models/block');

function readJson(p) { return JSON.parse(fs.readFileSync(p, 'utf8')); }

// family rule: (variantCount, modelParent) -> family name
function classify(state, parents, modelRefs) {
  if (state.multipart) return 'multipart-connection';
  const variants = Object.keys(state.variants || {});
  const n = variants.length;
  const refs = [...modelRefs].join(' ');
  if (refs.includes('gt_liquid_body')) return 'liquid-fallback';
  const parent = parents[0] || 'none';
  if (parent.includes('cube_column')) return n > 1 ? 'rotatable-pillar' : 'pillar-log';
  const rotated = Object.values(state.variants || {}).some(v =>
    [].concat(v).some(m => m && typeof m === 'object' && (m.y || m.x))
  );
  if (n > 1 && rotated) {
    return variants.some(v => v.includes('facing'))
      ? 'machine-oriented' : 'rotated-multi-variant';
  }
  if (parent === 'minecraft:block/block') return 'custom-element-cutout';
  if (parent.includes('cube_bottom_top')) return 'top-bottom-side';
  if (parent.includes('cube_all')) return 'plain-cube';
  if (parent.includes('cross')) return 'cross-plant';
  return n > 1 ? 'multi-variant' : 'single-variant';
}

const families = new Map();
for (const file of fs.readdirSync(bsDir).sort()) {
  const id = file.replace(/\.json$/, '');
  let state;
  try { state = readJson(path.join(bsDir, file)); } catch { continue; }
  const modelRefs = new Set();
  for (const v of Object.values(state.variants || {})) {
    for (const m of [].concat(v)) modelRefs.add(typeof m === 'string' ? m : m.model);
  }
  const parents = [];
  for (const ref of modelRefs) {
    if (!ref) continue;
    const rel = ref.replace('gt6modern:block/', '');
    const p = path.join(modelDir, rel + '.json');
    if (fs.existsSync(p)) {
      try { parents.push(readJson(p).parent || ''); } catch { /* ignore */ }
    } else if (ref.startsWith('minecraft:')) {
      parents.push(ref.replace('minecraft:block/', 'minecraft:'));
    }
  }
  const family = classify(state, parents, modelRefs);
  if (!families.has(family)) families.set(family, []);
  families.get(family).push(id);
}

// representative = alphabetically first id of the largest natural family
// ordering keeps the manifest deterministic.
const manifest = {
  schemaVersion: 1,
  generatedBy: 'qa/derive-visual-families.js',
  source: 'neoforge/src/generated/resources/assets/gt6modern/blockstates',
  policy: 'one representative screenshot per family; entries stay pending-real-client until a real client capture (this Windows host cannot run the Xvfb visual QA lane; Docker unusable per t4 findings). To capture: on a Linux host run qa/run-visual-qa.sh, place per-family captures under docs/reports/screenshots/<family>.png, then fill screenshot+status in this manifest.',
  captureCommand: 'bash qa/run-visual-qa.sh   # Linux + Xvfb lane; representative block ids per family are listed in .families[].representative',
  families: [...families.entries()].sort((a, b) => a[0].localeCompare(b[0])).map(([name, members]) => ({
    family: name,
    representative: members.slice().sort()[0],
    members: members.length,
    screenshot: null,
    status: 'pending-real-client',
  })),
};
const out = path.join(repo, 'docs/reports/screenshots');
fs.mkdirSync(out, { recursive: true });
fs.writeFileSync(path.join(out, 'visual-families-manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
console.log('families:', manifest.families.length, 'blocks:', manifest.families.reduce((s, f) => s + f.members, 0));
for (const f of manifest.families) console.log(' ', f.family, f.members, '->', f.representative);
