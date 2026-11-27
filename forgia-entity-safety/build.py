#!/usr/bin/env python3
"""Build the declaration-only compatibility mod without Java, Gradle, or network access."""

import argparse
import hashlib
import json
from pathlib import Path
import tomllib
import zipfile


def check_install(install: Path) -> None:
    prefix = "net/neoforged/neoforge/server/threading/"
    for jar in sorted(install.glob("libraries/net/neoforged/neoforge/*/*-universal.jar")):
        with zipfile.ZipFile(jar) as archive:
            if prefix + "RegionThreadingDeclarations.class" not in archive.namelist():
                continue
            loader = archive.read(prefix + "RegionThreadingDeclarations.class")
            engine = archive.read(prefix + "region/RegionThreadingEngine.class")
            if b"regionThreadingDeclarations" in loader and b"serverThreadOnlyEntityType" in engine:
                print(f"Compatible declaration API: {jar}")
                return
    raise SystemExit(f"No Forgia declaration API found under {install}; use a compatible Forgia install.")


def main() -> None:
    root = Path(__file__).resolve().parent
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--install-dir", type=Path, help="Optionally check an installed Forgia core for the required API")
    parser.add_argument("--output", type=Path, default=root / "build/libs/forgia-entity-safety-0.1.0.jar")
    args = parser.parse_args()
    resources = root / "src/main/resources"
    metadata = tomllib.loads((resources / "META-INF/neoforge.mods.toml").read_text())
    mod = metadata["mods"][0]
    declaration = resources / mod["regionThreadingDeclarations"]
    json.loads(declaration.read_text())
    if args.install_dir:
        check_install(args.install_dir)

    manifest = ("Manifest-Version: 1.0\r\n"
                "FMLModType: MOD\r\n"
                "Automatic-Module-Name: dev.forgia.entity.safety\r\n\r\n").encode()
    entries = {"META-INF/MANIFEST.MF": manifest}
    entries.update({path.relative_to(resources).as_posix(): path.read_bytes()
                    for path in sorted(resources.rglob("*")) if path.is_file()})
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(args.output, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for name, content in entries.items():
            entry = zipfile.ZipInfo(name, date_time=(1980, 1, 1, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            entry.external_attr = 0o100644 << 16
            archive.writestr(entry, content)
    digest = hashlib.sha256(args.output.read_bytes()).hexdigest()
    args.output.with_suffix(".jar.sha256").write_text(f"{digest}  {args.output.name}\n")
    print(f"Built: {args.output} ({args.output.stat().st_size} bytes)")
    print(f"SHA-256: {digest}")


if __name__ == "__main__":
    main()
