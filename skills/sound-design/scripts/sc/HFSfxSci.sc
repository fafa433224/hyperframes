// HFSfxSci — the creative SFX expansion: cinematic trailer staples (braams,
// downlifters, tape stops, sub drops), sci-fi hardware (lightsaber, warp jump,
// tractor beam, cloaking), and story beats (magic reveal, memory glitch,
// heartbeats). Pure-core UGens; the grain/spectral engines feed several
// presets, which is what makes them sound designed rather than beeped.

HFSfxSci {
        // ---- catalog -----------------------------------------------------------
        *names {
                ^[
                        // trailer / cinematic
                        \braam_dark, \swoosh_bass, \downlifter, \tape_stop, \vinyl_spinback,
                        \riser_tape, \riser_orchestral, \impact_metal, \impact_wood, \impact_glass,
                        \sub_drop_long, \shockwave,
                        // sci-fi hardware
                        \lightsaber_hum, \lightsaber_clash, \warp_jump, \tractor_beam, \plasma_field,
                        \cloaking, \hover_bike, \force_push, \energy_shield, \power_core,
                        // emotional / story
                        \magic_reveal, \sparkle_cascade, \memory_glitch, \heartbeat_soft,
                        \heartbeat_fast, \time_freeze, \dream_entry, \whisper_shimmer,
                        \sad_fall, \hero_land, \soul_choir_sw
                ]
        }

        *catalog {
                ^HFSfx.catalog ++ HFSfxNature.names ++ this.names ++ HFSfxWorld.names
        }

        // ---- router ------------------------------------------------------------
        *event { |score, time, name, args = nil|
                var a = args ? ();
                switch(name.asSymbol,
                        // trailer / cinematic
                        \braam_dark, { score.instr(\hf_sfx_braam_dark, time, a) },
                        \swoosh_bass, { this.swooshBass(score, time, a) },
                        \downlifter, { this.downlifter(score, time, a) },
                        \tape_stop, { score.instr(\hf_sfx_tape_stop, time, a) },
                        \vinyl_spinback, { score.instr(\hf_sfx_vinyl_spinback, time, a) },
                        \riser_tape, { score.instr(\hf_sfx_riser_tape, time, a) },
                        \riser_orchestral, { this.riserOrchestral(score, time, a) },
                        \impact_metal, { score.instr(\hf_sfx_impact_metal, time, a) },
                        \impact_wood, { score.instr(\hf_sfx_impact_wood, time, a) },
                        \impact_glass, { this.impactGlass(score, time, a) },
                        \sub_drop_long, { score.instr(\hf_sfx_sub_drop_long, time, a) },
                        \shockwave, { this.shockwave(score, time, a) },
                        // sci-fi hardware
                        \lightsaber_hum, { score.instr(\hf_sfx_saber_hum, time, a) },
                        \lightsaber_clash, { this.saberClash(score, time, a) },
                        \warp_jump, { this.warpJump(score, time, a) },
                        \tractor_beam, { score.instr(\hf_sfx_tractor, time, a) },
                        \plasma_field, { score.instr(\hf_sfx_plasma, time, a) },
                        \cloaking, { score.instr(\hf_sfx_cloak, time, a) },
                        \hover_bike, { score.instr(\hf_sfx_hover, time, a) },
                        \force_push, { this.forcePush(score, time, a) },
                        \energy_shield, { score.instr(\hf_sfx_shield, time, a) },
                        \power_core, { score.instr(\hf_sfx_core, time, a) },
                        // emotional / story
                        \magic_reveal, { this.magicReveal(score, time, a) },
                        \sparkle_cascade, { this.sparkleCascade(score, time, a) },
                        \memory_glitch, { this.memoryGlitch(score, time, a) },
                        \heartbeat_soft, { this.heartbeatRun(score, time, a, 0.5) },
                        \heartbeat_fast, { this.heartbeatRun(score, time, a, 0.9) },
                        \time_freeze, { score.instr(\hf_spec_freeze, time, a) },
                        \dream_entry, { this.dreamEntry(score, time, a) },
                        \whisper_shimmer, { score.instr(\hf_grain_shimmer, time,
                                (a ? ()).put(\dur, a[\dur] ? 6)) },
                        \sad_fall, { this.sadFall(score, time, a) },
                        \hero_land, { this.heroLand(score, time, a) },
                        \soul_choir_sw, { score.instr(\hf_spec_vocode, time, a) },
                        // fall through: the world layer, then the classic routers
                        {
                                if(HFSfxWorld.handles(name.asSymbol)) {
                                        HFSfxWorld.event(score, time, name, a)
                                } {
                                        HFSfx.event(score, time, name, a)
                                }
                        }
                )
        }

        // ---- multi-voice preset builders ----------------------------------------
        *swooshBass { |score, time, a|
                score.instr(\hf_sfx_swoosh_bass, time, a);
        }

        *downlifter { |score, time, a|
                var pr = HFPr((a[\seed] ? 91).asInteger);
                var dur = a[\dur] ? 2.4;
                // pitch-falling saw stack + reverse noise wash
                score.instr(\hf_sfx_downlifter, time, a);
                score.instr(\hf_sfx_riser_tape, time, (dur: dur, amp: (a[\amp] ? 0.3) * 0.4,
                        rise: 0.4, rev: 0.5, pan: pr.range(-0.3, 0.3)));
        }

        *riserOrchestral { |score, time, a|
                var pr = HFPr((a[\seed] ? 92).asInteger);
                var dur = a[\dur] ? 3.0;
                // swelling string cluster + taiko roll + noise riser
                [0, 3, 7, 10].do { |semi, i|
                        score.instr(\hf_bowed_sw, time + 0.2, (freq: 110 * (2 ** (semi / 12)),
                                amp: (a[\amp] ? 0.3) * 0.22, dur: dur, rev: 0.5,
                                pan: (i / 3 * 2 - 1) * 0.4));
                };
                8.do { |i|
                        score.instr(\hf_taiko, time + (i * (dur / 8)), (amp: 0.4 + (i * 0.06)));
                };
                score.instr(\hf_sfx_riser_tape, time, (dur: dur, amp: (a[\amp] ? 0.3) * 0.5,
                        rise: 1, rev: 0.4));
        }

        *impactGlass { |score, time, a|
                var pr = HFPr((a[\seed] ? 93).asInteger);
                score.instr(\hf_sfx_impact_glass, time, a);
                6.do { |i|
                        score.instr(\hf_glass_harp, time + pr.range(0, 0.4),
                                (freq: pr.range(1200, 3400), amp: 0.1, dur: 1.4,
                                        pan: pr.range(-0.8, 0.8)));
                };
        }

        *shockwave { |score, time, a|
                score.instr(\hf_sfx_shockwave, time, a);
                score.instr(\hf_sfx_sub_drop_long, time + 0.1,
                        (amp: (a[\amp] ? 0.5) * 0.7, dur: 2.2));
        }

        *saberClash { |score, time, a|
                score.instr(\hf_sfx_saber_clash, time, a);
                score.instr(\hf_sfx_impact_metal, time, (amp: (a[\amp] ? 0.5) * 0.6));
        }

        *warpJump { |score, time, a|
                score.instr(\hf_sfx_warp, time, a);
                score.instr(\hf_sfx_shockwave, time + (a[\dur] ? 1.6) - 0.3,
                        (amp: (a[\amp] ? 0.5) * 0.5));
        }

        *forcePush { |score, time, a|
                score.instr(\hf_sfx_force_push, time, a);
                score.instr(\hf_sfx_impact_wood, time + 0.02, (amp: (a[\amp] ? 0.5) * 0.5));
        }

        *magicReveal { |score, time, a|
                var pr = HFPr((a[\seed] ? 97).asInteger);
                var scale = [0, 2, 4, 7, 9, 12, 14, 16, 19, 21];
                score.instr(\hf_spec_shimmer, time, (dur: a[\dur] ? 4, freq: 330,
                        amp: (a[\amp] ? 0.4) * 0.35, rev: 0.6));
                8.do { |i|
                        score.instr(\hf_celesta, time + 0.25 + (i * 0.09),
                                (freq: 220 * (2 ** (pr.pick(scale) / 12)),
                                        amp: 0.2 * (1 - (i / 12)), pan: pr.range(-0.5, 0.5),
                                        dur: 2.2));
                };
        }

        *sparkleCascade { |score, time, a|
                var pr = HFPr((a[\seed] ? 98).asInteger);
                var n = a[\count] ? 14;
                n.do { |i|
                        score.instr(\hf_glockenspiel, time + (i * pr.range(0.04, 0.13)),
                                (freq: pr.range(1046, 3136), amp: pr.range(0.1, 0.22),
                                        pan: pr.range(-0.7, 0.7), dur: pr.range(0.8, 1.8)));
                };
        }

        *memoryGlitch { |score, time, a|
                var pr = HFPr((a[\seed] ? 99).asInteger);
                score.instr(\hf_sfx_memory_glitch, time, a);
                5.do { |i|
                        score.instr(\hf_grain_stutter, time + pr.range(0, 0.7),
                                (freq: pr.range(440, 1760), amp: 0.12, rate: pr.range(8, 24),
                                        dur: pr.range(0.15, 0.4), pan: pr.range(-0.6, 0.6)));
                };
        }

        *heartbeatRun { |score, time, a, rate = 0.5|
                var dur = a[\dur] ? 4;
                var beats = (dur * rate).asInteger.max(2);
                beats.do { |i|
                        score.instr(\hf_sfx_heart, time + (i / rate),
                                (amp: (a[\amp] ? 0.5) * (0.8 + (i * 0.03))));
                        score.instr(\hf_sfx_heart, time + (i / rate) + 0.22,
                                (amp: (a[\amp] ? 0.5) * 0.55));
                };
        }

        *dreamEntry { |score, time, a|
                score.instr(\hf_spec_vocode, time, (freq: 165, amp: 0.16, dur: a[\dur] ? 8, rev: 0.65));
                score.instr(\hf_grain_shimmer, time + 0.5, (freq: 660, amp: 0.12,
                        dur: a[\dur] ? 8, rev: 0.6, rate: 5));
        }

        *sadFall { |score, time, a|
                // descending minor phrase on glass harp — quiet grief
                var root = a[\freq] ? 880;
                [0, -2, -3, -7].do { |semi, i|
                        score.instr(\hf_glass_harp, time + (i * 0.45),
                                (freq: root * (2 ** (semi / 12)), amp: 0.16, dur: 2.6, rev: 0.6,
                                        pan: (i - 1.5) * 0.2));
                };
        }

        *heroLand { |score, time, a|
                score.instr(\hf_sfx_impact_metal, time, (amp: (a[\amp] ? 0.5) * 0.5));
                score.instr(\hf_sfx_shockwave, time, (amp: (a[\amp] ? 0.5) * 0.55));
                [0, 4, 7].do { |semi, i|
                        score.instr(\hf_supersaw7, time + 0.25,
                                (freq: 110 * (2 ** (semi / 12)), amp: 0.12, dur: 2.4, rev: 0.45,
                                        pan: (i - 1) * 0.25));
                };
        }

        *defs {
                var out = List.new;
                var mkOut = { |body| out.add(body) };

                // ---- trailer / cinematic ------------------------------------
                mkOut.(SynthDef(\hf_sfx_braam_dark, { |amp = 0.5, freq = 55, dur = 3.2, pan = 0,
                        out = 2, revBus = 4, rev = 0.5, gainDb = 0|
                        var env, saws, sub, sig;
                        env = EnvGen.ar(Env.perc(0.01, dur, 1, 2.5), 1, amp, doneAction: 2);
                        saws = Mix.ar((1..5).collect { |i|
                                Saw.ar(freq * i * LFNoise1.kr(0.3).range(0.998, 1.002), 1/(i * 1.4)) });
                        sub = SinOsc.ar(freq * 0.5);
                        sig = (saws * 0.6 + sub * 0.5) * env * (gainDb.dbamp);
                        sig = LPF.ar(sig, 2600);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_swoosh_bass, { |amp = 0.5, dur = 1.2, pan = 0,
                        out = 2, revBus = 4, rev = 0.35, gainDb = 0|
                        var env, noise, filt, sub, sig;
                        env = EnvGen.ar(Env.perc(0.15, dur, 1, 1.6), 1, amp, doneAction: 2);
                        noise = WhiteNoise.ar;
                        filt = BPF.ar(noise, XLine.kr(90, 2600, dur * 0.8), 1.2);
                        sub = SinOsc.ar(XLine.kr(120, 36, dur)) * 0.8;
                        sig = (filt * 0.6 + sub) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_downlifter, { |amp = 0.4, dur = 2.4, pan = 0,
                        out = 2, revBus = 4, rev = 0.4, gainDb = 0|
                        var env, sig, f;
                        env = EnvGen.ar(Env.perc(0.02, dur, 1, 1.4), 1, amp, doneAction: 2);
                        f = XLine.kr(880, 55, dur);
                        sig = Saw.ar([f, f * 1.006]).sum * 0.4 + Pulse.ar(f * 0.5, 0.3, 0.3);
                        sig = BPF.ar(sig, f * 2, 1.8) * env * (gainDb.dbamp) * 1.4;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_tape_stop, { |amp = 0.5, dur = 1.0, pan = 0,
                        out = 2, revBus = 4, rev = 0.3, gainDb = 0, tone = 220|
                        var env, src, speed, sig;
                        env = EnvGen.ar(Env.perc(0.01, dur, 1, 0.6), 1, amp, doneAction: 2);
                        src = Mix.ar([Saw.ar(tone), Saw.ar(tone * 1.5) * 0.5, Pulse.ar(tone * 2, 0.5) * 0.3]);
                        speed = EnvGen.ar(Env([1, 1, 0], [dur * 0.25, dur * 0.75]));
                        sig = PitchShift.ar(src, 0.08, speed.max(0.01));
                        sig = LPF.ar(sig, 3500) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_vinyl_spinback, { |amp = 0.4, dur = 0.9, pan = 0,
                        out = 2, revBus = 4, rev = 0.3, gainDb = 0, tone = 330|
                        var env, crackle, spin, sig;
                        env = EnvGen.ar(Env.perc(0.005, dur, 1, 1.2), 1, amp, doneAction: 2);
                        crackle = HPF.ar(WhiteNoise.ar, 2000) * 0.4;
                        spin = PitchShift.ar(Saw.ar(tone), 0.05, XLine.kr(1, 3.2, dur)) * 0.5;
                        sig = (spin + crackle) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_riser_tape, { |amp = 0.35, dur = 3.0, rise = 1, pan = 0,
                        out = 2, revBus = 4, rev = 0.45, gainDb = 0|
                        var env, noise, sig, f;
                        env = EnvGen.ar(Env.perc(0.4, dur, 1, 2.2), 1, amp, doneAction: 2);
                        f = Select.kr(rise > 0.5, [XLine.kr(6200, 200, dur), XLine.kr(200, 6200, dur)]);
                        noise = BPF.ar(WhiteNoise.ar, f, 2.4);
                        sig = noise * env * (gainDb.dbamp) * 1.6;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_impact_metal, { |amp = 0.55, freq = 160, dur = 2.6, pan = 0,
                        out = 2, revBus = 4, rev = 0.5, gainDb = 0|
                        var env, strike, ring, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur, 1, 2.0), 1, amp, doneAction: 2);
                        strike = WhiteNoise.ar(EnvGen.ar(Env.perc(0, 0.01))) * 0.7;
                        ring = DynKlank.ar(`[
                                [freq, freq * 1.41, freq * 2.37, freq * 3.66, freq * 5.12],
                                [1, 0.6, 0.42, 0.26, 0.15],
                                [3.0, 2.4, 1.9, 1.4, 1.0]
                        ], strike);
                        sig = (ring + (LPF.ar(strike, 400) * 0.5)) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_impact_wood, { |amp = 0.55, freq = 180, dur = 0.9, pan = 0,
                        out = 2, revBus = 4, rev = 0.35, gainDb = 0|
                        var env, knock, thud, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur, 1, 1.8), 1, amp, doneAction: 2);
                        knock = DynKlank.ar(`[
                                [freq * 2.1, freq * 3.4, freq * 5.1],
                                [0.7, 0.4, 0.2], [0.5, 0.35, 0.2]
                        ], Impulse.ar(0) * 0.5);
                        thud = SinOsc.ar(freq * 0.7) * EnvGen.ar(Env.perc(0, 0.18)) * 0.8;
                        sig = (knock + thud) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_impact_glass, { |amp = 0.5, dur = 2.0, pan = 0,
                        out = 2, revBus = 4, rev = 0.55, gainDb = 0|
                        var env, shards, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur, 1, 2.4), 1, amp, doneAction: 2);
                        shards = HPF.ar(WhiteNoise.ar, 3400) * 0.6
                                + (BPF.ar(WhiteNoise.ar, 7200, 2) * 0.5);
                        sig = shards * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_sub_drop_long, { |amp = 0.6, dur = 2.6, pan = 0,
                        out = 2, revBus = 4, rev = 0.2, gainDb = 0, top = 90|
                        var env, sig;
                        env = EnvGen.ar(Env.perc(0.01, dur, 1, 2.6), 1, amp, doneAction: 2);
                        sig = SinOsc.ar(XLine.kr(top, 24, dur)) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_shockwave, { |amp = 0.6, dur = 2.4, pan = 0,
                        out = 2, revBus = 4, rev = 0.5, gainDb = 0|
                        var env, boom, air, sig;
                        env = EnvGen.ar(Env.perc(0.004, dur, 1, 2.8), 1, amp, doneAction: 2);
                        boom = SinOsc.ar(XLine.kr(180, 30, dur * 0.8)) * 0.9;
                        air = LPF.ar(WhiteNoise.ar, XLine.kr(9000, 200, dur)) * 0.5;
                        sig = (boom + air) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                // ---- sci-fi hardware -----------------------------------------
                mkOut.(SynthDef(\hf_sfx_saber_hum, { |amp = 0.35, freq = 108, dur = 6, pan = 0,
                        out = 2, revBus = 4, rev = 0.4, gainDb = 0|
                        var env, hum, sig;
                        env = EnvGen.ar(Env.linen(0.15, dur - 0.3 max: 0.1, 0.3), 1, amp, doneAction: 2);
                        hum = Saw.ar(freq * [1, 1.4983, 2.0]).sum * 0.25
                                + (SinOsc.ar(freq * 0.503) * 0.3)
                                + (BPF.ar(BrownNoise.ar, freq * 4.2, 6) * 0.2);
                        sig = hum * (1 + (SinOsc.kr(6.3).range(0, 0.06))) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_saber_clash, { |amp = 0.55, dur = 1.2, pan = 0,
                        out = 2, revBus = 4, rev = 0.5, gainDb = 0|
                        var env, spark, zap, sig;
                        env = EnvGen.ar(Env.perc(0.001, dur, 1, 2.4), 1, amp, doneAction: 2);
                        spark = HPF.ar(WhiteNoise.ar, 5000) * 0.6;
                        zap = Saw.ar(XLine.kr(2400, 90, dur * 0.7)) * 0.5;
                        sig = (spark + zap) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_warp, { |amp = 0.5, dur = 1.8, pan = 0,
                        out = 2, revBus = 4, rev = 0.45, gainDb = 0|
                        var env, up, chime, sig;
                        env = EnvGen.ar(Env.perc(0.05, dur, 1, 1.8), 1, amp, doneAction: 2);
                        up = SinOsc.ar(XLine.kr(80, 3200, dur * 0.7))
                                + (Saw.ar(XLine.kr(120, 4800, dur * 0.7)) * 0.35);
                        chime = SinOsc.ar(XLine.kr(3200, 8000, dur * 0.3))
                                * EnvGen.ar(Env.perc(0.01, 0.4)) * 0.3;
                        sig = (up + chime) * env * (gainDb.dbamp) * 0.7;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_tractor, { |amp = 0.4, freq = 60, dur = 4, pan = 0,
                        out = 2, revBus = 4, rev = 0.35, gainDb = 0|
                        var env, beam, sig;
                        env = EnvGen.ar(Env.linen(0.5, dur - 1 max: 0.2, 0.5), 1, amp, doneAction: 2);
                        beam = Pulse.ar(freq, 0.42, 0.4)
                                * (1 + (LFSaw.kr(1.8).range(0, 0.8)));
                        sig = LPF.ar(beam, 900) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_plasma, { |amp = 0.3, dur = 5, pan = 0,
                        out = 2, revBus = 4, rev = 0.45, gainDb = 0|
                        var env, boil, sig;
                        env = EnvGen.ar(Env.linen(0.6, dur - 1.2 max: 0.2, 0.8), 1, amp, doneAction: 2);
                        boil = BPF.ar(BrownNoise.ar, LFNoise1.kr(0.6).range(280, 900), 9)
                                + (BPF.ar(WhiteNoise.ar, 2400, 4) * 0.4);
                        sig = boil * env * (gainDb.dbamp) * 1.8;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_cloak, { |amp = 0.4, dur = 2.2, pan = 0,
                        out = 2, revBus = 4, rev = 0.5, gainDb = 0, rise = 1|
                        var env, sweep, sig, f;
                        env = EnvGen.ar(Env.perc(0.05, dur, 1, 1.8), 1, amp, doneAction: 2);
                        f = Select.kr(rise > 0.5, [XLine.kr(90, 1400, dur), XLine.kr(1400, 90, dur)]);
                        sweep = SinOsc.ar(f) * 0.4 + (BPF.ar(WhiteNoise.ar, f * 2.4, 4) * 0.5);
                        sig = sweep * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_hover, { |amp = 0.35, freq = 95, dur = 8, pan = 0,
                        out = 2, revBus = 4, rev = 0.3, gainDb = 0|
                        var env, engine, sig;
                        env = EnvGen.ar(Env.linen(0.6, dur - 1.2 max: 0.2, 0.8), 1, amp, doneAction: 2);
                        engine = Pulse.ar(freq, 0.5, 0.3) * (1 + (SinOsc.kr(11.3).range(0, 0.4)))
                                + (SinOsc.ar(freq * 2.02) * 0.2)
                                + (BPF.ar(WhiteNoise.ar, 1800, 8) * 0.15);
                        sig = LPF.ar(engine, 2400) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_force_push, { |amp = 0.55, dur = 1.0, pan = 0,
                        out = 2, revBus = 4, rev = 0.4, gainDb = 0|
                        var env, whoosh, sig;
                        env = EnvGen.ar(Env.perc(0.02, dur, 1, 1.6), 1, amp, doneAction: 2);
                        whoosh = BPF.ar(WhiteNoise.ar, XLine.kr(6000, 180, dur), 1.1) * 1.6;
                        sig = whoosh * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_shield, { |amp = 0.3, freq = 320, dur = 3, pan = 0,
                        out = 2, revBus = 4, rev = 0.45, gainDb = 0|
                        var env, ring, sig;
                        env = EnvGen.ar(Env.perc(0.01, dur, 1, 2.0), 1, amp, doneAction: 2);
                        ring = SinOsc.ar(freq * [1, 1.5, 2.24]).sum * 0.3
                                * (1 + (SinOsc.kr(9.1).range(0, 0.5)));
                        sig = ring * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_core, { |amp = 0.3, freq = 55, dur = 10, pan = 0,
                        out = 2, revBus = 4, rev = 0.4, gainDb = 0|
                        var env, pulse, shimmer, sig;
                        env = EnvGen.ar(Env.linen(1.0, dur - 2 max: 0.2, 1.2), 1, amp, doneAction: 2);
                        pulse = Pulse.ar(freq, 0.5, 0.3) * (1 + (SinOsc.kr(0.9).range(0, 0.6)));
                        shimmer = SinOsc.ar(freq * 8.03) * SinOsc.kr(3.7).range(0.1, 0.4) * 0.3;
                        sig = (pulse + shimmer) * env * (gainDb.dbamp);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                // ---- emotional / story ---------------------------------------
                mkOut.(SynthDef(\hf_sfx_memory_glitch, { |amp = 0.3, dur = 1.4, pan = 0,
                        out = 2, revBus = 4, rev = 0.35, gainDb = 0|
                        var env, src, warped, sig;
                        env = EnvGen.ar(Env.perc(0.02, dur), 1, amp, doneAction: 2);
                        src = Mix.ar([SinOsc.ar(440), SinOsc.ar(657) * 0.6]);
                        warped = PitchShift.ar(src, 0.06,
                                LFPulse.kr(37).range(0.75, 1.33), 0, 0.005) * 0.5;
                        sig = (src * 0.4 + warped) * env * (gainDb.dbamp);
                        sig = LPF.ar(sig, 6000);
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                mkOut.(SynthDef(\hf_sfx_heart, { |amp = 0.5, freq = 52, pan = 0,
                        out = 2, revBus = 4, rev = 0.2, gainDb = 0|
                        var env, thump, sig;
                        env = EnvGen.ar(Env.perc(0.001, 0.32, 1, 1.8), 1, amp, doneAction: 2);
                        thump = SinOsc.ar(freq * XLine.kr(1.6, 1, 0.24));
                        sig = thump * env * (gainDb.dbamp) * 1.4;
                        Out.ar(out, Pan2.ar(sig, pan));
                        Out.ar(revBus, Pan2.ar(sig, pan) * rev * 0.5);
                }));

                ^out.asArray
        }
}
