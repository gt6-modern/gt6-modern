#!/usr/bin/env python3
"""Validate relative Markdown links in the live documentation tree.

The documentation under ``docs/archive/`` is frozen historical evidence: reports,
old plans and the pre-restructure claim boards were written against the former
paths and are deliberately not rewritten.  Archive links are therefore checked
against a checked-in baseline (``tools/docs/archive-link-baseline.txt``) so a new
broken link is still reported while the frozen debt does not block CI.

Checks performed for root Markdown files and every non-archive ``docs/**/*.md``:

* every relative Markdown link resolves to an existing file or directory;
* a ``#fragment`` on such a link matches a heading slug of the target file
  (GitHub slug rules: lower-case, punctuation dropped, spaces -> ``-``);
* plain-text references of the form ``docs/<path>`` resolve inside the
  repository (the restructured tree must not keep stale old paths in live docs).

Usage::

    python tools/docs/check_markdown_links.py            # from repository root
    python tools/docs/check_markdown_links.py --archive   # include archive scan

Exit status is 1 when any live or new archive broken link is found.
"""
from __future__ import annotations

import argparse
import os
import re
import sys
import unicodedata
import urllib.parse
from pathlib import Path

ROOT_FILES = ["AGENTS.md", "README.md", "HANDOFF.md", "THIRD_PARTY_NOTICES.md",
              "GOVERNANCE.md", "CONTRIBUTING.md", "CONTRIBUTING.zh-CN.md",
              "SECURITY.md", "SECURITY.zh-CN.md", "SUPPORT.md", "SUPPORT.zh-CN.md",
              "CODE_OF_CONDUCT.md", "CODE_OF_CONDUCT.zh-CN.md"]
ARCHIVE_PREFIX = "docs/archive/"
BASELINE = Path(__file__).resolve().parent / "archive-link-baseline.txt"
# Plain-text docs/ mentions in live docs that were already stale at the
# restructuring commit (the named file never existed in the repository).
# They are reported for information only and never introduced by the move.
STALE_BASELINE = Path(__file__).resolve().parent / "stale-reference-baseline.txt"

