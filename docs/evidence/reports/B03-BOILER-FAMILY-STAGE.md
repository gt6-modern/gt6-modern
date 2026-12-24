# B03 boiler family integration stage

Status: draft, B03 ACTIVE. Scope [#594](https://github.com/gt6-modern/gt6-modern/pull/594)
and [#873](https://github.com/gt6-modern/gt6-modern/pull/873). No claim of whole
package, whole dedicated suite, MP01, or upstream material closure.

## Source and ownership

The pinned [loader rows 551–579](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L551-L579)
define ordinary 1200–1212 and strong 1250–1262, five double or dense plates,
wrench, hard hammer. The source registration families and material aliases
are retained with the existing recipe provider. This is not a new machine
registry or a claim over B02's generated resources.

Ordinary rates are 32, 40, 48, 32, 64, 192, 224, 256, 256, 224, 48, 56,
512 SU/t by ascending ID; strong rates are four times ordinary. The existing
Bronze 1202 core/snapshot entry point stays compatible. Each variant has its
own capacity, conversion limit, pressure/cooling and identity-bound NBT.
New host state only migrates a validated empty legacy generic energy record;
malformed or paid old energy remains quarantined rather than being reclassified
as heat. The existing Bronze kind/schema and status text stay unchanged.

## Evidence as of candidate preparation

- [Pre-change dedicated baseline](https://github.com/gt6-modern/gt6-modern/pull/873#issuecomment-8016920776):
  main `acb92f52555511b781b68f741c81b6e419c61c4d`, tree
  `ed9b20df7855dd1393a9a239b9c2de2003387a62`. A legal survival workbench
  paid Steel Wiremill 20152; none of the 26 exact boiler patterns previewed
  or consumed ingredients. The native diagnostic failed on precisely those
  IDs; driver and server saved and exited normally.
- [First integrated focused run](https://github.com/gt6-modern/gt6-modern/pull/873#issuecomment-8017108122):
  179 core cases passed and full NeoForge source/test compilation succeeded.
  166 of 218 targeted NeoForge tests passed. The first run had a generated
  file absent before official datagen, 26 frozen-registry fixture failures,
  and 25 malformed generic-fixture failures; the fixture now references
  registered blocks and guarantees the wrong energy family differs. Its
  rerun must establish the corrected result, rather than treating those
  assertions as passed.
- [Official datagen](https://github.com/gt6-modern/gt6-modern/pull/873#issuecomment-8017264328):
  two runs exited 0; 26 new named B03 JSONs and exactly the authorized
  locale/coverage changes; no B02 generated changes. Second run wrote zero
  files, identical 26 recipe hashes and Git status. Existing recipe counts
  retain 87 B02 outputs while the aggregate increases from 104 to 130.

- The corrected NeoForge retest ran 260 assertions-level JUnit cases: 259
  passed, including all 181 boiler host cases, all 66 existing survival-steam
  cases, HOT and burning-box regressions. The only failure was the historical
  aggregate provider expectation 74 vs actual 130; the old fixture is now
  aligned to the current independently registered total 104 + 26 without
  weakening the per-file byte comparisons, exact B02 subset, or second-run
  checks. Final provider rerun passed all three cases. Pinned source test confirmed all
  26 loader rows, but its group search selected the earlier declaration
  instead of the later registration line. The assertion now selects the
  explicit registration call and retains both exact membership lists.
  The actual pinned-source retest exited 0, two tests passed; the checked-out legacy revision was the pinned commit above.

## Full JVM regression and required derivative build gate

- [Full core/migration/localization regression](https://github.com/gt6-modern/gt6-modern/pull/876#issuecomment-8018026397)
  passed 2,938 + 432 + 3 = 3,373 cases. Four distinct actual Gradle NeoForge
  partitions passed all 3,029 cases over 586 unique XML suites (no duplicates,
  removed prior classes, failures, errors or skips), for
  [6,402 Java tests](https://github.com/gt6-modern/gt6-modern/pull/876#issuecomment-8019199253)
  on the code tree before the documentation sync.
- The [first complete build attempt](https://github.com/gt6-modern/gt6-modern/pull/876#issuecomment-8019371154)
  reached `verifyReviewedContent` and exposed the derived localization
  manifest as stale. A read-only real generator probe compared 1,090 files,
  finding exactly three differences: community reconciliation and localization
  QA canonical keys +1 (16055 to 16056), and the reviewed manifest payload
  digest. Scope [#878](https://github.com/gt6-modern/gt6-modern/pull/878) was
  separately approved & merged; official generation twice exited 0 and
  produced identical byte hashes for just those three files matching the probe.
  Actual `:migration-tools:verifyReviewedContent` and the two direct manifest
  test classes (8/8 tests) then passed, exit 0. The complete build rerun and
  native acceptance are distinct; the first build is not claimed as passing.

## Acceptance still required

- Run the full required regression and build validation. Corrected targeted tests and pinned migration-source tests passed in the staged runs recorded above.
- Native survival menu: obtain all 26 items with exact five-plate and tool
  payment, no repeated result. Supplied plates, tools, fuel and water are
  inputs, not proof of their upstream acquisition.
- Actual placed ordinary and strong lead units: natural coal/heat/water/
  turbine transfer, state and cover preservation through same-server NBT
  reconstruction, continued consumption; restored full-pressure hazard
  fixtures separately. NBT reconstruction is not proof of cross-process
  cold restart, and seeded pressure is not naturally earned pressure.
- Complete exact latest-head review, required CI and record the actual native
  and regression outcomes before merge. Dynamic art, alternate tooling,
  full material acquisition and whole B03 signoff remain out of scope.
