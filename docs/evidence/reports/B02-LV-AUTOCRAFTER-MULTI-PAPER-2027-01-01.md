# B02 LV20341 genuine-paper bounded multi-ingredient product — 2027-01-01

Status: **bounded product acceptance PASS; B02 remains ACTIVE**. Functional batch [#1272](https://github.com/gt6-modern/gt6-modern/pull/1272) on long-lived `agent/dot/b02-basic-industrial`. Source scope: [RecipeMapAutocrafting L66–130](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/recipes/maps/RecipeMapAutocrafting.java#L66-L130). Reviewed scope #1271 is carried into this batch.

## Empirical source and product boundaries

Historical [#1269 RED](https://github.com/gt6-modern/gt6-modern/pull/1269#issuecomment-8276048320): genuine used paper retained; insufficient ingredient controls and single-input positive passed. With complete repeated plank and distinct cobblestone/stick inputs and 16,384 EU, both target recipes failed to craft; input, paper and energy retained. Two saved red, one lime, driver/queue10 and server0. Original raw archive SHA256 `ed6ea9ec0d45c9721b5766011d2a03dbb3d628edbdf926ad76dc78c4224953d0`.

The resolver now groups the exact typed native identity of the 1–3 occupied count-one paper cells into required quantities, allocates each group to actual compatible physical input slots 0–8, excludes unrelated and ambiguous identities, and uses a live standard native shaped/shapeless recipe with no nonempty remainders. Static-map priority, batch1, exact shared allocation and genuine paper lifecycle are preserved. No global dynamic recipe registration.

Actual dedicated product [#8276779540](https://github.com/gt6-modern/gt6-modern/pull/1272#issuecomment-8276779540), head `a4e32692118361051a2485e4c5e50f015698579b`, tree `9039308fef2aef9462240e42c9dfe75b3850c500`:

| Genuine paper template | Actual source input paid | Actual output | Actual energy consumed |
| --- | --- | --- | --- |
| Single ingredient | 1 oak log | 2 planks | 16,384 EU |
| Repeated ingredient | 2 planks | 4 sticks | 16,384 EU |
| Distinct + repeated | 1 cobble + 2 sticks | 1 shovel | 16,384 EU |

All three cases saved unique lime markers, actual 512 × 32 EU packets, 1,024 natural ticks, exact physical material debit, retained genuine blueprint 7011, no duplicated output. Incomplete repeat/distinct input controls retained all 16,384 EU without debit/output. Driver/server/queue exit0. Focused 43 tests / 8 XML all zero failures, errors, skips. Raw GREEN archive SHA256 `7df062743dc5cd555b4595f9dc9894f2618181a40e5de7892889447582f72529`.

## Current integration verification

Each receipt names its own executable tree. These are not claims that every full test was rerun after each base-only change.

| Actual tree | Validation | Raw evidence SHA256 |
| --- | --- | --- |
| `94f4f054ee60047b7e8253cb65d4bf0f859e7bac` | Fresh 7 groups: 3515 + 1599 + 618 + 129 + 619 + 140 + 211 = 6,831 tests / 1,358 XML; zero F/E/S; forced reviewed verifier, build 46 tasks, both JAR CRC passed | `3f182efde7465c1bf46253eb79433ef8a0449f129f67cdfcde40e4975b03806d` |
| `e07f819e8533330062467ed7de7eb99a017235f9` | actual #1235 main delta 34 paths; official runData twice identical all 51,033 files, no tracked change; forced reviewed verifier; 636 fresh focused / 163 XML all zero F/E/S, build 46 tasks, both JAR CRC | `f5c3a9f6dde7af321136f7385d55b8189efa2cab5fa24189bad79f152598b3e8` |
| `d5d885b6b83c4a89502c0f83594dade8cef843c3` | actual #1275 delta: B06 GameTest Java, structure and six docs; forced compileJava, reviewed verifier and 44 focused tests / 4 XML all zero F/E/S, build 46 tasks, both JAR CRC. All exits 0. B02 implementation/test blobs remained unchanged | `b8040aa3a9892941a2a8baa941c37f81f4948133e50d728e5e92601c47121d88` |

Latest verified executable head `4ce58b79b1df3b38a50944efb2eca309df8815f1`, base `266282691ed2b79ac8dc107ac514a0573f95cd81`; sources JAR SHA256 `b8f406ed5c1ce690f450a52fc5612dd843b7173498fcfb5df33b3478f41622b7`, runtime JAR `3846e5ba4849e116e309d5d67006545139e7daf256862f14d1a304ac657bbf76`; raw archives and original marker/region evidence retained. [Integration receipt](https://github.com/gt6-modern/gt6-modern/pull/1272#issuecomment-8277651182). The final evidence-only change does not modify code, assets, or tests. Latest commit review / CI still must pass before merge.

Not covered: 4–9 occupied templates, remainders or tools, custom/mod recipe behavior beyond the explicitly checked native types, USB/data, higher tiers, arbitrary full industrial chains, B04/MP01 or whole B02 completion. The 174/174 basic-machine physical acquisition inventory is a distinct subset.
