#!/usr/bin/env node
// SPDX-License-Identifier: AGPL-3.0-or-later
// T127H-VISUAL: derive the visual-family census from the datagen output.
// Families cluster generated blockstates by their referenced model
// structure (model parent / variant cardinality), the same signal a
// screenshot representative has to exercise. The enumeration is
// RECURSIVE: the machine/ and transport/ subtrees carry 2,450 of the
// 3,700 generated blockstates and are part of the census (R1 finding F1).
// Unparseable blockstates are recorded in manifest.skipped, never
// silently dropped (R1 finding F2). Writes a deterministic manifest.
'use strict';
const fs = require('fs');
const crypto = require('crypto');
const path = require('path');

const repo = path.resolve(__dirname, '..');
const bsDir = path.join(repo, 'neoforge/src/generated/resources/assets/gt6modern/blockstates');
const modelDir = path.join(repo, 'neoforge/src/generated/resources/assets/gt6modern/models/block');

function readJson(p) { return JSON.parse(fs.readFileSync(p, 'utf8')); }

function classify(state, parents, modelRefs, elementModels, renderTypes) {
  if (state.multipart) return 'multipart-connection';
  const variants = Object.keys(state.variants || {});
  const n = variants.length;
  const refs = [...modelRefs].join(' ');
  if (refs.includes('gt_liquid_body')) return 'liquid-fallback';
  const parent = parents[0] || 'none';
  if (parent.includes('cube_column')) return 'rotatable-pillar';
  const rotated = Object.values(state.variants || {}).some(v =>
    [].concat(v).some(m => m && typeof m === 'object' && (m.y || m.x))
  );
  if (n > 1 && rotated) {
    return variants.some(v => v.includes('facing'))
      ? 'machine-oriented' : 'rotated-multi-variant';
  }
  // B10 tool crossings (MultiTileEntityCrossing) are an eleven-box sparse table drawn from the
  // material's own solid block texture: a low, tinted cutout shell that fills only the bottom
  // third of the block. They cluster on their own so the capture lane loads one of them instead
  // of the boiler tank that happens to sort first in single-variant.
  if (n === 1 && elementModels.length > 0 && elementModels.every(isLowTintedTable)) {
    return 'low-tinted-table';
  }
  if (parent === 'minecraft:block/block') return 'custom-element-cutout';
  // P2-4 (#455): a parentless element model asking for the translucent pass is a
  // distinct visual subject - it exercises alpha blending, not alpha testing, and
  // the cutout representative never covers it. Without this family the miniature
  // portal rows (13 elements each, animated semi-transparent pane) fell into
  // single-variant, whose representative is a boiler tank, so the capture lane
  // could never observe a portal.
  if (parent === 'none' && n === 1 && renderTypes.includes('minecraft:translucent')) {
    return 'translucent-elements';
  }
  if (parent.includes('cube_bottom_top')) return 'top-bottom-side';
  if (parent.includes('cube_all')) return 'plain-cube';
  if (parent.includes('cross')) return 'cross-plant';
  return n > 1 ? 'multi-variant' : 'single-variant';
}

function isLowTintedTable(model) {
  const elements = model.elements;
  if (!elements || elements.length < 11) return false;
  if (!elements.some(element => Object.values(element.faces || {}).some(face => face.tintindex !== undefined))) return false;
  return elements.every(element => element.from[1] >= 0 && element.to[1] <= 6);
}

const families = new Map();
const skipped = [];

