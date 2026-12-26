// HFSfxWorld — the world layer: cities, crowds, disasters, weather surfaces,
// foley and machinery. What a story video actually needs beyond whooshes:
// places that feel inhabited and objects that feel handled. Pure core UGens,
// same contract as HFSfx (attack lands at the scheduled time; deterministic
// composites run on a seeded HFPr; textures honor --duration).

HFSfxWorld {
        // ---- catalog ---------------------------------------------------------------
        *names {
                ^[
                        // places
                        \city_day, \city_night, \traffic_pass, \subway_pass, \market_crowd,
                        \office_amb, \train_pass, \swamp_night,
                        // disasters
                        \avalanche, \earthquake, \volcano_rumble, \tornado, \landslide,
                        // weather surfaces
                        \rain_window, \rain_metal_roof, \rain_forest,
                        // fire
                        \torch, \campfire, \bonfire,
                        // foley
                        \footsteps_gravel, \footsteps_wood, \footsteps_metal, \footsteps_snow,
                        \horse_gallop, \door_creak, \door_slam, \door_metal, \door_elevator,
                        \airlock, \match_strike, \spray_can, \camera_shutter, \page_flip,
                        \coin_drop, \cash_register, \phone_ring, \doorbell, \clock_chime,
                        \wind_chime, \ice_crack, \glass_clink, \sword_unsheathe,
                        // crowds
                        \crowd_applause, \crowd_gasp, \crowd_murmur, \crowd_cheer,
                        // machines
                        \jackhammer, \power_drill, \helicopter, \bubbles
                ]
        }

        // ---- router ----------------------------------------------------------------
        *handles { |name|
                ^this.names.includes(name.asSymbol)
        }

        *event { |score, time, name, args = nil|
                var a = args ? ();
                switch(name.asSymbol,
                        // ---- composites (several voices scheduled by a seeded PRNG) ----
                        \footsteps_gravel, { this.footsteps(score, time, a, \gravel) },
                        \footsteps_wood, { this.footsteps(score, time, a, \wood) },
                        \footsteps_metal, { this.footsteps(score, time, a, \metal) },
                        \footsteps_snow, { this.footsteps(score, time, a, \snow) },
                        \horse_gallop, { this.horseGallop(score, time, a) },
                        \avalanche, { this.avalanche(score, time, a) },
                        \landslide, { this.landslide(score, time, a) },
                        \subway_pass, { this.subwayPass(score, time, a) },
                        \traffic_pass, { this.trafficPass(score, time, a) },
                        \jackhammer, { this.jackhammer(score, time, a) },
                        \crowd_applause, { this.crowdApplause(score, time, a) },
                        \crowd_cheer, { this.crowdCheer(score, time, a) },
                        // ---- single synths ----
                        { score.instr(("hf_sw_" ++ name).asSymbol, time, a) }
                )
        }

        // =========================================================================
        // PLACES
        // =========================================================================

        *cityDay { ^SynthDef(\hf_sw_city_day, { |amp = 0.4, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0, density = 1|
                var gate, bed, cars, horns, sig;
                gate = EnvGen.ar(Env.linen(0.4, dur, 0.8), doneAction: 2);
                // distant traffic bed: brown-ish rumble with slow swells
                bed = LPF.ar(WhiteNoise.ar, 420);
                bed = bed * (0.35 + (LFNoise2.ar(0.09) * 0.2 + 0.2));
                bed = HPF.ar(bed, 38);
                // passing cars: doppler-filtered noise swells at random intervals
                cars = Resonz.ar(WhiteNoise.ar, LFNoise1.ar(0.16).range(320, 900), 1.1)
                        * EnvGen.ar(Env.perc(0.9, 1.4, 1, 1), Dust.ar(0.22 * density));
                cars = LPF.ar(cars, 2600) * (0.5 + (LFNoise1.kr(0.5) * 0.5)); // moving L/R-ish
                // occasional horns: short dyads in the distance
                horns = Mix(SinOsc.ar([392, 494] * LFNoise1.kr(0.3).range(0.99, 1.01)) * 0.08)
                        * EnvGen.ar(Env.perc(0.01, 0.5, 1, -2), Dust.ar(0.05 * density));
                horns = LPF.ar(horns, 1800);
                sig = (bed * 0.55) + (cars * 0.6) + horns;
                sig = sig * gate * (0.7 + (density * 0.3));
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *cityNight { ^SynthDef(\hf_sw_city_night, { |amp = 0.38, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0|
                var gate, bed, cricket, siren, sig;
                gate = EnvGen.ar(Env.linen(0.4, dur, 1.0), doneAction: 2);
                // night hum: low, calm
                bed = LPF.ar(WhiteNoise.ar, 180) * 0.3;
                bed = HPF.ar(bed, 30);
                // lone cricket
                cricket = BPF.ar(WhiteNoise.ar, 4600, 14) * LFPulse.ar(11, 0, 0.4, 0.5);
                cricket = cricket * (0.5 + (LFNoise1.kr(0.2) * 0.5));
                // distant siren drifting by, rare
                siren = SinOsc.ar(LFNoise1.kr(0.6).range(680, 900))
                        * EnvGen.ar(Env.perc(2.2, 2.8, 1, 1), Dust.ar(0.035));
                siren = LPF.ar(siren, 1100) * 0.14;
                sig = bed + (cricket * 0.4) + siren;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *marketCrowd { ^SynthDef(\hf_sw_market_crowd, { |amp = 0.42, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0, energy = 0.7|
                var gate, murmur, hub, calls, sig;
                gate = EnvGen.ar(Env.linen(0.5, dur, 0.8), doneAction: 2);
                // human murmur: band-limited noise modulated by syllabic LFOs
                murmur = BPF.ar(WhiteNoise.ar, 560, 1.4)
                        * (0.25 + (LFPulse.ar(3.7, 0, 0.5, 0.35) * LFNoise2.ar(2.3).range(0.3, 1.0)));
                murmur = BPF.ar(murmur, 320, 0.9) + murmur;
                // hubbub motion
                hub = murmur * (0.6 + (LFNoise1.kr(0.4) * 0.4));
                // vendor calls: little swooping formant blips in the distance
                calls = BPF.ar(Saw.ar(LFNoise1.kr(1.7).range(180, 320) * XLine.kr(1.2, 1, 0.35)), 900, 2)
                        * EnvGen.ar(Env.perc(0.05, 0.3, 1, -2), Dust.ar(0.35 * energy));
                calls = LPF.ar(calls, 2200) * 0.35;
                sig = (hub * 0.8) + calls;
                sig = sig * gate * (0.5 + (energy * 0.5));
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *officeAmb { ^SynthDef(\hf_sw_office_amb, { |amp = 0.5, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var gate, air, keys, papers, sig;
                gate = EnvGen.ar(Env.linen(0.5, dur, 0.8), doneAction: 2);
                // ventilation hum
                air = LPF.ar(WhiteNoise.ar, 240) * 0.6;
                air = BPF.ar(air, 120, 0.7) + (HPF.ar(WhiteNoise.ar, 9000) * 0.04);
                // keyboard clacks, sparse
                keys = HPF.ar(WhiteNoise.ar, 3800)
                        * EnvGen.ar(Env.perc(0.0006, 0.02, 1.2, -7), Dust.ar(1.6));
                keys = BPF.ar(keys, 5200, 1.4);
                // paper rustles
                papers = HPF.ar(WhiteNoise.ar, 2600) * EnvGen.ar(Env.perc(0.08, 0.3, 0.9, -2), Dust.ar(0.12));
                papers = BPF.ar(papers, 4200, 0.9);
                sig = air + (keys * 0.9) + papers;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *swampNight { ^SynthDef(\hf_sw_swamp_night, { |amp = 0.36, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.55, dly = 0, gainDb = 0|
                var gate, crickets, frogs, water, sig;
                gate = EnvGen.ar(Env.linen(0.5, dur, 1.0), doneAction: 2);
                crickets = BPF.ar(WhiteNoise.ar, 4200, 16) * LFPulse.ar(13, 0, 0.5, 0.4);
                crickets = crickets * (0.4 + (LFNoise1.kr(0.3) * 0.6));
                frogs = SinOsc.ar(XLine.ar(210, 140, 0.09))
                        * EnvGen.ar(Env.perc(0.03, 0.22, 1, -4), Dust.ar(0.5));
                frogs = BPF.ar(frogs, 300, 1.1) * 0.7;
                water = BPF.ar(WhiteNoise.ar, 800, 0.8) * EnvGen.ar(Env.perc(0.1, 0.4, 0.2, -2), Dust.ar(0.1));
                sig = (crickets * 0.45) + (frogs * 0.55) + water;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // DISASTERS
        // =========================================================================

        *avalancheEvt { ^SynthDef(\hf_sw_avalanche, { |amp = 0.6, pan = 0, dur = 5.5, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0|
                var gate, crack, roar, slide, sig;
                gate = EnvGen.ar(Env([0, 1, 1, 0], [0.02, dur * 0.72, dur * 0.28]), doneAction: 2);
                // the crack: compact snow fracture
                crack = HPF.ar(WhiteNoise.ar, 1400)
                        * EnvGen.ar(Env.perc(0.002, 0.25, 0.8, -3));
                crack = BPF.ar(crack, 2400, 0.8);
                // the roar: rising mass of snow, brown + filtered layers
                roar = LPF.ar(WhiteNoise.ar, XLine.kr(500, 2600, dur * 0.7).min(2600));
                roar = roar * EnvGen.ar(Env([0, 0.2, 1, 0.85, 0], [dur * 0.18, dur * 0.4, dur * 0.25, dur * 0.2], [2, 0, -2]));
                // sliding debris: gravelly crackle under the roar
                slide = BPF.ar(WhiteNoise.ar, 900, 1.2)
                        * (LFPulse.ar(24, 0, 0.6, 0.4) * LFNoise2.ar(9).range(0.4, 1));
                slide = slide * EnvGen.ar(Env([0, 0.4, 1, 0], [dur * 0.3, dur * 0.35, dur * 0.35]));
                sig = crack + (roar * 0.7) + (slide * 0.45);
                sig = (sig * 1.2).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *earthquakeTex { ^SynthDef(\hf_sw_earthquake, { |amp = 0.65, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0|
                var gate, deep, rumble, cracks, sig;
                gate = EnvGen.ar(Env([0, 1, 1, 0], [1.2, dur - 2.4 max: 0.1, 1.2]), doneAction: 2);
                // tectonic sub-bass groan
                deep = SinOsc.ar(LFNoise1.kr(0.4).range(24, 34))
                        + (SinOsc.ar(LFNoise1.kr(0.23).range(11, 16)) * 0.6);
                deep = deep * (0.5 + (LFNoise1.kr(0.3) * 0.5));
                // rubble rumble
                rumble = LPF.ar(WhiteNoise.ar, 160) * (0.4 + (LFNoise1.kr(3) * 0.35));
                rumble = HPF.ar(rumble, 22);
                // surface cracks
                cracks = BPF.ar(WhiteNoise.ar, 700, 1.3)
                        * EnvGen.ar(Env.perc(0.002, 0.4, 0.7, -3), Dust.ar(0.5));
                sig = (deep * 0.9) + (rumble * 0.8) + (cracks * 0.35);
                sig = (sig * 1.1).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *volcanoRumble { ^SynthDef(\hf_sw_volcano_rumble, { |amp = 0.6, pan = 0, dur = 9, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.55, dly = 0, gainDb = 0|
                var gate, magma, hiss, vents, sig;
                gate = EnvGen.ar(Env.linen(1.0, dur - 1.4 max: 0.1, 1.0), doneAction: 2);
                magma = LPF.ar(WhiteNoise.ar, 90) * (0.5 + (LFNoise1.kr(0.7) * 0.5));
                magma = SinOsc.ar(14) * 0.25 + magma;
                hiss = BPF.ar(WhiteNoise.ar, 1800, 0.7)
                        * EnvGen.ar(Env.perc(0.8, 2.4, 0.35, 1), Dust.ar(0.14));
                vents = Resonz.ar(WhiteNoise.ar, LFNoise1.kr(0.9).range(300, 700), 2)
                        * (0.2 + (LFNoise1.kr(1.4) * 0.25));
                sig = (magma * 0.85) + hiss + vents;
                sig = (sig * 1.15).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *tornadoTex { ^SynthDef(\hf_sw_tornado, { |amp = 0.62, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                var gate, shear, core, debris, sig;
                gate = EnvGen.ar(Env.linen(1.0, dur, 1.4), doneAction: 2);
                // shearing wind walls: two detuned noise bands sweeping opposite
                shear = BPF.ar(WhiteNoise.ar, LFNoise1.ar(0.21).range(400, 1400), 0.8)
                        + BPF.ar(WhiteNoise.ar, LFNoise1.ar(0.17).range(900, 2400), 0.9);
                shear = shear * (0.45 + (LFNoise1.kr(0.4) * 0.4));
                // roaring core: low churning mass
                core = LPF.ar(WhiteNoise.ar, 130) * (0.6 + (LFNoise1.kr(2.1) * 0.4));
                // debris strikes
                debris = BPF.ar(WhiteNoise.ar, 1600, 1.2)
                        * EnvGen.ar(Env.perc(0.001, 0.09, 0.8, -4), Dust.ar(4));
                sig = (shear * 0.65) + (core * 0.85) + (debris * 0.3);
                sig = (sig * 1.2).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // WEATHER SURFACES
        // =========================================================================

        *rainWindow { ^SynthDef(\hf_sw_rain_window, { |amp = 0.4, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, intensity = 0.7|
                var gate, sheet, drops, sig;
                gate = EnvGen.ar(Env.linen(0.6, dur, 0.9), doneAction: 2);
                // muffled sheet through glass
                sheet = BPF.ar(WhiteNoise.ar, 2600, 0.7)
                        * (0.25 + (intensity * 0.5) + (LFNoise1.kr(0.3) * 0.1));
                sheet = LPF.ar(sheet, 4200);
                // individual drops hitting the glass: soft pips with tiny resonances
                drops = SinOsc.ar(TRand.kr(2800, 5200, Dust.ar(9 * intensity)).min(5200))
                        * EnvGen.ar(Env.perc(0.0006, 0.045, 0.5, -7), Dust.ar(9 * intensity));
                drops = HPF.ar(drops, 1200) * 0.5;
                sig = sheet + drops;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *rainMetalRoof { ^SynthDef(\hf_sw_rain_metal_roof, { |amp = 0.42, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0, intensity = 0.8|
                var gate, drops, ring, sheet, sig;
                gate = EnvGen.ar(Env.linen(0.4, dur, 0.8), doneAction: 2);
                // hard metallic pips with resonant ping per drop
                drops = BPF.ar(WhiteNoise.ar, 3400, 2.2)
                        * EnvGen.ar(Env.perc(0.0004, 0.03, 1, -8), Dust.ar(14 * intensity));
                ring = SinOsc.ar(TRand.kr(1900, 3600, Dust.ar(8 * intensity)).min(3600))
                        * EnvGen.ar(Env.perc(0.001, 0.1, 0.4, -6), Dust.ar(8 * intensity));
                // lighter sheet above
                sheet = BPF.ar(WhiteNoise.ar, 3000, 0.8) * (0.14 + (intensity * 0.22));
                sig = (drops * 0.65) + (ring * 0.45) + sheet;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *rainForest { ^SynthDef(\hf_sw_rain_forest, { |amp = 0.4, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0, intensity = 0.7|
                var gate, canopy, drips, sig;
                gate = EnvGen.ar(Env.linen(0.8, dur, 1.2), doneAction: 2);
                // soft leaf-filtered rain
                canopy = BPF.ar(WhiteNoise.ar, 1900, 0.6) * (0.2 + (intensity * 0.4));
                canopy = LPF.ar(canopy, 3400);
                canopy = canopy * (0.8 + (LFNoise1.kr(0.2) * 0.2));
                // big drips off leaves: fat resonant blips
                drips = SinOsc.ar(TRand.kr(700, 1500, Dust.ar(1.2)).min(1500))
                        * EnvGen.ar(Env.perc(0.001, 0.16, 0.6, -5), Dust.ar(1.2));
                drips = BPF.ar(drips, 1000, 1.2) * 0.6;
                sig = canopy + drips;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // FIRE
        // =========================================================================

        *torch { ^SynthDef(\hf_sw_torch, { |amp = 0.34, pan = 0, dur = 4, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var gate, hiss, flutter, sig;
                gate = EnvGen.ar(Env.linen(0.1, dur, 0.3), doneAction: 2);
                hiss = BPF.ar(WhiteNoise.ar, 1500, 0.9) * 0.4;
                flutter = hiss * (0.5 + (LFNoise1.kr(6) * 0.5));
                flutter = flutter * (0.7 + (LFNoise1.kr(0.8) * 0.3));
                sig = (hiss * 0.6) + (flutter * 0.5);
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *campfire { ^SynthDef(\hf_sw_campfire, { |amp = 0.4, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var gate, crackle, body, flame, sig;
                gate = EnvGen.ar(Env.linen(0.4, dur, 0.8), doneAction: 2);
                // pops with wooden body resonance
                crackle = BPF.ar(WhiteNoise.ar, 2600, 1.6)
                        * EnvGen.ar(Env.perc(0.0006, 0.05, 1, -6), Dust.ar(3.2));
                body = Resonz.ar(WhiteNoise.ar, 620, 1.4)
                        * EnvGen.ar(Env.perc(0.001, 0.12, 0.5, -4), Dust.ar(0.9));
                // gentle low flame
                flame = LPF.ar(WhiteNoise.ar, 480) * (0.12 + (LFNoise1.kr(0.9) * 0.08));
                sig = (crackle * 0.55) + (body * 0.4) + flame;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *bonfire { ^SynthDef(\hf_sw_bonfire, { |amp = 0.48, pan = 0, dur = 12, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                var gate, crackle, roar, gusts, sig;
                gate = EnvGen.ar(Env.linen(0.6, dur, 1.0), doneAction: 2);
                crackle = BPF.ar(WhiteNoise.ar, 3000, 1.3)
                        * EnvGen.ar(Env.perc(0.0005, 0.04, 1, -7), Dust.ar(6));
                roar = LPF.ar(WhiteNoise.ar, 700) * (0.2 + (LFNoise1.kr(0.5) * 0.15));
                gusts = BPF.ar(WhiteNoise.ar, 1100, 0.7)
                        * EnvGen.ar(Env.perc(1.2, 2.0, 0.5, 1), Dust.ar(0.22));
                sig = (crackle * 0.5) + (roar * 0.75) + gusts;
                sig = (sig * 1.1).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // MACHINES
        // =========================================================================

        *helicopterTex { ^SynthDef(\hf_sw_helicopter, { |amp = 0.55, pan = 0, dur = 10, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, near = 1|
                var gate, chop, turbine, sig;
                gate = EnvGen.ar(Env.linen(0.8, dur, 1.2), doneAction: 2);
                // blade chop: ~13 Hz thumps with rotor wash
                chop = LPF.ar(WhiteNoise.ar, 600) * LFPulse.ar(12.8, 0, 0.28, 1.4);
                chop = HPF.ar(chop, 25) * (0.6 + (near * 0.4));
                chop = chop + (SinOsc.ar(12.8) * 0.2);
                // turbine whine
                turbine = BPF.ar(WhiteNoise.ar, 2400, 3.5) * (0.12 * near);
                turbine = turbine + (SinOsc.ar(820 * near) * 0.03);
                sig = (chop * 0.85) + turbine;
                sig = (sig * 1.15).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *trainPassTex { ^SynthDef(\hf_sw_train_pass, { |amp = 0.55, pan = 0, dur = 9, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0|
                var gate, clack, railHiss, horn, approach, sig;
                gate = EnvGen.ar(Env([0, 1, 1, 0], [1.0, ((dur - 2.6).max(0.1)), 1.6]), doneAction: 2);
                // wheel clacks: pairs at track-joint rate
                clack = BPF.ar(WhiteNoise.ar, 900, 1.2)
                        * EnvGen.ar(Env.perc(0.001, 0.06, 1, -5),
                                Impulse.ar(2.6) + DelayL.ar(Impulse.ar(2.6), 0.2, 0.13));
                // rail hiss / air push
                railHiss = BPF.ar(WhiteNoise.ar, 2600, 0.8) * (0.2 + (LFNoise1.kr(0.5) * 0.15));
                // distant horn at the start
                horn = Mix(Saw.ar([311, 415]) * 0.06)
                        * EnvGen.ar(Env.perc(0.04, 1.6, 1, -1));
                horn = LPF.ar(horn, 1200);
                // low rumble under everything
                approach = LPF.ar(WhiteNoise.ar, 110) * 0.5;
                sig = (clack * 0.6) + (railHiss * 0.5) + (horn * 0.5) + approach;
                sig = (sig * 1.1).tanh * 0.9 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *jackhammerBurst { ^SynthDef(\hf_sw_jackhammer_hit, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                var env, body, exhaust, sig;
                env = EnvGen.ar(Env.perc(0.0006, 0.045, 1, -9), doneAction: 2);
                body = BPF.ar(WhiteNoise.ar, 800, 1.1) * env;
                body = body + (SinOsc.ar(120) * env * 0.5);
                exhaust = HPF.ar(WhiteNoise.ar, 2000) * EnvGen.ar(Env.perc(0.002, 0.09, 0.4, -6));
                sig = (body + exhaust) * 0.9;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *powerDrill { ^SynthDef(\hf_sw_power_drill, { |amp = 0.5, pan = 0, dur = 2.2, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0|
                var gate, motor, bite, sig;
                gate = EnvGen.ar(Env.linen(0.03, dur, 0.12), doneAction: 2);
                // whirring motor with load wobble
                motor = BPF.ar(WhiteNoise.ar, 1400, 1.2) * (0.5 + (LFNoise1.kr(13) * 0.5));
                motor = motor + (Saw.ar(LFNoise1.kr(9).range(160, 240)) * 0.1);
                // bit bite: raspy contact
                bite = BPF.ar(WhiteNoise.ar, 3800, 1.5) * (LFPulse.ar(31, 0, 0.5, 0.4));
                sig = (motor * 0.65) + (bite * 0.4);
                sig = (sig * 1.2).tanh * 0.85 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *bubblesTex { ^SynthDef(\hf_sw_bubbles, { |amp = 0.5, pan = 0, dur = 4, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0, rate = 9|
                var gate, pops, sig;
                gate = EnvGen.ar(Env.linen(0.05, dur, 0.2), doneAction: 2);
                // aqueous blips: rising pitch chirps under water pressure
                pops = SinOsc.ar(XLine.ar(340, 980, 0.035))
                        * EnvGen.ar(Env.perc(0.002, 0.055, 1, -6), Dust.ar(rate));
                pops = BPF.ar(pops, 800, 0.9) * 0.7;
                sig = pops + (LPF.ar(WhiteNoise.ar, 300) * 0.1);
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // SMALL FOLEY (single hits)
        // =========================================================================

        *doorCreak { ^SynthDef(\hf_sw_door_creak, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, dur = 1.6, pitch = 0.9|
                var gate, stick, wobble, body, sig;
                gate = EnvGen.ar(Env.linen(0.02, dur, 0.08), doneAction: 2);
                // sticking hinge: sawtooth through formant filters, irregular speed
                wobble = LFNoise1.kr(2.4).range(0.6, 1.5);
                stick = Saw.ar(210 * pitch * wobble);
                stick = BPF.ar(stick, 900, 3.5) + BPF.ar(stick, 2100, 5) * 0.5;
                stick = stick * (0.4 + (LFNoise1.kr(1.3) * 0.35));
                // wood body strain
                body = BPF.ar(WhiteNoise.ar, 320, 1.6) * (0.1 + (LFNoise1.kr(1.7) * 0.1));
                sig = (stick * 0.6 + body) * gate;
                sig = (sig * 1.3).tanh * 0.8;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *doorSlam { ^SynthDef(\hf_sw_door_slam, { |amp = 0.65, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                var env, thud, frame, rattle, sig;
                env = EnvGen.ar(Env.perc(0.001, 0.35, 1, -5), doneAction: 2);
                thud = SinOsc.ar(XLine.ar(120, 52, 0.09)) * env;
                thud = (thud * 1.8).tanh * 0.85;
                frame = BPF.ar(WhiteNoise.ar, 1100, 1.4) * EnvGen.ar(Env.perc(0.0006, 0.08, 0.8, -6));
                rattle = BPF.ar(WhiteNoise.ar, 2600, 2.2) * EnvGen.ar(Env.perc(0.01, 0.16, 0.3, -4));
                sig = thud + (frame * 0.6) + rattle;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *doorMetal { ^SynthDef(\hf_sw_door_metal, { |amp = 0.6, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0, dur = 1.2|
                var env, slide, clank, latch, sig;
                // heavy metal door: scrape + weight clank + latch
                slide = BPF.ar(WhiteNoise.ar, 1600, 1.1)
                        * EnvGen.ar(Env.linen(0.06, dur * 0.55, 0.1), doneAction: 0);
                slide = HPF.ar(slide, 900) * 0.4;
                clank = Pulse.ar([420, 940, 1580], 0.5, [0.5, 0.3, 0.2]).sum
                        * EnvGen.ar(Env.perc(0.001, 0.5, 1, -4));
                clank = BPF.ar(clank, 1200, 1.2);
                latch = BPF.ar(WhiteNoise.ar, 3200, 2) * EnvGen.ar(Env.perc(0.0005, 0.05, 0.7, -6));
                latch = DelayL.ar(latch, 1.0, dur * 0.7);
                sig = (slide * 0.5) + (clank * 0.7) + latch;
                sig = (sig * 1.1).tanh * 0.85;
                sig = sig * EnvGen.ar(Env([1, 1, 0], [dur * 0.9, 0.1]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *doorElevator { ^SynthDef(\hf_sw_door_elevator, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var ding, rumble, thunk, sig;
                // two-tone arrival chime
                ding = SinOsc.ar(988) * EnvGen.ar(Env.perc(0.002, 0.7, 0.5, -3));
                ding = ding + (SinOsc.ar(1319) * EnvGen.ar(Env.perc(0.002, 0.9, 0.45, -3)));
                ding = BPF.ar(ding, 1400, 0.8);
                // cable rumble + stop thunk
                rumble = LPF.ar(WhiteNoise.ar, 150) * EnvGen.ar(Env.linen(0.05, 0.5, 0.1));
                thunk = SinOsc.ar(XLine.ar(90, 45, 0.08)) * EnvGen.ar(Env.perc(0.001, 0.18, 0.8, -4));
                thunk = DelayL.ar(thunk, 1.5, 0.85);
                sig = (ding * 0.8) + (rumble * 0.4) + thunk;
                sig = sig * EnvGen.ar(Env([1, 1, 0], [1.7, 0.1]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *airlockEvt { ^SynthDef(\hf_sw_airlock, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0, dur = 2.0|
                var gate, hiss, seal, thunk, sig;
                gate = EnvGen.ar(Env([1, 1, 0], [dur, 0.15]), doneAction: 2);
                // pressure equalization hiss
                hiss = BPF.ar(WhiteNoise.ar, 3200, 0.9) * EnvGen.ar(Env.perc(0.02, dur * 0.55, 0.7, -1.5));
                hiss = HPF.ar(hiss, 1400);
                // motor seal: mechanical whirr
                seal = BPF.ar(WhiteNoise.ar, 800, 1.3)
                        * (LFPulse.ar(18, 0, 0.5, 0.4)) * EnvGen.ar(Env.linen(0.05, dur * 0.4, 0.05));
                // heavy locking thunk at the end
                thunk = SinOsc.ar(XLine.ar(140, 48, 0.1)) * EnvGen.ar(Env.perc(0.001, 0.3, 1, -4));
                thunk = (thunk * 1.5).tanh * 0.9;
                thunk = DelayL.ar(thunk, 2.5, dur * 0.8);
                sig = (hiss * 0.6) + (seal * 0.45) + thunk;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *matchStrike { ^SynthDef(\hf_sw_match_strike, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                var scrape, ignite, flame, sig;
                // gritty sandpaper scrape
                scrape = BPF.ar(WhiteNoise.ar, 2800, 1.2) * EnvGen.ar(Env.perc(0.004, 0.09, 0.9, -3));
                // ignition pop into flame
                ignite = HPF.ar(WhiteNoise.ar, 1800) * EnvGen.ar(Env.perc(0.01, 0.25, 0.6, -2));
                flame = BPF.ar(WhiteNoise.ar, 900, 0.7)
                        * EnvGen.ar(Env.linen(0.06, 0.9, 0.5))
                        * (0.4 + (LFNoise1.kr(7) * 0.3));
                sig = (scrape * 0.7) + (ignite * 0.6) + (flame * 0.5);
                sig = sig * EnvGen.ar(Env([1, 1, 0], [1.5, 0.2]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *sprayCan { ^SynthDef(\hf_sw_spray_can, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.2, dly = 0, gainDb = 0, dur = 1.0|
                var gate, jet, rattle, sig;
                gate = EnvGen.ar(Env.linen(0.005, dur, 0.08), doneAction: 2);
                // aerosol jet
                jet = BPF.ar(WhiteNoise.ar, 5200, 0.9) * 0.55;
                jet = HPF.ar(jet, 2600);
                // ball-bearing rattle at the start
                rattle = BPF.ar(WhiteNoise.ar, 3800, 3) * LFPulse.ar(24, 0, 0.4, 0.35);
                rattle = rattle * EnvGen.ar(Env.perc(0.01, dur * 0.35, 1, -3));
                sig = (jet + (rattle * 0.4)) * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *cameraShutter { ^SynthDef(\hf_sw_camera_shutter, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                var click1, click2, body, sig;
                // mirror up, mirror down
                click1 = BPF.ar(WhiteNoise.ar, 4200, 1.8) * EnvGen.ar(Env.perc(0.0003, 0.018, 1, -8));
                click2 = BPF.ar(WhiteNoise.ar, 3600, 1.6) * EnvGen.ar(Env.perc(0.0003, 0.024, 0.9, -8));
                click2 = DelayL.ar(click2, 0.2, 0.07);
                body = SinOsc.ar(430) * EnvGen.ar(Env.perc(0.0006, 0.03, 0.3, -7));
                sig = (click1 + click2 + body) * 0.8;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *pageFlip { ^SynthDef(\hf_sw_page_flip, { |amp = 0.45, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.15, dly = 0, gainDb = 0|
                var swish, snap, sig;
                // paper swish with a crisp leading edge
                swish = HPF.ar(WhiteNoise.ar, 1500)
                        * EnvGen.ar(Env.perc(0.012, 0.16, 1, -3));
                swish = BPF.ar(swish, 3400, 0.9);
                snap = HPF.ar(WhiteNoise.ar, 5200) * EnvGen.ar(Env.perc(0.0008, 0.02, 0.5, -7));
                sig = (swish * 0.8) + snap;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *coinDrop { ^SynthDef(\hf_sw_coin_drop, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                var ring, table, sig;
                // high metallic ring on a wooden table
                ring = Pulse.ar([5400, 8100], 0.5, [0.4, 0.2]).sum
                        * EnvGen.ar(Env.perc(0.0004, 0.5, 1, -5));
                ring = BPF.ar(ring, 6000, 1.4);
                table = SinOsc.ar(XLine.ar(500, 180, 0.05)) * EnvGen.ar(Env.perc(0.0008, 0.08, 0.5, -5));
                sig = (ring * 0.55) + table;
                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *cashRegister { ^SynthDef(\hf_sw_cash_register, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0|
                var drawer, bell, cha, sig;
                // drawer shoot
                drawer = BPF.ar(WhiteNoise.ar, 700, 1.1) * EnvGen.ar(Env.perc(0.004, 0.14, 0.7, -4));
                // "cha-ching" bell
                bell = Pulse.ar([2637, 5274], 0.5, [0.5, 0.3]).sum
                        * EnvGen.ar(Env.perc(0.001, 0.9, 1, -4));
                bell = DelayL.ar(bell, 0.2, 0.11);
                cha = SinOsc.ar(1319) * EnvGen.ar(Env.perc(0.001, 0.3, 0.6, -4));
                sig = drawer + (bell * 0.6) + (cha * 0.4);
                sig = sig * EnvGen.ar(Env([1, 1, 0], [1.4, 0.1]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *phoneRing { ^SynthDef(\hf_sw_phone_ring, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0, rings = 2|
                var ring, sig, gateEnv;
                // classic bell phone: two coiled bells at ~20 Hz tremolo
                ring = Pulse.ar([1770, 2349], 0.5, [0.45, 0.3]).sum;
                ring = BPF.ar(ring, 2100, 1.2);
                ring = ring * (0.3 + (LFPulse.ar(20, 0, 0.5, 0.7)));
                ring = ring * EnvGen.ar(Env([0, 1, 1, 0, 0, 1, 1, 0], [0.005, 0.9, 0.05, 0.9, 0.005, 0.9, 0.05]));
                sig = ring * EnvGen.ar(Env([1, 1, 0], [rings * 2.0 - 0.1, 0.1]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig * 0.7, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *doorbell { ^SynthDef(\hf_sw_doorbell, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var chime, sig;
                // two-note "ding dong"
                chime = SinOsc.ar(660) * EnvGen.ar(Env.perc(0.002, 0.9, 0.6, -3))
                        + (SinOsc.ar(528) * EnvGen.ar(Env.perc(0.002, 1.1, 0.5, -3)));
                chime = DelayL.ar(chime, 0.5, 0.28) + (SinOsc.ar(660)
                        * EnvGen.ar(Env.perc(0.002, 0.9, 0.55, -3)));
                sig = BPF.ar(chime, 900, 0.7);
                sig = sig * EnvGen.ar(Env([1, 1, 0], [1.8, 0.2]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *clockChime { ^SynthDef(\hf_sw_clock_chime, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0, strikes = 1|
                var strike, sig;
                // Westminster-ish strike with wooden hammer. Mix.fill is count-fixed
                // (SynthDef args are UGens at build time); per-strike masking with
                // (i < strikes) switches strikes on and off instead.
                strike = SinOsc.ar(830) * EnvGen.ar(Env.perc(0.002, 1.8, 1, -3));
                strike = strike + (SinOsc.ar(1660) * EnvGen.ar(Env.perc(0.002, 1.1, 0.3, -3)));
                strike = strike + (BPF.ar(WhiteNoise.ar, 2400, 2) * EnvGen.ar(Env.perc(0.0005, 0.02, 0.3)));
                strike = (strike * 1.2).tanh * 0.85;
                sig = Mix.fill(4, { |i|
                        DelayL.ar(strike * (i < strikes), 12, i * 1.1)
                }) * strikes.max(1).sqrt.reciprocal;
                sig = sig * EnvGen.ar(Env([1, 1, 0], [(strikes - 1) * 1.1 + 1.7, 0.3]), doneAction: 2);
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *windChime { ^SynthDef(\hf_sw_wind_chime, { |amp = 0.42, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.5, dly = 0, gainDb = 0, dur = 6|
                var gate, tubes, wind, sig;
                gate = EnvGen.ar(Env.linen(0.1, dur, 1.2), doneAction: 2);
                // random tube strikes: pentatonic-ish cluster, breath-driven
                tubes = SinOsc.ar(TIRand.kr(900, 2400, Dust.ar(1.4)).lag(0.01))
                        * EnvGen.ar(Env.perc(0.001, 1.6, 1, -4), Dust.ar(1.4));
                tubes = tubes * (0.4 + (LFNoise1.kr(0.4) * 0.35));
                wind = BPF.ar(WhiteNoise.ar, 700, 0.5) * (0.08 + (LFNoise1.kr(0.15) * 0.06));
                sig = tubes + wind;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *iceCrack { ^SynthDef(\hf_sw_ice_crack, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0, dur = 1.8|
                var gate, cracks, groan, sig;
                gate = EnvGen.ar(Env.linen(0.01, dur, 0.4), doneAction: 2);
                // branching cracks: HP noise bursts
                cracks = HPF.ar(WhiteNoise.ar, 2800)
                        * EnvGen.ar(Env.perc(0.0004, 0.06, 1, -7), Dust.ar(7));
                cracks = BPF.ar(cracks, 4200, 1.4);
                // deep ice groan underneath
                groan = SinOsc.ar(LFNoise1.kr(0.8).range(48, 90)) * 0.4;
                groan = groan * EnvGen.ar(Env.perc(0.3, dur, 0.7, -1));
                sig = (cracks * 0.6) + groan;
                sig = (sig * 1.15).tanh * 0.85 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *glassClink { ^SynthDef(\hf_sw_glass_clink, { |amp = 0.45, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0|
                var ring, tick, sig;
                // thin high glass ring
                ring = SinOsc.ar([3140, 4710, 6280]).sum * 0.33
                        * EnvGen.ar(Env.perc(0.0006, 0.7, 1, -5));
                tick = BPF.ar(WhiteNoise.ar, 5000, 2) * EnvGen.ar(Env.perc(0.0003, 0.015, 0.6, -8));
                sig = (ring * 0.6) + (tick * 0.5);
                HFOut.mix(Pan2.ar(sig * 0.8, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *swordUnsheathe { ^SynthDef(\hf_sw_sword_unsheathe, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0, dur = 0.8|
                var gate, slide, ring, tip, sig;
                gate = EnvGen.ar(Env.linen(0.01, dur, 0.15), doneAction: 2);
                // metal-on-leather slide with rising pitch
                slide = BPF.ar(WhiteNoise.ar, XLine.kr(1400, 3800, dur * 0.85).min(3800), 1.4)
                        * EnvGen.ar(Env.perc(dur * 0.3, dur * 0.7, 0.8, -1.5));
                // subtle steel ring at the release
                ring = SinOsc.ar([2110, 3170]).sum * 0.2
                        * EnvGen.ar(Env.perc(0.001, 0.5, 0.5, -4));
                ring = DelayL.ar(ring, 1.0, dur * 0.8);
                // tip clears the scabbard
                tip = HPF.ar(WhiteNoise.ar, 4500) * EnvGen.ar(Env.perc(0.0008, 0.05, 0.6, -6));
                tip = DelayL.ar(tip, 1.0, dur * 0.85);
                sig = (slide * 0.65) + ring + (tip * 0.5);
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *crowdMurmurTex { ^SynthDef(\hf_sw_crowd_murmur, { |amp = 0.5, pan = 0, dur = 10, out = 2,
                                revBus = 4, dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0, energy = 0.4|
                var gate, murmur, breath, sig;
                gate = EnvGen.ar(Env.linen(0.5, dur, 0.9), doneAction: 2);
                // a quiet room of people: soft voice-band texture with syllabic motion.
                // Single BPF wide open (a second one in series starved the level and the
                // render collapsed toward the noise floor — one filtered layer only).
                murmur = BPF.ar(WhiteNoise.ar, 420, 1.1)
                        * (0.55 + (LFPulse.ar(2.9, 0, 0.55, 0.5) * LFNoise2.ar(2.1).range(0.6, 1.4)));
                murmur = murmur * (0.75 + (LFNoise1.kr(0.3) * 0.35));
                // occasional audible syllable closer by
                breath = BPF.ar(WhiteNoise.ar, 900, 1.6)
                        * EnvGen.ar(Env.perc(0.04, 0.28, 0.9, -2), Dust.ar(1.4));
                sig = (murmur * 1.6) + (breath * 0.7);
                sig = sig * gate * (0.5 + (energy * 0.5));
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // CROWDS (single-synth cores; composites add texture)
        // =========================================================================

        *crowdGaspEvt { ^SynthDef(\hf_sw_crowd_gasp, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0|
                var env, inhale, voices, sig;
                env = EnvGen.ar(Env.perc(0.05, 0.9, 1, -2.5), doneAction: 2);
                // a wall of quick intakes: noise swells with vowel color
                inhale = BPF.ar(WhiteNoise.ar, 950, 0.8);
                inhale = inhale * env;
                voices = BPF.ar(inhale, 500, 1.5) + BPF.ar(inhale, 1500, 1.8) * 0.5;
                voices = voices * (0.8 + (SinOsc.ar(6.3, 0, 0.12)));
                sig = voices * 0.75;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // COMPOSITE BUILDERS (seeded scheduling of the synths above / drums)
        // =========================================================================

        *footsteps { |score, time, a, surface |
                var pr = HFPr((a[\seed] ? 171).asInteger);
                var steps = (a[\steps] ? 6).asInteger;
                var tempo = a[\tempo] ? 0.42;   // seconds between steps
                var amp = a[\amp] ? 0.55;
                var i = 0;
                steps.do {
                        var t = time + (i * tempo) + pr.range(0, 0.03);
                        var f = case
                                { surface == \gravel } { pr.range(1500, 2600) }
                                { surface == \wood } { pr.range(380, 520) }
                                { surface == \metal } { pr.range(900, 1600) }
                                { pr.range(900, 1500) };  // snow: soft crunch
                        score.instr(\hf_sw_step, t, (
                                amp: amp * pr.range(0.7, 1.0),
                                freq: f,
                                surface: case { surface == \gravel } { 0 } { surface == \wood } { 1 }
                                        { surface == \metal } { 2 } { 3 },
                                pan: pr.range(-0.12, 0.12) + (i % 2 * 0.06 - 0.03)
                        ));
                        i = i + 1;
                };
        }

        *horseGallop { |score, time, a|
                var pr = HFPr((a[\seed] ? 172).asInteger);
                var dur = a[\dur] ? 4;
                var tempo = a[\tempo] ? 0.38;   // one gallop cycle
                var amp = a[\amp] ? 0.6;
                var cycles = (dur / tempo).asInteger.max(1);
                cycles.do { |c|
                        var t = time + (c * tempo);
                        // four-beat gallop: 1... 2. 3.4 close together
                        [0, 0.19, 0.28, 0.33].do { |dt, i|
                                score.instr(\hf_sw_hoof, t + dt + pr.range(0, 0.012),
                                        (amp: amp * pr.range(0.55, 0.8) * [1, 0.7, 0.75, 0.65][i],
                                                freq: pr.range(150, 210),
                                                pan: pr.range(-0.18, 0.18)));
                        };
                };
        }

        *avalanche { |score, time, a|
                var pr = HFPr((a[\seed] ? 173).asInteger);
                score.instr(\hf_sw_avalanche, time, a);
                // pre-cracks: settling snow ticks before the slide
                4.do { |i|
                        score.instr(\hf_sw_ice_crack, (time - 0.9 + (i * 0.16)).max(0),
                                (amp: 0.12 + (i * 0.05), dur: 0.4));
                };
        }

        *landslide { |score, time, a|
                var pr = HFPr((a[\seed] ? 174).asInteger);
                score.instr(\hf_sw_avalanche, time, a.put(\dur, (a[\dur] ? 4) * 0.8));
                // boulders: heavy rolling impacts
                6.do { |i|
                        score.instr(\hf_tom, time + pr.range(0, (a[\dur] ? 4) * 0.7),
                                (amp: pr.range(0.5, 0.75), freq: pr.range(60, 110), decay: pr.range(0.3, 0.6),
                                        pan: pr.range(-0.5, 0.5)));
                };
        }

        *trafficPass { |score, time, a|
                var pr = HFPr((a[\seed] ? 175).asInteger);
                score.instr(\hf_sw_car_pass, time, a);
                // a second, softer lane behind
                score.instr(\hf_sw_car_pass, time + pr.range(0.1, 0.3),
                        (amp: (a[\amp] ? 0.5) * 0.4, pan: -0.4, pitch: pr.range(0.8, 1.2)));
        }

        *subwayPass { |score, time, a|
                var pr = HFPr((a[\seed] ? 176).asInteger);
                var amp = a[\amp] ? 0.55;
                score.instr(\hf_sw_train_pass, time, a.put(\amp, amp));
                // rail squeal at the approach
                score.instr(\hf_sw_rail_squeal, time + 0.4,
                        (amp: amp * 0.3, dur: 1.6, pan: pr.range(-0.5, 0.5)));
                // rumble sweep pan L->R under the train
                score.instr(\hf_sw_rumble_sweep, time, (amp: amp * 0.5, dur: (a[\dur] ? 9) * 0.6));
        }

        *jackhammer { |score, time, a|
                var pr = HFPr((a[\seed] ? 177).asInteger);
                var dur = a[\dur] ? 3.2;
                var cycle = 0.14;   // between hits
                var t = 0;
                while({ t < dur }, {
                        score.instr(\hf_sw_jackhammer_hit, time + t,
                                (amp: (a[\amp] ? 0.5) * pr.range(0.8, 1.0)));
                        // occasional pause (worker repositions)
                        t = t + cycle + (pr.coin(0.12).if(0.5, 0));
                });
        }

        *crowdApplause { |score, time, a|
                var pr = HFPr((a[\seed] ? 178).asInteger);
                var dur = a[\dur] ? 5;
                var amp = a[\amp] ? 0.5;
                // applause = 3 clapping densities: the layered synths smear into a crowd
                score.instr(\hf_sw_applause, time, (amp: amp, dur: dur, density: 1));
                score.instr(\hf_sw_applause, time + pr.range(0.02, 0.08),
                        (amp: amp * 0.6, dur: dur * 0.94, density: 0.7, pan: pr.range(-0.5, -0.2)));
                score.instr(\hf_sw_applause, time + pr.range(0.02, 0.08),
                        (amp: amp * 0.5, dur: dur * 0.9, density: 0.5, pan: pr.range(0.2, 0.5)));
        }

        *crowdCheer { |score, time, a|
                var pr = HFPr((a[\seed] ? 179).asInteger);
                var dur = a[\dur] ? 6;
                var amp = a[\amp] ? 0.55;
                score.instr(\hf_sw_cheer, time, (amp: amp, dur: dur, energy: a[\energy] ? 0.85));
                // whistles cutting through the wall
                4.do { |i|
                        score.instr(\hf_sfx_whistle, time + pr.range(0.2, dur * 0.8),
                                (amp: 0.06, dur: pr.range(0.4, 0.9), pitch: pr.range(1.1, 1.6),
                                        pan: pr.range(-0.7, 0.7)));
                };
                // a clap layer for body
                this.crowdApplause(score, time + 0.05, (amp: amp * 0.45, dur: dur * 0.8, seed: pr.next.asInteger));
        }

        // =========================================================================
        // COMPOSITE SUPPORT SYNTHS
        // =========================================================================

        *step { ^SynthDef(\hf_sw_step, { |amp = 0.5, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.18, dly = 0, gainDb = 0, freq = 1200, surface = 0|
                var env, body, grit, sig;
                env = EnvGen.ar(Env.perc(0.001, 0.09, 1, -5), doneAction: 2);
                grit = BPF.ar(WhiteNoise.ar, freq.clip(200, 5000), Select.kr(surface, [1.6, 3.5, 2.2, 1.1]))
                        * env;
                body = Select.kr(surface, [
                        BPF.ar(WhiteNoise.ar, 420, 1.4) * env * 0.35,      // gravel low crunch
                        SinOsc.ar(XLine.ar(180, 90, 0.05)) * env * 0.5,     // wood thump
                        SinOsc.ar(XLine.ar(300, 160, 0.05)) * env * 0.45,  // metal ring
                        HPF.ar(WhiteNoise.ar, 1800) * env * 0.5 * 0.4      // snow squeeze
                ]);
                sig = (grit * 0.7) + body;
                sig = (sig * 1.2).tanh * 0.8;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *hoof { ^SynthDef(\hf_sw_hoof, { |amp = 0.55, pan = 0, out = 2, revBus = 4, dlyBus = 6,
                                rev = 0.2, dly = 0, gainDb = 0, freq = 175|
                var env, thud, dirt, sig;
                env = EnvGen.ar(Env.perc(0.0008, 0.07, 1, -6), doneAction: 2);
                thud = SinOsc.ar(XLine.ar(freq * 1.6, freq, 0.03)) * env;
                dirt = BPF.ar(WhiteNoise.ar, 900, 1.2) * env * 0.3;
                sig = (thud * 1.3).tanh * 0.85 + dirt;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *carPass { ^SynthDef(\hf_sw_car_pass, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.25, dly = 0, gainDb = 0, dur = 3.2, pitch = 1|
                var gate, road, engine, doppler, sig, width;
                gate = EnvGen.ar(Env.linen(0.4, dur - 0.9 max: 0.1, 0.5), doneAction: 2);
                // tire-on-asphalt: broadband noise with rising-then-falling cutoff
                width = LFNoise1.kr(gate.reciprocal.max(0.1));
                road = BPF.ar(WhiteNoise.ar, 2200 * pitch, 0.7);
                // engine hum with doppler bend
                doppler = SinOsc.ar(XLine.ar(88 * pitch, 64 * pitch, dur))
                        + (Saw.ar(XLine.ar(176 * pitch, 128 * pitch, dur)) * 0.3);
                doppler = LPF.ar(doppler, 400);
                road = road * EnvGen.ar(Env([0.1, 1, 0.12], [dur * 0.45, dur * 0.55], [1.5, -1.5]));
                engine = doppler * EnvGen.ar(Env([0.15, 0.8, 0.12], [dur * 0.45, dur * 0.55], [1.5, -1.5]));
                sig = (road * 0.65) + (engine * 0.4);
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *railSqueal { ^SynthDef(\hf_sw_rail_squeal, { |amp = 0.4, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.4, dly = 0, gainDb = 0, dur = 1.6|
                var gate, squeal, sig;
                gate = EnvGen.ar(Env.perc(0.15, dur, 1, -2), doneAction: 2);
                squeal = SinOsc.ar(XLine.ar(2300, 3600, dur))
                        + (SinOsc.ar(XLine.ar(3100, 4900, dur)) * 0.4);
                squeal = squeal * (0.7 + (SinOsc.ar(23, 0, 0.3)));
                sig = BPF.ar(squeal, 3400, 0.6) * 0.5;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *rumbleSweep { ^SynthDef(\hf_sw_rumble_sweep, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, dur = 5|
                var gate, rumble, sig, sweep;
                gate = EnvGen.ar(Env.linen(0.3, dur, 0.6), doneAction: 2);
                rumble = LPF.ar(WhiteNoise.ar, 130) * (0.5 + (LFNoise1.kr(1.2) * 0.4));
                sweep = SinOsc.ar(XLine.ar(38, 55, dur)) * 0.5;
                sig = (rumble + sweep) * gate;
                sig = (sig * 1.2).tanh * 0.9;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *applauseTex { ^SynthDef(\hf_sw_applause, { |amp = 0.5, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, dur = 5, density = 1|
                var gate, claps, wash, sig;
                gate = EnvGen.ar(Env([0, 1, 1, 0], [0.12, ((dur - 1.2).max(0.1)), 1.1]), doneAction: 2);
                // dense random clapping: band-limited noise through a clap-shaped
                // impulse stream; density controls crowd size
                claps = BPF.ar(WhiteNoise.ar, 1750, 1.1)
                        * EnvGen.ar(Env.perc(0.0008, 0.045, 1, -7),
                                Dust.ar(34 * density * (0.85 + (LFNoise1.kr(0.4) * 0.3))));
                claps = HPF.ar(claps, 600) * 0.5;
                // hall wash underneath
                wash = BPF.ar(WhiteNoise.ar, 900, 0.6) * 0.12;
                sig = claps + wash;
                sig = sig * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *cheerTex { ^SynthDef(\hf_sw_cheer, { |amp = 0.55, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.35, dly = 0, gainDb = 0, dur = 6, energy = 0.85|
                var gate, voices, shout, sig;
                gate = EnvGen.ar(Env([0, 1, 1, 0], [0.25, dur - 1.0 max: 0.1, 0.9]), doneAction: 2);
                // crowd voice band with excited wobble
                voices = BPF.ar(WhiteNoise.ar, 700, 0.9)
                        * (0.5 + (LFPulse.ar(2.7 * energy, 0, 0.6, 0.3) * LFNoise2.ar(5).range(0.5, 1.2)));
                voices = voices * (0.6 + (LFNoise1.kr(0.5) * 0.4));
                // sharp shouts riding on top
                shout = BPF.ar(WhiteNoise.ar, 1300, 1.7)
                        * EnvGen.ar(Env.perc(0.03, 0.28, 1, -3), Dust.ar(5 * energy));
                shout = BPF.ar(shout, 950, 1.3) * 0.55;
                sig = (voices * 0.55) + shout;
                sig = (sig * 1.1).tanh * 0.85 * gate;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        *whistle { ^SynthDef(\hf_sfx_whistle, { |amp = 0.3, pan = 0, out = 2, revBus = 4,
                                dlyBus = 6, rev = 0.3, dly = 0, gainDb = 0, dur = 0.6, pitch = 1.3|
                var env, tone, sig;
                env = EnvGen.ar(Env.linen(0.04, dur * 0.7, 0.12), doneAction: 2);
                tone = SinOsc.ar(2400 * pitch + (SinOsc.ar(6) * 24));
                tone = tone + (SinOsc.ar(4800 * pitch) * 0.2);
                sig = BPF.ar(tone, 2600 * pitch, 1.2) * env;
                HFOut.mix(Pan2.ar(sig, pan), out, revBus, dlyBus, amp, rev, dly, gainDb);
        }) }

        // =========================================================================
        // DEF REGISTRY
        // =========================================================================
        *defs {
                ^[
                        this.cityDay, this.cityNight, this.marketCrowd, this.officeAmb, this.swampNight,
                        this.avalancheEvt, this.earthquakeTex, this.volcanoRumble, this.tornadoTex,
                        this.rainWindow, this.rainMetalRoof, this.rainForest,
                        this.torch, this.campfire, this.bonfire,
                        this.helicopterTex, this.trainPassTex, this.jackhammerBurst, this.powerDrill,
                        this.bubblesTex,
                        this.doorCreak, this.doorSlam, this.doorMetal, this.doorElevator, this.airlockEvt,
                        this.matchStrike, this.sprayCan, this.cameraShutter, this.pageFlip,
                        this.coinDrop, this.cashRegister, this.phoneRing, this.doorbell,
                        this.clockChime, this.windChime, this.iceCrack, this.glassClink,
                        this.swordUnsheathe, this.crowdGaspEvt,
                        this.step, this.hoof, this.carPass, this.railSqueal, this.rumbleSweep,
                        this.applauseTex, this.cheerTex, this.whistle, this.crowdMurmurTex
                ]
        }
}
