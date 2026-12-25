// HFGrain — granular synthesis: clouds, shimmer, stutter and buffer-granulation
// from sources synthesized in the language (pure code, no samples downloaded).
// GrainSin/GrainFM/GrainBuf are all core UGens, so every engine here runs on a
// stock SuperCollider.

HFGrain {
        // ---- language-side source synthesis ("procedural samples") ----------------
        // A few seconds of a rich evolving tone, computed sample by sample. These
        // become GrainBuf sources — sampled texture without shipping samples.
        *genSource { |kind = \pad, seed = 11, seconds = 4.0|
                var pr = HFPr(seed.asInteger);
                var sr = 48000;
                var n = (sr * seconds).asInteger;
                var out = Array.new(n);
                var phase = Array.fill(6, { pr.next * 2pi });
                var rates = case
                        { kind == \pad } { Array.fill(6, { |i| (110 * (2 ** (i / 5))) * pr.range(0.996, 1.004) }) }
                        { kind == \bell } { [110, 110 * 2.756, 110 * 5.404, 110 * 8.933, 110 * 13.34, 110 * 18.64] }
                        { kind == \choir } { Array.fill(6, { 220 * pr.range(0.995, 1.005) }) }
                        { Array.fill(6, { 165 * pr.range(0.98, 1.02) }) };
                var amps = case
                        { kind == \pad } { [1, 0.72, 0.55, 0.4, 0.3, 0.22] }
                        { kind == \bell } { [1, 0.62, 0.44, 0.3, 0.2, 0.13] * 1.4 }
                        { kind == \choir } { [1, 0.8, 0.5, 0.4, 0.25, 0.2] }
                        { Array.fill(6, 0.6) };
                var lp = 0.0;
                var i = 0;
                var lpCoef = case
                        { kind == \pad } { 0.12 }
                        { kind == \choir } { 0.16 }
                        { 0.25 };
                while({ i < n }, {
                        var t = i / n;
                        var s = 0.0;
                        var k = 0;
                        // slow amplitude drift per partial
                        while({ k < 6 }, {
                                var drift = 0.5 + (0.5 * (sin((phase[k] * 0.017) + (t * pi * 2 * pr.range(0.05, 0.14))) + 1 * 0.5));
                                s = s + (sin(phase[k]) * amps[k] * drift);
                                phase[k] = phase[k] + ((2pi * rates[k]) / sr);
                                k = k + 1;
                        });
                        // envelope: slow fade in/out for seamless looping
                        s = s * (min(t * 8, 1) * min((1 - t) * 8, 1)).max(0);
                        lp = lp + (lpCoef * (s - lp));
                        out.add(lp * 0.22);
                        i = i + 1;
                });
                ^out
        }

        // Register a generated source with a score; returns the buffer number.
        *attachSource { |score, kind = \pad, seed = 11, seconds = 4.0|
                ^score.allocSamples(this.genSource(kind, seed, seconds))
        }

        // Schedule a grain cloud bed over `dur` seconds: overlapping grains with
        // rising/falling density — the texture under mysterious or cosmic scenes.
        *cloud { |score, time, dur = 8, opts|
                var pr = HFPr((opts[\seed] ? 21).asInteger);
                var grainDur = opts[\grainDur] ? 0.35;
                var gap = opts[\gap] ? 0.11;
                var freq = opts[\freq] ? 660;
                var spread = opts[\spread] ? 0.5;      // pitch jitter in octaves
                var amp = opts[\amp] ? 0.16;
                var pan = opts[\pan] ? 0.0;
                var panWidth = opts[\panWidth] ? 0.8;
                var t = time;
                var ev = (dur / (grainDur + gap)).asInteger.max(2);
                var j = 0;
                while({ j < ev }, {
                        var f = freq * (2 ** pr.range((spread * 0.5).neg, spread * 0.5));
                        score.instr(\hf_grain_cloud, t,
                                (freq: f, amp: amp * pr.range(0.5, 1.1), dur: grainDur * pr.range(0.7, 1.4),
                                        pan: pan + pr.range(panWidth.neg, panWidth),
                                        rev: opts[\rev] ? 0.5, dly: opts[\dly] ? 0.2));
                        t = t + (grainDur + gap) * pr.range(0.6, 1.2);
                        j = j + 1;
                });
        }

        *defs {
                var out = List.new;
                // Pitch-drifting sine grains — the cosmic cloud voice.
                        out.add(SynthDef(\hf_grain_cloud, { |freq = 660, amp = 0.16, dur = 0.35, pan = 0,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0.1, gainDb = 0|
                                var trig = Impulse.ar(0);
                                var env = EnvGen.ar(Env.perc(dur * 0.3, dur * 0.7), trig, doneAction: 2);
                                var g = GrainSin.ar(1, trig, dur, freq,
                                        LFNoise2.kr(0.9), -1, 512, 0.5);
                                var sig = g * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));

                        // Octave-shimmer: grains that drift upward through octaves.
                        out.add(SynthDef(\hf_grain_shimmer, { |freq = 440, amp = 0.14, dur = 6, pan = 0,
                                out = 2, revBus = 4, rev = 0.6, dlyBus = 6, dly = 0.15, gainDb = 0,
                                rate = 7, octaves = 2|
                                var env = EnvGen.ar(Env.linen(1.2, dur - 2.4 max: 0.2, 1.2), doneAction: 2);
                                var dens = rate;
                                var trig = Impulse.ar(dens);
                                var oct = TIRand.ar(0, octaves.asInteger, trig);
                                var g = GrainSin.ar(1, trig, 0.4, freq * (2 ** oct),
                                        LFNoise2.kr(1.3), -1, 512, 0.5);
                                var sig = g * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));

                        // FM-grain pad: evolving index, slow breathing.
                        out.add(SynthDef(\hf_grain_pad, { |freq = 220, amp = 0.15, dur = 8, pan = 0,
                                out = 2, revBus = 4, rev = 0.55, dlyBus = 6, dly = 0.1, gainDb = 0|
                                var env = EnvGen.ar(Env.linen(1.5, dur - 3 max: 0.2, 1.5), doneAction: 2);
                                var trig = Impulse.ar(11);
                                var idx = LFNoise2.kr(0.23).range(0.5, 2.4);
                                var g = GrainFM.ar(1, trig, 0.5, freq, freq * 1.503, idx, 0, -1, 512);
                                var sig = g * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));

                        // Rhythmic grain bursts — glitch stutters and data-scramble FX.
                        out.add(SynthDef(\hf_grain_stutter, { |freq = 880, amp = 0.2, dur = 0.6, pan = 0,
                                rate = 16, out = 2, revBus = 4, rev = 0.25, dlyBus = 6, dly = 0.1, gainDb = 0|
                                var env = EnvGen.ar(Env.perc(0.01, dur), doneAction: 2);
                                var trig = Impulse.ar(rate);
                                var g = GrainSin.ar(1, trig, 0.03, freq * LFNoise0.ar(rate).range(0.98, 1.03),
                                        0, -1, 256, 0.5);
                                var sig = g * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));

                        // Buffer granulation: a generated source texture, crumbled into
                        // grains. `buf`, `bufDur` passed by HFGrain.texture.
                        out.add(SynthDef(\hf_grain_buf, { |buf = 0, bufDur = 4, amp = 0.14, dur = 8, pan = 0,
                                rate = 1, posJit = 0.3, grainDur = 0.3, density = 9,
                                out = 2, revBus = 4, rev = 0.5, dlyBus = 6, dly = 0.1, gainDb = 0|
                                var env = EnvGen.ar(Env.linen(1.0, dur - 2 max: 0.2, 1.0), doneAction: 2);
                                var trig = Impulse.ar(density);
                                var pos = LFNoise2.kr(0.4).range(0, posJit)
                                        + (LFSaw.kr((1 / bufDur) / rate).range(0, 1 - posJit));
                                var g = GrainBuf.ar(1, trig, grainDur, buf, rate, pos,
                                        4, LFNoise2.kr(0.5), -1, 512);
                                var sig = g * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));

                        // mi-UGens flavor: Mutable Clouds (granular) when the vendored
                        // plugin is built in; the pure-core path above stays the default.
                        // (registry-gated so a stock SC install never sees a missing class)
                        HFRegistry.available[\MiClouds].if { out.add(SynthDef(\hf_mi_clouds, { |freq = 440, amp = 0.14, dur = 6, pan = 0,
                                out = 2, revBus = 4, rev = 0.5, dlyBus = 6, dly = 0.1, gainDb = 0,
                                dens = 0.5, tex = 0.5, sz = 0.5|
                                var env = EnvGen.ar(Env.linen(0.8, dur - 1.6 max: 0.2, 0.8), doneAction: 2);
                                var src = { var t = Impulse.ar(dens * 24 + 2);
                                        GrainSin.ar(1, t, 0.12, freq * LFNoise2.kr(0.3).range(0.98, 1.02), 0, -1, 256, 0.5) }.sum;
                                var sig = MiClouds.ar([src], pit: ((freq / 440).log2 * 12), pos: 0.5, size: sz,
                                        dens: dens, tex: tex, drywet: 1.0, spread: 0.6);
                                sig = sig * env * amp * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(Mix.ar(sig), pan));
                                Out.ar(revBus, Pan2.ar(Mix.ar(sig), pan) * rev * 0.5);
                        })) }
                ^out.asArray
        }
}
