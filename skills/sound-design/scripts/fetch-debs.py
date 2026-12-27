#!/usr/bin/env python3
"""fetch-debs.py — install a headless SuperCollider (sclang + scsynth + sc3-plugins)
into a user-space prefix WITHOUT root, by downloading and extracting Debian/Ubuntu
packages. Works on any apt-based system, including containers where you cannot sudo.

Resolution mirrors what the distro would install, minus what a headless render does
not need (the JACK daemon, IDE web assets). The extracted tree keeps the relative
layout (bin/, usr/bin/, share/SuperCollider/...), so sclang finds its class library.

After extraction it applies the three fixes an extracted (not installed) sclang needs:
  1. a qt.conf next to sclang redirecting Qt paths into the prefix
  2. QtWebEngineProcess resources + locales symlinked where it looks for them
  3. a marker JSON with the environment variables the CLI must set

usage: python3 fetch-debs.py [DEST_PREFIX]   (default: ~/.local/share/hyperframes/sc)
"""
import gzip
import json
import os
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from urllib.parse import urlparse

from trusted_program import find_program

# Windows sizes stdio to the ANSI code page (cp1252). These scripts emit UTF-8 on
# every platform; say so rather than depending on the console's code page. Carry
# `errors` across: reconfigure() resets it to "strict", and CPython deliberately gives
# stderr "backslashreplace" so the diagnostic path can never itself raise.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors=_stream.errors)


HOME = os.path.expanduser("~")
DEFAULT_DEST = os.path.join(HOME, ".local", "share", "hyperframes", "sc")
MARKER = os.path.join(HOME, ".local", "share", "hyperframes", "sc-install.json")

SEEDS = [
    "supercollider-common",
    "supercollider-language",
    "supercollider-server",
    "sc3-plugins-server",
    "sc3-plugins-language",
]
# libscsynth is renamed across releases (t64 transition); try both.
SEED_ALTERNATIVES = {"libscsynth": ["libscsynth1t64", "libscsynth1"]}
EXCLUDE = re.compile(r"^(jackd|jackd2|jackd2-firefox|libjs-|emacs|gedit|vim-|ruby|supercollider-emacs|supercollider-gedit|supercollider-vim|supercollider-ide)")


def distro_info():
    """(is_debian_family, id, codename) from /etc/os-release."""
    info = {}
    try:
        with open("/etc/os-release", encoding="utf-8") as f:
            for line in f:
                if "=" in line:
                    k, v = line.split("=", 1)
                    info[k.strip()] = v.strip().strip('"')
    except FileNotFoundError:
        pass
    ident = info.get("ID", "")
    if ident not in ("debian", "ubuntu", "linuxmint", "pop", "deepin", "kali") and not ident.endswith("ubuntu"):
        return False, ident, info.get("VERSION_CODENAME", "")
    return True, ident, info.get("VERSION_CODENAME", "")


def mirror_for(dist_id):
    if dist_id in ("ubuntu", "pop", "linuxmint") or dist_id.endswith("ubuntu"):
        return "http://archive.ubuntu.com/ubuntu", ["universe", "main"]
    return "http://deb.debian.org/debian", ["main"]


def load_indexes(codename, dist_id):
    ok, ident, code = distro_info()
    mirror, components = mirror_for(ident)
    pkgs = {}
    provides = {}
    for comp in components:
        url = f"{mirror}/dists/{codename}/{comp}/binary-amd64/Packages.gz"
        print(f"index: {comp} ({url})")
        dest = f"/tmp/hf-pkgs-{codename}-{comp}.gz"
        if not os.path.exists(dest):
            r = subprocess.run([find_program("curl"), "-sfL", "--retry", "3", "-o", dest, url])
            if r.returncode != 0:
                print(f"  (unavailable, skipping)")
                continue
        try:
            with gzip.open(dest, "rt", encoding="utf-8", errors="replace") as f:
                data = f.read()
        except OSError:
            continue
        for block in data.split("\n\n"):
            if not block.strip():
                continue
            d = {}
            key = None
            for line in block.split("\n"):
                if line.startswith(" ") and key:
                    d[key] += "\n" + line.strip()
                elif ":" in line:
                    key, v = line.split(":", 1)
                    d[key.strip()] = v.strip()
            name = d.get("Package")
            if name and name not in pkgs:
                pkgs[name] = d
                for p in re.split(r",\s*", d.get("Provides", "")):
                    p = p.split()[0] if p.split() else ""
                    if p and p not in provides:
                        provides[p] = name
    return pkgs, provides, mirror


