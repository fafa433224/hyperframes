// quality.mjs — measure and master rendered audio with FFmpeg:
//   probe      duration / peak / RMS / LUFS / true peak / silence gaps
//   normalize  two-pass EBU R128 loudness to a target, with true-peak ceiling and
//              optional fades, then re-verified — the file that lands is the file
//              that was checked. This is what keeps every render inside the
//              HyperFrames audio rules (-16..-14 LUFS, -1 dBTP, no clipping, no silence).

import "./windows-exe-search.mjs";
import { spawnSync } from "node:child_process";
import { existsSync, statSync, unlinkSync } from "node:fs";

/** @param {string[]} args */
function ffmpeg(args) {
  return spawnSync("ffmpeg", ["-hide_banner", "-nostdin", ...args], { encoding: "utf8" });
}

/** @param {string} file */
export function probeDuration(file) {
  const r = spawnSync(
    "ffprobe",
    ["-v", "error", "-show_entries", "format=duration", "-of", "default=nw=1:nk=1", file],
    { encoding: "utf8" },
  );
  const d = Number.parseFloat(String(r.stdout || "").trim());
  return Number.isFinite(d) ? d : null;
}

/** Full loudness/peak/silence probe. @param {string} file
 *  @param {{silenceWindow?: number, silenceThresh?: number}} [opts] */
export function probe(file, opts = {}) {
  const silenceWindow = opts.silenceWindow ?? 1.5;
  const silenceThresh = opts.silenceThresh ?? -45;
  if (!existsSync(file) || statSync(file).size === 0) {
    throw new Error(`no audio file at ${file}`);
  }
  const duration = probeDuration(file);
  if (duration === null) throw new Error(`cannot probe ${file} (ffprobe failed or not audio)`);
  const r = ffmpeg([
    "-i",
    file,
    "-af",
    `silencedetect=noise=${silenceThresh}dB:d=${silenceWindow},astats=measure_overall=Peak_level+RMS_level+DC_offset:measure_perchannel=none,ebur128=peak=true`,
    "-f",
    "null",
    "-",
  ]);
  const text = (r.stderr || "") + (r.stdout || "");
  const grab = (re) => {
    const m = text.match(re);
    return m ? Number.parseFloat(m[1]) : null;
  };
  const peakDb = grab(/Peak level dB:\s*(-?[\d.]+)/);
  const rmsDb = grab(/RMS level dB:\s*(-?[\d.]+)/);
  const dc = grab(/DC offset:\s*(-?[\d.]+)/);
  // read the ebur128 SUMMARY block, not the momentary progress lines
  const lufs = grab(/Integrated loudness:\s*\n\s*I:\s*(-?[\d.]+)/);
  const lra = grab(/Loudness range:\s*\n\s*LRA:\s*(-?[\d.]+)/);
  const tp = grab(/True peak:\s*\n\s*Peak:\s*(-?[\d.]+)/);
  const silences = [...text.matchAll(/silence_start: (-?[\d.]+)/g)].map((m) => Number(m[1]));
  // NaN detection: only the real thing — astats reports "-nan" levels when the
  // audio itself contains NaN samples. (ffmpeg prints -inf/nan in ebur128
  // progress lines for ordinary digital silence; that is not an error.)
  const hasNan =
    /(?:Peak|RMS|Crest|Flat) level dB:\s*-?nan/i.test(text) ||
    /Integrated loudness:\s*\n\s*I:\s*-?nan/i.test(text);
  return {
    file,
    duration,
    peakDb,
    rmsDb,
    dc,
    lufs,
    lra,
    truePeakDb: tp,
    silenceStarts: silences,
    ok:
      Number.isFinite(duration) &&
      duration > 0.2 &&
      peakDb !== null &&
      peakDb > -60 &&
      !hasNan &&
      silences.length === 0 &&
      (dc === null || Math.abs(dc) < 0.02),
  };
}

/** Trim trailing silence (keeps up to `keep` seconds of ring) so a one-shot lands
 *  tight against its picture. Returns the path written (may equal inPath). */
export function trimTail(inPath, outPath, { keep = 0.35, threshold = -45 } = {}) {
  const r = ffmpeg([
    "-y",
    "-i",
    inPath,
    "-af",
    `areverse,silenceremove=start_periods=1:start_threshold=${threshold}dB:start_silence=${Math.max(0, keep - 0.05).toFixed(2)},areverse`,
    "-c:a",
    "pcm_f32le",
    outPath,
  ]);
  if (r.status !== 0)
    throw new Error("ffmpeg trim failed: " + (r.stderr || "").split("\n").slice(-3).join(" "));
  const before = probeDuration(inPath);
  const after = probeDuration(outPath);
  return {
    path: outPath,
    trimmed: before !== null && after !== null && after < before - 0.05 ? before - after : 0,
  };
}