LINK_RE = re.compile(r"!?\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
INLINE_CODE_RE = re.compile(r"`[^`]*`")
FENCE_RE = re.compile(r"^```.*?^```", re.M | re.S)
REF_DEF_RE = re.compile(r"^\[[^\]]+\]:\s*(\S+)")
PLAIN_DOC_RE = re.compile(r"docs/[A-Za-z0-9_./-]+")


def slugify(title: str) -> str:
    text = title.strip().lower()
    text = re.sub(r"`([^`]*)`", r"\1", text)
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = re.sub(r"[^\w\s-]", "", text, flags=re.UNICODE)
    text = re.sub(r"\s", "-", text)
    return text


def heading_slugs(path: Path) -> set[str]:
    slugs: set[str] = set()
    seen: dict[str, int] = {}
    text = path.read_text(encoding="utf-8", errors="replace")
    in_fence = False
    for line in text.splitlines():
        if line.startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        m = re.match(r"^#{1,6}\s+(.*?)\s*#*\s*$", line)
        if m:
            base = slugify(m.group(1))
            if base:
                count = seen.get(base, 0)
                slug = base if count == 0 else f"{base}-{count}"
                seen[base] = count + 1
                slugs.add(slug)
        for a in re.finditer(r'<a\s+(?:id|name)="([^"]+)"', line, re.I):
            slugs.add(a.group(1).lower())
    return slugs


def strip_fences(text: str) -> str:
    out = []
    in_fence = False
    for line in text.splitlines():
        if line.startswith("```"):
            in_fence = not in_fence
            out.append("")
            continue
        out.append("" if in_fence else line)
    return "\n".join(out)


def iter_links(path: Path):
    text = strip_fences(path.read_text(encoding="utf-8", errors="replace"))
    for i, line in enumerate(text.splitlines(), 1):
        for m in LINK_RE.finditer(line):
            yield i, m.group(1)
        m = REF_DEF_RE.match(line.strip())
        if m:
            yield i, m.group(1)


def is_external(target: str) -> bool:
    return bool(re.match(r"^(?:[a-zA-Z][a-zA-Z0-9+.-]*:|//)", target))


def exists_exact_case(path: Path) -> bool:
    """True only when every component matches the directory entry's case.

    Windows and macOS checkouts resolve ``COORDINATION/`` and ``coordination/``
    alike; GitHub Actions runs on a case-sensitive filesystem, so a link that
    only works here would fail CI.  The path is normalised lexically (never via
    ``resolve()``/``realpath()``, which on Windows rebuilds the canonical case of
    existing names) and every component is compared with ``os.listdir``.
    """
    normalised = Path(os.path.normpath(os.path.join(os.getcwd(), str(path))))
    parts = list(normalised.parts)
    if not parts:
        return False
    cur = Path(parts[0])
    for part in parts[1:]:
        if not cur.is_dir():
            return False
        try:
            names = os.listdir(cur)
        except OSError:
            return False
        if part not in names:
            return False
        cur = cur / part
    return True


STALE: set[str] = set()
stale_hits: list[tuple[str, int, str]] = []


MIGRATION_ROW_RE = re.compile(r"^\| `(docs/[^`\s]+)` \| `(docs/[^`\s]+)` \|$")


def check_migration_map(path: Path, rel: str):
    """Every right-column target of a per-file mapping row must exist (exact case)."""
    broken = []
    for lineno, line in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
        m = MIGRATION_ROW_RE.match(line.strip())
        if not m:
            continue
        old_path, new_path = m.group(1), m.group(2)
        target = path.parent.parent.parent / new_path  # repo root relative to docs/reference
        if not exists_exact_case(target) or not target.exists():
            broken.append((rel, lineno, f"{old_path} -> {new_path}", "migration map target missing"))
    return broken


def check_file(path: Path, rel: str, slugs_cache: dict[Path, set[str]]):
    broken = []
    for lineno, raw in iter_links(path):
        if is_external(raw) or raw.startswith("#"):
            continue
        target, _, frag = raw.partition("#")
        if not target:
            continue
        decoded = urllib.parse.unquote(target)
        resolved = (path.parent / decoded).resolve()
        if not resolved.exists():
            broken.append((rel, lineno, raw, "missing target"))
            continue
        if not exists_exact_case(path.parent / decoded):
            broken.append((rel, lineno, raw, "case mismatch (fails on Linux)"))
            continue
        if frag and resolved.is_file() and resolved.suffix == ".md":
            if resolved not in slugs_cache:
                slugs_cache[resolved] = heading_slugs(resolved)
            frag_dec = urllib.parse.unquote(frag).lower()
            if frag_dec not in slugs_cache[resolved]:
                broken.append((rel, lineno, raw, f"anchor not found: {frag}"))
    # The migration map deliberately lists former paths in its left column, so the
    # generic plain-text scan is skipped; instead every per-file row's RIGHT column
    # must be a current, existing target. This is what catches a mapping row that
    # points at a deleted or moved file (for example a removed stub page).
    if rel == "docs/reference/MIGRATION_MAP.md":
        broken.extend(check_migration_map(path, rel))
        return broken
    text = strip_fences(path.read_text(encoding="utf-8", errors="replace"))
    for i, line in enumerate(text.splitlines(), 1):
        url_spans = [(m.start(), m.end()) for m in re.finditer(r"https?://\S+", line)]
        for m in PLAIN_DOC_RE.finditer(line):
            if any(a <= m.start() < b for a, b in url_spans):
                continue
            if m.start() > 0 and (line[m.start() - 1].isalnum() or line[m.start() - 1] in "_-/"):
                continue
            raw = m.group(0)
            cleaned = raw.rstrip(".,;:)")
            candidate = Path(rel).parent / cleaned
            if raw in STALE or cleaned in STALE:
                stale_hits.append((rel, i, raw))
                continue
            # Case-exact existence: on Windows ``Path.exists`` would accept a
            # stale ``docs/COORDINATION/...`` path that fails on Linux CI.
            if exists_exact_case(Path(cleaned)) or exists_exact_case(candidate):
                continue
            # deliberate former-path mentions (e.g. "docs/reports/ is no longer a write target")
            line_l = line.lower()
            if any(marker in line_l for marker in ("no longer", "不再", "former ", "旧路径", "原路径", "旧前缀")):
                continue
            broken.append((rel, i, cleaned, "plain docs/ path missing"))
    return broken


def archive_broken(baseline: set[str]) -> list[str]:
    """Return archive broken-link keys not listed in the baseline."""
    new = []
    slugs_cache: dict[Path, set[str]] = {}
    for dp, dn, fn in os.walk("docs/archive"):
        for f in fn:
            if not f.endswith(".md"):
                continue
            p = Path(dp) / f
            rel = p.as_posix()
            for lineno, raw in iter_links(p):
                if is_external(raw) or raw.startswith("#"):
                    continue
                target, _, frag = raw.partition("#")
                resolved = (p.parent / urllib.parse.unquote(target)).resolve()
                if not resolved.exists() or not exists_exact_case(p.parent / urllib.parse.unquote(target)):
                    key = f"{rel}:{lineno}:missing"
                    if key not in baseline:
                        new.append(key)
                elif frag and resolved.suffix == ".md":
                    if resolved not in slugs_cache:
                        slugs_cache[resolved] = heading_slugs(resolved)
                    if urllib.parse.unquote(frag).lower() not in slugs_cache[resolved]:
                        key = f"{rel}:{lineno}:anchor"
                        if key not in baseline:
                            new.append(key)
    return sorted(new)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    ap.add_argument("--archive", action="store_true",
                    help="also print confirmation that archive debt beyond the baseline is zero")
    ap.add_argument("--write-baseline", action="store_true",
                    help="rewrite archive baseline from the current archive tree")
    args = ap.parse_args()
    os.chdir(args.root)
    baseline: set[str] = set()
    if BASELINE.exists():
        baseline = {l.strip() for l in BASELINE.read_text(encoding="utf-8").splitlines() if l.strip()}
    global STALE
    if STALE_BASELINE.exists():
        STALE = {l.strip() for l in STALE_BASELINE.read_text(encoding="utf-8").splitlines() if l.strip()}
    if args.write_baseline:
        broken = archive_broken(set())
        BASELINE.write_text("\n".join(broken) + ("\n" if broken else ""), encoding="utf-8")
        print(f"wrote baseline with {len(broken)} frozen archive entries")
        return 0
    files: list[tuple[Path, str]] = []
    for f in ROOT_FILES:
        p = Path(f)
        if p.exists():
            files.append((p, f))
    for dp, dn, fn in os.walk("docs"):
        dp_s = dp.replace("\\", "/")
        if dp_s == "docs/archive" or dp_s.startswith("docs/archive/"):
            continue
        for f in fn:
            if f.endswith(".md"):
                p = Path(dp) / f
                files.append((p, p.as_posix()))
    slugs_cache: dict[Path, set[str]] = {}
    all_broken = []
    for p, rel in sorted(files):
        all_broken.extend(check_file(p, rel, slugs_cache))
    new_archive = archive_broken(baseline)
    print(f"live markdown files checked: {len(files)}")
    if all_broken:
        print(f"live broken references: {len(all_broken)}")
        for rel, lineno, raw, why in all_broken[:200]:
            print(f"  {rel}:{lineno}: {raw} -> {why}")
    else:
        print("live broken references: 0")
    if stale_hits:
        print(f"pre-existing stale plain references (accepted baseline): {len(stale_hits)}")
        for rel, lineno, raw in stale_hits:
            print(f"  {rel}:{lineno}: {raw}")
    if new_archive:
        print(f"new archive broken references (not in baseline): {len(new_archive)}")
        for key in new_archive[:100]:
            print("  " + key)
    elif "--archive" in sys.argv:
        print("archive broken references beyond baseline: 0")
    return 1 if (all_broken or new_archive) else 0


if __name__ == "__main__":
    sys.exit(main())
