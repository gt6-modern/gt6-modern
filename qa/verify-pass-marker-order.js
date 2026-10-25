// Reverse verification for the pass-marker write point (task-8 finding 1).
//
// This does NOT run the visual lane. It extracts the real tail of
// qa/run-visual-qa.sh (from the attestation publish to the PASS banner) and
// executes it with stubs, to prove:
//   (a) when derive or --check fails, status=passed is NOT written;
//   (b) when both succeed, status=passed IS written, and as the last line.
//
// The snippet is taken from the shipped script so the check tracks the real code
// rather than a paraphrase of it.
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');

const script = fs.readFileSync('qa/run-visual-qa.sh', 'utf8').split('\n');

const startIdx = script.findIndex(l => l.includes('cp "$staged_dir/t127h-capture-attestation.json" "$attestation"'));
const endIdx = script.findIndex(l => l.includes("printf '[GT6 visual QA] PASS: %s\\n'"));
if (startIdx < 0 || endIdx < 0) {
  console.error('could not locate the tail block');
  process.exit(2);
}
// Trim leading blank lines so the snippet starts at the publish step.
const snippet = script.slice(startIdx, endIdx + 1);

function runCase(name, deriveExit, checkExit) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'vqa-reverse-'));
  const repo = path.join(dir, 'repo');
  fs.mkdirSync(repo, { recursive: true });
  const report = path.join(dir, 'report');
  fs.mkdirSync(report, { recursive: true });

  // Stub apply: write a fake derive-visual-families.js that honours the case.
  const stub = `if (process.argv.includes('--check')) process.exit(${checkExit}); else process.exit(${deriveExit});\n`;
  fs.writeFileSync(path.join(repo, 'derive.js'), stub);

  const preamble = `
set -u
fail() { printf '[GT6 visual QA] ERROR: %s\\n' "$*" >&2; exit 1; }
repository_root="${repo.replace(/\\/g, '/')}"
report_directory="${report.replace(/\\/g, '/')}"
publish_dir="${path.join(dir, 'publish').replace(/\\/g, '/')}"
attestation="$publish_dir/t127h-capture-attestation.json"
manifest_path="$publish_dir/visual-families-manifest.json"
staged_dir="$report_directory/publish-staging"
screenshot_directory="$report_directory/shots"
mkdir -p "$publish_dir" "$staged_dir" "$screenshot_directory"
printf '{}\\n' > "$staged_dir/t127h-capture-attestation.json"
# Point the real script's node invocations at the stub by shadowing the command path
derive_script="$repository_root/derive.js"
`;
  // Replace the shipped script path with the stub path so the cases differ only in exit codes.
  const patched = snippet
    .join('\n')
    .replace(/"\$repository_root\/qa\/derive-visual-families\.js"/g, '"$derive_script"')
    .replace(/node "\$repository_root\/qa\/derive-visual-families\.js" --check/g, 'node "$derive_script" --check');

  const full = preamble + patched + '\nexit 0\n';
  const scriptPath = path.join(dir, 'case.sh');
  fs.writeFileSync(scriptPath, full);

  let rc = 0;
  try {
    execFileSync('bash', [scriptPath], { stdio: 'pipe' });
  } catch (e) {
    rc = e.status;
  }

  const summaryPath = path.join(report, 'summary.txt');
  const summary = fs.existsSync(summaryPath) ? fs.readFileSync(summaryPath, 'utf8') : '';
  const wrotePass = summary.includes('status=passed');
  const lastLine = summary.trim().split('\n').pop();

  console.log(`${name.padEnd(28)} scriptRc=${rc}  status=passed written=${wrotePass}` +
    (wrotePass ? `  lastLine="${lastLine}"` : ''));

  fs.rmSync(dir, { recursive: true, force: true });
  return { rc, wrotePass, lastLine, summary };
}

let failures = 0;
const check = (label, cond) => {
  console.log(`  ${cond ? 'PASS' : 'FAIL'}  ${label}`);
  if (!cond) failures++;
};

console.log('reverse verification: pass marker must not survive a failing final gate\n');

const deriveFail = runCase('derive fails', 1, 0);
check('script exits non-zero', deriveFail.rc !== 0);
check('status=passed NOT written', !deriveFail.wrotePass);

const checkFail = runCase('--check fails', 0, 1);
check('script exits non-zero', checkFail.rc !== 0);
check('status=passed NOT written', !checkFail.wrotePass);

const ok = runCase('both succeed', 0, 0);
check('script exits zero', ok.rc === 0);
check('status=passed written', ok.wrotePass);
check('status=passed is the last line', ok.lastLine === 'status=passed');

console.log('');
if (failures) {
  console.log(`RESULT: ${failures} check(s) FAILED`);
  process.exit(1);
}
console.log('RESULT: all reverse-verification checks passed');
