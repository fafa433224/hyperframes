#!/usr/bin/env node
// hf-sc.mjs — the HyperFrames sound-design engine CLI: pure-code SFX and BGM
// rendered headless with SuperCollider (no audio device, no server, deterministic).
//
//   node hf-sc.mjs doctor
//   node hf-sc.mjs install [--user]
//   node hf-sc.mjs presets [--kind sfx|bgm|instruments]
//   node hf-sc.mjs sfx <name> --out file.wav [options]
//   node hf-sc.mjs bgm <style> --out file.wav --duration 120 [options]
//   node hf-sc.mjs show --out mix.wav --duration 180 [--cues file.json] [--bgm file.json]
//   node hf-sc.mjs render patch.scd --out file.wav --duration 30
//   node hf-sc.mjs freehand 'CODE' --out file.wav       (inline patch, no file)
//   node hf-sc.mjs mix --voice v.wav --bed b.wav --out mix.wav [--duck 6]
//   node hf-sc.mjs batch jobs.json [--jobs 2]          (parallel renders)
//   node hf-sc.mjs selftest                           (confidence check)
//   node hf-sc.mjs normalize in.wav --out out.wav [--lufs -14] [--tp -1.5] [--fade-out 2]
//
// Every render: sclang builds the score -> scsynth renders offline (NRT) ->
// FFmpeg checks it (duration, peaks, silence, DC) -> EBU R128 master to target ->
// re-check. The file that lands is the file that was verified. Identical requests
// are served from a render cache (HF_SC_CACHE=0 disables, HF_SC_CACHE_DIR moves it).
// Seeded scheduling makes the arrangement reproducible; stochastic noise sources
// (WhiteNoise & friends) are re-drawn per render — two takes of one performance.

import "./lib/windows-exe-search.mjs";
import { spawnSync } from "node:child_process";
import { createHash } from "node:crypto";
import {
  copyFileSync,
  existsSync,
  mkdirSync,
  mkdtempSync,
  readFileSync,
  rmSync,
  writeFileSync,
} from "node:fs";
import { homedir, tmpdir } from "node:os";
import { dirname, isAbsolute, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { findSC, sclangConfig, spawnEnv } from "./lib/sc-env.mjs";
import { mixVoice, normalize, probe, trimTail } from "./lib/quality.mjs";

const HERE = dirname(fileURLToPath(import.meta.url));
const HF_SC_DIR = join(HERE, "sc");

// ---------- render cache ----------
// Seeded scheduling + gating make each request reproducible; the cache stores one
// verified take and serves it again for identical requests (HF_SC_CACHE=0 off).
const CACHE_DIR =
  process.env.HF_SC_CACHE_DIR || join(homedir(), ".cache", "hyperframes", "hf-sc-render");
const cacheEnabled = () => process.env.HF_SC_CACHE !== "0";

function cacheKey(scdCode, opts) {
  return createHash("sha256")
    .update(scdCode)
    .update(
      JSON.stringify({
        lufs: opts.lufs,
        tp: opts.tp,
        gainDb: opts.gainDb,
        fadeIn: opts.fadeIn,
        fadeOut: opts.fadeOut,
        trim: opts.trim,
        trimKeep: opts.trimKeep,
        gateLoose: opts.gateLoose,
        exact: opts.exact,
        raw: !!opts.raw,
      }),
    )
    .digest("hex")
    .slice(0, 40);
}
const cachePathFor = (key) => join(CACHE_DIR, `${key}.wav`);

// Presets that fill a requested duration (ambience/grooves). They are NOT tail-trimmed
// and they need a looser silence gate; everything else is a one-shot that lands tight.
const TEXTURE_PRESETS = new Set([
  "rain",
  "fire",
  "ocean",
  "wind",
  "stream",
  "crickets",
  "space_ambience",
  "leaves",
  "engine",
  "heartbeat",
  "clock_tick",
  "cave_drip",
  "geiger",
  "birds",
  "typing",
  "data_stream",
  "alarm",
  "alarm_soft",
  "suspense",
  "droid_chatter",
  "thruster",
  "radio_static",
  "forcefield",
  "lightsaber_hum",
  "hover_bike",
  "power_core",
  "plasma_field",
  "tractor_beam",
  "whisper_shimmer",
  "soul_choir_sw",
  // the world layer (HFSfxWorld): places, weather, fire, crowds, machines
  "city_day",
  "city_night",
  "market_crowd",
  "office_amb",
  "swamp_night",
  "earthquake",
  "tornado",
  "volcano_rumble",
  "rain_window",
  "rain_metal_roof",
  "rain_forest",
  "campfire",
  "bonfire",
  "crowd_murmur",
  "crowd_applause",
  "crowd_cheer",
  "helicopter",
  "train_pass",
]);

// ---------- arg parsing ----------
/** @param {string[]} argv */
function parseArgs(argv) {
  const out = { _: [] };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "--") {
      out._.push(...argv.slice(i + 1));
      break;
    }
    if (a.startsWith("--")) {
      const key = a.slice(2);
      const next = argv[i + 1];
      if (next === undefined || next.startsWith("--")) out[key] = true;
      else {
        out[key] = next;
        i++;
      }
    } else out._.push(a);
  }
  return out;
}

