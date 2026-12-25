// HFSfxNature — the sound-effects factory, part 2: ambience textures, nature, and
// story sounds. Textures take a `dur` and loop internally; composites schedule small
// event streams with a seeded HFPr so every cue is reproducible.

HFSfxNature {
        *names {
                ^[
                        \wind, \wind_gust, \rain, \thunder_distant, \thunder_crack, \water_drop, \splash,
                        \stream, \ocean, \fire, \crickets, \birds, \leaves, \space_ambience, \cave_drip,
                        \musicbox_gliss, \harp_gliss, \bell_temple, \bell_church, \gong,
                        \sword_swing, \sword_clash, \magic, \magic_cast, \sparkle, \twinkle,
                        \heartbeat, \clock_tick, \suspense, \dream, \glitch_1, \glitch_2, \glitch_3,
                        \pop_bubble, \balloon, \punch, \slide_whistle, \boing, \ricochet, \splat,
                        \camera, \step_sand, \footstep, \whale, \alien_call
                ]
        }

        *handles { |name|
                ^this.names.includes(name)
        }

        *event { |score, time, name, a|
                switch(name,
                        \birds, { this.birds(score, time, a) },
                        \musicbox_gliss, { this.gliss(score, time, a, \hf_music_box, 1.8) },
                        \harp_gliss, { this.gliss(score, time, a, \hf_harp, 1.6) },
                        \magic, { this.magicSparkle(score, time, a) },
                        \magic_cast, { this.magicCast(score, time, a) },
                        \sparkle, { this.magicSparkle(score, time, a, 0.5) },
                        \camera, { this.camera(score, time, a) },
                        \cave_drip, { this.caveDrips(score, time, a) },
                        {
                                score.instr(("hf_sfx_" ++ name).asSymbol, time, a)
                        }
                )
        }

        // ---- composites -------------------------------------------------------------
        *birds { |score, time, a|
                var pr = HFPr((a[\seed] ? 42).asInteger);
                var dur = a[\dur] ? 3.0, t = 0, base = a[\pitch] ? 1.0;
                while({ t < dur }, {
                        var chirps = pr.int(2, 5), j = 0;
                        { j < chirps }.while({
                                score.instr(\hf_sfx_chirp, time + t + (j * pr.range(0.05, 0.1)),
                                        (freq: pr.range(2100, 3600) * base, amp: pr.range(0.1, 0.2),
                                                pan: pr.range(-0.6, 0.6), dur: pr.range(0.03, 0.07), rev: 0.15));
                                j = j + 1;
                        });
                        t = t + pr.range(0.3, 0.9);
                });
        }

        *gliss { |score, time, a, instr, spread = 1.6|
                var pr = HFPr((a[\seed] ? 13).asInteger);
                var n = a[\notes] ? 9, root = (a[\pitch] ? 1.0) * 523.25, up = (a[\up] ? true);
                var scale = [1, 9 / 8, 5 / 4, 4 / 3, 3 / 2, 5 / 3, 15 / 8, 2, 9 / 4, 5 / 2];
                n.do { |i|
                        var r = scale[(i / (n - 1) * (scale.size - 1)).round(1).asInteger] * root;
                        if(up.not) { r = scale.reverse[(i / (n - 1) * (scale.size - 1)).round(1).asInteger] * root };
                        score.instr(instr, time + (i * 0.065) + (pr.next * 0.01),
                                (freq: r, amp: (a[\amp] ? 0.35) * (1 - (i / (n + 4))), dur: pr.range(0.8, 1.6),
                                        rev: 0.4, pan: (i / (n - 1) - 0.5) * spread * 0.6));
                };
        }

        *magicSparkle { |score, time, a, spreadMul = 1.0|
                var pr = HFPr((a[\seed] ? 25).asInteger);
                var n = (a[\notes] ? 7), pitch = a[\pitch] ? 1.0;
                n.do { |i|
                        score.instr(\hf_music_box, time + (i * 0.05) + (pr.next * 0.03),
                                (freq: pr.pick([1568, 1760, 2093, 2349, 2637, 3136, 3520]) * pitch,
                                        amp: (a[\amp] ? 0.4) * pr.range(0.5, 1), dur: pr.range(0.7, 1.5),
                                        rev: 0.5, pan: pr.range(-0.6, 0.6) * spreadMul));
                };
        }

        *magicCast { |score, time, a|
                var pr = HFPr((a[\seed] ? 31).asInteger);
                var dur = a[\dur] ? 1.4;
                score.instr(\hf_sfx_whoosh, time, a.put(\reverse, 1).put(\dur, dur).put(\pitch, 1.6));
                this.magicSparkle(score, time + dur - 0.05, a.put(\amp, (a[\amp] ? 0.4) * 0.9));
        }

        *camera { |score, time, a|
                score.instr(\hf_sfx_click, time, a.put(\freq, 2600).put(\amp, (a[\amp] ? 0.5) * 0.9));
                score.instr(\hf_sfx_click, time + 0.07, a.put(\freq, 1500).put(\amp, (a[\amp] ? 0.5) * 0.7));
        }

        *caveDrips { |score, time, a|
                var pr = HFPr((a[\seed] ? 55).asInteger);
                var dur = a[\dur] ? 6.0, t = 0;
                while({ t < dur }, {
                        score.instr(\hf_sfx_water_drop, time + t,
                                (freq: pr.range(700, 1600), amp: pr.range(0.2, 0.4),
                                        pan: pr.range(-0.7, 0.7), rev: 0.75));
                        t = t + pr.range(0.25, 1.4);
                });
        }

        // ---- SynthDefs ---------------------------------------------------------------
        *defs {
                ^[
                        // ---- weather / water ----
                        SynthDef(\hf_sfx_wind, { |amp = 0.35, pan = 0, dur = 6, pitch = 1, intensity = 0.6,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                                var sig, cutoff, gust;
                                gust = LFNoise1.ar(0.07).range(0.3, 1);
                                cutoff = LFNoise1.ar(0.05).range(300, 1400) * pitch;
                                sig = LPF.ar(WhiteNoise.ar, cutoff) * gust * (0.4 + (intensity * 0.6));
                                sig = sig * EnvGen.ar(Env([0, 1, 1, 0], [1.2, (dur - 2.2).max(0.1), 1.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan + (SinOsc.kr(0.05) * 0.3)), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_wind_gust, { |amp = 0.45, pan = 0, dur = 2.2, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig;
                                sig = LPF.ar(WhiteNoise.ar, XLine.ar(240, 1500, dur * 0.5, doneAction: 0) * pitch);
                                sig = sig * EnvGen.ar(Env([0, 0.8, 1, 0.5, 0], [dur * 0.35, dur * 0.25, dur * 0.25, dur * 0.15]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan + (SinOsc.kr(0.3) * 0.4)), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_rain, { |amp = 0.3, pan = 0, dur = 8, intensity = 0.6,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig, bed, drops;
                                bed = LPF.ar(WhiteNoise.ar, 2200 + (intensity * 3000)) * 0.4;
                                drops = BPF.ar(WhiteNoise.ar, 1700, 0.5) * Dust.ar(14 + (intensity * 50)) * 0.35;
                                sig = (bed + drops) * EnvGen.ar(Env([0, 1, 0.9, 0], [0.8, (dur - 1.9).max(0.1), 1.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_thunder_distant, { |amp = 0.55, pan = 0, dur = 4, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0, gainDb = 0|
                                var sig, rumble, peak;
                                peak = EnvGen.ar(Env([0, 1, 0.6, 0], [0.4, 0.8, dur - 1.4].max(0.1)));
                                rumble = LPF.ar(WhiteNoise.ar, 120 * pitch) * peak;
                                rumble = rumble * (0.6 + (SinOsc.ar(0.6) * 0.2));
                                sig = rumble * EnvGen.ar(Env([0, 1, 1, 0], [0.3, dur - 0.9, 0.6]), doneAction: 2);
                                HFOut.mix(Pan2.ar((sig * 1.2).tanh * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_thunder_crack, { |amp = 0.7, pan = 0, dur = 3, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.55, dly = 0, gainDb = 0|
                                var crack, rumble, sig;
                                crack = HPF.ar(WhiteNoise.ar, 900) * EnvGen.ar(Env.perc(0.0006, 0.5, 1, -4.5));
                                rumble = LPF.ar(WhiteNoise.ar, 140 * pitch) * EnvGen.ar(Env.perc(0.3, dur, 0.9, -2), doneAction: 2);
                                sig = (crack * 0.8) + (rumble * 0.7);
                                HFOut.mix(Pan2.ar((sig * 1.2).tanh * 0.75, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_water_drop, { |amp = 0.4, pan = 0, freq = 900,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, plip;
                                plip = SinOsc.ar(XLine.ar(freq, freq * 0.55, 0.04)) * EnvGen.ar(Env.perc(0.001, 0.12, 1, -4), doneAction: 2);
                                HFOut.mix(Pan2.ar(plip * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_splash, { |amp = 0.5, pan = 0, dur = 0.8, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, burst, wash;
                                burst = BPF.ar(WhiteNoise.ar, XLine.ar(2500 * pitch, 500, dur * 0.5), 0.9)
                                        * EnvGen.ar(Env.perc(0.001, dur * 0.5, 1, -3.5));
                                wash = LPF.ar(WhiteNoise.ar, 900) * EnvGen.ar(Env.perc(0.02, dur, 0.6, -2), doneAction: 2);
                                sig = (burst * 0.8) + (wash * 0.5);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_stream, { |amp = 0.32, pan = 0, dur = 8,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                                var sig, bubbles;
                                bubbles = BPF.ar(WhiteNoise.ar, LFNoise1.ar(1.3).range(400, 1400), 0.6)
                                        * (0.4 + (SinOsc.ar(LFNoise1.ar(2).range(2, 6)) * 0.3));
                                sig = (LPF.ar(WhiteNoise.ar, 700) * 0.5) + bubbles;
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.6, (dur - 1.5).max(0.1), 0.9]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_ocean, { |amp = 0.45, pan = 0, dur = 12,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                                var sig, wave;
                                wave = SinOsc.ar(0.08).range(0.25, 1) * SinOsc.ar(0.055).range(0.5, 1);
                                sig = LPF.ar(WhiteNoise.ar, 450 + (wave * 1600)) * wave;
                                sig = sig + (LPF.ar(WhiteNoise.ar, 120) * wave * 0.4);
                                sig = sig * EnvGen.ar(Env([0, 1, 1, 0], [1.5, (dur - 3).max(0.1), 1.5]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_fire, { |amp = 0.4, pan = 0, dur = 8, intensity = 0.6,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig, crackle, bed;
                                bed = LPF.ar(WhiteNoise.ar, 320) * 0.5;
                                crackle = BPF.ar(WhiteNoise.ar, LFNoise1.ar(2.2).range(1200, 3200), 1.1)
                                        * Dust.ar(6 + (intensity * 22)) * 0.8;
                                sig = (bed + crackle) * EnvGen.ar(Env([0, 1, 0.9, 0], [0.7, (dur - 1.7).max(0.1), 1.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_crickets, { |amp = 0.22, pan = 0, dur = 8, freq = 4300,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig, chirp, gate;
                                gate = LFPulse.ar(1.8, 0, 0.18) * LFPulse.ar(16, 0, 0.6);
                                chirp = SinOsc.ar(freq) * gate * 0.4;
                                sig = chirp + (SinOsc.ar(freq * 0.995) * gate * LFPulse.ar(1.8, 0.5, 0.12) * 0.25);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.8, 0], [0.5, (dur - 1.5).max(0.1), 1.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_leaves, { |amp = 0.3, pan = 0, dur = 3.5,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig, flutter;
                                flutter = LFNoise1.ar(3.5).range(0.2, 1);
                                sig = BPF.ar(WhiteNoise.ar, 3200, 0.7) * flutter;
                                sig = HPF.ar(sig, 1800) * EnvGen.ar(Env([0, 1, 0.7, 0], [dur * 0.25, dur * 0.5, dur * 0.25]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_space_ambience, { |amp = 0.35, pan = 0, dur = 12, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0.1, gainDb = 0|
                                var drone, shine, dust, sig;
                                drone = SinOsc.ar([55, 55.4, 82.5] * pitch, mul: [0.4, 0.35, 0.2]).sum;
                                shine = SinOsc.ar([164.8, 220.5] * pitch, mul: [0.12, 0.08]).sum * SinOsc.kr(0.07).range(0.4, 1);
                                dust = BPF.ar(WhiteNoise.ar, 6000, 1.5) * Dust.ar(1.6) * 0.1;
                                sig = drone + (shine * 0.8) + dust;
                                sig = sig * EnvGen.ar(Env([0, 1, 1, 0], [2.0, (dur - 4).max(0.1), 2.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- bells / musical ----
                        SynthDef(\hf_sfx_bell_temple, { |amp = 0.5, pan = 0, freq = 220, dur = 5,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0, gainDb = 0|
                                var sig, env;
                                env = EnvGen.ar(Env.perc(0.002, dur, 1, -3.2), doneAction: 2);
                                sig = SinOsc.ar([freq, freq * 1.51, freq * 2.66, freq * 3.01, freq * 4.42],
                                        mul: [1, 0.5, 0.32, 0.28, 0.15]).sum;
                                HFOut.mix(Pan2.ar(sig * 0.3, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_bell_church, { |amp = 0.55, pan = 0, freq = 165, dur = 7,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.65, dly = 0, gainDb = 0|
                                var sig, env, hum;
                                env = EnvGen.ar(Env.perc(0.004, dur, 1, -2.8), doneAction: 2);
                                sig = SinOsc.ar([freq * 0.5, freq, freq * 1.19, freq * 1.56, freq * 2, freq * 2.66, freq * 3.36],
                                        mul: [0.5, 1, 0.55, 0.45, 0.3, 0.18, 0.1]).sum;
                                hum = SinOsc.ar(freq * 0.25) * 0.2;
                                HFOut.mix(Pan2.ar((sig + hum) * 0.28, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_gong, { |amp = 0.55, pan = 0, freq = 98, dur = 8,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0, gainDb = 0|
                                var sig, env, wash;
                                env = EnvGen.ar(Env.perc(0.006, dur, 1, -2.5), doneAction: 2);
                                sig = SinOsc.ar([freq, freq * 1.48, freq * 2.39, freq * 2.78, freq * 3.98, freq * 4.83],
                                        mul: [1, 0.6, 0.4, 0.34, 0.2, 0.12]).sum;
                                wash = BPF.ar(WhiteNoise.ar, 3000, 0.4) * EnvGen.ar(Env.perc(0.01, 0.6, 0.12));
                                HFOut.mix(Pan2.ar((sig + wash) * 0.3, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_twinkle, { |amp = 0.3, pan = 0, freq = 2500,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar([freq, freq * 1.27]) * EnvGen.ar(Env.perc(0.001, 0.35, 1, -4), doneAction: 2) * [1, 0.4];
                                HFOut.mix(Pan2.ar(sig.sum * 0.4, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_heartbeat, { |amp = 0.6, pan = 0, dur = 8, rate = 1.0,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.05, dly = 0, gainDb = 0|
                                var sig, beat, beat2, period;
                                period = 60 / (72 * rate);
                                beat = SinOsc.ar(48) * Decay2.ar(Impulse.ar(1 / period), 0.004, 0.18);
                                beat2 = SinOsc.ar(44) * Decay2.ar(Impulse.ar(1 / period, 0.3), 0.004, 0.14) * 0.7;
                                sig = beat + beat2;
                                sig = (sig * 1.3).tanh * 0.7;
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.5, (dur - 1.5).max(0.1), 1.0]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_clock_tick, { |amp = 0.5, pan = 0, dur = 8,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0, gainDb = 0|
                                var tick, tock, sig;
                                tick = BPF.ar(WhiteNoise.ar, 2600, 2.4) * Decay2.ar(Impulse.ar(1), 0.0004, 0.02) * 4;
                                tock = BPF.ar(WhiteNoise.ar, 1900, 2.2) * Decay2.ar(Impulse.ar(1, 0.5), 0.0004, 0.025) * 3.5;
                                sig = tick + tock;
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.3, (dur - 1.1).max(0.1), 0.8]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan + 0.1), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_suspense, { |amp = 0.45, pan = 0, dur = 6, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                                var drone, pulse, sig;
                                drone = LFSaw.ar(48 * pitch) * 0.25 + (SinOsc.ar(49.3 * pitch) * 0.25);
                                pulse = SinOsc.ar(90 * pitch) * LFPulse.ar(2.1, 0, 0.09) * 0.35;
                                sig = LPF.ar(drone + pulse, 700);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.85, 0], [0.6, (dur - 1.5).max(0.1), 0.9]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_dream, { |amp = 0.3, pan = 0, dur = 6, freq = 523,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.65, dly = 0.2, gainDb = 0|
                                var sig, env;
                                env = EnvGen.ar(Env([0, 1, 0.8, 0], [dur * 0.3, (dur * 0.4).max(0.1), dur * 0.3]), doneAction: 2);
                                sig = SinOsc.ar(freq * [1, 1.5, 2.01, 2.98], mul: [0.4, 0.25, 0.2, 0.08]).sum;
                                sig = sig * (0.8 + (SinOsc.kr(0.35) * 0.2));
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- glitch family ----
                        SynthDef(\hf_sfx_glitch_1, { |amp = 0.4, pan = 0, dur = 0.35, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0.15, gainDb = 0|
                                var sig, gate;
                                gate = LFPulse.ar(26, 0, 0.4) * LFPulse.ar(11, 0, 0.7);
                                sig = Pulse.ar(720 * pitch * LFPulse.ar(43, 0, 0.5).range(1, 2.4), 0.4);
                                sig = HPF.ar(sig * gate, 300);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.8, 0], [0.01, dur * 0.7, 0.05]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_glitch_2, { |amp = 0.4, pan = 0, dur = 0.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0, gainDb = 0|
                                var sig;
                                sig = Latch.ar(Saw.ar(1400 * pitch), LFPulse.ar(XLine.ar(2200, 80, dur), 0, 0.5));
                                sig = sig * EnvGen.ar(Env([0, 1, 0.7, 0], [0.005, dur * 0.6, dur * 0.3]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.4, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_glitch_3, { |amp = 0.4, pan = 0, dur = 0.28, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.08, dly = 0.1, gainDb = 0|
                                var sig, freq;
                                freq = EnvGen.ar(Env([3200, 500, 2400, 900], [dur * 0.25, dur * 0.3, dur * 0.4])) * pitch;
                                sig = Pulse.ar(freq, 0.5) * 0.5 + (SinOsc.ar(freq) * 0.3);
                                sig = BPF.ar(sig, freq * 1.5, 1.4);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.6, 1, 0], [0.004, dur * 0.3, dur * 0.3, dur * 0.25]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- foley / cartoon ----
                        SynthDef(\hf_sfx_pop_bubble, { |amp = 0.4, pan = 0, freq = 500,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.12, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(XLine.ar(freq * 1.6, freq.max(60), 0.05)) * EnvGen.ar(Env.perc(0.001, 0.06, 1, -6), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_balloon, { |amp = 0.5, pan = 0, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig, pop, wobble;
                                pop = HPF.ar(WhiteNoise.ar, 1200) * EnvGen.ar(Env.perc(0.0005, 0.03, 1, -5));
                                wobble = SinOsc.ar(XLine.ar(300, 90, 0.22) * pitch) * EnvGen.ar(Env.perc(0.002, 0.25, 0.7, -3));
                                sig = pop + wobble;
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_punch, { |amp = 0.6, pan = 0, dur = 0.3, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var thud, slap, sig;
                                thud = SinOsc.ar(XLine.ar(160 * pitch, 55, 0.16)) * EnvGen.ar(Env.perc(0.001, dur, 1, -4));
                                slap = BPF.ar(WhiteNoise.ar, 1100, 0.8) * EnvGen.ar(Env.perc(0.0005, 0.05, 0.6, -4));
                                sig = (thud.tanh * 0.8) + (slap * 0.5);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_slide_whistle, { |amp = 0.4, pan = 0, dur = 0.7, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(500 * pitch, 1750 * pitch, dur);
                                sig = SinOsc.ar(freq + (SinOsc.ar(6) * freq * 0.006)) * 0.6
                                        + (BPF.ar(WhiteNoise.ar, freq * 1.4, 1.8) * 0.1);
                                sig = sig * EnvGen.ar(Env([0, 0.9, 1, 0], [0.02, dur * 0.7, 0.06]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_boing, { |amp = 0.45, pan = 0, dur = 0.8, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.18, dly = 0, gainDb = 0|
                                var sig, freqEnv, gate;
                                freqEnv = EnvGen.ar(Env([1, 0.62, 1, 0.66, 1, 0.72, 1],
                                        [0.07, 0.09, 0.11, 0.13, 0.15, 0.17]));
                                gate = LFPulse.ar(XLine.ar(14, 3, dur), 0, 0.45).range(0.35, 1);
                                sig = SinOsc.ar(240 * pitch * freqEnv) * gate;
                                sig = sig * EnvGen.ar(Env.perc(0.002, dur, 1, -2.5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_ricochet, { |amp = 0.4, pan = 0, dur = 0.8, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.25, dly = 0.1, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(1900 * pitch, 320, dur) * (1 + (SinOsc.ar(22) * 0.05));
                                sig = SinOsc.ar(freq) * 0.6 + (Pulse.ar(freq, 0.3) * 0.2);
                                sig = sig * EnvGen.ar(Env.perc(0.002, dur, 1, -2.5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_splat, { |amp = 0.5, pan = 0, dur = 0.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig, wet;
                                wet = LPF.ar(WhiteNoise.ar, XLine.ar(3000 * pitch, 300, dur));
                                sig = wet * EnvGen.ar(Env.perc(0.0008, dur, 1, -3.5), doneAction: 2);
                                sig = sig + (SinOsc.ar(XLine.ar(280, 90, dur * 0.6)) * EnvGen.ar(Env.perc(0.001, dur * 0.7, 0.5, -3)));
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_step_sand, { |amp = 0.4, pan = 0,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.12, dly = 0, gainDb = 0|
                                var sig, crunch, thud;
                                crunch = LPF.ar(WhiteNoise.ar, 900) * EnvGen.ar(Env.perc(0.002, 0.09, 1, -2.5));
                                thud = SinOsc.ar(72) * EnvGen.ar(Env.perc(0.001, 0.09, 0.4, -3), doneAction: 2);
                                sig = (crunch * 0.8) + thud;
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_footstep, { |amp = 0.4, pan = 0, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.18, dly = 0, gainDb = 0|
                                var sig;
                                sig = BPF.ar(WhiteNoise.ar, 700 * pitch, 1.1) * EnvGen.ar(Env.perc(0.001, 0.07, 1, -3));
                                sig = sig + (SinOsc.ar(95 * pitch) * EnvGen.ar(Env.perc(0.001, 0.08, 0.5, -4), doneAction: 2));
                                HFOut.mix(Pan2.ar(sig * 0.75, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_chirp, { |amp = 0.18, pan = 0, freq = 2800, dur = 0.05,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(XLine.ar(freq, freq * 1.3, dur)) * EnvGen.ar(Env.perc(0.001, dur, 1, -4), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_whale, { |amp = 0.4, pan = 0, dur = 3.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.6, dly = 0.1, gainDb = 0|
                                var sig, freq;
                                freq = SinOsc.ar(0.4).range(180, 420) * pitch;
                                sig = SinOsc.ar(freq) * 0.5 + (SinOsc.ar(freq * 1.5) * 0.15);
                                sig = sig * EnvGen.ar(Env([0, 0.9, 0.7, 0], [0.5, dur * 0.5, 0.8]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_alien_call, { |amp = 0.4, pan = 0, dur = 2.2, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.55, dly = 0.25, gainDb = 0|
                                var sig, freq;
                                freq = SinOsc.ar(2.3).range(300, 900) * pitch;
                                sig = SinOsc.ar(freq + (SinOsc.ar(freq * 2.4) * (freq * 0.8)));
                                sig = sig * EnvGen.ar(Env([0, 1, 0.6, 0.9, 0], [0.3, 0.7, 0.4, 0.5]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.45, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_sword_swing, { |amp = 0.55, pan = 0, dur = 0.35, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig;
                                sig = BPF.ar(WhiteNoise.ar, XLine.ar(900 * pitch, 3800 * pitch, dur * 0.7), 2.2);
                                sig = sig * EnvGen.ar(Env([0, 0.7, 1, 0], [dur * 0.3, dur * 0.4, dur * 0.3], [2, 0, -4]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_sword_clash, { |amp = 0.6, pan = 0, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                                var sig, ring, strike;
                                strike = HPF.ar(WhiteNoise.ar, 2000) * EnvGen.ar(Env.perc(0.0004, 0.08, 0.9, -4));
                                ring = Klank.ar(`[[2200, 3260, 4470, 5930] * pitch, [0.5, 0.4, 0.3, 0.2], [0.7, 0.6, 0.5, 0.4]],
                                        strike * 0.7);
                                sig = strike + (ring * 0.5);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        })
                ]
        }
}
