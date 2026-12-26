// HFSfx — the sound-effects factory, part 1: transitions, impacts, UI and sci-fi.
// Textures and story sounds live in HFSfxNature.sc. Every preset:
//   - starts its attack AT the scheduled time (no lead-in silence), so "first transient
//     lands one frame after its picture" holds by construction;
//   - is deterministic given the same seed (HFPr drives all composite scheduling);
//   - takes amp, pan, dur, pitch (0.5..2 multiplies the tonal center), intensity (0..1),
//     gainDb and the standard routing args.

HFSfx {
        // ---- catalog ---------------------------------------------------------------
        *catalog {
                ^HFSfx.names ++ HFSfxNature.names
        }

        *names {
                ^[
                        \whoosh, \whoosh_short, \whoosh_cinematic, \whoosh_reverse,
                        \riser, \riser_impact, \impact, \impact_bass_1, \impact_bass_2, \hit_sparkle,
                        \boom, \sub_drop, \braam, \slam, \sweep_down,
                        \click, \click_soft, \tap, \tick, \pop, \blip, \beep_soft, \boop, \ping, \chime, \typing,
                        \notification, \success, \error, \confirm, \cancel, \toggle, \keystroke, \key_press,
                        \laser, \laser_soft, \zap, \teleport, \portal, \scanner, \sonar,
                        \radio_static, \radio_blip, \geiger, \hyperspace, \forcefield,
                        \power_up, \power_down, \energy_charge, \emp, \alarm, \alarm_soft,
                        \thruster, \engine, \servo, \robot_beep, \droid_chatter, \computer_boot, \data_stream
                ]
        }

        // ---- router ----------------------------------------------------------------
        *event { |score, time, name, args = nil|
                var a = args ? ();
                switch(name.asSymbol,
                        \key_press, { score.instr(\hf_sfx_keystroke, time, a) },
                        \keystroke, { score.instr(\hf_sfx_keystroke, time, a) },
                        \typing, { this.typingBurst(score, time, a) },
                        \riser_impact, { this.riserImpact(score, time, a) },
                        \hit_sparkle, { this.impactSparkle(score, time, a) },
                        \power_up, { this.powerSequence(score, time, a, true) },
                        \power_down, { this.powerSequence(score, time, a, false) },
                        \success, { this.twoNote(score, time, a, [880, 1318.5]) },
                        \error, { this.twoNote(score, time, a, [392, 311.1]) },
                        \confirm, { this.twoNote(score, time, a, [660, 660], 0.09) },
                        \cancel, { this.twoNote(score, time, a, [520, 392]) },
                        \notification, { this.twoNote(score, time, a, [987.8, 1318.5], 0.12) },
                        \toggle, { this.twoNote(score, time, a, [1100, 700], 0.07) },
                        \droid_chatter, { this.droidChatter(score, time, a) },
                        \geiger, { this.geiger(score, time, a) },
                        \computer_boot, { this.computerBoot(score, time, a) },
                        \data_stream, { this.dataStream(score, time, a) },
                        \whoosh_reverse, {
                                score.instr(\hf_sfx_whoosh, time, a.put(\reverse, 1))
                        },
                        \whoosh_short, {
                                score.instr(\hf_sfx_whoosh, time, a.put(\dur, 0.32).put(\rev, 0.18))
                        },
                        \whoosh_cinematic, {
                                score.instr(\hf_sfx_whoosh, time,
                                        a.put(\dur, 1.1).put(\rev, 0.5).put(\pitch, 0.7).put(\intensity, 0.95))
                        },
                        \impact_bass_1, {
                                score.instr(\hf_sfx_impact, time,
                                        a.put(\sub, 1.3).put(\ring, 0.3).put(\dur, 1.6))
                        },
                        \impact_bass_2, {
                                score.instr(\hf_sfx_impact, time,
                                        a.put(\sub, 1.6).put(\ring, 0.15).put(\dur, 1.2).put(\pitch, 0.72))
                        },
                        {
                                // everything else is one synth; every def in both SFX files shares the
                                // hf_sfx_ prefix, and nature/texture composites route in HFSfxNature.
                                if(HFSfxNature.handles(name.asSymbol)) {
                                        HFSfxNature.event(score, time, name.asSymbol, a)
                                } {
                                        score.instr(("hf_sfx_" ++ name).asSymbol, time, a)
                                }
                        }
                )
        }

        *typingBurst { |score, time, a|
                var pr = HFPr((a[\seed] ? 77).asInteger);
                var dur = a[\dur] ? 1.6, t = 0;
                while({ t < dur }, {
                        score.instr(\hf_sfx_keystroke, time + t,
                                (amp: pr.range(0.22, 0.4), freq: pr.range(1200, 2200), pan: pr.range(-0.1, 0.1)));
                        t = t + pr.gauss(0.11, 0.035).max(0.045);
                });
        }

        // ---- composites ------------------------------------------------------------
        *riserImpact { |score, time, a|
                var dur = (a[\dur] ? 2.0), pitch = (a[\pitch] ? 1.0);
                score.instr(\hf_sfx_riser, time, a.put(\dur, dur * 0.9));
                score.instr(\hf_sfx_impact, time + (dur * 0.9) - 0.04,
                        (freq: 40 * pitch, amp: (a[\amp] ? 0.8), pan: (a[\pan] ? 0), gainDb: (a[\gainDb] ? 0)));
        }

        *impactSparkle { |score, time, a|
                var pr = HFPr((a[\seed] ? 5).asInteger);
                var pitch = a[\pitch] ? 1.0;
                score.instr(\hf_sfx_impact, time, a);
                5.do { |i|
                        score.instr(\hf_music_box, time + 0.05 + (i * 0.055) + (pr.next * 0.02),
                                (freq: pr.pick([1568, 1976, 2349, 2637, 3136]) * pitch,
                                        amp: 0.1 * (a[\amp] ? 0.7), dur: 0.8, rev: 0.5, pan: pr.range(-0.5, 0.5)));
                };
        }

        *powerSequence { |score, time, a, up = true|
                var pr = HFPr((a[\seed] ? 11).asInteger);
                var n = 7, base = a[\pitch] ? 1.0;
                n.do { |i|
                        var t = i / (n - 1);
                        if(up.not) { t = 1 - t };
                        score.instr(\hf_sfx_blip, time + (i * 0.065),
                                (freq: (240 + (t.squared * 1300)) * base,
                                        amp: (a[\amp] ? 0.55) * (0.5 + (t * 0.5)), dur: 0.09, pan: (a[\pan] ? 0),
                                        rev: 0.2 + (t * 0.2)));
                };
        }

        *twoNote { |score, time, a, freqs, gap = 0.13|
                var amp = a[\amp] ? 0.5, pan = a[\pan] ? 0, pitch = a[\pitch] ? 1.0;
                score.instr(\hf_sfx_blip, time,
                        (freq: freqs[0] * pitch, amp: amp * 0.85, dur: 0.1, pan: pan, rev: 0.25));
                score.instr(\hf_sfx_blip, time + gap,
                        (freq: freqs[1] * pitch, amp: amp, dur: 0.14, pan: pan, rev: 0.3));
        }

        *droidChatter { |score, time, a|
                var pr = HFPr((a[\seed] ? 21).asInteger);
                var n = pr.int(4, 8), t = 0, base = a[\pitch] ? 1.0;
                n.do { |i|
                        var dur = pr.range(0.05, 0.16);
                        score.instr(\hf_lead_fm, time + t,
                                (freq: pr.range(300, 900) * base, amp: 0.16, dur: dur,
                                        ratio: pr.pick([1.5, 2.0, 3.01, 4.0]), index: pr.range(2, 6),
                                        pan: pr.range(-0.6, 0.6), rev: 0.15));
                        t = t + dur + pr.range(0.02, 0.09);
                };
        }

        *geiger { |score, time, a|
                var pr = HFPr((a[\seed] ? 33).asInteger);
                var dur = a[\dur] ? 3.0, t = 0, rate = a[\intensity] ? 6;
                while({ t < dur }, {
                        score.instr(\hf_sfx_tick, time + t,
                                (amp: pr.range(0.12, 0.3), pan: pr.range(-0.3, 0.3)));
                        t = t + pr.gauss(1 / rate, 0.4).max(0.02);
                });
        }

        *computerBoot { |score, time, a|
                var pr = HFPr((a[\seed] ? 7).asInteger);
                var pitch = a[\pitch] ? 1.0;
                score.instr(\hf_sfx_thruster, time, (dur: 1.6, amp: 0.25, pitch: 1.4, rev: 0.2));
                4.do { |i|
                        score.instr(\hf_sfx_blip, time + 0.15 + (i * 0.09),
                                (freq: [660, 880, 1100, 1470][i] * pitch, amp: 0.3, dur: 0.08, rev: 0.25));
                };
                score.instr(\hf_sfx_blip, time + 0.15 + (4 * 0.09) + 0.06,
                        (freq: 1960 * pitch, amp: 0.35, dur: 0.2, rev: 0.35));
        }

        *dataStream { |score, time, a|
                var pr = HFPr((a[\seed] ? 9).asInteger);
                var dur = a[\dur] ? 1.5, t = 0;
                while({ t < dur }, {
                        score.instr(\hf_sfx_blip, time + t,
                                (freq: pr.range(600, 2400), amp: pr.range(0.08, 0.2),
                                        dur: pr.range(0.02, 0.05), pan: pr.range(-0.7, 0.7), rev: 0.2));
                        t = t + pr.range(0.02, 0.09);
                });
        }

        // ---- SynthDefs --------------------------------------------------------------
        *defs {
                ^[
                        SynthDef(\hf_sfx_whoosh, { |amp = 0.6, pan = 0, dur = 0.7, pitch = 1, intensity = 0.7,
                                reverse = 0, out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var env, fenv, noise, sig, aenv;
                                env = EnvGen.ar(Env([0, 0.35, 1, 0.55, 0], [dur * 0.3, dur * 0.25, dur * 0.25, dur * 0.2], [2, 0, -2.5]), doneAction: 2);
                                aenv = Select.ar(reverse, [env, EnvGen.ar(Env([0, 0.2, 1, 1.2, 0], [dur * 0.55, dur * 0.35, dur * 0.05, 0.02], 2), doneAction: 2)]);
                                fenv = EnvGen.ar(Env([300, 2600, 700], [dur * 0.55, dur * 0.45], [3, -3]));
                                noise = BPF.ar(WhiteNoise.ar, fenv * pitch, 1.15);
                                sig = noise * aenv * (0.6 + (intensity * 0.6));
                                sig = sig + (BPF.ar(WhiteNoise.ar, fenv * pitch * 2.7, 1.4) * aenv * intensity * 0.25);
                                HFOut.mix(Pan2.ar(sig, pan + EnvGen.ar(Env([-0.75, 0.75], [dur]))), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_riser, { |amp = 0.6, pan = 0, dur = 2, pitch = 1, intensity = 0.8,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                                var env, freq, sig;
                                env = EnvGen.ar(Env([0, 0.1, 0.45, 1, 0], [dur * 0.5, dur * 0.3, dur * 0.18, 0.1], [2.5, 1.5, 2.5, -5]), doneAction: 2);
                                freq = XLine.ar(180 * pitch, 2900 * pitch, dur);
                                sig = (BPF.ar(WhiteNoise.ar, freq, 1.8) * (0.8 + (intensity * 0.3)))
                                        + (LFSaw.ar(freq) * 0.22 * intensity)
                                        + (SinOsc.ar(freq * 0.5) * 0.12);
                                sig = sig * env;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_impact, { |amp = 0.85, pan = 0, dur = 1.4, pitch = 1, sub = 1.0, ring = 0.5,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                                var subOsc, slam, metal, sig;
                                subOsc = SinOsc.ar(XLine.ar(110 * pitch, 27, dur * 0.6)) * EnvGen.ar(Env.perc(0.001, dur, 1, -4)) * sub;
                                slam = LPF.ar(WhiteNoise.ar, 3400) * EnvGen.ar(Env.perc(0.0005, 0.14, 0.9, -3));
                                metal = Klank.ar(`[[187, 283, 468, 731, 1053], [0.7, 0.55, 0.35, 0.22, 0.12] * ring, [2.3, 1.9, 1.4, 1.1, 0.8]],
                                        slam * 0.6) * 0.5;
                                sig = (subOsc * 0.9).tanh + slam + metal;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_boom, { |amp = 0.85, pan = 0, dur = 2.2, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0|
                                var sig, rumble, crack;
                                crack = LPF.ar(WhiteNoise.ar, 1200) * EnvGen.ar(Env.perc(0.001, 0.1, 0.7, -3));
                                rumble = LPF.ar(WhiteNoise.ar, 220) * EnvGen.ar(Env.perc(0.05, dur, 1, -2.2));
                                sig = SinOsc.ar(XLine.ar(70 * pitch, 26, dur * 0.5)) * EnvGen.ar(Env.perc(0.002, dur * 0.8, 1, -3.5));
                                sig = (sig + (rumble * 0.6) + (crack * 0.4)).tanh * 0.85;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_sub_drop, { |amp = 0.85, pan = 0, dur = 1.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.08, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(XLine.ar(120 * pitch, 24, dur)) * EnvGen.ar(Env.perc(0.002, dur, 1, -3), doneAction: 2);
                                sig = (sig * 1.4).tanh * 0.9;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_braam, { |amp = 0.65, pan = 0, dur = 3, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0|
                                var sig, env;
                                env = EnvGen.ar(Env([0, 1, 0.7, 0], [0.18, dur * 0.5, dur * 0.3], [1, 0, -2.5]), doneAction: 2);
                                sig = LFSaw.ar(55 * pitch * [0.5, 1, 1.006, 0.503], mul: [0.5, 0.6, 0.5, 0.4]).sum;
                                sig = LPF.ar(sig, 900) * env;
                                sig = (sig * 1.4).tanh * 0.6;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_slam, { |amp = 0.8, pan = 0, dur = 0.9, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, thud, rattle;
                                thud = SinOsc.ar(XLine.ar(90 * pitch, 35, 0.3)) * EnvGen.ar(Env.perc(0.001, dur * 0.6, 1, -4));
                                rattle = BPF.ar(WhiteNoise.ar, 900, 0.9) * EnvGen.ar(Env.perc(0.005, 0.25, 0.3, -2));
                                sig = (thud + (LPF.ar(WhiteNoise.ar, 2000) * EnvGen.ar(Env.perc(0.0005, 0.06, 0.6))) + rattle).tanh;
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_sweep_down, { |amp = 0.5, pan = 0, dur = 1.2, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                                var sig;
                                sig = BPF.ar(WhiteNoise.ar, XLine.ar(6500, 220, dur), 1.3)
                                        * EnvGen.ar(Env([0, 1, 0.5, 0], [dur * 0.2, dur * 0.5, dur * 0.3]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- UI one-shots ----
                        SynthDef(\hf_sfx_click, { |amp = 0.45, pan = 0, freq = 2400,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.08, dly = 0, gainDb = 0|
                                var sig;
                                sig = BPF.ar(WhiteNoise.ar, freq, 1.6) * EnvGen.ar(Env.perc(0.0004, 0.03, 1, -6), doneAction: 2);
                                sig = sig + (SinOsc.ar(freq * 0.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 0.25, -7)));
                                HFOut.mix(Pan2.ar(sig * 0.9, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_click_soft, { |amp = 0.32, pan = 0, freq = 1700,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.08, dly = 0, gainDb = 0|
                                var sig;
                                sig = BPF.ar(WhiteNoise.ar, freq, 1.2) * EnvGen.ar(Env.perc(0.0008, 0.045, 1, -5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_tap, { |amp = 0.4, pan = 0, freq = 1200,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.06, dly = 0, gainDb = 0|
                                var sig;
                                sig = LPF.ar(WhiteNoise.ar, freq) * EnvGen.ar(Env.perc(0.0005, 0.05, 1, -4), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_tick, { |amp = 0.3, pan = 0, freq = 3000,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.05, dly = 0, gainDb = 0|
                                var sig;
                                sig = HPF.ar(WhiteNoise.ar, freq) * EnvGen.ar(Env.perc(0.0003, 0.012, 1, -7), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_pop, { |amp = 0.45, pan = 0, freq = 420, dur = 0.09,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0, gainDb = 0|
                                var sig, drop;
                                drop = XLine.ar(freq * 2.2, freq.max(80), dur * 0.4);
                                sig = SinOsc.ar(drop) * EnvGen.ar(Env.perc(0.001, dur, 1, -5), doneAction: 2);
                                sig = sig + (HPF.ar(WhiteNoise.ar, 1500) * EnvGen.ar(Env.perc(0.0004, 0.01, 0.3)));
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_blip, { |amp = 0.4, pan = 0, freq = 880, dur = 0.09,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(freq) + (SinOsc.ar(freq * 2.01) * 0.25) + (SinOsc.ar(freq * 3.02) * 0.08);
                                sig = sig * EnvGen.ar(Env.perc(0.001, dur, 1, -4.5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_beep_soft, { |amp = 0.32, pan = 0, freq = 660, dur = 0.14,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.18, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(freq) * EnvGen.ar(Env.perc(0.004, dur, 1, -3), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_boop, { |amp = 0.42, pan = 0, freq = 520, dur = 0.12,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(XLine.ar(freq * 1.4, freq, dur * 0.3)) * EnvGen.ar(Env.perc(0.002, dur, 1, -3.5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_ping, { |amp = 0.4, pan = 0, freq = 1244,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0.1, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(freq) + (SinOsc.ar(freq * 2.76) * 0.2);
                                sig = sig * EnvGen.ar(Env.perc(0.001, 0.5, 1, -4), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_chime, { |amp = 0.4, pan = 0, freq = 1046.5,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar([freq, freq * 1.5, freq * 2.51], mul: [0.5, 0.25, 0.1]).sum;
                                sig = sig * EnvGen.ar(Env.perc(0.002, 1.1, 1, -3.5), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_keystroke, { |amp = 0.35, pan = 0, freq = 1500,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.06, dly = 0, gainDb = 0|
                                var sig, click, body;
                                click = BPF.ar(WhiteNoise.ar, freq, 1.4) * EnvGen.ar(Env.perc(0.0004, 0.018, 1, -6));
                                body = SinOsc.ar(freq * 0.28) * EnvGen.ar(Env.perc(0.0006, 0.035, 0.35, -5));
                                sig = click + body;
                                HFOut.mix(Pan2.ar(sig * 0.9, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        // ---- sci-fi ----
                        SynthDef(\hf_sfx_laser, { |amp = 0.5, pan = 0, dur = 0.28, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0.1, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(2600 * pitch, 140, dur);
                                sig = Pulse.ar(freq, 0.5) * 0.5 + (SinOsc.ar(freq) * 0.4);
                                sig = sig * EnvGen.ar(Env.perc(0.001, dur, 1, -5), doneAction: 2);
                                sig = BPF.ar(sig, XLine.ar(6000, 500, dur), 0.9);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_laser_soft, { |amp = 0.42, pan = 0, dur = 0.34, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(1900 * pitch, 220, dur);
                                sig = SinOsc.ar(freq) * EnvGen.ar(Env.perc(0.002, dur, 1, -4), doneAction: 2);
                                sig = sig + (BPF.ar(WhiteNoise.ar, freq * 1.4, 2) * EnvGen.ar(Env.perc(0.002, dur * 0.6, 0.2)));
                                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_zap, { |amp = 0.5, pan = 0, dur = 0.18, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig, noise;
                                noise = HPF.ar(WhiteNoise.ar, 1800) * EnvGen.ar(Env.perc(0.0005, dur, 1, -4));
                                sig = SinOsc.ar(60 * pitch) * noise;  // ring-mod crackle
                                HFOut.mix(Pan2.ar(((sig * 0.7) + (noise * 0.4)), pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_teleport, { |amp = 0.5, pan = 0, dur = 0.9, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0.1, gainDb = 0|
                                var sig, freq, shimmer;
                                freq = XLine.ar(180 * pitch, 1600 * pitch, dur);
                                sig = SinOsc.ar(freq) * 0.5 + (LFTri.ar(freq * 1.01) * 0.2);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.4, 0], [dur * 0.8, dur * 0.15, 0.05], [2, -2, -6]), doneAction: 2);
                                shimmer = BPF.ar(WhiteNoise.ar, XLine.ar(800, 8000, dur), 2) * 0.25
                                        * EnvGen.ar(Env([0, 1, 0], [dur * 0.7, 0.15]));
                                HFOut.mix(Pan2.ar(sig + shimmer, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_portal, { |amp = 0.55, pan = 0, dur = 1.6, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.55, dly = 0.15, gainDb = 0|
                                var sig, shimmer, in, fb;
                                in = SinOsc.ar(LFNoise1.ar(3).range(220, 880) * pitch) * 0.3;
                                fb = LocalIn.ar(1);
                                fb = DelayL.ar(in + fb, 0.35, 0.13 + (SinOsc.kr(0.5) * 0.02));
                                fb = BPF.ar(fb, 900, 1.6);
                                LocalOut.ar(fb * 0.92);
                                shimmer = BPF.ar(WhiteNoise.ar, XLine.ar(600, 7000, dur), 2.2)
                                        * EnvGen.ar(Env([0, 0.5, 1, 0], [dur * 0.4, dur * 0.4, dur * 0.2]), doneAction: 2);
                                sig = (in + fb + (shimmer * 0.35)) * EnvGen.ar(Env([0, 1, 0.8, 0], [dur * 0.3, dur * 0.4, dur * 0.3]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_scanner, { |amp = 0.4, pan = 0, dur = 0.8, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(500 * pitch, 3200 * pitch, dur);
                                sig = SinOsc.ar(freq) * 0.4 + (BPF.ar(WhiteNoise.ar, freq, 3) * 0.5);
                                sig = sig * EnvGen.ar(Env([0, 0.8, 0.8, 0], [0.05, dur - 0.15, 0.1]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan + SinOsc.kr(2.2) * 0.2), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_sonar, { |amp = 0.5, pan = 0, freq = 900,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.55, dly = 0.35, gainDb = 0|
                                var sig;
                                sig = SinOsc.ar(freq) * EnvGen.ar(Env.perc(0.002, 0.7, 1, -3), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_radio_static, { |amp = 0.4, pan = 0, dur = 1.2,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig, noise, gate;
                                noise = BPF.ar(WhiteNoise.ar, 2000, 0.6);
                                gate = LFPulse.ar(7, 0, 0.3) * LFPulse.ar(1.3, 0, 0.6);
                                sig = noise * gate;
                                sig = sig + (SinOsc.ar(LFNoise1.ar(8).range(400, 1800)) * 0.08 * LFPulse.ar(3, 0, 0.2));
                                sig = sig * EnvGen.ar(Env([0, 1, 1, 0], [0.03, dur - 0.1, 0.07]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_radio_blip, { |amp = 0.35, pan = 0, freq = 750,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                                var sig;
                                sig = Pulse.ar(freq, 0.5) * 0.3 + (SinOsc.ar(freq) * 0.3);
                                sig = BPF.ar(sig, freq * 1.6, 1.1) * EnvGen.ar(Env.perc(0.001, 0.07, 1, -4), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_hyperspace, { |amp = 0.6, pan = 0, dur = 1.4, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0|
                                var sig, freq, noise;
                                freq = XLine.ar(80 * pitch, 3800 * pitch, dur);
                                noise = BPF.ar(WhiteNoise.ar, freq, 1.2);
                                sig = (SinOsc.ar(freq) * 0.4) + (noise * 0.6);
                                sig = sig * EnvGen.ar(Env([0, 0.5, 1, 0], [dur * 0.75, dur * 0.2, 0.06], [2.5, 3, -7]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_forcefield, { |amp = 0.4, pan = 0, dur = 1.8, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                                var sig, hum;
                                hum = SinOsc.ar((120 * pitch) + (SinOsc.ar(1.7) * 6)) * 0.5;
                                sig = hum + (BPF.ar(WhiteNoise.ar, 2400 * pitch, 4) * 0.3);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.8, 0], [0.03, dur * 0.8, 0.3]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.55, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_energy_charge, { |amp = 0.5, pan = 0, dur = 1.1, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                                var sig, freq;
                                freq = XLine.ar(120 * pitch, 1400 * pitch, dur);
                                sig = SinOsc.ar(freq) + (SinOsc.ar(freq * 1.5) * 0.3) + (Pulse.ar(freq, 0.3) * 0.15);
                                sig = sig * EnvGen.ar(Env([0, 1, 1.2, 0], [dur * 0.85, dur * 0.1, 0.05], [3, 0, -8]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.45, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_emp, { |amp = 0.7, pan = 0, dur = 1.2, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                                var sig, sub, crackle;
                                sub = SinOsc.ar(XLine.ar(150 * pitch, 28, dur * 0.8)) * EnvGen.ar(Env.perc(0.002, dur, 1, -3));
                                crackle = HPF.ar(WhiteNoise.ar, 4000) * LFPulse.ar(30, 0, 0.2)
                                        * EnvGen.ar(Env.perc(0.001, dur * 0.5, 0.5, -4), doneAction: 2);
                                sig = (sub.tanh * 0.8) + (crackle * 0.4);
                                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_alarm, { |amp = 0.45, pan = 0, dur = 2.4, freq = 620,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                                var sig, tone;
                                tone = LFPulse.ar(1.6, 0, 0.5).range(freq, freq * 1.26);
                                sig = Pulse.ar(tone, 0.45) * 0.4;
                                sig = BPF.ar(sig, freq * 1.8, 1.4);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.02, dur - 0.15, 0.12]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_alarm_soft, { |amp = 0.35, pan = 0, dur = 2.0, freq = 520,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, tone;
                                tone = LFPulse.ar(1.1, 0, 0.5).range(freq, freq * 1.19);
                                sig = SinOsc.ar(tone) * 0.5 + (SinOsc.ar(tone * 2) * 0.08);
                                sig = sig * EnvGen.ar(Env([0, 1, 0.85, 0], [0.05, dur - 0.2, 0.15]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_thruster, { |amp = 0.5, pan = 0, dur = 2.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                                var sig, rumble, hiss;
                                rumble = LPF.ar(WhiteNoise.ar, 140 * pitch);
                                hiss = BPF.ar(WhiteNoise.ar, 2000, 0.8) * 0.4;
                                sig = (rumble * 1.3).tanh * 0.7 + hiss;
                                sig = sig * EnvGen.ar(Env([0, 0.7, 1, 0.8, 0], [dur * 0.25, dur * 0.35, dur * 0.25, dur * 0.15]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_engine, { |amp = 0.45, pan = 0, dur = 4, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig, rumble, chug;
                                rumble = LPF.ar(WhiteNoise.ar, 180 * pitch);
                                chug = LFPulse.ar(11 * pitch, 0, 0.5) * LFPulse.ar(22 * pitch, 0, 0.3) * 0.4;
                                sig = (rumble * (0.5 + chug)).tanh * 0.7;
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.15, dur - 0.4, 0.25]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_servo, { |amp = 0.4, pan = 0, dur = 0.5, pitch = 1,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.12, dly = 0, gainDb = 0|
                                var sig, motor, whine;
                                motor = BPF.ar(WhiteNoise.ar, XLine.ar(400 * pitch, 1600 * pitch, dur), 1.2) * 0.7;
                                whine = SinOsc.ar(XLine.ar(180 * pitch, 320 * pitch, dur) + SinOsc.ar(35) * 14) * 0.25;
                                sig = (motor + whine) * EnvGen.ar(Env([0, 1, 0.85, 0], [0.01, dur - 0.06, 0.05]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.6, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        }),
                        SynthDef(\hf_sfx_robot_beep, { |amp = 0.4, pan = 0, freq = 990,
                                out = 2, revBus = 4, dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                                var sig;
                                sig = Pulse.ar([freq, freq * 1.26], 0.4, 0.3).sum;
                                sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0, 0.8, 0], [0.004, 0.05, 0.02, 0.02, 0.04]), doneAction: 2);
                                HFOut.mix(Pan2.ar(sig * 0.5, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
                        })
                ]
        }
}
