// HFDrums — the percussion bank, synthesized from scratch with core UGens:
// tuned bodies, designed transients, saturation and tone shaping on every hit.
//
// Same voice contract as HFInstruments (freq/amp/pan/dur + routing + gainDb),
// with tunable "hard" (attack click), "tone" and "decay" colors.

HFDrums {
        *defs {
                ^[
                        // ---- Kicks -------------------------------------------------------------------
                        SynthDef(\hf_kick, { |amp = 0.9, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.03, dly = 0, gainDb = 0, freq = 48, hard = 0.8, decay = 0.4|
                                var env, drop, body, click, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -4.5), doneAction: 2);
                                drop = XLine.ar(freq * 2.6, freq, 0.055);
                                body = SinOsc.ar(drop) * env;
                                body = (body * 1.5).tanh * 0.85;
                                click = HPF.ar(WhiteNoise.ar, 2500) * EnvGen.ar(Env.perc(0.0005, 0.011, hard * 0.5));
                                sig = body + click;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_kick_punch, { |amp = 0.85, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.02, dly = 0, gainDb = 0, freq = 52, hard = 1.0, decay = 0.22|
                                var env, drop, body, click, sig;
                                env = EnvGen.ar(Env.perc(0.0008, decay, 1, -6), doneAction: 2);
                                drop = XLine.ar(freq * 3.2, freq, 0.03);
                                body = SinOsc.ar(drop) * env;
                                click = HPF.ar(WhiteNoise.ar, 3500) * EnvGen.ar(Env.perc(0.0004, 0.006, hard * 0.6));
                                sig = (body * 1.6).tanh * 0.8 + click;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_kick_808, { |amp = 0.95, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.02, dly = 0, gainDb = 0, freq = 40, decay = 1.1|
                                var env, drop, sig;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -3.2), doneAction: 2);
                                drop = XLine.ar(freq * 2.2, freq, 0.04);
                                sig = SinOsc.ar(drop) * env;
                                sig = (sig * 1.4).tanh * 0.85;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Snares --------------------------------------------------------------------
                        SynthDef(\hf_snare, { |amp = 0.7, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.12, dly = 0, gainDb = 0, freq = 190, hard = 0.7, tone = 0.6, decay = 0.18|
                                var env, noise, body, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -4), doneAction: 2);
                                noise = WhiteNoise.ar;
                                noise = BPF.ar(HPF.ar(noise, 1300), 6200, 0.6) * env;
                                body = Mix(SinOsc.ar([freq, freq * 1.77]) * [0.55, 0.35]) * env * tone;
                                body = (body * 1.3).tanh;
                                sig = noise * (1.2 - (tone * 0.4)) + body + (HPF.ar(WhiteNoise.ar, 4500) * EnvGen.ar(Env.perc(0.0004, 0.008, hard * 0.5)));
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_snare_rock, { |amp = 0.75, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.15, dly = 0, gainDb = 0, freq = 205, decay = 0.24|
                                var env, noise, body, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -3.6), doneAction: 2);
                                noise = BPF.ar(HPF.ar(WhiteNoise.ar, 900), 4000, 0.5) * env;
                                body = Mix(SinOsc.ar([freq, freq * 1.52]) * [0.5, 0.3]) * env;
                                sig = (noise * 0.9) + ((body * 1.2).tanh * 0.6);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_snare_808, { |amp = 0.65, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0, freq = 180, decay = 0.14|
                                var env, noise, body, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -3), doneAction: 2);
                                noise = HPF.ar(BPF.ar(WhiteNoise.ar, 2200, 0.8), 1200) * env;
                                body = SinOsc.ar(XLine.ar(freq * 1.6, freq, 0.02)) * env * 0.7;
                                sig = noise * 0.8 + body;
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Hats / cymbals --------------------------------------------------------------
                        SynthDef(\hf_hat_closed, { |amp = 0.5, pan = 0.1, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.05, dly = 0, gainDb = 0, decay = 0.045|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.0006, decay, 1, -8), doneAction: 2);
                                sig = HPF.ar(WhiteNoise.ar, 8000) * env;
                                sig = sig + (Pulse.ar([9870, 11320], 0.5, 0.05).sum * env);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_hat_open, { |amp = 0.45, pan = 0.15, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0, decay = 0.32|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.0006, decay, 1, -4), doneAction: 2);
                                sig = HPF.ar(WhiteNoise.ar, 7500) * env;
                                sig = sig + (Pulse.ar([8970, 10520], 0.5, 0.04).sum * env);
                                HFOut.mix(Pan2.ar(sig * 0.42, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_ride, { |amp = 0.4, pan = 0.2, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0, decay = 1.1|
                                var env, sig, metal;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -2.6), doneAction: 2);
                                metal = Pulse.ar([2637, 3520, 4223, 5274], 0.5, 0.12).sum;
                                sig = BPF.ar(HPF.ar(WhiteNoise.ar, 5500), 7000, 0.5) * env * 0.6 + (metal * env * 0.4);
                                HFOut.mix(Pan2.ar(sig * 0.4, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_crash, { |amp = 0.42, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.3, dly = 0, gainDb = 0, decay = 1.9|
                                var env, sig, metal;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -3.4), doneAction: 2);
                                metal = Pulse.ar([3180, 4210, 5730, 7210], 0.5, 0.1).sum * 0.5;
                                sig = HPF.ar(WhiteNoise.ar, 4200) * env * 0.7 + (metal * env * 0.5);
                                sig = sig * (0.85 + (SinOsc.ar(7.3, 0, 0.15)));
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- Toms / percussion --------------------------------------------------------------
                        SynthDef(\hf_tom, { |amp = 0.7, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.12, dly = 0, gainDb = 0, freq = 160, decay = 0.4|
                                var env, drop, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -3.4), doneAction: 2);
                                drop = XLine.ar(freq * 1.5, freq, decay * 0.4);
                                sig = SinOsc.ar(drop) * env;
                                sig = sig + (BPF.ar(WhiteNoise.ar, freq * 2.5, 1.2) * env * 0.15);
                                sig = (sig * 1.4).tanh * 0.8;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_clap, { |amp = 0.6, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0, spread = 0.011, decay = 0.3|
                                var noise, bursts, tail, sig;
                                // classic multi-burst clap: gated noise hits + rolled tail
                                noise = HPF.ar(BPF.ar(WhiteNoise.ar, 1400, 0.7), 700);
                                bursts = noise * Mix([
                                        EnvGen.ar(Env([0, 1, 0], [0.0004, spread])),
                                        EnvGen.ar(Env([0, 0, 1, 0], [spread, 0.0004, spread])),
                                        EnvGen.ar(Env([0, 0, 1, 0], [spread * 2, 0.0004, spread])),
                                        EnvGen.ar(Env([0, 0, 1, 0], [spread * 3, 0.0004, spread * 2]))
                                ]) * 0.6;
                                tail = noise * EnvGen.ar(Env.perc(0.004, decay, 0.5, -3), doneAction: 2);
                                sig = bursts + (tail * 0.7);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_rim, { |amp = 0.55, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0, freq = 1700|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.0005, 0.035, 1, -5), doneAction: 2);
                                sig = BPF.ar(WhiteNoise.ar, freq, 3) * env + (SinOsc.ar(freq * 0.47) * env * 0.4);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_cowbell, { |amp = 0.4, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.08, dly = 0, gainDb = 0, decay = 0.35|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.001, decay, 1, -5.5), doneAction: 2);
                                sig = Pulse.ar([562, 845], 0.5, 0.5).sum * env;
                                sig = BPF.ar(sig, 2600, 1.1);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_shaker, { |amp = 0.45, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.06, dly = 0, gainDb = 0, decay = 0.07|
                                var env, sig;
                                env = EnvGen.ar(Env([0, 0.4, 1, 0], [decay * 0.5, decay * 0.3, decay * 0.2]), doneAction: 2);
                                sig = HPF.ar(WhiteNoise.ar, 5500) * env;
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_taiko, { |amp = 0.9, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.35, dly = 0, gainDb = 0, freq = 72, decay = 0.6|
                                var env, drop, skin, sig;
                                env = EnvGen.ar(Env.perc(0.0008, decay, 1, -3), doneAction: 2);
                                drop = XLine.ar(freq * 2.2, freq, 0.06);
                                skin = BPF.ar(WhiteNoise.ar, 2200, 0.9) * EnvGen.ar(Env.perc(0.0006, 0.05, 0.3));
                                sig = SinOsc.ar(drop) * env;
                                sig = (sig * 1.5).tanh * 0.9 + skin;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sidestick, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.12, dly = 0, gainDb = 0|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.0004, 0.028, 1, -6), doneAction: 2);
                                sig = BPF.ar(WhiteNoise.ar, 2100, 2.4) * env + (SinOsc.ar(1000) * env * 0.2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        })
                ]
        }
}