const usage = () => `hf-sc — HyperFrames sound design (headless SuperCollider)

usage:
  doctor                      check SuperCollider + plugins + ffmpeg, print JSON
  install [--user]            install SuperCollider (apt/brew; --user: no-root extract)
  selftest                    60-second end-to-end engine check
  presets [--kind KIND]       list SFX presets, BGM styles, instruments (JSON)
  sfx NAME --out F [opts]     render one sound effect (230+ presets)
  bgm STYLE --out F [opts]    render a music bed (50 scored styles)
  show --out F [opts]         full soundtrack: bed + timed cues in one file
  render X.scd --out F        run a custom SuperCollider patch file
  freehand 'CODE' --out F     any SuperCollider code, inline, no file
  mix --voice V --bed B --out F   narration over music, auto-ducked + mastered
  batch jobs.json [--jobs N]  render a job list in parallel
  normalize IN --out F        loudness-master any audio file

options:
  --duration S                length (bgm/show/render/sfx textures)
  --seed N                    deterministic variation seed
  --gain DB                   trim before mastering
  --lufs T                    target loudness (default: sfx -18, bgm -16, show/mix -14)
  --tp DB                     true-peak ceiling (default -1.5)
  --fade-out S / --fade-in S  fades
  --params JSON               style/sound parameters as JSON (or @file.json)
  --cues file.json            [{t, name, params?, gain_db?}]
  --bgm file.json             {"style":..., "sections":[{start,dur,energy,style}]}
  --raw                       skip loudness mastering (keep the NRT render)
  --json                      machine-readable output

caching: identical renders are served from ~/.cache/hyperframes/hf-sc-render
         (HF_SC_CACHE=0 disables, HF_SC_CACHE_DIR moves it)`;

function fail(msg, code = 1) {
  console.error(`hf-sc: ${msg}`);
  process.exit(code);
}

/** @param {string} v @param {string} what */
function parseJsonArg(v, what) {
  if (v === undefined || v === true) return {};
  if (typeof v === "object") return v;
  let s = String(v);
  if (s.startsWith("@")) s = readFileSync(s.slice(1), "utf8");
  else {
    try {
      return JSON.parse(s);
    } catch {}
    if (existsSync(s)) s = readFileSync(s, "utf8");
    else fail(`invalid JSON for ${what}`);
  }
  try {
    return JSON.parse(s);
  } catch {
    fail(`invalid JSON for ${what}`);
  }
}

// ---------- the render pipeline ----------
/**
 * @param {string} scdCode   sclang code that ends with HFScore.current.save + 0.exit
 * @param {{duration: number, raw?: boolean, lufs?: number, tp?: number, gainDb?: number,
 *          fadeIn?: number, fadeOut?: number}} opts
 */
