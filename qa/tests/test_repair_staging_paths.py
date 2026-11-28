#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
"""Unit tests for tools/provenance/repair_staging_paths.py (stdlib only).

The script rewrites provenance rows, and its whole value rests on one rule: a row is
rewritten only when a candidate **is the file the row recorded**, and an ambiguous match is
refused rather than guessed. These tests pin that rule against a synthetic tree, so a future
change to the fallbacks cannot quietly turn verification into guesswork.
"""

from __future__ import annotations

import hashlib
import os
import sys
import uuid
import shutil
import unittest
from contextlib import redirect_stdout
from io import StringIO
from pathlib import Path

HERE = os.path.dirname(os.path.abspath(__file__))
REPO_ROOT = Path(HERE).parents[1]
sys.path.insert(0, str(REPO_ROOT / "tools" / "provenance"))

import repair_staging_paths as repair  # noqa: E402

STAGING = "E:/src/gt6-modern/.wt/f02/"
LEGACY_TEXTURES = "legacy-reference/src/main/resources/assets/gregtech/textures"
MODERN_PREFIX = "neoforge/src/main/resources/assets/gt6modern/textures/block/machine"
FAMILY = "lockers/normal"
FIXTURE_ROOT = REPO_ROOT / ".tmp-test"


def digest(payload: bytes) -> str:
    return hashlib.sha256(payload).hexdigest().upper()


