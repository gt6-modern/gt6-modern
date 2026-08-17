#!/usr/bin/env python3

"""Materialize the client side of a Modrinth pack with hash verification."""

from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import shutil
import tempfile
import urllib.request
import zipfile


USER_AGENT = "GT6ModernCompatibilityQA/1.0"


def safe_path(root: Path, raw_path: str) -> Path:
    relative = PurePosixPath(raw_path)
    if relative.is_absolute() or ".." in relative.parts:
        raise ValueError(f"Unsafe mrpack path: {raw_path}")
    target = root.joinpath(*relative.parts)
    target.relative_to(root)
    return target


def digest(path: Path, algorithm: str) -> str:
    value = hashlib.new(algorithm)
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            value.update(chunk)
    return value.hexdigest()


def validate_file(entry: dict[str, object], path: Path) -> None:
    expected_size = int(entry["fileSize"])
    if path.stat().st_size != expected_size:
        raise ValueError(
            f"Size mismatch for {entry['path']}: {path.stat().st_size} != {expected_size}"
        )
    hashes = entry.get("hashes")
    if not isinstance(hashes, dict) or not hashes:
        raise ValueError(f"No hashes for {entry['path']}")
    for algorithm in ("sha512", "sha1"):
        expected = hashes.get(algorithm)
        if expected is not None and digest(path, algorithm) != expected:
            raise ValueError(f"{algorithm} mismatch for {entry['path']}")


def download_verified(entry: dict[str, object], output_root: Path) -> None:
    target = safe_path(output_root, str(entry["path"]))
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.is_file():
        try:
            validate_file(entry, target)
            print(f"cached {entry['path']}", flush=True)
            return
        except ValueError:
            target.unlink()
    downloads = entry.get("downloads")
    if not isinstance(downloads, list) or not downloads:
        raise ValueError(f"No download URL for {entry['path']}")

    request = urllib.request.Request(str(downloads[0]), headers={"User-Agent": USER_AGENT})
    with tempfile.NamedTemporaryFile(
        dir=target.parent,
        prefix=".gt6-download-",
        suffix=".part",
        delete=False,
    ) as temporary:
        temporary_path = Path(temporary.name)
        try:
            with urllib.request.urlopen(request, timeout=90) as response:
                shutil.copyfileobj(response, temporary)
        except Exception:
            temporary_path.unlink(missing_ok=True)
            raise

    try:
        validate_file(entry, temporary_path)
        os.replace(temporary_path, target)
    except Exception:
        temporary_path.unlink(missing_ok=True)
        raise
    print(f"verified {entry['path']}", flush=True)


def extract_overrides(archive: zipfile.ZipFile, output_root: Path) -> None:
    for prefix in ("overrides/", "client-overrides/"):
        for member in archive.infolist():
            if member.is_dir() or not member.filename.startswith(prefix):
                continue
            relative = member.filename[len(prefix) :]
            target = safe_path(output_root, relative)
            target.parent.mkdir(parents=True, exist_ok=True)
            with archive.open(member) as source, target.open("wb") as destination:
                shutil.copyfileobj(source, destination)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("mrpack", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--minecraft", required=True)
    parser.add_argument("--neoforge", required=True)
    arguments = parser.parse_args()

    output_root = arguments.output.resolve()
    output_root.mkdir(parents=True, exist_ok=True)
    for stale_download in output_root.rglob(".gt6-download-*.part"):
        stale_download.unlink()
    with zipfile.ZipFile(arguments.mrpack) as archive:
        index = json.loads(archive.read("modrinth.index.json"))
        dependencies = index.get("dependencies", {})
        if dependencies.get("minecraft") != arguments.minecraft:
            raise ValueError(f"Unexpected Minecraft version: {dependencies.get('minecraft')}")
        if dependencies.get("neoforge") != arguments.neoforge:
            raise ValueError(f"Unexpected NeoForge version: {dependencies.get('neoforge')}")
        client_entries = []
        for entry in index.get("files", []):
            client_environment = entry.get("env", {}).get("client", "required")
            if client_environment != "unsupported":
                client_entries.append(entry)
        with ThreadPoolExecutor(max_workers=6) as executor:
            for _ in executor.map(
                lambda entry: download_verified(entry, output_root),
                client_entries,
            ):
                pass
        extract_overrides(archive, output_root)

    print(
        f"prepared {index.get('name')} {index.get('versionId')} "
        f"for Minecraft {arguments.minecraft} / NeoForge {arguments.neoforge}"
    )


if __name__ == "__main__":
    main()
