// Verifies that withdrawing the three families is enforced by the generating code,
// not only by the edited JSON: run the real attestation writer out of
// qa/run-visual-qa.sh with a families report that names all ten, and confirm the three
// withdrawn families do not come back (a re-run of the lane must not restore the claim).
//
// This does not run the visual lane; it exercises the writer's NOT_ATTESTABLE filter.
const fs = require('fs');
const os = require('os');
const path = require('path');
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
  'cross-plant', 'custom-element-cutout', 'liquid-fallback', 'machine-oriented',
  'multi-variant', 'multipart-connection', 'plain-cube', 'rotatable-pillar',
  'single-variant', 'top-bottom-side',
];
// One representative + one PNG per family, so the writer's hash step has real files.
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
const WITHDRAWN = ['cross-plant', 'custom-element-cutout', 'plain-cube'];

console.log('input report families :', families.length);
console.log('attested              :', attested.length, '->', attested.join(', '));

let failures = 0;
const check = (label, cond) => {
  console.log(`  ${cond ? 'PASS' : 'FAIL'}  ${label}`);
  if (!cond) failures++;
};

for (const f of WITHDRAWN) {
  check(`${f} is NOT attested by the writer`, !att.families[f]);
}
check('multipart-connection still not attested', !att.families['multipart-connection']);
check('the six legitimate families ARE attested', attested.length === 6);
for (const f of ['liquid-fallback', 'machine-oriented', 'multi-variant',
  'rotatable-pillar', 'single-variant', 'top-bottom-side']) {
  check(`${f} still attested`, Boolean(att.families[f]));
}
check('every attested entry carries status=passed',
  attested.every(k => att.families[k].status === 'passed'));

console.log('');
if (failures) {
  console.log(`RESULT: ${failures} check(s) FAILED`);
  process.exit(1);
}
console.log('RESULT: withdrawal is enforced by the writer (a lane re-run cannot restore it)');
