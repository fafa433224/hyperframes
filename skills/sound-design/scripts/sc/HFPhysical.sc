// HFPhysical — physical-modeling instruments: Karplus-Strong strings, glass
// harps, kalimbas, steelpans, water physics. Core UGens only (CombL, Formlet,
// DynKlank), with plugin-gated waveguide/DWG variants when sc3-plugins is
// present.

HFPhysical {
        *defs {
                var out = List.new;
                // ---- Karplus-Strong string family --------------------------------
                // The core implementation: a filtered noise burst in a delay feedback
                // loop. One def, many instruments via params.
                out.add(SynthDef(\hf_ks_string, { |freq = 220, amp = 0.3, pan = 0, dur = 1.5,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0.1, gainDb = 0,
                        bright = 0.5, decay = 3.0|
                        var env, noise, delayTime, string, dc, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                        noise = WhiteNoise.ar(EnvGen.ar(Env.perc(0, 0.012)));
                        delayTime = freq.reciprocal;
                        string = CombL.ar(noise, delayTime, delayTime, decay)
                                * (0.75 + (bright * 0.3));
                        dc = LPF.ar(string, 180 + (bright * 8500));
                        sig = HPF.ar(dc * 6 * env, 60) * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Kalimba: short stiff tine + woody body resonance.
                out.add(SynthDef(\hf_kalimba, { |freq = 660, amp = 0.32, pan = 0, dur = 1.2,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.08, gainDb = 0|
                        var env, tine, body, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                        tine = CombL.ar(WhiteNoise.ar(EnvGen.ar(Env.perc(0, 0.006))),
                                freq.reciprocal, freq.reciprocal, 0.45) * 6;
                        body = DynKlank.ar(`[
                                [freq * 2.4, freq * 4.9, freq * 7.1],
                                [0.6, 0.3, 0.15],
                                [0.9, 0.6, 0.4]
                        ], tine * 0.4);
                        sig = (tine * 0.5 + body) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Glass harp: rubbed-rim partials with slow friction shimmer.
                out.add(SynthDef(\hf_glass_harp, { |freq = 880, amp = 0.18, pan = 0, dur = 5,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0.15, gainDb = 0|
                        var env, rub, partials, sig;
                        env = EnvGen.ar(Env.linen(0.8, dur - 1.6 max: 0.2, 1.2), 1, amp, doneAction: 2);
                        rub = WhiteNoise.ar * 0.035;
                        partials = DynKlank.ar(`[
                                [freq, freq * 2.71, freq * 5.17, freq * 8.6, freq * 12.3],
                                [1, 0.55, 0.34, 0.2, 0.12],
                                [4.5, 3.2, 2.6, 2.1, 1.7]
                        ], rub);
                        sig = partials * env * (gainDb.dbamp) * LFNoise1.kr(0.4).range(0.7, 1.1);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Steelpan: inharmonic metal partials with fast strike transient.
                out.add(SynthDef(\hf_steelpan, { |freq = 440, amp = 0.3, pan = 0, dur = 1.6,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0.08, gainDb = 0|
                        var env, strike, tone, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                        strike = WhiteNoise.ar(EnvGen.ar(Env.perc(0, 0.008))) * 0.5;
                        tone = DynKlank.ar(`[
                                [freq, freq * 2.02, freq * 3.01, freq * 4.47, freq * 6.83],
                                [1, 0.6, 0.42, 0.25, 0.15],
                                [2.2, 1.6, 1.2, 0.9, 0.7]
                        ], strike);
                        sig = (tone + (SinOsc.ar(freq) * 0.3)) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Water drop: the classic bent-pitch droplet.
                out.add(SynthDef(\hf_water_drop, { |freq = 900, amp = 0.3, pan = 0,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0.05, gainDb = 0,
                        dropDur = 0.16|
                        var env, pitchEnv, sig;
                        env = EnvGen.ar(Env.perc(0.001, dropDur * 2), 1, amp, doneAction: 2);
                        pitchEnv = EnvGen.ar(Env([0.4, 1.8, 1], [dropDur, dropDur * 2]));
                        sig = SinOsc.ar(freq * pitchEnv) * env * (gainDb.dbamp);
                        sig = sig + (BPF.ar(WhiteNoise.ar, (freq * 3).min(8000), 2) * env * 0.12);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Didgeridoo-ish drone: pressure-blown tube with formant motion.
                out.add(SynthDef(\hf_tube_drone, { |freq = 72, amp = 0.3, pan = 0, dur = 8,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0.05, gainDb = 0|
                        var env, breath, buzz, formants, sig;
                        env = EnvGen.ar(Env.linen(0.5, dur - 1 max: 0.2, 0.8), 1, amp, doneAction: 2);
                        breath = BrownNoise.ar(0.08);
                        buzz = Pulse.ar(freq, 0.48, 0.5);
                        formants = Mix.ar([
                                Formlet.ar(buzz + breath, 320 + (LFNoise1.kr(0.7).range(0, 220)), 0.006, 0.12),
                                Formlet.ar(buzz + breath, 900 + (LFNoise1.kr(0.5).range(0, 400)), 0.006, 0.09),
                                Formlet.ar(buzz + breath, 1600 + (LFNoise1.kr(0.3).range(0, 700)), 0.006, 0.07)
                        ]) * 0.35;
                        sig = (buzz * 0.25 + formants + breath) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Bowed glass/metal bar: continuous bow pressure on resonator bank.
                out.add(SynthDef(\hf_bowed_bar, { |freq = 440, amp = 0.2, pan = 0, dur = 4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0.1, gainDb = 0|
                        var env, bow, reson, sig;
                        env = EnvGen.ar(Env.linen(0.6, dur - 1.2 max: 0.2, 0.8), 1, amp, doneAction: 2);
                        bow = BrownNoise.ar(0.28);
                        reson = DynKlank.ar(`[
                                [freq, freq * 3.02, freq * 6.3, freq * 9.8],
                                [1, 0.4, 0.22, 0.1],
                                [3.5, 2.5, 1.8, 1.2]
                        ], bow, 0, freq.reciprocal * 0.5);
                        sig = HPF.ar(reson * 2.2, 90) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Waterphone: bowed waterphone — horror/mystery staple.
                out.add(SynthDef(\hf_waterphone, { |freq = 440, amp = 0.2, pan = 0, dur = 4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0.12, gainDb = 0|
                        var env, bow, reson, sig, wob;
                        env = EnvGen.ar(Env.linen(0.7, dur - 1.4 max: 0.2, 1.0), 1, amp, doneAction: 2);
                        bow = BrownNoise.ar(0.22);
                        reson = DynKlank.ar(`[
                                [freq * 1.0, freq * 2.76, freq * 5.4, freq * 8.9, freq * 12.4],
                                [1, 0.62, 0.4, 0.24, 0.13],
                                [5.0, 3.6, 2.8, 2.0, 1.6]
                        ], bow);
                        wob = PitchShift.ar(reson, 0.05, 1 + (SinOsc.kr(0.9).range(-0.004, 0.004)));
                        sig = HPF.ar(wob * 2.0, 110) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // ---- plugin-gated waveguides (sc3-plugins DWG) --------------------
                // Physical waveguide plucked string with sympathetic resonance.
                if(HFRegistry.available[\DWGPlucked] == true, {
                        out.add(SynthDef(\hf_dwg_pluck, { |freq = 220, amp = 0.3, pan = 0, dur = 2,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.1, gainDb = 0|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                                sig = DWGPlucked.ar(freq, amp: 1, gate: 0.5, pos: 0.14, c1: 1, c3: 30);
                                sig = sig * env * (gainDb.dbamp);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));
                });

                // Bowed waveguide string (DWGBowed, sc3-plugins).
                if(HFRegistry.available[\DWGBowed] == true, {
                        out.add(SynthDef(\hf_dwg_bowed, { |freq = 220, amp = 0.24, pan = 0, dur = 3,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0.1, gainDb = 0|
                                var env, gate, sig;
                                env = EnvGen.ar(Env.linen(0.25, dur - 0.5 max: 0.1, 0.35), 1, amp, doneAction: 2);
                                gate = EnvGen.ar(Env.linen(0.25, dur - 0.5 max: 0.1, 0.35));
                                sig = DWGBowed.ar(freq, velb: 0.8, force: 0.9, gate: gate,
                                        pos: 0.14, release: 0.2);
                                sig = sig * env * (gainDb.dbamp) * 0.4;
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));
                });

                // mi-UGens Rings (Mutable Instruments modal resonator) when vendored.
                if(HFRegistry.available[\MiRings] == true, {
                        out.add(SynthDef(\hf_mi_rings, { |freq = 220, amp = 0.22, pan = 0, dur = 3,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0.1, gainDb = 0,
                                struct = 0.3, bright = 0.6, damp = 0.5, pos = 0.2|
                                var env, trig, sig;
                                env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                                trig = Impulse.ar(0);
                                sig = MiRings.ar(0, pit: (freq / 440) * 60, struct: struct,
                                        bright: bright, damp: damp, pos: pos, model: 1,
                                        trig: trig, poly: 2);
                                sig = Mix.ar(sig) * env * (gainDb.dbamp) * 0.5;
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));
                });

                ^out.asArray
        }
}
