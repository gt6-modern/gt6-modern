# Third-party notices

GT6 Modern is a behavioral and architectural port that uses the pinned
GregTech 6 source as a read-only specification. This notice must be updated
whenever legacy code, data, translations or assets are migrated.

## GregTech 6

- Project: GregTech 6
- Copyright notice: Copyright (c) 2018 Gregorius Techneticies
- Repository: `https://github.com/GregTech6/gregtech6.git`
- Pinned commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`
- Reference path: `legacy-reference/`

### Code

GregTech 6 code is licensed under the GNU Lesser General Public License,
version 3 or, at the recipient's option, any later version
(`LGPL-3.0-or-later`). The pinned upstream repository carries its own
license texts under the read-only `legacy-reference/` submodule; GT6 Modern
does not bundle copies of upstream license texts.

GT6 Modern's project-original code is separately distributed under
`AGPL-3.0-or-later`; see the root `LICENSE`. This does not change the license
or notices of the pinned upstream reference or any separately licensed asset.

### Assets

Upstream assets are not covered by the code license:

- Assets are dedicated under CC0 1.0 unless upstream states otherwise
  (`LICENSE.assets` / `COPYING.assets` in `legacy-reference/`).
- The GregTech logo and derivatives are licensed under CC BY-NC 4.0
  (`LICENSE.logos` / `COPYING.logos` in `legacy-reference/`).

No upstream license texts are bundled in this repository; they remain in the
pinned read-only `legacy-reference/` submodule.

GregTech 6 assets are imported only under the license terms above, and every
import is recorded in `docs/assets/ASSET_PROVENANCE.md` before it is committed.
As of 2026-09-05 that provenance log tracks 14 imported legacy asset entries
(exact non-logo CC0 art with a direct visual match); no logo or logo derivative
is included. Imports beyond that log remain forbidden until recorded there.

## Build dependencies

Gradle, NeoForge, Minecraft mappings and test dependencies retain their own
licenses. They are build/runtime dependencies and are not copied into the
GT6 Modern source tree by T002. Packaged dependency notices will be reviewed
again before a public release.

## Optional TeamNED Simplified Chinese migration source

The development-only localization importer has a reviewed mapping for the
TeamNED `gregtech6-chinese-translation` project, tag `v6.14.21`, commit
`f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`, file
`lang/oredict/zh_cn.lang`. TeamNED licenses that translation project under
CC BY-NC-SA 4.0 and credits Team Amamiya for the original file.

The source file and its translated values are not distributed with GT6 Modern.
A user may provide the pinned file to generate a separate resource pack subject
to the source license. The base mod's bundled `zh_cn` catalog is
project-original.
