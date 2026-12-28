// SPDX-License-Identifier: AGPL-3.0-or-later
// D214: verifies the attestation writer embedded in qa/run-visual-qa.sh. A full
// families report (all twelve manifest families) must be attested entry-for-entry:
// every family bound to the representative and staged PNG the lane reports, with the
// PNG sha256, and no family withdrawn (the four families that were withdrawn under
// the earlier coordination ruling now have dedicated scenes in the capture loop).
//
// This does not run the visual lane; it exercises the writer heredoc with synthetic
// PNGs and checks the written JSON.
const fs = require('fs');
const os = require('os');
const path = require('path');
const crypto = require('crypto');
const { execFileSync } = require('child_process');

const sh = fs.readFileSync('qa/run-visual-qa.sh', 'utf8');

// The writer is a bash heredoc: node - "$att..." <<'JSATT' ... JSATT
const heredocStart = sh.indexOf("<<'JSATT'");
const heredocEnd = sh.indexOf('\nJSATT', heredocStart);
if (heredocStart < 0 || heredocEnd < 0) {
  console.error('could not locate the JSATT heredoc');
  process.exit(2);
}
const writer = sh.slice(sh.indexOf('\n', heredocStart) + 1, heredocEnd);

const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'vqa-attest-'));
const families = [
  'cross-plant', 'custom-element-cutout', 'liquid-fallback', 'low-tinted-table',
  'machine-oriented', 'multi-variant', 'multipart-connection', 'plain-cube',
  'rotatable-pillar', 'single-variant', 'top-bottom-side', 'translucent-elements',
];
const report = families
  .map(f => `${f}\trep_${f}\tt127h-family-${f}.png`)
  .join('\n') + '\n';
fs.writeFileSync(path.join(dir, 'families.txt'), report);
for (const f of families) {
  fs.writeFileSync(path.join(dir, `t127h-family-${f}.png`), `png-bytes-of-${f}`);
}

const attPath = path.join(dir, 'attestation.json');
const writerPath = path.join(dir, 'writer.js');
fs.writeFileSync(writerPath, writer);
execFileSync('node', [writerPath, attPath, path.join(dir, 'families.txt'), dir, 'deadbeef'], {
  stdio: 'pipe',
});

const att = JSON.parse(fs.readFileSync(attPath, 'utf8'));
const attested = Object.keys(att.families).sort();

console.log('input report families :', families.length);
console.log('attested              :', attested.length, '->', attested.join(', '));

let failures = 0;
const check = (label, cond) => {
  console.log(`  ${cond ? 'PASS' : 'FAIL'}  ${label}`);
  if (!cond) failures++;
};

check('all twelve families are attested', attested.length === 12 && families.every(f => att.families[f]));
check('no family remains withdrawn', Array.isArray(att.withdrawn) && att.withdrawn.length === 0);
for (const f of families) {
  const entry = att.families[f];
  const digest = crypto.createHash('sha256')
    .update(fs.readFileSync(path.join(dir, `t127h-family-${f}.png`)))
    .digest('hex');
  check(`${f}: status=passed, representative + screenshot bound, sha256 matches`,
    Boolean(entry) && entry.status === 'passed' &&
    entry.representative === `rep_${f}` &&
    entry.screenshot === `t127h-family-${f}.png` &&
    entry.sha256 === digest);
}
check('commit under test is recorded', att.commit === 'deadbeef');
check('the four reinstated families are present',
  ['cross-plant', 'custom-element-cutout', 'multipart-connection', 'plain-cube']
    .every(f => Boolean(att.families[f])));

console.log('');
if (failures) {
  console.log(`RESULT: ${failures} check(s) FAILED`);
  process.exit(1);
}
console.log('RESULT: the writer attests all twelve families (no withdrawal left)');
