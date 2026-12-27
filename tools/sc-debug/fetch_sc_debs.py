#!/usr/bin/env python3
"""Resolve + download + extract a headless SuperCollider stack from Debian trixie .debs (no root needed).

Seeds: supercollider (language+server+common), libscsynth, sc3-plugins.
Skips packages already installed on the system; extracts the rest into PREFIX.
"""
import gzip
import os
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

INDEX = "/tmp/trixie-pkgs.gz"
MIRROR = "http://deb.debian.org/debian"
OUT_DEBS = "/tmp/sc-debs"
PREFIX = os.environ.get("SC_ROOT", os.path.expanduser("~/sc-root"))
SEEDS = [
    "supercollider-common",
    "supercollider-language",
    "supercollider-server",
    "libscsynth1t64",
    "sc3-plugins-server",
    "sc3-plugins-language",
]
# Not needed to RUN sclang/scsynth headless NRT (IDE web assets, the JACK daemon itself).
EXCLUDE = re.compile(r"^(jackd|jackd2|libjs-|libjs$|pulseaudio|pipewire)")

def load_index():
    pkgs = {}
    provides = {}
    with gzip.open(INDEX, "rt", errors="replace") as f:
        for block in f.read().split("\n\n"):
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
            if name:
                pkgs[name] = d
                for p in re.split(r",\s*", d.get("Provides", "")):
                    p = p.split()[0] if p.split() else ""
                    if p and p not in provides:
                        provides[p] = name
    return pkgs, provides

def installed_set():
    out = subprocess.run(["dpkg-query", "-W", "-f=${Package}\t${Status}\n"],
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

def main():
    pkgs, provides = load_index()
    inst = installed_set()
    print(f"index: {len(pkgs)} packages, installed on system: {len(inst)}")

    todo, seen, skipped = [], set(), []
    queue = list(SEEDS)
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
                    pick = None  # satisfied already -> skip clause
                    break
                if a in pkgs and not EXCLUDE.match(a):
                    pick = a
                    break
            if pick:
                queue.append(pick)

    total = sum(int(d.get("Size", "0")) for d in todo)
    print(f"to extract: {len(todo)} pkgs, {total/1048576:.1f} MB compressed")
    for d in sorted(todo, key=lambda x: x["Package"]):
        print(f"  - {d['Package']} ({int(d['Size'])//1024} KB)")

    os.makedirs(OUT_DEBS, exist_ok=True)
    urls = [f"{MIRROR}/{d['Filename']}" for d in todo]
    def fetch(url):
        dest = os.path.join(OUT_DEBS, url.rsplit("/", 1)[-1])
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            return dest
        r = subprocess.run(["curl", "-sfL", "--retry", "3", "-o", dest, url])
        if r.returncode != 0:
            raise RuntimeError(f"download failed: {url}")
        return dest
    with ThreadPoolExecutor(max_workers=4) as ex:
        list(ex.map(fetch, urls))
    print("downloads complete")

    for d in todo:
        deb = os.path.join(OUT_DEBS, d["Filename"].rsplit("/", 1)[-1])
        subprocess.run(["dpkg-deb", "-x", deb, PREFIX], check=True)
    print(f"extracted into {PREFIX}")
    if skipped:
        print("skipped (not needed / not found):", ", ".join(sorted(set(skipped))))

if __name__ == "__main__":
    sys.exit(main())
