// HFInstruments — the melodic instrument bank. Core UGens only, except where a plugin
// flavor is marked and detected at build time.
//
// Voice contract (every instrument):
//   freq, amp, pan, dur          musical controls
//   out, revBus, dlyBus          routing (master bus 2, reverb 4, delay 6)
//   rev, dly                     send amounts 0..1
//   gainDb                       per-note trim
// Every voice has an amplitude envelope that always ends with doneAction: 2, so nothing
// in a non-realtime render ever dangles or clicks.

HFOut {
        *mix { |sig, out = 2, revBus = 4, dlyBus = 6, amp = 0.2, rev = 0.25, dly = 0, gainDb = 0|
                var a = amp * (10 ** (gainDb * 0.05));
                Out.ar(out, sig * a);
                Out.ar(revBus, sig * (a * rev));
                Out.ar(dlyBus, sig * (a * dly));
        }
}

HFInstruments {
        *defs {
                var defs = [
                        // ---- Pianos / keys -----------------------------------------------------------
                        SynthDef(\hf_piano, { |freq = 440, amp = 0.3, pan = 0, dur = 1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.22, dly = 0, gainDb = 0, bright = 0.5|
                                var idx, car, body, strike, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.35, 0.22, 0], [0.004, 0.09, (dur - 0.35).max(0.02), 0.22], -3.2), doneAction: 2);
                                idx = freq * (2.5 + (bright * 3.5)) * EnvGen.ar(Env.perc(0.001, 0.4, 1, -5));
                                car = SinOsc.ar(freq + (SinOsc.ar(freq * 3.017) * idx));
                                body = SinOsc.ar(freq * 2.003) * 0.22 + (SinOsc.ar(freq * 4.01) * 0.07);
                                strike = BPF.ar(WhiteNoise.ar, 2500 + (bright * 3000), 1.2) * EnvGen.ar(Env.perc(0.0008, 0.028, 0.5));
                                sig = (car * 0.55 + body + strike) * env;
                                sig = LPF.ar(sig, 3000 + (bright * 5500));
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_epiano, { |freq = 440, amp = 0.3, pan = 0, dur = 1.5, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.25, dly = 0.05, gainDb = 0, bright = 0.5|
                                var tine, body, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.5, 0.3, 0], [0.003, 0.25, (dur - 0.7).max(0.05), 0.4], -2.5), doneAction: 2);
                                tine = SinOsc.ar(freq + (SinOsc.ar(freq * 6.91) * (freq * 2.2 * EnvGen.ar(Env.perc(0.001, 0.14, 1, -7)))));
                                body = SinOsc.ar(freq) * 0.8 + (SinOsc.ar(freq * 2.002) * 0.2);
                                sig = (tine * 0.5 + body * 0.6) * env;
                                sig = sig * (0.85 + (SinOsc.ar(4.6) * 0.12));  // tine tremolo
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_organ, { |freq = 440, amp = 0.22, pan = 0, dur = 2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.3, dly = 0, gainDb = 0|
                                var partials, ratios, amps, env, sig, leslie;
                                ratios = [0.5, 1, 2, 3, 4, 8];
                                amps = [0.35, 1.0, 0.5, 0.22, 0.28, 0.12];
                                env = EnvGen.ar(Env([0, 1, 1, 0], [0.02, (dur - 0.1).max(0.05), 0.1]), doneAction: 2);
                                leslie = SinOsc.ar(0.7).range(-0.4, 0.4);
                                sig = Mix(SinOsc.ar(freq * ratios) * amps) * 0.22 * env;
                                sig = sig * (0.9 + (SinOsc.kr(5.2) * 0.08));
                                HFOut.mix(Pan2.ar(sig, pan + (leslie * 0.2)), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Bells / mallets ---------------------------------------------------------
                        SynthDef(\hf_music_box, { |freq = 880, amp = 0.28, pan = 0, dur = 1.2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.35, dly = 0, gainDb = 0|
                                var mod, car, env, sig;
                                env = EnvGen.ar(Env.perc(0.002, (dur * 0.75).max(0.5), 1, -4.5), doneAction: 2);
                                mod = SinOsc.ar(freq * 3.53) * (freq * 1.6 * EnvGen.ar(Env.perc(0.001, 0.12, 1, -6)));
                                car = SinOsc.ar(freq + mod) + (SinOsc.ar(freq * 2.01) * 0.25);
                                sig = car * env * 0.7;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_bell, { |freq = 660, amp = 0.25, pan = 0, dur = 3, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.45, dly = 0, gainDb = 0|
                                var env, sig, pair1, pair2;
                                env = EnvGen.ar(Env.perc(0.001, dur.max(1), 1, -3.4), doneAction: 2);
                                pair1 = SinOsc.ar(freq) + (SinOsc.ar(freq * 1.41) * 0.55);
                                pair2 = SinOsc.ar(freq * 2.71) * 0.35 + (SinOsc.ar(freq * 4.05) * 0.18);
                                sig = (pair1 + pair2) * env * 0.5;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_marimba, { |freq = 440, amp = 0.32, pan = 0, dur = 0.8, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0, hard = 0.6|
                                var env, sig, strike;
                                env = EnvGen.ar(Env.perc(0.002, (dur * 0.6).max(0.3), 1, -4), doneAction: 2);
                                strike = BPF.ar(WhiteNoise.ar, freq * 4.5, 1.5) * EnvGen.ar(Env.perc(0.0006, 0.012, hard * 0.4));
                                sig = ((SinOsc.ar(freq) * 1) + (SinOsc.ar(freq * 3.93) * 0.22) + strike) * env * 0.8;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_vibraphone, { |freq = 660, amp = 0.26, pan = 0, dur = 2.5, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.3, dly = 0, gainDb = 0|
                                var env, sig, trem;
                                env = EnvGen.ar(Env.perc(0.003, dur.max(0.5), 1, -3.2), doneAction: 2);
                                trem = 0.72 + (SinOsc.ar(4.7, 0, 0.25));
                                sig = Mix([SinOsc.ar(freq), SinOsc.ar(freq * 4) * 0.24, SinOsc.ar(freq * 9.6) * 0.09]) * env * trem * 0.65;
                                HFOut.mix(Pan2.ar(sig, pan + (SinOsc.ar(4.7, 0, 0.25) * 0.3)), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_glockenspiel, { |freq = 1320, amp = 0.22, pan = 0, dur = 1.6, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.35, dly = 0, gainDb = 0|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.001, dur.max(0.4), 1, -4.2), doneAction: 2);
                                sig = (SinOsc.ar(freq) + (SinOsc.ar(freq * 5.4) * 0.3) + (SinOsc.ar(freq * 13.3) * 0.08)) * env * 0.6;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Plucked ------------------------------------------------------------------
                        SynthDef(\hf_pluck, { |freq = 330, amp = 0.3, pan = 0, dur = 1.2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.25, dly = 0, gainDb = 0, damp = 5000|
                                var exc, string, sig, env, dScale;
                                env = EnvGen.ar(Env([0, 1, 0], [0.001, dur.max(0.2)]), doneAction: 2);
                                // the pick: filtered noise burst
                                exc = BPF.ar(WhiteNoise.ar, freq * 3, 0.9) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9));
                                // the string: a Klank resonator bank (biquad Ringz partials —
                                // no delay-line feedback buffer, so nothing can inherit heap
                                // garbage in NRT, and every pitch rings loud and in tune).
                                dScale = dur.clip(0.5, 3);
                                string = Klank.ar(`[
                                        [freq, freq * 2.01, freq * 3.03, freq * 4.08],
                                        [1, 0.55, 0.32, 0.18],
                                        [dScale, dScale * 0.7, dScale * 0.5, dScale * 0.35]
                                ], exc) * 0.3;
                                sig = HPF.ar(LPF.ar(string, damp), 70) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_harp, { |freq = 550, amp = 0.24, pan = 0, dur = 2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.4, dly = 0, gainDb = 0|
                                var exc, string, sig, env, dScale;
                                env = EnvGen.ar(Env([0, 1, 0], [0.001, dur.max(0.3)]), doneAction: 2);
                                exc = BPF.ar(WhiteNoise.ar, freq * 4, 0.9) * EnvGen.ar(Env.perc(0.0005, 0.01, 0.7));
                                // Klank resonator bank: glissando harp partials, no feedback buffers
                                dScale = dur.clip(0.8, 4);
                                string = Klank.ar(`[
                                        [freq, freq * 2.005, freq * 2.99, freq * 4.2, freq * 6.3],
                                        [1, 0.6, 0.35, 0.2, 0.1],
                                        [dScale, dScale * 0.8, dScale * 0.6, dScale * 0.45, dScale * 0.3]
                                ], exc) * 0.3;
                                sig = HPF.ar(LPF.ar(string, 7000), 90) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Strings / pads ------------------------------------------------------------
                        SynthDef(\hf_strings, { |freq = 220, amp = 0.22, pan = 0, dur = 2.5, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.35, dly = 0, gainDb = 0, bright = 0.55|
                                var saws, vib, bow, env, sig;
                                env = EnvGen.ar(Env([0, 0.55, 1, 0.85, 0], [0.22, 0.5, (dur - 1.2).max(0.1), 0.45], 2), doneAction: 2);
                                vib = SinOsc.ar(5.3) * XLine.ar(0.3, 4.2, 0.9) * freq.reciprocal * 12;
                                saws = LFSaw.ar(freq * [0.997, 1, 1.004] + vib, mul: [0.4, 0.5, 0.4]).sum
                                        + (LFSaw.ar(freq * 0.5, mul: 0.25));
                                bow = BPF.ar(WhiteNoise.ar, 3200, 0.8) * EnvGen.ar(Env.perc(0.06, 0.22, 0.06));
                                sig = (saws * 0.25 + bow) * env;
                                sig = LPF.ar(sig, 900 + (bright * 3800));
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_pad_warm, { |freq = 220, amp = 0.2, pan = 0, dur = 4, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.4, dly = 0.1, gainDb = 0, bright = 0.45|
                                var detunes, saws, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.8, 0], [1.1, (dur - 1.9).max(0.1), 1.2], [2, 0, -2]), doneAction: 2);
                                detunes = [0.9965, 1, 1.0038, 2.001];
                                saws = LFSaw.ar(freq * detunes, mul: [0.28, 0.34, 0.28, 0.1]).sum;
                                sig = LPF.ar(saws, 500 + (bright * 4200) + (SinOsc.kr(0.17) * 260)) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_pad_cinematic, { |freq = 110, amp = 0.24, pan = 0, dur = 6, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.5, dly = 0.12, gainDb = 0, bright = 0.4|
                                var layer1, layer2, air, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.9, 0], [1.8, (dur - 2.8).max(0.1), 2.0], [2.5, 0, -2.5]), doneAction: 2);
                                layer1 = LFSaw.ar(freq * [0.997, 1, 1.0035], mul: [0.2, 0.26, 0.2]).sum
                                        + (LFTri.ar(freq * 0.5, mul: 0.22));
                                layer2 = SinOsc.ar(freq * [2.01, 3.99, 4.02], mul: [0.1, 0.05, 0.05]).sum;
                                air = HPF.ar(WhiteNoise.ar, 5000) * 0.006 * SinOsc.kr(0.11).range(0.2, 1);
                                sig = (layer1 + layer2 + air) * env;
                                sig = LPF.ar(sig, 400 + (bright * 3400) + (SinOsc.kr(0.07) * 300));
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_pad_shimmer, { |freq = 440, amp = 0.16, pan = 0, dur = 6, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.55, dly = 0.2, gainDb = 0|
                                var env, base, sh, sig;
                                env = EnvGen.ar(Env([0, 1, 0.7, 0], [1.4, (dur - 2.4).max(0.1), 1.6], [2, 0, -3]), doneAction: 2);
                                base = SinOsc.ar(freq * [1, 1.5, 2.003], mul: [0.2, 0.12, 0.1]).sum;
                                sh = LocalIn.ar(1);
                                sh = DelayL.ar((base * 0.4) + sh, 0.4, 0.11);
                                sh = LPF.ar(sh, 6000);
                                LocalOut.ar(sh * 0.86);
                                sig = (base + (sh * 0.6)) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_choir, { |freq = 220, amp = 0.22, pan = 0, dur = 5, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.5, dly = 0.1, gainDb = 0|
                                var vib, src, f1, f2, f3, breath, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.85, 0], [0.9, (dur - 1.9).max(0.1), 1.1], [2, 0, -2]), doneAction: 2);
                                vib = SinOsc.kr(4.9) * 0.006;
                                src = LFSaw.ar(freq * [0.997, 1.004] * (1 + vib), mul: [0.5, 0.5]).sum;
                                f1 = BPF.ar(src, 730, 6) * 1.0;
                                f2 = BPF.ar(src, 1090, 7) * 0.6;
                                f3 = BPF.ar(src, 2440, 8) * 0.35;
                                breath = BPF.ar(WhiteNoise.ar, 3000, 1.2) * 0.015;
                                sig = (f1 + f2 + f3 + breath) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Basses --------------------------------------------------------------------
                        SynthDef(\hf_bass_sub, { |freq = 55, amp = 0.5, pan = 0, dur = 1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.05, dly = 0, gainDb = 0|
                                var env, sig, click;
                                env = EnvGen.ar(Env([0, 1, 0.7, 0], [0.006, dur.max(0.1), 0.12], -2), doneAction: 2);
                                click = HPF.ar(WhiteNoise.ar, 1200) * EnvGen.ar(Env.perc(0.0005, 0.01, 0.25));
                                sig = SinOsc.ar(freq) * 0.9 + (SinOsc.ar(freq * 2.01) * 0.18);
                                sig = (sig * 1.4).tanh * 0.7;
                                HFOut.mix(Pan2.ar((sig + click) * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_bass_synth, { |freq = 82.5, amp = 0.42, pan = 0, dur = 0.9, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.08, dly = 0, gainDb = 0, cutoff = 2400, res = 3.5|
                                var env, fenv, sig;
                                env = EnvGen.ar(Env([0, 1, 0.75, 0], [0.004, dur.max(0.08), 0.1], -2.5), doneAction: 2);
                                fenv = EnvGen.ar(Env.perc(0.002, 0.4, 1, -3.5));
                                sig = LFSaw.ar(freq * [0.9965, 1.0045], mul: [0.5, 0.5]).sum;
                                sig = RLPF.ar(sig, 180 + (cutoff * fenv), res);
                                sig = (sig * 1.6).tanh * 0.55;
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_bass_pluck, { |freq = 98, amp = 0.4, pan = 0, dur = 0.8, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0|
                                var exc, string, sig, env, dScale;
                                env = EnvGen.ar(Env([0, 1, 0], [0.001, dur.max(0.2)]), doneAction: 2);
                                exc = BPF.ar(WhiteNoise.ar, freq * 2.5, 0.9) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9));
                                // Klank bass string: biquad partials, no feedback buffer
                                dScale = dur.clip(0.4, 2.2);
                                string = Klank.ar(`[
                                        [freq, freq * 1.998, freq * 3.01],
                                        [1, 0.6, 0.3],
                                        [dScale, dScale * 0.6, dScale * 0.4]
                                ], exc) * 0.35;
                                sig = HPF.ar(LPF.ar(string, 1600), 55) * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp * 1.6, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_bass_808, { |freq = 41.2, amp = 0.55, pan = 0, dur = 1.4, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.03, dly = 0, gainDb = 0|
                                var env, drop, sig;
                                env = EnvGen.ar(Env([0, 1, 0.001], [0.002, dur.max(0.2)], -3.5), doneAction: 2);
                                drop = XLine.ar(freq * 2.4, freq, 0.045);
                                sig = SinOsc.ar(drop) * env;
                                sig = (sig * 1.5).tanh * 0.8;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Leads ---------------------------------------------------------------------
                        SynthDef(\hf_lead_saw, { |freq = 440, amp = 0.26, pan = 0, dur = 0.8, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.25, dly = 0.15, gainDb = 0, cutoff = 6500, vibDepth = 0.004|
                                var env, fenv, vib, sig;
                                env = EnvGen.ar(Env([0, 1, 0.85, 0], [0.008, dur.max(0.1), 0.12], -2), doneAction: 2);
                                fenv = EnvGen.ar(Env.perc(0.004, 0.35, 1, -2.5));
                                vib = SinOsc.ar(5.6) * freq * vibDepth * EnvGen.ar(Env([0, 1], [0.25]));
                                sig = LFSaw.ar(freq * [0.998, 1.002] + vib, mul: [0.45, 0.45]).sum + (Pulse.ar(freq + vib, 0.32) * 0.18);
                                sig = RLPF.ar(sig, 600 + (cutoff * fenv), 1.8);
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_lead_supersaw, { |freq = 330, amp = 0.22, pan = 0, dur = 1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.3, dly = 0.2, gainDb = 0, cutoff = 7000|
                                var env, fenv, detunes, sig;
                                env = EnvGen.ar(Env([0, 1, 0.8, 0], [0.012, dur.max(0.1), 0.16], -2), doneAction: 2);
                                fenv = EnvGen.ar(Env.perc(0.005, 0.6, 1, -2));
                                detunes = [0.9938, 0.9969, 1, 1.0031, 1.0062, 0.5, 2];
                                sig = LFSaw.ar(freq * detunes, mul: [0.22, 0.24, 0.28, 0.24, 0.22, 0.1, 0.08]).sum;
                                sig = BLowShelf.ar(sig, 250, 0.6, -4);
                                sig = RLPF.ar(sig, 900 + (cutoff * fenv), 1.6);
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_lead_fm, { |freq = 440, amp = 0.24, pan = 0, dur = 0.9, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.25, dly = 0.1, gainDb = 0, ratio = 2.0, index = 3.0|
                                var env, ienv, sig;
                                env = EnvGen.ar(Env([0, 1, 0.85, 0], [0.006, dur.max(0.1), 0.14], -3), doneAction: 2);
                                ienv = EnvGen.ar(Env.perc(0.002, 0.3, 1, -3.5));
                                sig = SinOsc.ar(freq + (SinOsc.ar(freq * ratio) * (freq * index * ienv)));
                                sig = LPF.ar(sig, 9000);
                                HFOut.mix(Pan2.ar(sig * env * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_lead_square, { |freq = 440, amp = 0.2, pan = 0, dur = 0.5, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.2, dly = 0.12, gainDb = 0|
                                var env, sig, pwm;
                                env = EnvGen.ar(Env([0, 1, 0.8, 0], [0.004, dur.max(0.05), 0.08], -2), doneAction: 2);
                                pwm = 0.28 + (SinOsc.kr(3.1) * 0.14);
                                sig = Pulse.ar(freq, pwm) * 0.5 + (Pulse.ar(freq * 2.005, 0.5) * 0.12);
                                sig = BHiShelf.ar(RLPF.ar(sig, 7000, 1.2), 3000, 0.5, -3);
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_neon, { |freq = 660, amp = 0.18, pan = 0, dur = 2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.5, dly = 0.25, gainDb = 0|
                                var env, index, sig;
                                env = EnvGen.ar(Env([0, 1, 0.7, 0], [0.05, dur.max(0.1), 0.4], -2), doneAction: 2);
                                index = freq * (1.5 + (SinOsc.kr(0.4) * 1.1));
                                sig = SinOsc.ar(freq + (SinOsc.ar(freq * 1.5) * index));
                                sig = sig + (SinOsc.ar(freq * 2.01 + (SinOsc.ar(freq * 2.99) * index * 0.4)) * 0.3);
                                HFOut.mix(Pan2.ar(sig * env * 0.55, pan + (SinOsc.kr(0.3) * 0.15)), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_wobble_bass, { |freq = 65, amp = 0.42, pan = 0, dur = 1.6, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0, rate = 3.5, cutoff = 3000|
                                var env, wob, sig;
                                env = EnvGen.ar(Env([0, 1, 0.85, 0], [0.004, dur.max(0.1), 0.1], -2.5), doneAction: 2);
                                wob = SinOsc.ar(rate) * 0.5 + 0.5;
                                sig = LFSaw.ar(freq * [0.996, 1.005], mul: [0.5, 0.5]).sum;
                                sig = RLPF.ar(sig, 140 + (cutoff * wob), 2.6);
                                sig = (sig * 1.7).tanh * 0.5;
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_brass, { |freq = 330, amp = 0.26, pan = 0, dur = 1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.3, dly = 0, gainDb = 0, bright = 0.6|
                                var env, fenv, bend, sig, noise;
                                env = EnvGen.ar(Env([0, 1, 0.9, 0], [0.04, dur.max(0.1), 0.14], -2), doneAction: 2);
                                fenv = EnvGen.ar(Env.perc(0.02, 0.5, 1, -2.2));
                                bend = XLine.ar(0.955, 1, 0.09);
                                noise = BPF.ar(WhiteNoise.ar, 2500, 1.4) * EnvGen.ar(Env.perc(0.01, 0.09, 0.06));
                                sig = LFSaw.ar(freq * [0.997, 1.004] * bend, mul: [0.42, 0.42]).sum + noise;
                                sig = RLPF.ar(sig, 500 + ((800 + (bright * 3600)) * fenv), 1.9);
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_chip, { |freq = 440, amp = 0.2, pan = 0, dur = 0.3, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0|
                                var env, sig, crush;
                                env = EnvGen.ar(Env([0, 1, 0.7, 0], [0.002, dur.max(0.04), 0.03], -6), doneAction: 2);
                                sig = Pulse.ar(freq, 0.5) * 0.6 + (Pulse.ar(freq * 0.501, 0.25) * 0.25);
                                crush = Latch.ar(sig, LFPulse.ar(freq * 24, 0, 0.5));  // rate-reduced chip grit
                                sig = SelectX.ar(0.3, [sig, crush]);
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_voice_oo, { |freq = 220, amp = 0.2, pan = 0, dur = 3, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.5, dly = 0.1, gainDb = 0|
                                var vib, src, env, sig;
                                env = EnvGen.ar(Env([0, 1, 0.85, 0], [0.7, (dur - 1.5).max(0.1), 0.9], [2, 0, -2]), doneAction: 2);
                                vib = SinOsc.kr(4.6) * 0.005;
                                src = LFTri.ar(freq * [0.998, 1.003] * (1 + vib), mul: [0.55, 0.55]).sum;
                                // "oo" formants
                                sig = Mix(BPF.ar(src, [280, 610, 2230], 7) * [1.0, 0.28, 0.09]) * 0.9;
                                HFOut.mix(Pan2.ar(sig * env, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        })
                ];
                defs = defs.addAll(this.pluginDefs);
                ^defs
        }

        // Optional flavors that need plugin UGen classes; guarded so a core-only
        // SuperCollider still compiles the whole bank.
        *pluginDefs {
                var out = List.new;
                if(HFRegistry.available[\MdaPiano] == true) {
                        out.add(SynthDef(\hf_piano_mda, { |freq = 440, amp = 0.3, pan = 0, dur = 1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.22, dly = 0, gainDb = 0, bright = 0.5|
                                var sig, env;
                                env = EnvGen.ar(Env([0, 1, 0], [(dur - 0.2).max(0.05), 0.2]), doneAction: 2);
                                sig = MdaPiano.ar(freq, gate: 1, vel: 40 + (bright * 87), decay: 0.6, release: 0.3,
                                                hard: 0.5, stereo: 0.3, tune: 0.5, random: 0.1, stretch: 0.1);
                                HFOut.mix(Pan2.ar(LPF.ar(sig, 9000).sum * 0.8 * env, pan), out, revBus, dlyBus, amp * 0.32, rev, dly, gainDb);
                        }));
                };
                if(HFRegistry.available[\Greyhole] == true) {
                        out.add(SynthDef(\hf_grey_send, { |inBus = 4, outBus = 2, wet = 1.0, dt = 0.5, fb = 0.8|
                                var in, sig;
                                in = In.ar(inBus, 2);
                                ReplaceOut.ar(inBus, 0);
                                sig = Greyhole.ar(in[0] + in[1], delayTime: dt, feedback: fb, damp: 0.5);
                                Out.ar(outBus, sig * wet * 0.3);
                        }, [\ir, \ir, nil, nil, nil]));
                };
                ^out
        }
}
