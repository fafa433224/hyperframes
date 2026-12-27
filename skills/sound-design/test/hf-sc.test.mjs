// hf-sc.test.mjs — sound-design engine tests. Everything that needs SuperCollider
// is skipped when it is not installed (fresh CI machines), so the suite is safe to
// run everywhere; with an install present it exercises the real render pipeline.

import { spawnSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import test from "node:test";
import assert from "node:assert/strict";
import { existsSync } from "node:fs";

const HERE = new URL(".", import.meta.url).pathname;
const CLI = join(HERE, "..", "scripts", "hf-sc.mjs");

const hasSC = existsSync(join(HERE, "..", "scripts", "sc", "HFCore.sc"));
const hasFfmpeg = spawnSync("ffmpeg", ["-version"]).status === 0;

/** @param {string[]} args */
const run = (args) =>
  spawnSync(process.execPath, [CLI, ...args], { encoding: "utf8", timeout: 240000 });

test("skill ships its class library", { skip: !hasSC ? "no SC files" : false }, () => {
  for (const f of [
    "HFCore",
    "HFFX",
    "HFInstruments",
    "HFInstruments2",
    "HFDrums",
    "HFMusic",
    "HFSfx",
    "HFSfxNature",
    "HFSfxSci",
    "HFBgm",
    "HFShow",
    "HFGrain",
    "HFSpectral",
    "HFPhysical",
    "HFSpaces",
    "HFTuning",
  ]) {
    assert.ok(existsSync(join(HERE, "..", "scripts", "sc", `${f}.sc`)), `${f}.sc missing`);
  }
});

test(
  "quality: probe + normalize on a generated tone",
  { skip: !hasFfmpeg ? "no ffmpeg" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-q-"));
    try {
      const tone = join(dir, "tone.wav");
      const out = join(dir, "out.wav");
      spawnSync("ffmpeg", [
        "-y",
        "-f",
        "lavfi",
        "-i",
        "sine=frequency=440:duration=3",
        "-c:a",
        "pcm_s16le",
        tone,
      ]);
      const r = run(["normalize", tone, "--out", out, "--lufs", "-20", "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(Math.abs(report.lufs + 20) < 1.5, `lufs ${report.lufs} far from -20`);
      assert.ok(report.truePeakDb <= -1.2, `true peak ${report.truePeakDb} over ceiling`);
      assert.ok(Math.abs(report.duration - 3) < 0.2, "duration drifted");
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test("doctor reports an install or a hint", () => {
  const r = run(["doctor"]);
  const ok = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
  assert.equal(typeof ok.supercollider, "string");
  if (ok.supercollider === "ok") {
    assert.ok(ok.sclang.length > 0);
    assert.match(ok.version, /3\.\d+/);
  } else {
    assert.ok(ok.hint.includes("install"));
  }
});

test(
  "presets list the catalogs",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const r = run(["presets"]);
    assert.equal(r.status, 0, r.stderr);
    const cats = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
    assert.ok(cats.sfx.length >= 80, `only ${cats.sfx.length} sfx presets`);
    assert.ok(cats.bgm.length >= 15, `only ${cats.bgm.length} bgm styles`);
    assert.ok(cats.instruments.length >= 60, `only ${cats.instruments.length} instruments`);
    for (const must of ["whoosh", "impact_bass_1", "glitch_1", "chime", "typing", "riser"]) {
      assert.ok(cats.sfx.includes(must), `missing compatibility preset ${must}`);
    }
  },
);

test(
  "sfx render goes through the full pipeline",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-s-"));
    try {
      const out = join(dir, "whoosh.wav");
      const r = run(["sfx", "whoosh", "--out", out, "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(report.duration > 0.4 && report.duration < 3, `whoosh duration ${report.duration}`);
      assert.ok(report.lufs <= -16 && report.lufs >= -21, `whoosh lufs ${report.lufs}`);
      assert.ok(report.truePeakDb <= -1.2, "true peak over ceiling");
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "bgm render matches duration and targets",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-b-"));
    try {
      const out = join(dir, "bgm.wav");
      const r = run(["bgm", "lofi", "--out", out, "--duration", "12", "--seed", "3", "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(Math.abs(report.duration - 14) < 2.5, `bgm duration ${report.duration}`);
      assert.ok(report.lufs <= -14 && report.lufs >= -18, `bgm lufs ${report.lufs}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

// ——— the expansion: world layer, street/club styles, voice, freedom ————————

test(
  "presets include the world layer and modern styles",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const r = run(["presets"]);
    const cats = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
    assert.ok(cats.sfx.length >= 200, `only ${cats.sfx.length} sfx presets`);
    assert.ok(cats.bgm.length >= 40, `only ${cats.bgm.length} bgm styles`);
    for (const must of [
      "city_day",
      "crowd_cheer",
      "footsteps_gravel",
      "avalanche",
      "phone_ring",
      "clock_chime",
      "horse_gallop",
      "door_creak",
      "train_pass",
    ]) {
      assert.ok(cats.sfx.includes(must), `missing world preset ${must}`);
    }
    for (const must of [
      "trap",
      "drill",
      "afrobeats",
      "amapiano",
      "dancehall",
      "reggaeton",
      "gospel",
      "baroque",
      "koto_japan",
      "guzheng_china",
      "bollywood",
      "klezmer",
      "tango",
      "salsa",
    ]) {
      assert.ok(cats.bgm.includes(must), `missing modern style ${must}`);
    }
  },
);

test(
  "world texture renders and holds duration",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-w-"));
    try {
      const out = join(dir, "city.wav");
      const r = run(["sfx", "city_day", "--out", out, "--duration", "5", "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(report.duration > 4, `city_day duration ${report.duration}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "a modern style renders (trap)",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-t-"));
    try {
      const out = join(dir, "trap.wav");
      const r = run(["bgm", "trap", "--out", out, "--duration", "14", "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(Math.abs(report.duration - 16) < 3, `trap duration ${report.duration}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "freehand: any SuperCollider code, inline",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-f-"));
    try {
      const out = join(dir, "free.wav");
      const code =
        "HFScore.open(6); HFScore.current.instr(\\hf_bell, 0.2, (freq: 880, amp: 0.25, dur: 2)); HFScore.current.save;";
      const r = run(["freehand", code, "--out", out, "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(report.duration > 0.5, `freehand duration ${report.duration}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "freehand: a brand-new custom instrument via def_",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-c-"));
    try {
      const out = join(dir, "custom.wav");
      const code = [
        "HFScore.open(8, (reverb: 0.5));",
        "HFScore.current.def_(SynthDef(\\x_test, { |freq = 660, amp = 0.3, dur = 2, out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|",
        "  var env = EnvGen.ar(Env.perc(0.004, dur, 1, -3), doneAction: 2);",
        "  var sig = Pan2.ar(SinOsc.ar(freq) * env * 0.5, 0);",
        "  HFOut.mix(sig, out, revBus, dlyBus, amp, rev, dly, gainDb); }));",
        "HFScore.current.instr(\\x_test, 0.2, (freq: 660, dur: 2));",
        "HFScore.current.instr(\\x_test, 0.8, (freq: 990, dur: 2));",
        "HFScore.current.save;",
      ].join(" ");
      const r = run(["freehand", code, "--out", out, "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(report.duration > 0.5, `custom def duration ${report.duration}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "mix: voice over bed with ducking and mastering",
  { skip: !(run(["doctor"]).status === 0 || !hasFfmpeg) ? "SuperCollider not installed" : false },
  () => {
    const dir = mkdtempSync(join(tmpdir(), "hf-m-"));
    try {
      const bed = join(dir, "bed.wav");
      const voice = join(dir, "voice.wav");
      const out = join(dir, "mix.wav");
      assert.equal(run(["bgm", "lofi", "--out", bed, "--duration", "10", "--json"]).status, 0);
      spawnSync("ffmpeg", [
        "-y",
        "-f",
        "lavfi",
        "-i",
        "sine=frequency=300:duration=4",
        "-c:a",
        "pcm_s16le",
        voice,
      ]);
      const r = run(["mix", "--voice", voice, "--bed", bed, "--out", out, "--json"]);
      assert.equal(r.status, 0, r.stderr);
      const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
      assert.ok(Math.abs(report.lufs + 14) < 1.5, `mix lufs ${report.lufs}`);
      assert.ok(report.duration >= 9, `mix duration ${report.duration}`);
    } finally {
      rmSync(dir, { recursive: true, force: true });
    }
  },
);

test(
  "selftest passes end to end",
  { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false },
  () => {
    const r = run(["selftest"]);
    assert.equal(r.status, 0, (r.stdout || r.stderr).slice(-500));
    const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
    assert.equal(report.ok, true);
    const names = report.checks.map((c) => c.name);
    for (const must of [
      "environment",
      "sfx-render",
      "world-texture",
      "modern-style",
      "cache",
      "freehand",
    ]) {
      assert.ok(names.includes(must), `selftest missing ${must}`);
    }
  },
);

test("the python bindings import and locate the engine", () => {
  const r = spawnSync(
    "python3",
    [
      "-c",
      "import sys; sys.path.insert(0, '" +
        join(HERE, "..", "..", "..", "bindings", "python") +
        "');" +
        "from hf_sc import SoundDesign;" +
        "sd = SoundDesign();" +
        "assert sd.cli.exists();" +
        "print('ok')",
    ],
    { encoding: "utf8", timeout: 60000 },
  );
  assert.equal(r.status, 0, r.stderr);
  assert.match(r.stdout, /ok/);
});

test("the Kokoro voice is optional but never silently broken", () => {
  const tts = join(HERE, "..", "scripts", "tts", "hf-tts.py");
  assert.ok(existsSync(tts), "hf-tts.py missing");
  const r = spawnSync("python3", [tts, "doctor"], { encoding: "utf8", timeout: 180000 });
  // either ready or a structured "missing with hint" — never a crash
  const report = JSON.parse((r.stdout || "").slice((r.stdout || "").indexOf("{")));
  assert.ok(report.ready === true || report.ready === false);
  assert.ok(report.ready === true || String(report.hint || "").includes("install-tts"));
});