/**
 * Two-pass EBU R128 normalization with a corrective third pass when linear
 * mode drifts (wide-LRA material undershoots), and a true-peak safety
 * limiter so the measured ceiling actually lands at or under `tp`.
 * @param {string} inPath
 * @param {string} outPath
 * @param {{lufs?: number, tp?: number, fadeIn?: number, fadeOut?: number, gainDb?: number, exact?: number}} opts
 */
export function normalize(inPath, outPath, opts = {}) {
  const lufs = opts.lufs ?? -14;
  const tp = opts.tp ?? -1.5;
  const fadeIn = opts.fadeIn ?? 0;
  const fadeOut = opts.fadeOut ?? 0;
  const gainDb = opts.gainDb ?? 0;
  const pre = probe(inPath);
  if (pre.lufs === null) throw new Error("cannot measure loudness of " + inPath);
  // pass 1: measure
  const m1 = ffmpeg([
    "-i",
    inPath,
    "-af",
    `loudnorm=I=${lufs}:TP=${tp}:LRA=11:print_format=json`,
    "-f",
    "null",
    "-",
  ]);
  const jm = /[\s\S]*\{[\s\S]*\}/.exec(m1.stderr || "");
  let measured = null;
  if (jm) {
    try {
      const jsonStart = jm[0].indexOf("{");
      measured = JSON.parse(jm[0].slice(jsonStart));
    } catch {}
  }
  if (!measured || !measured.input_i) throw new Error("loudnorm measurement failed");
  // very short or near-silent material measures -inf: linear mode would blow up.
  // Fall back to dynamic single-pass for those.
  const inputI = Number(measured.input_i);
  const usable =
    Number.isFinite(inputI) && inputI > -70 && Number.isFinite(Number(measured.input_tp));
  if (!usable) measured = null;

  /** run the apply filter chain; @param {number} [extraGain] corrective
   *  post-gain — applied AFTER loudnorm so it is not re-tracked away */
  const apply = (extraGain) => {
    const filters = [];
    if (gainDb !== 0) filters.push(`volume=${gainDb}dB`);
    filters.push(
      measured
        ? `loudnorm=I=${lufs}:TP=${tp}:LRA=11:measured_I=${measured.input_i}:measured_TP=${measured.input_tp}:measured_LRA=${measured.input_lra}:measured_thresh=${measured.input_thresh}:offset=${measured.target_offset}:linear=true:print_format=none`
        : `loudnorm=I=${lufs}:TP=${tp}:LRA=11:print_format=none`,
    );
    if (extraGain) filters.push(`volume=${extraGain.toFixed(2)}dB`);
    if (fadeIn > 0) filters.push(`afade=t=in:st=0:d=${fadeIn}`);
    const dur = pre.duration;
    if (fadeOut > 0 && dur) {
      filters.push(`afade=t=out:st=${Math.max(0, dur - fadeOut).toFixed(3)}:d=${fadeOut}`);
    }
    // true-peak safety: hard-limit just below the ceiling so measured TP
    // never overshoots (loudnorm's linear mode can miss by up to ~1 dB)
    const limit = Math.pow(10, tp / 20) * 0.985;
    filters.push(`alimiter=limit=${limit.toFixed(5)}:level=false:attack=1:release=20`);
    const r = ffmpeg([
      "-y",
      "-i",
      inPath,
      "-af",
      filters.join(","),
      ...(opts.exact ? ["-t", String(opts.exact)] : []),
      "-ar",
      "48000",
      "-c:a",
      "pcm_s16le",
      outPath,
    ]);
    if (r.status !== 0)
      throw new Error(
        "ffmpeg normalize failed: " + (r.stderr || "").split("\n").slice(-4).join(" "),
      );
  };

  apply(0);
  let out = probe(outPath);
  // corrective pass: linear loudnorm drifts on wide-LRA material (quiet
  // intros); re-apply with the missing dB as pre-gain, then re-verify.
  if (out.lufs !== null && Math.abs(out.lufs - lufs) > 1.0) {
    apply(lufs - out.lufs);
    out = probe(outPath);
  }
  return out;
}

