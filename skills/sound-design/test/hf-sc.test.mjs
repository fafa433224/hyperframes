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
const run = (args) => spawnSync(process.execPath, [CLI, ...args], { encoding: "utf8", timeout: 240000 });

test("skill ships its class library", { skip: !hasSC ? "no SC files" : false }, () => {
  for (const f of ["HFCore", "HFFX", "HFInstruments", "HFInstruments2", "HFDrums", "HFMusic",
    "HFSfx", "HFSfxNature", "HFSfxSci", "HFBgm", "HFShow", "HFGrain", "HFSpectral",
    "HFPhysical", "HFSpaces", "HFTuning"]) {
    assert.ok(existsSync(join(HERE, "..", "scripts", "sc", `${f}.sc`)), `${f}.sc missing`);
  }
});

test("quality: probe + normalize on a generated tone", { skip: !hasFfmpeg ? "no ffmpeg" : false }, () => {
  const dir = mkdtempSync(join(tmpdir(), "hf-q-"));
  try {
    const tone = join(dir, "tone.wav");
    const out = join(dir, "out.wav");
    spawnSync("ffmpeg", ["-y", "-f", "lavfi", "-i", "sine=frequency=440:duration=3", "-c:a", "pcm_s16le", tone]);
    const r = run(["normalize", tone, "--out", out, "--lufs", "-20", "--json"]);
    assert.equal(r.status, 0, r.stderr);
    const report = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
    assert.ok(Math.abs(report.lufs + 20) < 1.5, `lufs ${report.lufs} far from -20`);
    assert.ok(report.truePeakDb <= -1.2, `true peak ${report.truePeakDb} over ceiling`);
    assert.ok(Math.abs(report.duration - 3) < 0.2, "duration drifted");
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});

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

test("presets list the catalogs", { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false }, () => {
  const r = run(["presets"]);
  assert.equal(r.status, 0, r.stderr);
  const cats = JSON.parse(r.stdout.slice(r.stdout.indexOf("{")));
  assert.ok(cats.sfx.length >= 80, `only ${cats.sfx.length} sfx presets`);
  assert.ok(cats.bgm.length >= 15, `only ${cats.bgm.length} bgm styles`);
  assert.ok(cats.instruments.length >= 60, `only ${cats.instruments.length} instruments`);
  for (const must of ["whoosh", "impact_bass_1", "glitch_1", "chime", "typing", "riser"]) {
    assert.ok(cats.sfx.includes(must), `missing compatibility preset ${must}`);
  }
});

test("sfx render goes through the full pipeline", { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false }, () => {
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
});

test("bgm render matches duration and targets", { skip: !(run(["doctor"]).status === 0) ? "SuperCollider not installed" : false }, () => {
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
});