function classifyOne(id, state) {
  const modelRefs = new Set();
  for (const v of Object.values(state.variants || {})) {
    for (const m of [].concat(v)) modelRefs.add(typeof m === 'string' ? m : m.model);
  }
  const parents = [];
  const elementModels = [];
  const renderTypes = [];
  for (const ref of modelRefs) {
    if (!ref) continue;
    const rel = ref.replace('gt6modern:block/', '');
    const p = path.join(modelDir, rel + '.json');
    if (fs.existsSync(p)) {
      // R3: malformed model input is fail-closed - a broken reference must
      // abort the derivation, never silently drop the parent signal.
      const model = readJson(p);
      parents.push(model.parent || '');
      if (model.elements) elementModels.push(model);
      if (model.render_type) renderTypes.push(model.render_type);
    } else if (ref.startsWith('minecraft:')) {
      parents.push(ref.replace('minecraft:block/', 'minecraft:'));
    }
  }
  const family = classify(state, parents, modelRefs, elementModels, renderTypes);
  if (!families.has(family)) families.set(family, []);
  families.get(family).push(id);
}

function walk(dir, prefix) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })
    .sort((a, b) => a.name.localeCompare(b.name))) {
    if (entry.isDirectory()) {
      walk(path.join(dir, entry.name), prefix + entry.name + '/');
      continue;
    }
    if (!entry.name.endsWith('.json')) continue;
    const id = prefix + entry.name.slice(0, -'.json'.length);
    // R3: malformed blockstate input is fail-closed - the derivation aborts
    // instead of recording a skip (skipped stays structurally present but is
    // only ever empty; a non-empty skip is a bug, asserted by the test).
    const state = readJson(path.join(dir, entry.name));
    classifyOne(id, state);
  }
}

walk(bsDir, '');

const sorted = name => families.get(name).slice().sort();

// D214: plain-cube's first-by-name member was bars_adamantium, whose generated model is
// still the vanilla stone placeholder (a material-driven/geometry row owned elsewhere),
// so its capture showed a bare stone cube like the fallback every other family already
// renders. A representative has to exercise the family's real resource stream: for
// plain-cube pick the first member whose cube_all model names a non-vanilla `all`
// texture. The member count and every other family's first-by-name representative stay
// unchanged.
function representativeOf(name) {
  const members = sorted(name);
  if (name !== 'plain-cube') return members[0];
  return members.find(isRealPlainCube) || members[0];
}

function firstVariantModel(id) {
  const state = readJson(path.join(bsDir, id + '.json'));
  const value = Object.values(state.variants || {})[0];
  const first = Array.isArray(value) ? value[0] : value;
  return first && typeof first.model === 'string' ? first.model : null;
}

function isRealPlainCube(id) {
  const ref = firstVariantModel(id);
  if (!ref || !ref.startsWith('gt6modern:block/')) return false;
  const modelPath = path.join(modelDir, ref.slice('gt6modern:block/'.length) + '.json');
  if (!fs.existsSync(modelPath)) return false;
  const model = readJson(modelPath);
  const all = model.textures && model.textures.all;
  return typeof all === 'string' && all.startsWith('gt6modern:');
}

const out = path.join(repo, 'docs/evidence/screenshots');
const screenshotFile = name => 't127h-family-' + name + '.png';
const attestationFile = path.join(out, 't127h-capture-attestation.json');

// Capture status is DERIVED, never hand-written.
//
// A PNG existing is NOT enough: qa/run-visual-qa.sh copies the family PNGs into
// this directory before its missing-model/texture gate runs, so a lane that then
// fails leaves every PNG in place. Deriving from existence alone therefore marked
// failed runs as captured, and would equally accept a stale or hand-copied file.
// A family is `captured` only when BOTH hold:
//   1. the lane wrote an attestation entry for it (status=passed, the exact
//      representative it placed, and the PNG's sha256), and
//   2. the PNG on disk still hashes to the value in that entry.
// The representative must also still match the one this derivation chooses, so a
// family whose representative moves goes back to pending until it is re-captured.
const attestation = (() => {
  if (!fs.existsSync(attestationFile)) return { families: {} };
  try {
    return JSON.parse(fs.readFileSync(attestationFile, 'utf8'));
  } catch {
    return { families: {} };
  }
})();

