// HFInstruments2 — the extended bank: orchestral hybrids, world instruments
// (sitar, gamelan with ombak beating, theremin), and modern electronic
// voices (7-voice supersaw, formant lead, dub bass). Core UGens only, with
// registry-gated flavors when mi-UGens / sc3-plugins are built in.

HFInstruments2 {
        *defs {
                var out = List.new;

                // ---- orchestral hybrids ---------------------------------------------
                // Solo cello: sawtooth through cello-body formants, expressive vibrato.
                out.add(SynthDef(\hf_cello, { |freq = 220, amp = 0.22, pan = 0, dur = 2.5,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0.08, gainDb = 0,
                        bright = 0.5|
                        var env, src, body, sig;
                        env = EnvGen.ar(Env.linen(0.14, dur - 0.3 max: 0.1, 0.3), 1, amp, doneAction: 2);
                        src = Saw.ar(freq * (1 + (SinOsc.kr(5.2).range(0, 0.004)
                                * EnvGen.ar(Env([0, 1], [0.9])))), 0.6);
                        body = Mix.ar([
                                Formlet.ar(src, 228, 0.008, 0.14) * 0.9,
                                Formlet.ar(src, 386, 0.008, 0.12) * 0.7,
                                Formlet.ar(src, 654, 0.006, 0.09) * 0.4
                        ]);
                        sig = (src * 0.3 + body * 1.4) * env * (gainDb.dbamp);
                        sig = LPF.ar(sig, 1200 + (bright * 5200));
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Bowed-string section: three detuned voices, slow swell — the
                // "strings" of a synthesized orchestra, warmer than a pad.
                out.add(SynthDef(\hf_bowed_sw, { |freq = 220, amp = 0.18, pan = 0, dur = 4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0.1, gainDb = 0|
                        var env, src, body, sig, det;
                        env = EnvGen.ar(Env.linen(0.7, dur - 1.4 max: 0.2, 0.9), 1, amp, doneAction: 2);
                        det = [0.998, 1, 1.003];
                        src = Mix.ar(det.collect { |d|
                                Saw.ar(freq * d * (1 + (SinOsc.kr(4.5 + (d * 0.7)).range(0, 0.003)))) * 0.33 });
                        body = Mix.ar([
                                Formlet.ar(src, freq * 2.01, 0.01, 0.08) * 0.5,
                                Formlet.ar(src, freq * 2.98, 0.008, 0.07) * 0.35,
                                Formlet.ar(src, freq * 4.52, 0.006, 0.05) * 0.2
                        ]);
                        sig = (src * 0.4 + body) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Flute: breathy sine/triangle hybrid with air noise and vibrato.
                out.add(SynthDef(\hf_flute, { |freq = 440, amp = 0.2, pan = 0, dur = 2,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0.1, gainDb = 0,
                        breath = 0.3|
                        var env, tone, air, sig;
                        env = EnvGen.ar(Env.linen(0.08, dur - 0.2 max: 0.05, 0.18), 1, amp, doneAction: 2);
                        tone = SinOsc.ar(freq * (1 + (SinOsc.kr(5.5).range(0, 0.005))))
                                + (SinOsc.ar(freq * 2) * 0.18) + (SinOsc.ar(freq * 3) * 0.05);
                        // breath band: keep bandwidth below Nyquist (rq must shrink
                        // as the center rises, or BPF goes numerically unstable)
                        air = BPF.ar(WhiteNoise.ar, (freq * 2.5).min(9000), 1.4) * breath;
                        sig = (tone * 0.8 + air * 0.5) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Timpani: skin boom + inharmonic bowl + mallet thud.
                out.add(SynthDef(\hf_timpani, { |freq = 82, amp = 0.6, pan = 0, dur = 1.6,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0.05, gainDb = 0|
                        var env, skin, bowl, thud, sig;
                        env = EnvGen.ar(Env.perc(0.002, dur), 1, amp, doneAction: 2);
                        skin = SinOsc.ar(freq * [1, 1.48, 2.0]).sum * 0.5;
                        bowl = DynKlank.ar(`[
                                [freq * 1.5, freq * 2.13, freq * 2.66],
                                [0.5, 0.3, 0.18], [1.6, 1.1, 0.8]
                        ], Impulse.ar(0) * 0.4);
                        thud = LPF.ar(WhiteNoise.ar, 300) * EnvGen.ar(Env.perc(0, 0.03)) * 0.8;
                        sig = (skin + bowl + thud) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Tubular bells: bright inharmonic chimes.
                out.add(SynthDef(\hf_tubular, { |freq = 660, amp = 0.22, pan = 0, dur = 4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0.08, gainDb = 0|
                        var env, strike, sig;
                        env = EnvGen.ar(Env.perc(0.002, dur), 1, amp, doneAction: 2);
                        strike = Impulse.ar(0);
                        sig = DynKlank.ar(`[
                                [freq, freq * 2.756, freq * 5.404, freq * 8.933, freq * 13.34],
                                [1, 0.65, 0.45, 0.28, 0.16],
                                [4.5, 3.8, 3.0, 2.4, 1.8]
                        ], strike) * 0.4;
                        sig = sig * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Celesta: fast, glassy, FM-sparkled struck metal.
                out.add(SynthDef(\hf_celesta, { |freq = 880, amp = 0.24, pan = 0, dur = 2.2,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0.08, gainDb = 0|
                        var env, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                        sig = SinOsc.ar(freq) + (SinOsc.ar(freq * 3.99) * 0.35 * EnvGen.ar(Env.perc(0.001, dur * 0.4)));
                        sig = sig * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // ---- world / character ------------------------------------------------
                // Sitar: buzzing bridge resonance and sympathetic drone strings.
                out.add(SynthDef(\hf_sitar, { |freq = 330, amp = 0.28, pan = 0, dur = 2,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.12, gainDb = 0,
                        drone = 0.4|
                        var env, buzz, jawari, symp, sig;
                        env = EnvGen.ar(Env.perc(0.002, dur), 1, amp, doneAction: 2);
                        buzz = Pulse.ar(freq, 0.51, 0.5) * EnvGen.ar(Env.perc(0.001, dur * 0.6));
                        jawari = BPF.ar(WhiteNoise.ar, (freq * 6).min(8000), 2.2)
                                * Amplitude.ar(buzz) * 0.4; // buzz grows with signal
                        symp = SinOsc.ar(freq * 2.0) * drone * 0.3;
                        sig = (buzz * 0.5 + jawari + symp) * env * (gainDb.dbamp) * 1.6;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Gamelan pair: two detuned metallophones (ombak beating), slendro-flavored.
                out.add(SynthDef(\hf_gamelan, { |freq = 440, amp = 0.3, pan = 0, dur = 3,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0.1, gainDb = 0,
                        ombak = 0.007|
                        var env, p1, p2, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur), 1, amp, doneAction: 2);
                        p1 = DynKlank.ar(`[
                                [freq, freq * 2.76, freq * 5.4, freq * 8.9],
                                [1, 0.6, 0.4, 0.2], [3.5, 2.6, 2.0, 1.5]
                        ], Impulse.ar(0));
                        p2 = DynKlank.ar(`[
                                [freq * (1 + ombak), freq * 2.76 * (1 + ombak),
                                        freq * 5.4 * (1 - ombak)],
                                [0.9, 0.55, 0.35], [3.5, 2.6, 2.0]
                        ], Impulse.ar(0));
                        sig = (p1 + p2) * 0.35 * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Theremin: sweeping sine with wide vibrato and portamento glide.
                out.add(SynthDef(\hf_theremin, { |freq = 660, amp = 0.18, pan = 0, dur = 4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0.1, gainDb = 0,
                        glide = 3, vib = 0.012|
                        var env, sig;
                        env = EnvGen.ar(Env.linen(0.5, dur - 1 max: 0.2, 0.7), 1, amp, doneAction: 2);
                        sig = SinOsc.ar(freq * Line.kr(0.5, 1, glide)
                                * (1 + (SinOsc.kr(5.8).range(0, vib))));
                        sig = sig * env * (gainDb.dbamp) * 1.2;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // ---- modern electronic --------------------------------------------------
                // 7-voice supersaw with PWM-ish movement — the anthem lead stack.
                out.add(SynthDef(\hf_supersaw7, { |freq = 330, amp = 0.2, pan = 0, dur = 1.5,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.1, gainDb = 0,
                        detune = 0.012|
                        var env, sig, voices;
                        env = EnvGen.ar(Env.linen(0.06, dur - 0.12 max: 0.02, 0.12), 1, amp, doneAction: 2);
                        voices = [-3, -2, -1, 0, 1, 2, 3].collect { |i|
                                Saw.ar(freq * (1 + (detune * i)), 1/7)
                                        * (0.7 + (0.3 * SinOsc.kr(0.7 + (i * 0.31)))) };
                        sig = Mix.ar(voices) * env * (gainDb.dbamp);
                        sig = LPF.ar(sig, freq * 12);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Formant lead: vowel-morphing saw — a voice that sings "ah->ee".
                out.add(SynthDef(\hf_formant_lead, { |freq = 440, amp = 0.2, pan = 0, dur = 1.2,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.12, gainDb = 0|
                        var env, src, formants, sig, morph;
                        env = EnvGen.ar(Env.linen(0.05, dur - 0.1 max: 0.02, 0.1), 1, amp, doneAction: 2);
                        src = Saw.ar(freq);
                        morph = Line.kr(0, 1, dur);
                        formants = Mix.ar([
                                Formlet.ar(src, 730 + (morph * 340), 0.01, 0.1) * 0.9,   // ah -> ee
                                Formlet.ar(src, 1090 + (morph * 1500), 0.01, 0.09) * 0.7,
                                Formlet.ar(src, 2440 + (morph * 400), 0.008, 0.08) * 0.5
                        ]);
                        sig = formants * env * (gainDb.dbamp) * 1.8;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // Dub bass: sub + formant-morph wobble, the modern trailer/EDM low end.
                out.add(SynthDef(\hf_dub_bass, { |freq = 55, amp = 0.5, pan = 0, dur = 1.4,
                        out = 2, revBus = 4, dlyBus = 6, rev = 0.08, dly = 0.05, gainDb = 0,
                        wobRate = 3|
                        var env, sub, mid, growl, sig, wob;
                        env = EnvGen.ar(Env.perc(0.005, dur), 1, amp, doneAction: 2);
                        wob = SinOsc.kr(wobRate).range(0.1, 1);
                        sub = SinOsc.ar(freq) * 0.8;
                        mid = Saw.ar(freq * 2.02) * wob * 0.4;
                        growl = Formlet.ar(mid, 180 + (wob * 620), 0.01, 0.09) * 0.9;
                        sig = (sub + growl) * env * (gainDb.dbamp);
                        sig = LPF.ar(sig, 2400);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                        Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                }));

                // ---- plugin-gated flavors (mi-UGens) ----------------------------------
                if(HFRegistry.available[\MiBraids] == true, {
                        out.add(SynthDef(\hf_mi_braids_lead, { |freq = 440, amp = 0.2, pan = 0, dur = 1.2,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.1, gainDb = 0,
                                timbre = 0.5, color = 0.5, model = 0|
                                var env, sig;
                                env = EnvGen.ar(Env.perc(0.005, dur), 1, amp, doneAction: 2);
                                sig = MiBraids.ar(pit: (freq / 440).log2 * 12 + 60,
                                        timbre: timbre, color: color, model: model);
                                sig = sig[0] * env * (gainDb.dbamp) * 0.5;
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }));
                });

                ^out.asArray
        }
}
