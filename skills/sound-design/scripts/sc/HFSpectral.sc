// HFSpectral — FFT-domain voices: upward-drifting shimmer, morphing spectral
// filters, frozen-spectrum magic and a vocoder choir. Every UGen here (FFT,
// IFFT, PV_BinShift, PV_BrickWall, PV_MagSmear, PV_MagFreeze, PV_Diffuser,
// PV_BinScramble, PV_ConformalMap, PV_MagAbove) is core SuperCollider, so the
// whole engine runs headless on a stock install.

HFSpectral {
        *defs {
                ^[
                        // Spectral shimmer: a warm saw stack, its bins shifted slowly
                        // upward and smeared — light rising through water.
                        SynthDef(\hf_spec_shimmer, { |freq = 220, amp = 0.13, dur = 8, pan = 0,
                                out = 2, revBus = 4, rev = 0.6, dlyBus = 6, dly = 0.12, gainDb = 0,
                                drift = 0.6|
                                var env, src, chain, sig;
                                env = EnvGen.ar(Env.linen(1.0, dur - 2 max: 0.2, 1.0), doneAction: 2);
                                src = Mix.ar([
                                        Saw.ar(freq * 0.997, 0.5), Saw.ar(freq * 1.004, 0.5),
                                        Saw.ar(freq * 0.501, 0.35), Saw.ar(freq * 2.002, 0.2)
                                ]);
                                chain = FFT(LocalBuf(1024), src);
                                chain = PV_BinShift(chain, 1,
                                        LFSaw.kr(0.07).range(0.25, 1 + drift), LFSaw.kr(0.05).range(0, 8));
                                chain = PV_MagSmear(chain, 0.55);
                                sig = LeakDC.ar(IFFT(chain) * env * amp * (gainDb.dbamp) * 0.5);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }),

                        // Spectral warp: a comb of bins that opens and closes — ghost
                        // radio / alien signal. The rect-comb width breathes.
                        SynthDef(\hf_spec_warp, { |freq = 330, amp = 0.14, dur = 5, pan = 0,
                                out = 2, revBus = 4, rev = 0.45, dlyBus = 6, dly = 0.2, gainDb = 0|
                                var env, src, chain, sig;
                                env = EnvGen.ar(Env.linen(0.4, dur - 0.8 max: 0.2, 0.4), doneAction: 2);
                                src = Mix.ar([Pulse.ar(freq, 0.5, 0.4), Pulse.ar(freq * 1.4983, 0.5, 0.25)]);
                                chain = FFT(LocalBuf(1024), src);
                                chain = PV_RectComb(chain,
                                        LFNoise0.kr(0.4).range(4, 16),  // teeth
                                        LFSaw.kr(0.11).range(0.15, 0.85)); // gap width morphs
                                chain = PV_MagAbove(chain, 0.02);
                                sig = LeakDC.ar(IFFT(chain) * env * amp * (gainDb.dbamp) * 0.6);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }),

                        // Frozen spectrum: an internal bell source freezes mid-decay and
                        // holds — time-stop magic, hovering objects.
                        SynthDef(\hf_spec_freeze, { |freq = 660, amp = 0.15, dur = 3, pan = 0,
                                out = 2, revBus = 4, rev = 0.55, dlyBus = 6, dly = 0.1, gainDb = 0|
                                var env, src, chain, sig, freezeEnv;
                                env = EnvGen.ar(Env.linen(0.15, dur - 0.3 max: 0.1, 0.9), doneAction: 2);
                                src = Mix.ar([
                                        SinOsc.ar(freq), SinOsc.ar(freq * 2.7565) * 0.5,
                                        SinOsc.ar(freq * 5.404) * 0.3, SinOsc.ar(freq * 8.93) * 0.2
                                ]) * EnvGen.ar(Env.perc(0.002, 1.2));
                                chain = FFT(LocalBuf(1024), src);
                                // freeze after 0.35s: before that, pass through
                                freezeEnv = EnvGen.ar(Env([0, 0, 1], [0.35, 0.01]));
                                chain = PV_MagFreeze(chain, freezeEnv);
                                chain = PV_MagSmear(chain, 0.35);
                                sig = LeakDC.ar(IFFT(chain) * env * amp * (gainDb.dbamp) * 0.55);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }),

                        // Vocoder choir: formant carrier morphs under a vowel-shaped
                        // modulator — a choir that sings vowels without words.
                        SynthDef(\hf_spec_vocode, { |freq = 220, amp = 0.12, dur = 10, pan = 0,
                                out = 2, revBus = 4, rev = 0.6, dlyBus = 6, dly = 0.1, gainDb = 0|
                                var env, carrier, f1, formants, cChain, mChain, chain, sig;
                                env = EnvGen.ar(Env.linen(1.5, dur - 3 max: 0.2, 1.5), doneAction: 2);
                                carrier = Mix.ar([Saw.ar(freq), Saw.ar(freq * 1.006)]);
                                // vowel formants sweep a..o..u through band-limited pulses
                                f1 = LFGauss.ar(0.2).range(0, 1); // slow morph control
                                // formant filters: NARROW Q (rq ~0.02-0.03). Wide rq
                                // near-unstable BPFs explode the magnitudes (1e10) and
                                // slam the master limiter into asymmetric clipping DC.
                                formants = Mix.ar([
                                        BPF.ar(Pulse.ar(freq * 0.5, 0.5), 730 + (f1 * 300), 0.03) * 6,
                                        BPF.ar(Pulse.ar(freq * 0.5, 0.5), 1090 + (f1 * -350), 0.025) * 5,
                                        BPF.ar(Pulse.ar(freq * 0.5, 0.5), 2440 + (f1 * -900), 0.02) * 4
                                ]);
                                cChain = FFT(LocalBuf(1024), carrier);
                                mChain = FFT(LocalBuf(1024), formants * 0.5);
                                chain = PV_MagMul(cChain, mChain);
                                chain = PV_MagSmear(chain, 0.25);
                                // PV_MagMul fattens the lowest bins into sub-audio
                                // rumble; highpass it at the voice, not the master
                                sig = LeakDC.ar(HPF.ar(IFFT(chain), 30) * env * amp * (gainDb.dbamp) * 0.5);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        }),

                        // Spectral scatter: bins scattered in bands — glitchy data
                        // streams and crystal machinery.
                        SynthDef(\hf_spec_scatter, { |freq = 880, amp = 0.13, dur = 4, pan = 0,
                                out = 2, revBus = 4, rev = 0.4, dlyBus = 6, dly = 0.18, gainDb = 0|
                                var env, src, chain, sig;
                                env = EnvGen.ar(Env.linen(0.2, dur - 0.4 max: 0.1, 0.3), doneAction: 2);
                                src = Pulse.ar(freq, 0.35, 0.5) + (Pulse.ar(freq * 2.01, 0.6, 0.3));
                                chain = FFT(LocalBuf(1024), src);
                                chain = PV_BinScramble(chain,
                                        LFSaw.kr(0.3).range(0.1, 0.85),
                                        LFNoise0.kr(3).range(0.1, 0.7));
                                chain = PV_MagSmear(chain, 0.4);
                                sig = LeakDC.ar(IFFT(chain) * env * amp * (gainDb.dbamp) * 0.6);
                                Out.ar(out, Pan2.ar(sig, pan));
                                Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                                Out.ar(dlyBus, Pan2.ar(sig, pan) * dly * 0.5);
                        })
                ]
        }
}