def installed_set():
    out = subprocess.run([find_program("dpkg-query"), "-W", "-f=${Package}\t${Status}\n"],
                        capture_output=True, text=True).stdout
    inst = set()
    for line in out.splitlines():
        parts = line.split("\t")
        if len(parts) == 2 and "install ok installed" in parts[1]:
            inst.add(parts[0].split(":")[0])
    return inst


def dep_names(depends):
    if not depends:
        return []
    clauses = []
    for clause in re.split(r",\s*", depends):
        alts = [re.split(r"\s*\(", a.strip(), 1)[0].strip() for a in clause.split("|")]
        clauses.append([a.split(":")[0] for a in alts])
    return clauses


def resolve(pkgs, provides, inst):
    seeds = list(SEEDS)
    # pick the libscsynth name that exists in this release
    for _, alts in SEED_ALTERNATIVES.items():
        name = next((a for a in alts if a in pkgs), None)
        if name:
            seeds.append(name)
    todo, seen, skipped = [], set(), []
    queue = list(seeds)
    while queue:
        name = queue.pop(0)
        if name in seen:
            continue
        seen.add(name)
        if name in inst:
            continue
        if name not in pkgs:
            alt = provides.get(name)
            if alt and alt in pkgs:
                name = alt
            else:
                skipped.append(name)
                continue
        if EXCLUDE.match(name):
            skipped.append(name)
            continue
        d = pkgs[name]
        todo.append(d)
        for alts in dep_names(d.get("Depends", "")):
            pick = None
            for a in alts:
                if a in inst:
                    pick = None
                    break
                if a in pkgs and not EXCLUDE.match(a):
                    pick = a
                    break
            if pick:
                queue.append(pick)
    return todo, skipped


def download_and_extract(todo, mirror, prefix):
    outdir = "/tmp/hf-sc-debs"
    os.makedirs(outdir, exist_ok=True)
    urls = [f"{mirror}/{d['Filename']}" for d in todo]

    def fetch(url):
        dest = os.path.join(outdir, url.rsplit("/", 1)[-1])
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            return dest
        r = subprocess.run([find_program("curl"), "-sfL", "--retry", "3", "-o", dest, url])
        if r.returncode != 0:
            raise RuntimeError(f"download failed: {url}")
        return dest

    with ThreadPoolExecutor(max_workers=4) as ex:
        list(ex.map(fetch, urls))
    print(f"downloaded {len(todo)} packages")
    for d in todo:
        deb = os.path.join(outdir, d["Filename"].rsplit("/", 1)[-1])
        subprocess.run([find_program("dpkg-deb"), "-x", deb, prefix], check=True)
    print(f"extracted into {prefix}")