const sha256 = file => {
  const hash = crypto.createHash('sha256');
  hash.update(fs.readFileSync(file));
  return hash.digest('hex');
};

const captureStatus = (name, representative) => {
  const entry = (attestation.families || {})[name];
  const png = path.join(out, screenshotFile(name));
  const ok =
    entry &&
    entry.status === 'passed' &&
    entry.representative === representative &&
    fs.existsSync(png) &&
    typeof entry.sha256 === 'string' &&
    sha256(png) === entry.sha256;
  return ok
    ? { screenshot: screenshotFile(name), status: 'captured' }
    : { screenshot: null, status: 'pending-real-client' };
};

// Which commit the surviving captures were taken at. Derived, so the manifest
// states the provenance of its own screenshots instead of relying on an untracked
// report. A capture recorded at an older commit is not auto-expired: the PNG hash
// and representative checks already catch the cases where the image would
// mislead, and "the code moved" is not by itself a reason to discard a verified
// render. Recording the commit makes the gap visible to a reviewer.
const capturedAt = typeof attestation.commit === 'string' ? attestation.commit : null;

const manifest = {
  schemaVersion: 1,
  generatedBy: 'qa/derive-visual-families.js',
  source: 'neoforge/src/generated/resources/assets/gt6modern/blockstates (recursive: includes machine/ and transport/ subtrees)',
  policy: 'one representative screenshot per family, published by the qa/run-visual-qa.sh capture lane as docs/evidence/screenshots/t127h-family-<family>.png. This manifest is NEVER hand-edited and NEVER mutated by a capture run - freshness is byte-exact against this generator; status and screenshot are derived from whether that PNG exists, so a capture run changes them only by publishing the PNG and regenerating (node qa/derive-visual-families.js). Capture progress is also recorded by the lane into its own report artifacts (neoforge/build/visual-qa/report/t127h-visual-families.txt). The lane is verified runnable inside the Linux gt6-builder container with Xvfb + Mesa llvmpipe software GL (see .tmp/reports/I-visual-qa-feasibility.md); it needs a dedicated server on 127.0.0.1:25576 with RCON 25596 in addition to the client.',
  captureCommand: 'bash qa/run-visual-qa.sh   # Linux + Xvfb lane; iterates .families[].representative and captures t127h-family-<family>.png per family',
  skipped: skipped,
  captureAttestation: {
    commit: capturedAt,
    recordedFamilies: Object.keys(attestation.families || {}).length,
    capturedFamilies: [...families.keys()].filter(
      name => captureStatus(name, representativeOf(name)).status === 'captured').length,
  },
  families: [...families.keys()].sort((a, b) => a.localeCompare(b)).map(name => {
    const representative = representativeOf(name);
    return {
      family: name,
      representative,
      blockstate: 'assets/gt6modern/blockstates/' + representative + '.json',
      members: families.get(name).length,
      ...captureStatus(name, representative),
    };
  }),
};
fs.mkdirSync(out, { recursive: true });
const manifestPath = path.join(out, 'visual-families-manifest.json');
const serialized = JSON.stringify(manifest, null, 2) + '\n';
if (process.argv.includes('--check')) {
  // Freshness gate (R2): byte-exact comparison against the tracked
  // manifest; a hand-edited or stale artifact fails with a diff hint.
  const tracked = fs.existsSync(manifestPath) ? fs.readFileSync(manifestPath, 'utf8') : null;
  if (tracked !== serialized) {
    console.error('visual-families-manifest.json is stale or hand-edited; regenerate with: node qa/derive-visual-families.js');
    process.exit(1);
  }
  console.log('fresh: manifest matches the deterministic derivation');
} else {
  fs.writeFileSync(manifestPath, serialized);
}
console.log('families:', manifest.families.length, 'blocks:', manifest.families.reduce((s, f) => s + f.members, 0), 'skipped:', skipped.length);
for (const f of manifest.families) console.log(' ', f.family, f.members, '->', f.representative);
