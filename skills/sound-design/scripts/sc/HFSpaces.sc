// HFSpaces — studio-grade space: convolution reverb from procedurally generated
// impulse responses (no IR files, no downloads — the IR is synthesized in the
// language from seeded noise), plus mid/side stereo widening.
//
// The IR recipe: exponential decay envelope * seeded noise, lowpassed with a
// coefficient that darkens over time (air absorption), plus a sparse early-
// reflection comb in the first 80 ms. Two decorrelated seeds make the L/R pair.
// The kernels are prepared for PartConv via the core PreparePartConv b_gen
// command, so everything runs inside the offline (NRT) score — no server.

HFSpaces {
        // IR presets: seconds, darkness (0 bright..1 dark), early-reflection level,
        // low smear (filter coef), and gain. (classvar initializers must be
        // simple literals — filled in initClass, like HFMusic.)
        classvar <>irProfiles;

        *initClass {
                irProfiles = (
                        hall:          (sec: 2.6, dark: 0.45, early: 0.35, coef: 0.16, gain: 3.0),
                        chamber:       (sec: 1.6, dark: 0.38, early: 0.45, coef: 0.18, gain: 3.2),
                        plate:         (sec: 1.3, dark: 0.15, early: 0.15, coef: 0.22, gain: 3.4),
                        cave:          (sec: 3.4, dark: 0.72, early: 0.55, coef: 0.10, gain: 2.8),
                        underwater:    (sec: 2.2, dark: 0.85, early: 0.20, coef: 0.05, gain: 3.0),
                        bright_room:   (sec: 0.7, dark: 0.10, early: 0.55, coef: 0.26, gain: 3.6),
                        cathedral:     (sec: 4.2, dark: 0.55, early: 0.30, coef: 0.12, gain: 2.6)
                );
        }

        // Generate one channel of impulse response (mono array).
        *genIR { |profileName = \hall, seed = 31|
                var p = irProfiles[profileName.asSymbol] ? irProfiles[\hall];
                var pr = HFPr(seed.asInteger);
                var sr = 48000;
                var n = (sr * p[\sec]).asInteger;
                var ir = Array.new(n);
                var lp = 0.0;
                var i = 0;
                var earlyEnd = (sr * 0.08).asInteger;
                while({ i < n }, {
                        var t = i / n;
                        var env = (1 - t) ** (1.8 + (p[\dark] * 2.2));
                        var s = env * pr.range(-1, 1);
                        // darken over time: coef shrinks as the tail decays
                        var coef = p[\coef] * (1 - (p[\dark] * 0.6 * t));
                        lp = lp + (coef.max(0.03) * (s - lp));
                        // sparse early reflections
                        if((i < earlyEnd) and: { pr.coin(0.006) }, {
                                lp = lp + (pr.range(0.5, 1) * p[\early]);
                        });
                        ir.add(lp * p[\gain]);
                        i = i + 1;
                });
                ^ir
        }

        // Attach a convolution reverb to a score's reverb bus. Two flavors:
        //   * attachConvolution — used by HFScore.open when reverbEngine == \conv
        //     (spawns \hf_conv_rev as chain node 1501, tail order).
        //   * attachChain — used by HFScore.useConvolution mid-build (spawn at
        //     `id` with addToHead so it sits before the delay/master nodes).
        *attachConvolution { |score, profile = \hall, wet = 0.35|
                var bufL = score.allocSamples(this.genIR(profile, 31));
                var bufR = score.allocSamples(this.genIR(profile, 77));
                var fftSize = 1024;
                var kFramesL = fftSize * ((this.irFrames(profile) / (fftSize div: 2)).ceil.asInteger);
                var kFramesR = kFramesL;
                var kBufL = score.nextBuffer;
                var kBufR = score.nextBuffer;
                score.bufCommands.add([0, [\b_alloc, kBufL, kFramesL, 1]]);
                score.bufCommands.add([0, [\b_alloc, kBufR, kFramesR, 1]]);
                score.bufCommands.add([0, [\b_gen, kBufL, \PreparePartConv, bufL, fftSize]]);
                score.bufCommands.add([0, [\b_gen, kBufR, \PreparePartConv, bufR, fftSize]]);
                score.add(0, [\s_new, \hf_conv_rev, 1501, 1, 1000,
                        \inBus, HFBus.reverb, \outBus, HFBus.master, \wet, wet,
                        \kL, kBufL, \kR, kBufR]);
        }

        // Mid-build swap flavor (see HFScore.useConvolution). addToHead (0)
        // keeps the conv node before the delay/master nodes in audio order.
        *attachChain { |score, profile = \hall, wet = 0.35, id = 1504|
                var bufL = score.allocSamples(this.genIR(profile, 31));
                var bufR = score.allocSamples(this.genIR(profile, 77));
                var fftSize = 1024;
                var kFrames = fftSize * ((this.irFrames(profile) / (fftSize div: 2)).ceil.asInteger);
                var kBufL = score.nextBuffer;
                var kBufR = score.nextBuffer;
                score.bufCommands.add([0, [\b_alloc, kBufL, kFrames, 1]]);
                score.bufCommands.add([0, [\b_alloc, kBufR, kFrames, 1]]);
                score.bufCommands.add([0, [\b_gen, kBufL, \PreparePartConv, bufL, fftSize]]);
                score.bufCommands.add([0, [\b_gen, kBufR, \PreparePartConv, bufR, fftSize]]);
                score.add(0, [\s_new, \hf_conv_rev, id, 0, 1000,
                        \inBus, HFBus.reverb, \outBus, HFBus.master, \wet, wet,
                        \kL, kBufL, \kR, kBufR]);
        }

        *irFrames { |profile = \hall|
                var p = irProfiles[profile.asSymbol] ? irProfiles[\hall];
                ^((48000 * p[\sec]).asInteger)
        }

        *defs {
                ^[
                        // Convolution reverb bus: reads the shared reverb send bus,
                        // convolves with the generated kernels, writes to master.
                        SynthDef(\hf_conv_rev, { |inBus = 4, outBus = 2, wet = 0.35,
                                kL = 0, kR = 0, mult = 0.5|
                                var in = In.ar(inBus, 2);
                                var mono = (in[0] + in[1]) * 0.7;
                                var wetL = PartConv.ar(mono, 1024, kL);
                                var wetR = PartConv.ar(mono, 1024, kR);
                                ReplaceOut.ar(inBus, 0);
                                Out.ar(outBus, [wetL, wetR] * (wet * mult));
                        }, [\ir, \ir, nil, \ir, \ir, nil, \ir, \ir])
                ]
        }
}
