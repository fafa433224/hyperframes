// sc-env.mjs — find and validate a SuperCollider installation (headless or normal)
// and compute the environment needed to run sclang + scsynth from Node.
//
// Resolution order:
//   1. $HF_SC_PREFIX (a prefix containing bin/, share/SuperCollider/, lib/)
//   2. a marker written by scripts/install-supercollider.sh
//      (~/.local/share/hyperframes/sc-install.json)
//   3. sclang/scsynth on $PATH (apt, brew, pacman, dnf...)
//   4. common install locations, including the official macOS app bundle

import { existsSync, readFileSync, mkdtempSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { delimiter, join } from "node:path";

export const MARKER_PATHS = () => {
  const home = process.env.HOME || process.env.USERPROFILE || "";
  return home ? [join(home, ".local", "share", "hyperframes", "sc-install.json")] : [];
};

/**
 * @typedef {Object} SCEnv
 * @property {string} sclang
 * @property {string} scsynth
 * @property {string} classLibrary   SCClassLibrary directory
 * @property {string} extensions     system Extensions directory ("" if none)
 * @property {string} plugins        scsynth UGen plugin directory (-U), "" if none
 * @property {Record<string,string>} env  extra env (LD_LIBRARY_PATH, QT_*, ...)
 * @property {string} source         where the install was found
 * @property {string} version
 */

/** @param {string} file */
function readJson(file) {
  try {
    return JSON.parse(readFileSync(file, "utf8"));
  } catch {
    return null;
  }
}

/** Validate a candidate layout: bin/sclang + SCClassLibrary (+ plugins).
 *  @param {string} prefix
 *  @param {Partial<SCEnv>} [extra]
 *  @returns {SCEnv | null} */
export function layoutFromPrefix(prefix, extra = {}) {
  const p = prefix.replace(/\/+$/, "");
  const candidates = [
    {
      sclang: join(p, "bin", "sclang"),
      scsynth: join(p, "bin", "scsynth"),
      lib: join(p, "share", "SuperCollider"),
    },
    {
      sclang: join(p, "usr", "bin", "sclang"),
      scsynth: join(p, "usr", "bin", "scsynth"),
      lib: join(p, "usr", "share", "SuperCollider"),
    },
    // macOS app bundle layout
    {
      sclang: join(p, "Contents", "MacOS", "sclang"),
      scsynth: join(p, "Contents", "MacOS", "scsynth"),
      lib: join(p, "Contents", "Resources"),
    },
  ];
  for (const c of candidates) {
    if (!existsSync(c.sclang) || !existsSync(c.scsynth)) continue;
    const classLibrary = join(c.lib, "SCClassLibrary");
    if (!existsSync(classLibrary)) continue;
    const plugins =
      [
        join(c.lib, "plugins"),
        join(p, "usr", "lib", "SuperCollider", "plugins"),
        join(p, "lib", "SuperCollider", "plugins"),
      ].find((d) => existsSync(d)) || "";
    // A prefix outside /usr means binaries run from an extracted tree: they need
    // the prefix's own library dirs + Qt headless vars. (apt installs in /usr do not.)
    let env = {};
    if (!/^\/usr(\/local)?$/.test(p)) {
      const libDirs = [
        join(p, "usr", "lib"),
        join(p, "usr", "lib", "x86_64-linux-gnu"),
        join(p, "lib"),
        join(p, "lib", "x86_64-linux-gnu"),
      ].filter((d) => existsSync(d));
      const webEngine = join(
        p,
        "usr",
        "lib",
        "x86_64-linux-gnu",
        "qt5",
        "libexec",
        "QtWebEngineProcess",
      );
      env = {
        LD_LIBRARY_PATH: libDirs.join(":"),
        QT_QPA_PLATFORM: "offscreen",
        QTWEBENGINE_DISABLE_SANDBOX: "1",
        ...(existsSync(webEngine) ? { QTWEBENGINEPROCESS_PATH: webEngine } : {}),
      };
    }
    return {
      sclang: c.sclang,
      scsynth: c.scsynth,
      classLibrary,
      extensions: existsSync(join(c.lib, "Extensions")) ? join(c.lib, "Extensions") : "",
      plugins,
      env: { ...env, ...(extra.env || {}) },
      source: extra.source || `prefix:${p}`,
      version: extra.version || "",
    };
  }
  return null;
}

/** PATH-style discovery (apt/brew installs have everything in place). */
function fromPath() {
  const found = (process.env.PATH || "")
    .split(delimiter)
    .map((d) => join(d, "sclang"))
    .find((p) => existsSync(p));
  if (!found) return null;
  const dir = found.slice(0, found.length - "sclang".length);
  /** @param {string} root */
  const mk = (root) => {
    const classLibrary = join(root, "share", "SuperCollider", "SCClassLibrary");
    if (!existsSync(classLibrary)) return null;
    return {
      sclang: join(dir, "sclang"),
      scsynth: join(dir, "scsynth"),
      classLibrary,
      extensions: existsSync(join(root, "share", "SuperCollider", "Extensions"))
        ? join(root, "share", "SuperCollider", "Extensions")
        : "",
      plugins:
        [
          join(root, "lib", "SuperCollider", "plugins"),
          join(root, "lib", "x86_64-linux-gnu", "SuperCollider", "plugins"),
          join(root, "lib", "supercollider", "plugins"),
        ].find((d) => existsSync(d)) || "",
      env: {},
      source: "path",
      version: "",
    };
  };
  return mk("/usr") || mk("/usr/local") || mk(dir.replace(/bin\/?$/, ""));
}

/** Common explicit locations (homebrew, official installs). */
function fromCommon() {
  const homes = [
    "/usr/local",
    "/opt/homebrew/opt/supercollider",
    "/opt/homebrew",
    ...(process.env.HOME
      ? [join(process.env.HOME, ".local"), join(process.env.HOME, "supercollider")]
      : []),
    ...(process.platform === "darwin"
      ? ["/Applications/SuperCollider/SuperCollider.app", "/Applications/SuperCollider.app"]
      : []),
    ...(process.platform === "win32"
      ? ["C:/Program Files/SuperCollider-3.13.0", "C:/Program Files/SuperCollider"]
      : []),
  ];
  for (const h of homes) {
    const layout = layoutFromPrefix(h);
    if (layout) return { ...layout, source: `common:${h}` };
  }
  return null;
}

/** @returns {SCEnv | null} */
export function findSC() {
  if (process.env.HF_SC_PREFIX) {
    const layout = layoutFromPrefix(process.env.HF_SC_PREFIX, { source: "HF_SC_PREFIX" });
    if (layout) return layout;
  }
  for (const marker of MARKER_PATHS()) {
    const m = readJson(marker);
    if (!m || !m.prefix) continue;
    const layout = layoutFromPrefix(m.prefix, {
      source: `marker:${marker}`,
      env: m.env || {},
      version: m.version || "",
    });
    if (layout) return layout;
  }
  return fromPath() || fromCommon();
}

/** The user's SuperCollider Extensions dir, if one exists (where install-quarks.sh
 *  links the pure-class libraries: ATK, Vowel, Feedback, BatLib, MathLib). */
export function userExtensions() {
  const home = process.env.HOME || process.env.USERPROFILE || "";
  if (!home) return "";
  const candidates = [
    join(home, ".local", "share", "SuperCollider", "Extensions"), // Linux
    join(home, "Library", "Application Support", "SuperCollider", "Extensions"), // macOS
    join(home, "AppData", "Local", "SuperCollider", "Extensions"), // Windows
  ];
  return candidates.find((d) => existsSync(d)) || "";
}

/** Write a sclang config (YAML) that includes the HFSound classes plus the
 *  installation's own class library. Returns the temp config path. */
export function sclangConfig(sc, hfScDir) {
  const includePaths = [];
  if (sc.classLibrary) includePaths.push(sc.classLibrary);
  if (sc.extensions) includePaths.push(sc.extensions);
  const userExts = userExtensions();
  if (userExts) includePaths.push(userExts);
  includePaths.push(hfScDir);
  const dir = mkdtempSync(join(tmpdir(), "hf-sc-"));
  const file = join(dir, "sclang_conf.yaml");
  writeFileSync(
    file,
    "includePaths:\n" + includePaths.map((p) => `    - ${p}`).join("\n") + "\nexcludePaths: []\n",
    "utf8",
  );
  return file;
}

/** Full environment for spawning sclang (prefix installs need LD_LIBRARY_PATH + Qt vars). */
export function spawnEnv(sc) {
  return { ...process.env, ...sc.env };
}