/** Suggest a placement gain (dB) so a cue sits `over` dB above the bed. */
export function cueGain(sfxLoudness, bedLoudness, over = 4) {
  if (sfxLoudness === null || bedLoudness === null) return 0;
  return Math.round((bedLoudness - sfxLoudness + over) * 10) / 10;
}

/** True when the ffmpeg build carries a given filter (probed once per process). */
const filterCache = new Map();
function hasFilter(name) {
  if (filterCache.has(name)) return filterCache.get(name);
  const r = spawnSync("ffmpeg", ["-hide_banner", "-nostdin", "-filters"], { encoding: "utf8" });
  const ok = r.status === 0 && new RegExp(`\\s${name}\\s`).test(r.stdout || "");
  filterCache.set(name, ok);
  return ok;
}

/**
 * Mix a narration track over a music/effects bed with sidechain ducking — the
 * single biggest "listening quality" move for voice-led video: the bed breathes
 * out of the way whenever the voice speaks, and the result is mastered to spec.
 *
 * The voice itself gets a broadcast polish chain (rumble cut, de-ess, presence)
 * before mixing, de-ess skipped automatically when the filter is unavailable.
 *
 * @param {string} voicePath
 * @param {string} bedPath
 * @param {string} outPath
 * @param {{duck?: number, lufs?: number, tp?: number, deess?: boolean,
 *          fadeIn?: number, fadeOut?: number, pad?: number}} opts
 */
export function mixVoice(voicePath, bedPath, outPath, opts = {}) {
  const duck = opts.duck ?? 6; // dB the bed dips under speech
  const lufs = opts.lufs ?? -14; // final mix loudness
  const tp = opts.tp ?? -1.5;
  const pad = opts.pad ?? 0.12; // lead-in silence before the voice
  if (!existsSync(voicePath)) throw new Error(`no voice file at ${voicePath}`);
  if (!existsSync(bedPath)) throw new Error(`no bed file at ${bedPath}`);

  // voice polish: rumble cut, de-ess, presence lift for speech clarity.
  // deesser takes normalized frequency (fraction of the sample rate, 48 kHz here)
  const vFilters = ["highpass=f=70"];
  if ((opts.deess ?? true) && hasFilter("deesser")) {
    vFilters.push("deesser=i=0.5:m=0.5:f=0.135");
  }
  vFilters.push("equalizer=f=3000:t=q:w=2:g=1.5", "equalizer=f=6500:t=q:w=2:g=1");
  const voiceChain = vFilters.join(",");

  // pad the voice to the bed's length so amix keeps the bed's timeline
  const bedDur = probeDuration(bedPath) ?? 0;
  const padPart = `adelay=${Math.round(pad * 1000)}|${Math.round(pad * 1000)}`;
  const voicePart =
    bedDur > 0
      ? `${padPart},${voiceChain},apad=whole_dur=${bedDur.toFixed(3)}`
      : `${padPart},${voiceChain},apad`;

  // sidechain ducking: the bed compresses while the voice speaks.
  const ratio = Math.max(2, Math.min(20, duck));
  const mkGraph = (amixTail) =>
    [
      `[0:a]${voicePart}[voice];`,
      `[1:a]anull[bedraw];`,
      `[bedraw][voice]sidechaincompress=threshold=0.05:ratio=${ratio}:attack=8:release=400:makeup=1:link=average[bed];`,
      `[voice][bed]${amixTail}`,
    ].join("");
  const tmp = `${outPath}.mix.wav`;
  const run = (graph) =>
    ffmpeg([
      "-y",
      "-i",
      voicePath,
      "-i",
      bedPath,
      "-filter_complex",
      graph,
      "-map",
      "[mix]",
      "-c:a",
      "pcm_f32le",
      tmp,
    ]);
  let r1 = run(mkGraph("amix=inputs=2:duration=longest:dropout_transition=0:normalize=0[mix]"));
  if (r1.status !== 0) {
    // older ffmpeg without amix normalize option
    r1 = run(mkGraph("amix=inputs=2:duration=longest:dropout_transition=0[mix]"));
    if (r1.status !== 0) {
      throw new Error("mix failed: " + (r1.stderr || "").split("\n").slice(-4).join(" "));
    }
  }
  // master the mix to spec (reuse the verified normalizer), then land it
  const out = normalize(tmp, outPath, {
    lufs,
    tp,
    fadeIn: opts.fadeIn ?? 0,
    fadeOut: opts.fadeOut ?? 0,
  });
  try {
    unlinkSync(tmp);
  } catch {}
  return out;
}