function renderScore(scdCode, opts) {
  const sc = findSC();
  if (!sc) fail("SuperCollider not found — run `node hf-sc.mjs doctor` for install hints");
  // cache hit? deterministic render + same options = same file
  const key = cacheKey(scdCode, opts);
  if (cacheEnabled() && !opts.out?.includes(".hf-render-") && existsSync(cachePathFor(key))) {
    try {
      const hit = probe(
        cachePathFor(key),
        opts.gateLoose ? { silenceWindow: 6, silenceThresh: -55 } : {},
      );
      if (hit.ok) {
        mkdirSync(dirname(opts.out), { recursive: true });
        copyFileSync(cachePathFor(key), opts.out);
        return { ...hit, cached: true };
      }
    } catch {
      /* stale cache entry — fall through to render */
    }
  }
  const dir = mkdtempSync(join(tmpdir(), "hf-render-"));
  const oscPath = join(dir, "score.osc");
  const rawWav = join(dir, "raw.wav");
  const scd = join(dir, "patch.scd");
  const conf = sclangConfig(sc, HF_SC_DIR);
  try {
    // Errors inside interpreted code drop sclang into an interactive REPL that
    // never exits (and hangs the spawn until timeout). Wrap the patch so any
    // error is caught, printed, and the process still reaches 0.exit.
    writeFileSync(
      scd,
      "try {\n" + scdCode + '\n} { |err| ("HF-ERROR: " ++ err.errorString).postln; };\n0.exit;\n',
      "utf8",
    );
    const env = { ...spawnEnv(sc), HF_OSC_PATH: oscPath, QT_QPA_PLATFORM: "offscreen" };
    const lang = spawnSync(sc.sclang, ["-l", conf, scd], {
      env,
      cwd: dir,
      encoding: "utf8",
      timeout: 300000,
    });
    const langErr = (lang.stderr || "") + (lang.stdout || "");
    if (!existsSync(oscPath)) {
      const lines = langErr
        .split("\n")
        .filter((l) => /error|ERROR|not understood/.test(l))
        .slice(0, 6);
      fail(`sclang produced no score${lines.length ? ":\n  " + lines.join("\n  ") : ""}`);
    }
    const srv = spawnSync(
      sc.scsynth,
      [
        "-N",
        oscPath,
        "_",
        rawWav,
        "48000",
        "WAVE",
        "float",
        "-o",
        "2",
        "-i",
        "0",
        ...(sc.plugins ? ["-U", sc.plugins] : []),
      ],
      {
        env: { ...spawnEnv(sc), XDG_RUNTIME_DIR: process.env.XDG_RUNTIME_DIR || tmpdir() },
        cwd: dir,
        encoding: "utf8",
        timeout: 600000,
      },
    );
    if (!existsSync(rawWav)) {
      const lines = ((srv.stderr || "") + (srv.stdout || ""))
        .split("\n")
        .filter((l) => /exception|ERROR|FAILURE/i.test(l))
        .slice(0, 6);
      fail(`scsynth render failed${lines.length ? ":\n  " + lines.join("\n  ") : ""}`);
    }
    // Always cut the trailing render buffer, then gate on what remains.
    // Loose gates (textures with intentionally sparse events) use a wider window.
    let source = rawWav;
    if (opts.trim !== false) {
      const trimmed = join(dir, "trimmed.wav");
      trimTail(rawWav, trimmed, { keep: opts.trimKeep ?? 0.35 });
      source = trimmed;
    }
    const gateOpts = opts.gateLoose ? { silenceWindow: 6, silenceThresh: -55 } : {};
    const raw = probe(source, gateOpts);
    if (!raw.ok) {
      const why = [];
      if (raw.silenceStarts.length) why.push(`silence gap at ${raw.silenceStarts[0].toFixed(2)}s`);
      if (raw.peakDb !== null && raw.peakDb <= -60) why.push("rendered silence");
      if (raw.duration < 0.05) why.push("render is empty");
      if (Math.abs(raw.dc ?? 0) >= 0.02) why.push(`DC offset ${raw.dc}`);
      if (!Number.isFinite(raw.peakDb)) why.push("NaN in output");
      fail(
        `render failed quality gate: ${why.join(", ") || `file not ok (peak ${raw.peakDb} rms ${raw.rmsDb} lufs ${raw.lufs})`}`,
      );
    }
    if (opts.raw) {
      copyFileSync(source, opts.out);
      return { ...probe(opts.out), normalized: false };
    }
    normalize(source, opts.out, {
      lufs: opts.lufs,
      tp: opts.tp,
      fadeIn: opts.fadeIn,
      fadeOut: opts.fadeOut,
      gainDb: opts.gainDb,
      exact: opts.exact,
    });
    const gate = probe(opts.out, opts.gateLoose ? { silenceWindow: 6, silenceThresh: -55 } : {});
    if (!gate.ok) fail(`master failed quality gate on ${opts.out}`);
    // cache the verified master for identical future requests
    if (cacheEnabled() && !opts.out.includes(".hf-render-")) {
      try {
        mkdirSync(CACHE_DIR, { recursive: true });
        copyFileSync(opts.out, cachePathFor(key));
      } catch {
        /* cache write failures never block a render */
      }
    }
    return { ...gate, normalized: true, cached: false };
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

/** Turn nested JSON into a sclang literal string (objects -> Events). */
function toSC(value, _indent = "") {
  if (value === null || value === undefined) return "nil";
  if (typeof value === "number") return String(value);
  if (typeof value === "boolean") return value ? "true" : "false";
  if (typeof value === "string") return JSON.stringify(value);
  if (Array.isArray(value)) {
    return "[" + value.map((v) => toSC(v)).join(", ") + "]";
  }
  if (typeof value === "object") {
    const entries = Object.entries(value)
      .filter(([, v]) => v !== undefined)
      .map(([k, v]) => `${k}: ${toSC(v)}`);
    return "(" + entries.join(", ") + ")";
  }
  return "nil";
}

// ---------- commands ----------

function cmdDoctor() {
  const sc = findSC();
  const tool = (name) => {
    const r = spawnSync(name, ["-version"], { encoding: "utf8" });
    return r.status === 0;
  };
  let version = "";
  if (sc) {
    const v = spawnSync(sc.sclang, ["-v"], { env: spawnEnv(sc), encoding: "utf8", timeout: 60000 });
    version =
      String(v.stdout || v.stderr || "")
        .trim()
        .split("\n")[0] || "";
  }
  const report = {
    supercollider: sc ? "ok" : "missing",
    sclang: sc ? sc.sclang : "",
    scsynth: sc ? sc.scsynth : "",
    plugins: sc && sc.plugins ? sc.plugins : "",
    source: sc ? sc.source : "",
    version,
    ffmpeg: tool("ffmpeg") ? "ok" : "missing",
    ffprobe: tool("ffprobe") ? "ok" : "missing",
    hint: sc
      ? "ready — render with: node hf-sc.mjs sfx whoosh --out test.wav"
      : "install with: node hf-sc.mjs install   (or set HF_SC_PREFIX to an existing install)",
  };
  console.log(JSON.stringify(report, null, 2));
  if (!sc || report.ffmpeg === "missing") process.exit(1);
}

function cmdPresets() {
  const args = parseArgs(process.argv.slice(2));
  const sc = findSC();
  if (!sc) fail("SuperCollider not found — run install first");
  const dir = mkdtempSync(join(tmpdir(), "hf-presets-"));
  const conf = sclangConfig(sc, HF_SC_DIR);
  const scd = join(dir, "p.scd");
  writeFileSync(
    scd,
    `"[HF-SFX-BEGIN]".postln;\n` +
      `HFSfxSci.catalog.do({ |n| n.asString.postln });\n` +
      `"[HF-SFX-END]".postln;\n` +
      `"[HF-BGM-BEGIN]".postln;\n` +
      `HFBgm.styleNames.do({ |n| n.asString.postln });\n` +
      `"[HF-BGM-END]".postln;\n` +
      `"[HF-INS-BEGIN]".postln;\n` +
      `HFSynthLib.ensure;\n` +
      `HFSynthLib.defs.do({ |d| d.name.asString.postln });\n` +
      `"[HF-INS-END]".postln;\n` +
      `0.exit;\n`,
    "utf8",
  );
  const r = spawnSync(sc.sclang, ["-l", conf, scd], {
    env: { ...spawnEnv(sc), QT_QPA_PLATFORM: "offscreen" },
    cwd: dir,
    encoding: "utf8",
    timeout: 120000,
  });
  rmSync(dir, { recursive: true, force: true });
  const text = (r.stdout || "") + (r.stderr || "");
  const between = (a, b) => {
    const m = text.split(a)[1]?.split(b)[0] || "";
    return m
      .split("\n")
      .map((s) => s.trim())
      .filter(Boolean);
  };
  const out = {
    sfx: between("[HF-SFX-BEGIN]", "[HF-SFX-END]"),
    bgm: between("[HF-BGM-BEGIN]", "[HF-BGM-END]"),
    instruments: between("[HF-INS-BEGIN]", "[HF-INS-END]"),
  };
  const kind = args.kind;
  if (kind && out[kind]) console.log(JSON.stringify({ [kind]: out[kind] }, null, 2));
  else console.log(JSON.stringify(out, null, 2));
}

function optsFromArgs(args, defaults) {
  const duration = Number(args.duration ?? defaults.duration ?? 10);
  if (!Number.isFinite(duration) || duration <= 0 || duration > 7200)
    fail(`bad duration: ${args.duration}`);
  return {
    duration,
    seed: Number(args.seed ?? defaults.seed ?? 42),
    gainDb: Number(args.gain ?? 0),
    lufs: args.lufs !== undefined ? Number(args.lufs) : defaults.lufs,
    tp: args.tp !== undefined ? Number(args.tp) : -1.5,
    fadeIn: args["fade-in"] !== undefined ? Number(args["fade-in"]) : (defaults.fadeIn ?? 0),
    fadeOut: args["fade-out"] !== undefined ? Number(args["fade-out"]) : (defaults.fadeOut ?? 0),
    raw: !!args.raw,
    params: parseJsonArg(args.params, "--params"),
  };
}

function cmdSfx() {
  const args = parseArgs(process.argv.slice(2));
  const name = args._[1];
  if (!name || !args.out) fail("usage: sfx NAME --out file.wav [--duration s] [--params JSON]");
  const o = optsFromArgs(args, { duration: null, lufs: -18, fadeOut: 0.08 });
  const dur = o.params.dur ?? (args.duration !== undefined ? Number(args.duration) : null);
  const scd = [
    `HFScore.open(${dur ? String(Math.min(30, dur) + 2) : "10"}, (reverb: 0.35, delay: 0.1, seed: ${o.seed}));`,
    `HFSfxSci.event(HFScore.current, 0, ${JSON.stringify(name)}, ${toSC({ ...o.params, ...(dur ? { dur } : {}) })});`,
    `HFScore.current.save;`,
  ].join("\n");
  const isTexture = TEXTURE_PRESETS.has(name);
  const result = renderScore(scd, {
    ...o,
    trim: true,
    trimKeep: isTexture ? 0.5 : 0.35,
    gateLoose: isTexture,
    ...(dur ? { exact: dur + (isTexture ? 0.4 : 0) } : {}),
    out: resolveOut(args.out),
  });
  report(result, { name, kind: "sfx", ...o });
}

function cmdBgm() {
  const args = parseArgs(process.argv.slice(2));
  const style = args._[1];
  if (!style || !args.out) fail("usage: bgm STYLE --out file.wav --duration 120");
  const o = optsFromArgs(args, { duration: null, lufs: -16, fadeOut: 2.5 });
  if (args.duration === undefined) fail("bgm needs --duration (seconds)");
  const engine = o.params.reverbEngine || o.params.engine || "free";
  const ir = o.params.ir || "hall";
  const scd = [
    `HFScore.open(${o.duration}, (reverb: 0.4, delay: 0.15, reverbEngine: ${JSON.stringify(engine)}, ir: ${JSON.stringify(ir)}, seed: ${o.seed}));`,
    `HFBgm.style(HFScore.current, ${JSON.stringify(style)}, ${toSC({ ...o.params, duration: o.duration, seed: o.seed })});`,
    `HFScore.current.save;`,
  ].join("\n");
  const result = renderScore(scd, { ...o, exact: o.duration + 2, out: resolveOut(args.out) });
  report(result, { style, kind: "bgm", ...o });
}

function cmdShow() {
  const args = parseArgs(process.argv.slice(2));
  if (!args.out || !args.duration)
    fail("usage: show --out mix.wav --duration 180 [--cues f.json] [--bgm f.json]");
  const o = optsFromArgs(args, { lufs: -14, fadeOut: 3 });
  const bgm = parseJsonArg(args.bgm, "--bgm");
  const cues = parseJsonArg(args.cues, "--cues");
  if (!Array.isArray(cues)) fail("--cues must be a JSON array [{t, name, params?, gain_db?}]");
  const engine =
    (bgm.params && (bgm.params.reverbEngine || bgm.params.engine)) || bgm.engine || "free";
  const lines = [
    `HFScore.open(${o.duration}, (reverb: 0.4, delay: 0.15, reverbEngine: ${JSON.stringify(engine)}, seed: ${o.seed}));`,
  ];
  if (bgm.beats) {
    lines.push(
      `HFBgm.show(HFScore.current, ${toSC(bgm.beats)}, ${toSC({ ...bgm, beats: undefined, seed: o.seed })});`,
    );
  } else {
    lines.push(
      `HFBgm.style(HFScore.current, ${JSON.stringify(bgm.style || "cinematic")}, ${toSC({ ...bgm.params, duration: o.duration, seed: o.seed })});`,
    );
  }
  cues.forEach((c) => {
    if (typeof c.t !== "number" || !c.name) fail(`bad cue: ${JSON.stringify(c)}`);
    lines.push(
      `HFSfxSci.event(HFScore.current, ${c.t}, ${JSON.stringify(c.name)}, ${toSC({ ...(c.params || {}), gainDb: c.gain_db || 0 })});`,
    );
  });
  lines.push("HFScore.current.save;");
  const result = renderScore(lines.join("\n"), {
    ...o,
    exact: o.duration + 2,
    out: resolveOut(args.out),
  });
  report(result, { kind: "show", cues: cues.length, ...o });
}

function cmdRender() {
  const args = parseArgs(process.argv.slice(2));
  const file = args._[1];
  if ((!file && !args.eval) || !args.out) {
    fail(
      "usage: render patch.scd --out file.wav [--duration s]  |  render --eval 'CODE' --out f.wav",
    );
  }
  const o = optsFromArgs(args, { lufs: -16 });
  // --eval: the patch inline, no file. `freehand` is this path — the agent
  // is not limited to presets; any SuperCollider code renders through the
  // same gated, mastered pipeline.
  const code = args.eval ? String(args.eval) : readFileSync(file, "utf8");
  const result = renderScore(code, { ...o, out: resolveOut(args.out) });
  report(result, { kind: "render", patch: args.eval ? "<inline>" : file, ...o });
}

// freehand: an alias of render --eval that says what it does — total freedom.
function cmdFreehand() {
  const args = parseArgs(process.argv.slice(2));
  const code = args._.slice(1).join(" ");
  if (!code || !args.out) fail("usage: freehand 'CODE' --out file.wav [--duration s]");
  const o = optsFromArgs(args, { lufs: -16 });
  const result = renderScore(code, { ...o, out: resolveOut(args.out) });
  report(result, { kind: "freehand", ...o });
}

function cmdMix() {
  const args = parseArgs(process.argv.slice(2));
  if (!args.voice || !args.bed || !args.out) {
    fail(
      "usage: mix --voice narration.wav --bed soundtrack.wav --out mix.wav [--duck 6] [--lufs -14]",
    );
  }
  if (!existsSync(args.voice)) fail(`no voice file at ${args.voice}`);
  if (!existsSync(args.bed)) fail(`no bed file at ${args.bed}`);
  const out = mixVoice(resolve(args.voice), resolve(args.bed), resolveOut(args.out), {
    duck: args.duck !== undefined ? Number(args.duck) : 6,
    lufs: args.lufs !== undefined ? Number(args.lufs) : -14,
    tp: args.tp !== undefined ? Number(args.tp) : -1.5,
    deess: !args["no-deess"],
    fadeIn: args["fade-in"] !== undefined ? Number(args["fade-in"]) : 0,
    fadeOut: args["fade-out"] !== undefined ? Number(args["fade-out"]) : 0,
    pad: args.pad !== undefined ? Number(args.pad) : 0.12,
  });
  report(out, { kind: "mix", duck: args.duck ?? 6 });
}

// batch: render a job list in parallel. Jobs are the same options as the
// single-render commands, as a JSON array:
//   [{"cmd":"sfx","name":"whoosh","out":"a.wav"},
//    {"cmd":"bgm","style":"trap","out":"b.wav","duration":30}]
function cmdBatch() {
  const args = parseArgs(process.argv.slice(2));
  const file = args._[1];
  if (!file) fail("usage: batch jobs.json [--jobs 2]");
  if (!existsSync(file)) fail(`no job file at ${file}`);
  let jobs;
  try {
    jobs = JSON.parse(readFileSync(file, "utf8"));
  } catch (e) {
    fail(`bad jobs JSON: ${e.message}`);
  }
  if (!Array.isArray(jobs) || !jobs.length) fail("jobs.json must be a non-empty array");
  const jobsN = Math.max(1, Math.min(Number(args.jobs) || 2, 8));
  const cli = fileURLToPath(import.meta.url);
  let index = 0,
    failures = 0;
  const results = [];
  const worker = () =>
    new Promise((done) => {
      const step = () => {
        const i = index++;
        if (i >= jobs.length) return done();
        const job = jobs[i];
        const argv = [job.cmd];
        if (job.name) argv.push(job.name);
        if (job.style) argv.push(job.style);
        for (const [k, v] of Object.entries(job)) {
          if (["cmd", "name", "style"].includes(k)) continue;
          argv.push(`--${k}`, typeof v === "string" ? v : JSON.stringify(v));
        }
        argv.push("--json");
        const r = spawnSync("node", [cli, ...argv], { encoding: "utf8", timeout: 600000 });
        const ok = r.status === 0;
        if (!ok) failures++;
        let parsed = null;
        try {
          const lines = (r.stdout || "").trim().split("\n");
          parsed = JSON.parse(lines[lines.length - 1]);
        } catch {}
        results.push({
          ok,
          job,
          result: parsed,
          error: ok ? null : (r.stderr || r.stdout || "").split("\n").slice(-3).join("\n"),
        });
        console.error(
          `hf-sc batch ${i + 1}/${jobs.length} ${ok ? "ok" : "FAILED"} — ${job.out ?? job.name ?? job.style}`,
        );
        setImmediate(step);
      };
      setImmediate(step);
    });
  const workers = Array.from({ length: jobsN }, worker);
  Promise.all(workers).then(() => {
    const summary = { ok: failures === 0, total: jobs.length, failed: failures, results };
    const dest = args["results-file"] ? resolveOut(args["results-file"]) : null;
    if (dest) writeFileSync(dest, JSON.stringify(summary, null, 2));
    if (args.json) console.log(JSON.stringify({ ...summary, results: undefined }, null, 2));
    else
      console.log(
        `hf-sc: batch done — ${jobs.length - failures}/${jobs.length} renders ok${dest ? ` (results: ${dest})` : ""}`,
      );
    process.exit(failures ? 1 : 0);
  });
}

// selftest: a fast end-to-end confidence check — engine, gating, mastering,
// new-world texture, a modern style, caching, and (if installed) the TTS voice.
function cmdSelftest() {
  // the selftest verifies the cache, so it force-enables it for its own run
  const prevCache = process.env.HF_SC_CACHE;
  process.env.HF_SC_CACHE = "1";
  const t0 = Date.now();
  const out = join(tmpdir(), `hf-selftest-${Date.now()}`);
  mkdirSync(out, { recursive: true });
  const checks = [];
  const run = (name, fn) => {
    try {
      fn();
      checks.push({ name, ok: true });
      console.error(`hf-sc selftest: ${name} — ok`);
    } catch (e) {
      checks.push({ name, ok: false, error: String(e.message || e) });
      console.error(`hf-sc selftest: ${name} — FAIL: ${e.message}`);
    }
  };
  const assert = (cond, msg) => {
    if (!cond) throw new Error(msg);
  };
  // 1. doctor-level environment
  run("environment", () => {
    const sc = findSC();
    assert(sc, "SuperCollider not found");
    assert(spawnSync("ffmpeg", ["-version"]).status === 0, "ffmpeg missing");
  });
  // 2. classic one-shot + gates + mastering
  run("sfx-render", () => {
    const r = renderScore(
      [
        "HFScore.open(10, (reverb: 0.35, delay: 0.1));",
        'HFSfxSci.event(HFScore.current, 0, "whoosh", ());',
        "HFScore.current.save;",
      ].join("\n"),
      { duration: 10, lufs: -18, fadeOut: 0.08, out: join(out, "whoosh.wav") },
    );
    assert(r.duration > 0.3 && r.lufs !== null, "no verified output");
  });
  // 3. world texture (new layer) + a modern style (new bank)
  run("world-texture", () => {
    const r = renderScore(
      [
        "HFScore.open(10, (reverb: 0.4));",
        'HFSfxSci.event(HFScore.current, 0, "city_day", (dur: 5, amp: 0.5));',
        "HFScore.current.save;",
      ].join("\n"),
      { duration: 10, gateLoose: true, trimKeep: 0.5, out: join(out, "city.wav") },
    );
    assert(r.duration > 3, "texture too short");
  });
  run("modern-style", () => {
    const r = renderScore(
      [
        "HFScore.open(14, (reverb: 0.35));",
        'HFBgm.style(HFScore.current, "trap", (duration: 12, seed: 1));',
        "HFScore.current.save;",
      ].join("\n"),
      { duration: 14, exact: 14, lufs: -16, out: join(out, "trap.wav") },
    );
    assert(r.lufs !== null, "style render failed");
  });
  // 4. caching round-trip
  run("cache", () => {
    const code = [
      "HFScore.open(10);",
      'HFSfxSci.event(HFScore.current, 0, "click", ());',
      "HFScore.current.save;",
    ].join("\n");
    renderScore(code, { duration: 10, lufs: -18, out: join(out, "c1.wav") });
    const r2 = renderScore(code, { duration: 10, lufs: -18, out: join(out, "c2.wav") });
    assert(r2.cached === true, "second identical render was not cached");
  });
  // 5. freehand — any SuperCollider code path
  run("freehand", () => {
    const r = renderScore(
      `HFScore.open(8);
HFScore.current.instr("hf_bell", 0.2, (freq: 880, amp: 0.25, dur: 2));
HFScore.current.save;`,
      { duration: 8, lufs: -18, out: join(out, "free.wav") },
    );
    assert(r.duration > 1, "freehand render failed");
  });
  // 6. TTS (optional, not required for a pass)
  const ttsScript = join(HERE, "tts", "hf-tts.py");
  if (existsSync(ttsScript)) {
    const r = spawnSync("python3", [ttsScript, "doctor"], { encoding: "utf8", timeout: 120000 });
    const ok = r.status === 0;
    checks.push({
      name: "tts-voice",
      ok,
      error: ok ? null : (r.stderr || "").split("\n").slice(-1)[0],
    });
    console.error(`hf-sc selftest: tts-voice — ${ok ? "ok" : "missing (optional)"}`);
  }
  const failed = checks.filter((c) => !c.ok);
  const summary = {
    ok: failed.filter((c) => c.name !== "tts-voice").length === 0,
    seconds: Math.round((Date.now() - t0) / 100) / 10,
    checks,
    hint: failed.length ? "see the failing check above" : "everything works — render something",
  };
  console.log(JSON.stringify(summary, null, 2));
  rmSync(out, { recursive: true, force: true });
  if (prevCache !== undefined) process.env.HF_SC_CACHE = prevCache;
  else delete process.env.HF_SC_CACHE;
  process.exit(summary.ok ? 0 : 1);
}

function cmdNormalize() {
  const args = parseArgs(process.argv.slice(2));
  const file = args._[1];
  if (!file || !args.out)
    fail("usage: normalize IN --out F [--lufs -14] [--tp -1.5] [--fade-out 2]");
  if (!existsSync(file)) fail(`no file at ${file}`);
  const result = normalize(file, resolveOut(args.out), {
    lufs: args.lufs !== undefined ? Number(args.lufs) : -14,
    tp: args.tp !== undefined ? Number(args.tp) : -1.5,
    fadeIn: args["fade-in"] !== undefined ? Number(args["fade-in"]) : 0,
    fadeOut: args["fade-out"] !== undefined ? Number(args["fade-out"]) : 0,
  });
  report(result, { kind: "normalize", ...result });
}

function resolveOut(p) {
  const abs = isAbsolute(p) ? p : join(process.cwd(), p);
  mkdirSync(dirname(abs), { recursive: true });
  return abs;
}

function report(result, extra) {
  if (process.argv.includes("--json")) {
    console.log(
      JSON.stringify(
        {
          ok: true,
          ...extra,
          duration: round(result.duration),
          lufs: round(result.lufs),
          truePeakDb: round(result.truePeakDb ?? result.peakDb),
        },
        null,
        2,
      ),
    );
  } else {
    const f = round(result.duration);
    console.log(
      `hf-sc: ${extra.kind} ok -> ${f}s, ${round(result.lufs)} LUFS, ${round(result.truePeakDb ?? result.peakDb)} dBTP`,
    );
  }
}

const round = (x) => (typeof x === "number" ? Math.round(x * 100) / 100 : null);

// ---------- main ----------
const [cmd] = parseArgs(process.argv.slice(2))._;
switch (cmd) {
  case "doctor":
    cmdDoctor();
    break;
  case "presets":
    cmdPresets();
    break;
  case "sfx":
    cmdSfx();
    break;
  case "bgm":
    cmdBgm();
    break;
  case "show":
    cmdShow();
    break;
  case "render":
    cmdRender();
    break;
  case "freehand":
    cmdFreehand();
    break;
  case "mix":
    cmdMix();
    break;
  case "batch":
    cmdBatch();
    break;
  case "selftest":
    cmdSelftest();
    break;
  case "normalize":
    cmdNormalize();
    break;
  case "install": {
    const r = spawnSync(
      "bash",
      [
        join(HERE, "install-supercollider.sh"),
        ...(process.argv.includes("--user") ? ["--user"] : []),
      ],
      { stdio: "inherit" },
    );
    process.exit(r.status ?? 1);
    break;
  }
  default:
    console.log(usage());
    process.exit(cmd ? 1 : 0);
}
