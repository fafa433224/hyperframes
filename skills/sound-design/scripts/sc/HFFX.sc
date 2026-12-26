// HFFX — bus effects and the master chain, all from core UGens.
//
// Signal flow: every instrument writes dry to the master bus and a scaled copy to the
// reverb/delay send buses. The three bus synths below run at the group tail, in order
// reverb, delay, master, so voices always execute before them. Each bus synth reads its
// bus, CLEARS it (ReplaceOut) so nothing rings twice, then writes its processed output
// into the master bus.

HFFX {
        *defs {
                ^[
                        SynthDef(\hf_rev, { |inBus = 4, outBus = 2, wet = 1.0, revTime = 3.2, damp = 0.35|
                                var in, mono, wetL, wetR, out;
                                in = In.ar(inBus, 2);
                                ReplaceOut.ar(inBus, 0);   // read-once semantics for the send bus
                                mono = (in[0] + in[1]) * 0.7;
                                // Freeverb-style comb bank, decorrelated L/R
                                wetL = CombN.ar(mono, 0.02,
                                        [0.01116, 0.01188, 0.01277, 0.01356, 0.01422, 0.01491, 0.01557, 0.01617], revTime).sum;
                                wetR = CombN.ar(mono, 0.02,
                                        [0.01139, 0.01211, 0.01300, 0.01379, 0.01445, 0.01514, 0.01580, 0.01641], revTime).sum;
                                // Series allpass diffusion (freeverb topology, feedback ~0.5 per stage)
                                [0.00556, 0.00441, 0.00341, 0.00225].do { |d| wetL = AllpassN.ar(wetL, 0.01, d, d * 10) };
                                [0.00579, 0.00464, 0.00364, 0.00248].do { |d| wetR = AllpassN.ar(wetR, 0.01, d, d * 10) };
                                out = LPF.ar([wetL, wetR] * 0.125, 20000 - (damp * 14000));
                                Out.ar(outBus, out * wet * 0.35);
                        }, [\ir, \ir, nil, nil, nil]),

                        SynthDef(\hf_dly, { |inBus = 6, outBus = 2, wet = 1.0, dt = 0.375, fbAmt = 0.35, tone = 5000, blur = 0.12|
                                var in, sig, fb;
                                in = In.ar(inBus, 2);
                                ReplaceOut.ar(inBus, 0);
                                fb = LocalIn.ar(2);
                                // ping-pong: each side reads the opposite feedback leg
                                sig = in + ([fb[1], fb[0]] * fbAmt);
                                sig = DelayC.ar(sig, 2.0, dt + (LFNoise1.ar(0.13 ! 2) * blur * 0.01));
                                sig = LPF.ar(HPF.ar(sig, 160), tone);
                                LocalOut.ar(sig);
                                Out.ar(outBus, sig * wet * 0.42);
                        }, [\ir, \ir, nil, nil, nil, nil, nil]),

                        // Studio master v2 — the "sounds good on a phone speaker" chain.
                        // Order matters: rumble cut -> bass mono (phone-safe low end) ->
                        // stereo width above the mono band -> multiband warmth -> tonal
                        // tilt -> air exciter (harmonic sheen) -> glue comp -> soft clip
                        // -> safety limiter.
                        SynthDef(\hf_master, { |inBus = 2, outBus = 0, drive = 0.1, tilt = 0.15,
                                level = 1.0, width = 0.12, mbDrive = 0.0, air = 0.5, monoFreq = 110|
                                var sig, mid, side, lowMono, midHigh, sideHigh, wide;
                                var low, high, midBand, lowGain, midGain, highGain;
                                var airBand, sat;
                                sig = In.ar(inBus, 2);
                                // 1. rumble/DC control
                                sig = HPF.ar(sig, 24);
                                // 2. bass mono under monoFreq — tight, translation-proof low end
                                mid = (sig[0] + sig[1]) * 0.5;
                                side = (sig[0] - sig[1]) * 0.5;
                                lowMono = LPF.ar(mid, monoFreq);
                                midHigh = HPF.ar(mid, monoFreq);
                                sideHigh = HPF.ar(side, monoFreq);
                                wide = sideHigh * (1 + (width * 1.5));
                                sig = [lowMono + midHigh + wide, lowMono + midHigh - wide];
                                // 3. multiband shape: crossover by subtraction
                                low = LPF.ar(sig, 250);
                                high = HPF.ar(sig, 3500);
                                midBand = sig - low - high;
                                lowGain = 1 + (drive * 2.2) + mbDrive;
                                midGain = 1 + (drive * 1.2) + (mbDrive * 0.5);
                                highGain = 1 + (drive * 0.5);
                                low = (low * lowGain).tanh * (1 / lowGain).sqrt;
                                midBand = (midBand * midGain).tanh * (1 / midGain).sqrt;
                                high = (high * highGain).tanh * (1 / highGain).sqrt;
                                sig = (low + midBand + high) * 0.9;
                                // 4. gentle tonal tilt: airy top + solid low end
                                sig = BHiShelf.ar(BLowShelf.ar(sig, 240, 0.5, tilt.max(0)), 5500, 0.5, tilt * 0.8);
                                // 5. air exciter: generated harmonics above 6.5 kHz —
                                //    presence and detail on small speakers, sheen on big ones
                                airBand = HPF.ar(sig, 6500);
                                airBand = (airBand * 2.2).tanh * 0.55;
                                sig = sig + (airBand * air * 0.35);
                                // 6. glue compression (subtle 2:1 over -12 dB)
                                sig = Compander.ar(sig, sig, 0.25, 1.0, 0.5, 0.012, 0.18);
                                // 7. soft clip warmth — the last dB of analog-style density.
                                //    Asymmetric material rectifies slightly under tanh, so a
                                //    LeakDC right after keeps the output mean-centered.
                                sat = (sig * 1.06).tanh * 0.94;
                                sig = sig + ((sat - sig) * 0.7);
                                sig = LeakDC.ar(sig, 0.995);
                                // 8. safety limiter at -0.5 dBFS
                                sig = Limiter.ar(sig * level, 0.944, 0.008);
                                Out.ar(outBus, sig);
                        }, [\ir, \ir, nil, nil, nil, nil, nil, nil, nil])
                ]
        }
}