class RepairStagingPathsTest(unittest.TestCase):
    def setUp(self) -> None:
        # Fixtures live inside the checkout: the platform temp area is not writable in every
        # sandbox, and a fixture tree is exactly as temporary wherever it sits.
        self._root = FIXTURE_ROOT / uuid.uuid4().hex
        self._root.mkdir(parents=True)
        self.doc = self._root / "ASSET_PROVENANCE.md"

        # Point the module at the synthetic tree, and clear its lazily built caches.
        self._saved = (repair.REPO, repair.DOC, repair.ICONSETS, repair.HASH_INDEX)
        repair.REPO = self._root
        repair.DOC = self.doc
        repair.ICONSETS = None
        repair.HASH_INDEX = None

    def tearDown(self) -> None:
        repair.REPO, repair.DOC, repair.ICONSETS, repair.HASH_INDEX = self._saved
        shutil.rmtree(self._root, ignore_errors=True)

    # --- fixture helpers -------------------------------------------------------------

    def write_file(self, relative: str, payload: bytes) -> Path:
        path = repair.REPO / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(payload)
        return path

    def write_legacy(self, relative: str, payload: bytes) -> Path:
        return self.write_file(f"{LEGACY_TEXTURES}/blocks/machines/{relative}", payload)

    def write_modern(self, relative: str, payload: bytes) -> Path:
        return self.write_file(f"{MODERN_PREFIX}/{relative}", payload)

    def write_doc(self, rows: list[str]) -> None:
        lines = [f"- **{FAMILY}**"] + [f"  - `{row}` SHA-256 `{self._hash}`" for row in rows]
        self.doc.write_text("\n".join(lines) + "\n", encoding="utf-8")

    def run_repair(self, check_only: bool = False) -> str:
        return self.run_repair_rc(check_only)[1]

    def run_repair_rc(self, check_only: bool = False) -> tuple[int, str]:
        """Run the tool and keep its exit code: `--check` has to be gateable."""
        buffer = StringIO()
        with redirect_stdout(buffer):
            code = repair.main(["--check"] if check_only else [])
        return code, buffer.getvalue()

    def staged(self) -> str:
        return self.doc.read_text(encoding="utf-8")

    # --- the rule: a candidate must be the recorded file ------------------------------

    def test_row_is_rewritten_when_both_sides_hash_to_the_recorded_value(self) -> None:
        payload = b"same pixels"
        self._hash = digest(payload)
        self.write_legacy(f"{FAMILY}/overlay/front.png", payload)
        self.write_modern(f"{FAMILY}/overlay/front.png", payload)
        self.write_doc([f"{STAGING}overlay/front.png"])

        output = self.run_repair()

        self.assertIn("rows rewritten: 1", output)
        text = self.staged()
        self.assertIn(f"{LEGACY_TEXTURES}/blocks/machines/{FAMILY}/overlay/front.png", text)
        self.assertIn(f"{MODERN_PREFIX}/{FAMILY}/overlay/front.png", text)
        self.assertNotIn(STAGING, text)

    def test_check_fails_when_a_row_still_holds_a_staging_path(self) -> None:
        recorded = b"what the ledger saw"
        self._hash = digest(recorded)
        self.write_legacy(f"{FAMILY}/overlay/front.png", recorded)
        self.write_modern(f"{FAMILY}/overlay/front.png", b"re-exported since")
        self.write_doc([f"{STAGING}overlay/front.png"])

        code, output = self.run_repair_rc(check_only=True)

        self.assertEqual(1, code, "a staging path that cannot be rewritten must fail --check")
        self.assertIn("check failed", output)
        self.assertIn("1 staging path(s) unresolvable", output)
        self.assertIn("1 unresolved row(s)", output)
        self.assertIn(STAGING, self.staged(), "--check never writes")

    def test_check_fails_when_a_resolvable_row_still_needs_rewriting(self) -> None:
        # `--check` does not write, so a row it *could* rewrite is still a row the file carries:
        # the only passing state is a document that already is its own rewrite.
        payload = b"same pixels"
        self._hash = digest(payload)
        self.write_legacy(f"{FAMILY}/overlay/front.png", payload)
        self.write_modern(f"{FAMILY}/overlay/front.png", payload)
        self.write_doc([f"{STAGING}overlay/front.png"])
        before = self.staged()

        code, output = self.run_repair_rc(check_only=True)

        self.assertEqual(1, code, "a rewrite is pending, so the document is not clean")
        self.assertIn("1 row(s) would be rewritten", output)
        self.assertIn(STAGING, self.staged(), "--check never writes")
        self.assertEqual(before, self.staged())

    def test_check_passes_only_when_the_document_is_already_final(self) -> None:
        self._hash = digest(b"already rewritten")
        self.doc.write_text(
            f"- **{FAMILY}**\n"
            f"  - `{LEGACY_TEXTURES}/blocks/machines/{FAMILY}/overlay/front.png` -> "
            f"`{MODERN_PREFIX}/{FAMILY}/overlay/front.png` SHA-256 `{self._hash}`\n",
            encoding="utf-8",
        )
        before = self.staged()

        code, output = self.run_repair_rc(check_only=True)

        self.assertEqual(0, code, "nothing to rewrite anywhere: this is the passing state")
        self.assertIn("the document is already final", output)
        self.assertEqual(before, self.staged())

    def test_a_modern_file_with_other_content_leaves_the_row_untouched(self) -> None:
        recorded = b"what the ledger saw"
        self._hash = digest(recorded)
        self.write_legacy(f"{FAMILY}/overlay/front.png", recorded)
        self.write_modern(f"{FAMILY}/overlay/front.png", b"re-exported since")
        self.write_doc([f"{STAGING}overlay/front.png"])

        output = self.run_repair()

        self.assertIn("rows rewritten: 0", output)
        self.assertIn("modern hash mismatch", output)
        self.assertIn(STAGING, self.staged(), "an unverified row must keep its original text")

    def test_glued_token_is_split_into_one_line_per_file(self) -> None:
        payload = b"three identical files"
        self._hash = digest(payload)
        names = ["overlay/back.png", "overlay/side.png", "overlay/top.png"]
        for name in names:
            self.write_legacy(f"{FAMILY}/{name}", payload)
            self.write_modern(f"{FAMILY}/{name}", payload)
        self.write_doc(["/".join(f"{STAGING}{name}" for name in names)])

        output = self.run_repair()

        self.assertIn("rows rewritten: 1", output)
        self.assertIn("files emitted:  3", output)
        text = self.staged()
        for name in names:
            self.assertIn(f"{MODERN_PREFIX}/{FAMILY}/{name}", text)

    # --- the fallback: content may identify a source, ambiguity may not ---------------

    def test_a_source_is_found_by_content_when_its_name_differs(self) -> None:
        payload = b"legacy sprite under another name"
        self._hash = digest(payload)
        # The legacy file lives in iconsets with a name no candidate would construct.
        self.write_file(f"{LEGACY_TEXTURES}/blocks/iconsets/COIN_SIDE.png", payload)
        self.write_modern(f"{FAMILY}/coin/sides.png", payload)
        self.write_doc([f"{STAGING}coin/sides.png"])

        output = self.run_repair()

        self.assertIn("rows rewritten: 1", output)
        self.assertIn("blocks/iconsets/COIN_SIDE.png", self.staged())

    def test_an_ambiguous_content_match_is_refused(self) -> None:
        payload = b"two legacy files share these bytes"
        self._hash = digest(payload)
        self.write_file(f"{LEGACY_TEXTURES}/blocks/iconsets/ONE.png", payload)
        self.write_file(f"{LEGACY_TEXTURES}/blocks/iconsets/TWO.png", payload)
        self.write_modern(f"{FAMILY}/overlay/front.png", payload)
        self.write_doc([f"{STAGING}overlay/front.png"])

        output = self.run_repair()

        self.assertIn("rows rewritten: 0", output)
        self.assertIn("exceptions:     1", output)
        self.assertIn(STAGING, self.staged(),
                      "two files with the same hash do not identify one source")

    # --- re-runnable -----------------------------------------------------------------

    def test_a_second_run_finds_nothing_to_do(self) -> None:
        payload = b"one file"
        self._hash = digest(payload)
        self.write_legacy(f"{FAMILY}/overlay/front.png", payload)
        self.write_modern(f"{FAMILY}/overlay/front.png", payload)
        self.write_doc([f"{STAGING}overlay/front.png"])

        self.run_repair()
        after_first = self.staged()
        output = self.run_repair()

        self.assertIn("rows rewritten: 0", output)
        self.assertEqual(after_first, self.staged())

    def test_check_mode_reports_without_writing(self) -> None:
        payload = b"one file"
        self._hash = digest(payload)
        self.write_legacy(f"{FAMILY}/overlay/front.png", payload)
        self.write_modern(f"{FAMILY}/overlay/front.png", payload)
        self.write_doc([f"{STAGING}overlay/front.png"])
        before = self.staged()

        code, output = self.run_repair_rc(check_only=True)

        self.assertEqual(1, code, "check mode writes nothing, so the row is still pending")
        self.assertIn("1 row(s) would be rewritten", output)
        self.assertEqual(before, self.staged(), "--check must not write")


if __name__ == "__main__":
    unittest.main()
