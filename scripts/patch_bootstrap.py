#!/usr/bin/env python3
"""Patch upstream Termux aarch64 bootstrap for com.aiterm and strip dead docs."""

from __future__ import annotations

import os
import sys
import zipfile

OLD_PKG = b"com.termux"
NEW_PKG = b"com.aiterm"
STRIP_PREFIXES = ("share/man/", "share/doc/", "share/info/")
APT_HOOK = (
    "// Managed by AgentTerm.\n"
    "DPkg::Pre-Install-Pkgs { \"/data/data/com.aiterm/files/usr/libexec/agentterm/relocate-debs --apt\"; };\n"
)


def patch_bootstrap(src_zip: str, dst_zip: str) -> None:
    if len(OLD_PKG) != len(NEW_PKG):
        raise ValueError("Package name replacement must preserve exact byte length")

    tmp_zip = f"{dst_zip}.tmp"
    os.makedirs(os.path.dirname(os.path.abspath(dst_zip)), exist_ok=True)

    kept_files = 0
    stripped_files = 0
    replaced_hits = 0

    with zipfile.ZipFile(src_zip, "r") as zin, zipfile.ZipFile(
        tmp_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9
    ) as zout:
        for info in zin.infolist():
            name = info.filename
            if name.startswith(STRIP_PREFIXES):
                stripped_files += 1
                continue

            data = zin.read(name)
            if name == "SYMLINKS.txt":
                lines = []
                for raw_line in data.decode("utf-8").splitlines():
                    if not raw_line:
                        continue
                    parts = raw_line.split("←")
                    if len(parts) == 2 and parts[1].startswith(STRIP_PREFIXES):
                        continue
                    lines.append(raw_line.replace("com.termux", "com.aiterm"))
                data = ("\n".join(lines) + "\n").encode("utf-8")
            else:
                hits = data.count(OLD_PKG)
                if hits:
                    replaced_hits += hits
                    data = data.replace(OLD_PKG, NEW_PKG)

            new_info = zipfile.ZipInfo(name, date_time=info.date_time)
            new_info.compress_type = zipfile.ZIP_DEFLATED
            new_info.external_attr = info.external_attr
            zout.writestr(new_info, data)
            kept_files += 1

        hook_info = zipfile.ZipInfo("etc/apt/apt.conf.d/99agentterm-relocate")
        hook_info.compress_type = zipfile.ZIP_DEFLATED
        hook_info.external_attr = 0o100644 << 16
        zout.writestr(hook_info, APT_HOOK.encode("utf-8"))
        kept_files += 1

    os.replace(tmp_zip, dst_zip)
    print(
        f"Patched bootstrap -> {dst_zip}: kept={kept_files}, "
        f"stripped={stripped_files}, prefix_replacements={replaced_hits}"
    )


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print(f"Usage: {sys.argv[0]} <src_bootstrap.zip> <dst_bootstrap.zip>", file=sys.stderr)
        sys.exit(2)
    patch_bootstrap(sys.argv[1], sys.argv[2])
