// HFDrums2 — the second percussion bank: the kits today's social-media music is
// actually built from. Trap 808s with glide, hat rolls, amapiano log drums,
// guira, tabla, dhol, surdo, cajon, orchestral tam-tam and bell tree — every
// one pure core UGens, same voice contract as HFDrums (amp/pan/rev/dly/gainDb).

HFDrums2 {
        *defs {
                ^[
                        // Trap / drill 808 sub kick: pitch glide, tanh drive, long tuned decay.
                        SynthDef(\hf_kick_trap, { |amp = 0.95, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.02, dly = 0, gainDb = 0, freq = 41, glide = 1.6, decay = 0.9|
                                var env, drop, body, click, sig;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -3.2), doneAction: 2);
                                drop = XLine.ar(freq * (1.5 + glide), freq, 0.09);
                                body = SinOsc.ar(drop) * env;
                                body = (body * 2.2).tanh * 0.82;
                                click = HPF.ar(WhiteNoise.ar, 2000) * EnvGen.ar(Env.perc(0.0003, 0.008, 0.4));
                                sig = body + click;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Trap hat roll: one burst of hats accelerating from rateLo to rateHi.
                        SynthDef(\hf_hat_roll, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.06, dly = 0, gainDb = 0, dur = 0.6, rateLo = 10, rateHi = 34, tone = 9500|
                                var gate, rate, hits, env, sig;
                                gate = EnvGen.ar(Env.linen(0.01, dur, 0.03), doneAction: 2);
                                rate = XLine.kr(rateLo, rateHi, dur);
                                hits = Impulse.ar(rate);
                                sig = HPF.ar(WhiteNoise.ar, tone)
                                        * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -8), hits);
                                // sparkle rises as it accelerates
                                sig = sig * (1 + (0.5 * EnvGen.ar(Env.linen(0, dur, 0))));
                                sig = sig * gate;
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Amapiano log drum: pitched percussive bass blob with a downward bend.
                        SynthDef(\hf_log_drum, { |amp = 0.85, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.08, dly = 0, gainDb = 0, freq = 110, decay = 0.35|
                                var env, bend, body, knock, sig;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -4), doneAction: 2);
                                bend = XLine.ar(freq * 2.4, freq, 0.06);
                                body = SinOsc.ar(bend) * env;
                                body = (body * 1.8).tanh * 0.9;
                                knock = BPF.ar(WhiteNoise.ar, freq * 6, 1.5) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.35));
                                sig = body + knock;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Guira / guiro scraper: jittery metal brush bursts (dembow, cumbia).
                        SynthDef(\hf_guira, { |amp = 0.45, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.12, dly = 0, gainDb = 0, dur = 0.18, tone = 5200|
                                var env, scrape, ribbed, sig;
                                env = EnvGen.ar(Env.linen(0.004, dur, 0.03), doneAction: 2);
                                // ribbed surface: amplitude comb from a fast LFO with slight drift
                                ribbed = 0.55 + (LFPulse.ar(70, 0, 0.5, 0.45) * LFNoise1.ar(11).range(0.6, 1.1));
                                scrape = HPF.ar(WhiteNoise.ar, tone) * ribbed;
                                sig = (scrape * 0.7 + (BPF.ar(WhiteNoise.ar, tone * 0.6, 2) * ribbed * 0.3)) * env;
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Tabla pair in one def: voice 0 = bayan (bass, palm-glide),
                        // voice 1 = dayan (ringing tonic + slap). The signature of India.
                        SynthDef(\hf_tabla, { |amp = 0.6, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.25, dly = 0, gainDb = 0, freq = 110, voice = 0, decay = 0.5|
                                var env, glide, body, slap, ring, sig;
                                env = EnvGen.ar(Env.perc(0.0015, decay, 1, -3.4), doneAction: 2);
                                glide = XLine.ar(freq * Select.kr(voice < 0.5, [1.9, 1.35]), freq, 0.05);
                                body = SinOsc.ar(glide) * env;
                                body = (body * 1.6).tanh * 0.85;
                                slap = BPF.ar(WhiteNoise.ar, freq * Select.kr(voice < 0.5, [7, 14]), 1.4)
                                        * EnvGen.ar(Env.perc(0.0005, 0.018, 0.4));
                                ring = Select.kr(voice < 0.5, [
                                        SinOsc.ar(freq * 2.51) * env * 0.18,        // bayan overtone
                                        SinOsc.ar(freq * 5.97) * env * 0.12          // dayan harmonic
                                ]);
                                sig = body + slap + ring;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Dhol (bhangra barrel drum): tight double-headed punch with a snap.
                        SynthDef(\hf_dhol, { |amp = 0.8, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.15, dly = 0, gainDb = 0, freq = 120, open = 0|
                                var env, dec, body, snap, sig;
                                dec = Select.kr(open > 0.5, [0.28, 0.7]);
                                env = EnvGen.ar(Env.perc(0.001, dec, 1, -3.8), doneAction: 2);
                                body = SinOsc.ar(XLine.ar(freq * 1.8, freq, 0.04)) * env;
                                snap = BPF.ar(WhiteNoise.ar, 2800, 1.1) * EnvGen.ar(Env.perc(0.0004, 0.014, 0.5));
                                sig = (body * 1.4).tanh * 0.85 + snap;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Surdo: the deep Brazilian carnival bass drum, softly muffled.
                        SynthDef(\hf_surdo, { |amp = 0.85, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.1, dly = 0, gainDb = 0, freq = 62, decay = 0.55|
                                var env, drop, skin, sig;
                                env = EnvGen.ar(Env.perc(0.002, decay, 1, -2.6), doneAction: 2);
                                drop = XLine.ar(freq * 1.4, freq, 0.08);
                                skin = BPF.ar(WhiteNoise.ar, 900, 0.8) * EnvGen.ar(Env.perc(0.0008, 0.04, 0.22));
                                sig = (SinOsc.ar(drop) * env + skin) * 0.95;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Cajon: snappy wooden box thump with a slap corner.
                        SynthDef(\hf_cajon, { |amp = 0.7, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.12, dly = 0, gainDb = 0, freq = 95, slap = 0.3|
                                var env, body, snare, sig;
                                env = EnvGen.ar(Env.perc(0.001, 0.3, 1, -4.2), doneAction: 2);
                                body = SinOsc.ar(XLine.ar(freq * 2.1, freq, 0.05)) * env;
                                snare = BPF.ar(WhiteNoise.ar, 1700, 1.3) * EnvGen.ar(Env.perc(0.0005, 0.05, 0.6 * slap));
                                sig = (body * 1.5).tanh * 0.8 + snare;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Tam-tam: the big orchestral gong. Inharmonic partials + breathy wash.
                        SynthDef(\hf_tamtam, { |amp = 0.6, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.5, dly = 0, gainDb = 0, freq = 68, decay = 6|
                                var env, wash, partials, sig, wobble;
                                env = EnvGen.ar(Env.perc(0.012, decay, 1, -2.2), doneAction: 2);
                                wash = Resonz.ar(WhiteNoise.ar, freq * 3.1, 0.6) * env * 0.4;
                                partials = Mix([
                                        SinOsc.ar(freq * 1.0) * 0.5, SinOsc.ar(freq * 2.41) * 0.35,
                                        SinOsc.ar(freq * 3.87) * 0.22, SinOsc.ar(freq * 5.42) * 0.13,
                                        SinOsc.ar(freq * 8.19) * 0.08
                                ]);
                                wobble = 1 + (SinOsc.ar(4.7, 0, 0.06) * env);
                                sig = (partials * env * wobble) + wash;
                                sig = (sig * 1.3).tanh * 0.85;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Castanets: two quick ribbed wooden clacks.
                        SynthDef(\hf_castanets, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.14, dly = 0, gainDb = 0, freq = 2400|
                                var click1, click2, sig;
                                click1 = BPF.ar(WhiteNoise.ar, freq, 2.2) * EnvGen.ar(Env.perc(0.0004, 0.03, 1, -6));
                                click2 = BPF.ar(WhiteNoise.ar, freq * 1.18, 2.0) * EnvGen.ar(Env.perc(0.0004, 0.026, 0.8, -6));
                                sig = click1 + DelayL.ar(click2, 0.1, 0.055);
                                HFOut.mix(Pan2.ar(sig * 0.9, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Temple block: hollow wooden knock (koto ensembles, kung-fu films).
                        SynthDef(\hf_temple_block, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0, freq = 520, decay = 0.12|
                                var env, body, knock, sig;
                                env = EnvGen.ar(Env.perc(0.0006, decay, 1, -5), doneAction: 2);
                                body = SinOsc.ar(freq * [1, 1.48]).sum * 0.6 * env;
                                knock = BPF.ar(WhiteNoise.ar, freq * 2.4, 1.8) * env * 0.4;
                                sig = body + knock;
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Anvil: bright metal clang with a long ring.
                        SynthDef(\hf_anvil, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.35, dly = 0, gainDb = 0, freq = 1720, decay = 1.4|
                                var env, strike, ring, sig;
                                env = EnvGen.ar(Env.perc(0.0008, decay, 1, -4.4), doneAction: 2);
                                strike = BPF.ar(WhiteNoise.ar, freq * 1.6, 1.1) * EnvGen.ar(Env.perc(0.0004, 0.015, 0.7));
                                ring = Pulse.ar([freq, freq * 2.34, freq * 3.09, freq * 4.72], 0.5, [0.5, 0.3, 0.2, 0.1]).sum * env;
                                sig = strike + ring;
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Shekere: beaded-gourd rattle, a handful of wobbly bursts.
                        SynthDef(\hf_shekere, { |amp = 0.4, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.16, dly = 0, gainDb = 0, dur = 0.16|
                                var env, bead, net, sig;
                                env = EnvGen.ar(Env.linen(0.003, dur, 0.04), doneAction: 2);
                                bead = HPF.ar(WhiteNoise.ar, 4800);
                                net = bead * (0.4 + (LFPulse.ar(46, 0, 0.62, 0.5) * LFNoise2.ar(17).range(0.5, 1.2)));
                                sig = (net + (BPF.ar(WhiteNoise.ar, 2300, 1.4) * net * 0.25)) * env;
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),

                        // Bell tree: a cascade of tiny bells sweeping up — the magic riser.
                        SynthDef(\hf_bell_tree, { |amp = 0.4, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.45, dly = 0, gainDb = 0, dur = 1.4, base = 2100|
                                var env, gate, hits, idx, sig, panSweep;
                                gate = EnvGen.ar(Env.linen(0.01, dur, 0.1), doneAction: 2);
                                hits = Impulse.ar((dur.reciprocal) * 16);
                                idx = Phasor.ar(0, 1, 0, 16) / 16;  // rising position each hit
                                sig = SinOsc.ar(base * (1 + (idx * 1.9)))
                                        * EnvGen.ar(Env.perc(0.0005, 0.14, 1, -7), hits)
                                        * (0.25 + (idx * 0.75));
                                sig = sig + (BPF.ar(WhiteNoise.ar, base * 2.6, 2)
                                        * EnvGen.ar(Env.perc(0.0003, 0.05, 0.3), hits));
                                panSweep = pan + (idx * 0.7 - 0.35);
                                sig = Pan2.ar(sig * gate, panSweep);
                                HFOut.mix(sig, out, revBus, dlyBus, amp, rev, dly, gainDb);
                        })
                ]
        }
}