def apply_prefix_fixes(prefix):
    """qt.conf + webengine symlinks so the extracted sclang runs without an install."""
    def rel(*p):
        return os.path.join(prefix, *p)

    # 1. qt.conf next to every sclang binary
    for binroot in ("usr/bin", "bin", "Contents/MacOS"):
        b = rel(binroot)
        if not os.path.isdir(b):
            continue
        if os.path.exists(os.path.join(b, "sclang")):
            with open(os.path.join(b, "qt.conf"), "w", encoding="utf-8") as f:
                f.write(
                    "[Paths]\n"
                    f"Prefix = {prefix}/usr\n"
                    f"Data = {prefix}/usr/share/qt5\n"
                    f"Translations = {prefix}/usr/share/qt5/translations\n"
                    f"ArchData = {prefix}/usr/lib/x86_64-linux-gnu/qt5\n"
                    f"Plugins = {prefix}/usr/lib/x86_64-linux-gnu/qt5/plugins\n"
                    f"LibraryExecutables = {prefix}/usr/lib/x86_64-linux-gnu/qt5/libexec\n"
                )
            break

    # 2. webengine resources/locales where QtWebEngineProcess looks
    lx = rel("usr/lib/x86_64-linux-gnu/qt5/libexec")
    if os.path.isdir(lx):
        res = rel("usr/share/qt5/resources")
        loc = rel("usr/share/qt5/translations/qtwebengine_locales")
        if os.path.isdir(res):
            for f in os.listdir(res):
                if f.endswith(".pak"):
                    dst = os.path.join(lx, f)
                    if not os.path.exists(dst):
                        os.symlink(os.path.join(res, f), dst)
        if os.path.isdir(loc):
            ldir = os.path.join(lx, "locales")
            os.makedirs(ldir, exist_ok=True)
            for f in os.listdir(loc):
                dst = os.path.join(ldir, f)
                if not os.path.exists(dst):
                    os.symlink(os.path.join(loc, f), dst)
        reslink = rel("usr/lib/x86_64-linux-gnu/qt5/resources")
        if os.path.isdir(res) and not os.path.exists(reslink):
            os.symlink(res, reslink)


def write_marker(prefix, todo):
    libdirs = [os.path.join(prefix, "usr/lib"), os.path.join(prefix, "usr/lib/x86_64-linux-gnu")]
    env = {
        "LD_LIBRARY_PATH": ":".join(libdirs),
        "QT_QPA_PLATFORM": "offscreen",
        "QTWEBENGINE_DISABLE_SANDBOX": "1",
        "QTWEBENGINEPROCESS_PATH": os.path.join(prefix, "usr/lib/x86_64-linux-gnu/qt5/libexec/QtWebEngineProcess"),
    }
    version = next((d.get("Version", "") for d in todo if d.get("Package") == "supercollider-language"), "")
    marker = {
        "prefix": prefix,
        "version": version,
        "env": env,
        "note": "headless SuperCollider extracted by the hyperframes sound-design skill",
    }
    os.makedirs(os.path.dirname(MARKER), exist_ok=True)
    with open(MARKER, "w", encoding="utf-8") as f:
        json.dump(marker, f, indent=2)
    print(f"marker: {MARKER}")


def main():
    ok, ident, codename = distro_info()
    if not ok or not codename:
        print("not a Debian/Ubuntu-family system with a known suite; "
              "use the package manager or build from external/supercollider instead")
        return 2
    print(f"distro: {ident} {codename}")
    pkgs, provides, mirror = load_indexes(codename, ident)
    if not pkgs:
        print("no package index reachable (offline?)")
        return 2
    inst = installed_set()
    todo, skipped = resolve(pkgs, provides, inst)
    if len(todo) < 4:
        print("SuperCollider packages not found in this release's index")
        return 2
    total = sum(int(d.get("Size", "0")) for d in todo)
    print(f"extracting {len(todo)} packages, {total / 1048576:.1f} MB compressed")
    prefix = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_DEST
    os.makedirs(prefix, exist_ok=True)
    download_and_extract(todo, mirror, prefix)
    apply_prefix_fixes(prefix)
    write_marker(prefix, todo)
    if skipped:
        print("skipped (not needed headless / not found):", ", ".join(sorted(set(skipped))))
    print("done — verify with: node hf-sc.mjs doctor")
    return 0


if __name__ == "__main__":
    sys.exit(main())
