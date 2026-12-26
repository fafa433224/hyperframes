// HFBgm — background-music style engines. One call builds a full arrangement —
// chords, arpeggio, bass, melody and drums — with an intro / build / peak / outro
// energy curve fitted to the requested duration. Every style is deterministic for a
// given seed, and every style runs on the core instrument bank.

HFBgm {
        classvar styles;

        *initStyles {
                styles.notNil.if { ^styles };
                styles = (
                        // ——— cinematic ———
                        cinematic: (
                                bpm: 72, beats: 4, scale: \minor, prog: \epic, chordSize: 4,
                                pad: \hf_pad_cinematic, strings: \hf_strings, bass: \hf_bass_sub,
                                bassPattern: \roots, arp: \hf_music_box, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_music_box, leadAmp: 0.09, leadOctave: 1,
                                drums: \none, chordAmp: 0.16, chordSizeMax: 4,
                                rev: 0.45, dly: 0.1, energy: [0.15, 0.5, 0.85, 0.35], melodyFrom: 1
                        ),
                        epic_trailer: (
                                bpm: 88, beats: 4, scale: \minor, prog: \epic, chordSize: 4,
                                pad: \hf_pad_cinematic, strings: \hf_strings, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_pluck, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_lead_supersaw, leadAmp: 0.14, leadOctave: 0,
                                drums: \halfTime, kick: \hf_taiko, snare: \hf_taiko, crashStart: true,
                                chordAmp: 0.18, rev: 0.5, dly: 0.08, energy: [0.25, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        orchestral_hybrid: (
                                bpm: 92, beats: 4, scale: \minor, prog: \journey, chordSize: 4,
                                pad: \hf_strings, strings: \hf_pad_cinematic, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_harp, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_piano, leadAmp: 0.12, leadOctave: 0,
                                drums: \halfTime, kick: \hf_taiko, snare: \hf_taiko, crashStart: true,
                                chordAmp: 0.17, rev: 0.5, energy: [0.2, 0.55, 0.95, 0.4], melodyFrom: 1
                        ),
                        triumphant: (
                                bpm: 96, beats: 4, scale: \major, prog: \hopeful, chordSize: 4,
                                pad: \hf_pad_cinematic, strings: \hf_strings, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_harp, arpRate: 0.5, arpAmp: 0.1,
                                lead: \hf_brass, leadAmp: 0.15, leadOctave: 0,
                                drums: \rock, kick: \hf_taiko, snare: \hf_taiko, crashStart: true,
                                chordAmp: 0.17, rev: 0.45, energy: [0.25, 0.6, 1.0, 0.6], melodyFrom: 1
                        ),
                        // ——— electronic ———
                        uplifting: (
                                bpm: 112, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_pad_warm, bass: \hf_bass_synth, bassPattern: \eighth,
                                arp: \hf_pluck, arpRate: 1, arpAmp: 0.11,
                                lead: \hf_lead_saw, leadAmp: 0.12, leadOctave: 1,
                                drums: \fourOnFloor, chordAmp: 0.15, rev: 0.35, dly: 0.15,
                                energy: [0.3, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        synthwave: (
                                bpm: 100, beats: 4, scale: \minor, prog: \synthwave, chordSize: 4,
                                pad: \hf_pad_warm, bass: \hf_wobble_bass, bassPattern: \eighth,
                                arp: \hf_lead_square, arpRate: 0.5, arpAmp: 0.08,
                                lead: \hf_lead_supersaw, leadAmp: 0.13, leadOctave: 0,
                                drums: \fourOnFloor, chordAmp: 0.15, rev: 0.4, dly: 0.25,
                                energy: [0.3, 0.65, 1.0, 0.45], melodyFrom: 1
                        ),
                        techno: (
                                bpm: 128, beats: 4, scale: \phrygian, prog: \tension, chordSize: 3,
                                pad: \hf_pad_warm, bass: \hf_wobble_bass, bassPattern: \eighth,
                                arp: \hf_neon, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_neon, leadAmp: 0.1, leadOctave: 0,
                                drums: \fourOnFloor, chordAmp: 0.12, rev: 0.35, dly: 0.2,
                                energy: [0.4, 0.7, 1.0, 0.6], melodyFrom: 2
                        ),
                        minimal_pulse: (
                                bpm: 122, beats: 4, scale: \minor, prog: \tension, chordSize: 3,
                                pad: \hf_pad_shimmer, bass: \hf_bass_synth, bassPattern: \eighth,
                                lead: \hf_lead_fm, leadAmp: 0.1, leadOctave: 0,
                                drums: \fourOnFloor, chordAmp: 0.09, rev: 0.45, dly: 0.2,
                                energy: [0.35, 0.6, 0.9, 0.5], melodyFrom: 2
                        ),
                        // ——— chill / organic ———
                        lofi: (
                                bpm: 78, beats: 4, scale: \dorian, prog: \lofi, chordSize: 4,
                                pad: \hf_epiano, bass: \hf_bass_pluck, bassPattern: \walk,
                                arp: \hf_vibraphone, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_epiano, leadAmp: 0.11, leadOctave: 0,
                                drums: \boomBap, swing: 0.16, chordAmp: 0.16, rev: 0.4, dly: 0.2,
                                energy: [0.3, 0.55, 0.8, 0.4], melodyFrom: 1
                        ),
                        ambient: (
                                bpm: 60, beats: 4, scale: \lydian, prog: \dreamy, chordSize: 4,
                                pad: \hf_pad_shimmer, bass: \hf_bass_sub, bassPattern: \roots,
                                arp: \hf_pad_warm, arpRate: 0.25, arpAmp: 0.08,
                                lead: \hf_voice_oo, leadAmp: 0.07, leadOctave: 0,
                                drums: \none, chordAmp: 0.15, rev: 0.6, dly: 0.25,
                                energy: [0.2, 0.4, 0.6, 0.3], melodyFrom: 1
                        ),
                        jazz_lounge: (
                                bpm: 96, beats: 4, scale: \dorian, prog: \jazz, chordSize: 4,
                                pad: \hf_epiano, bass: \hf_bass_pluck, bassPattern: \walk,
                                lead: \hf_epiano, leadAmp: 0.12, leadOctave: 0,
                                arp: \hf_vibraphone, arpRate: 0.5, arpAmp: 0.05,
                                drums: \boomBap, ride: \hf_ride, swing: 0.12,
                                chordAmp: 0.14, rev: 0.35, dly: 0.15, energy: [0.3, 0.5, 0.75, 0.45], melodyFrom: 1
                        ),
                        // ——— character / story ———
                        playful: (
                                bpm: 120, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_marimba, bass: \hf_bass_pluck, bassPattern: \eighth,
                                arp: \hf_glockenspiel, arpRate: 1, arpAmp: 0.09,
                                lead: \hf_marimba, leadAmp: 0.14, leadOctave: 0,
                                drums: \backbeat, chordAmp: 0.13, rev: 0.3, dly: 0.12,
                                energy: [0.4, 0.65, 1.0, 0.5], melodyFrom: 1
                        ),
                        fantasy: (
                                bpm: 92, beats: 4, scale: \lydian, prog: \dreamy, chordSize: 4,
                                pad: \hf_pad_warm, strings: \hf_choir, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_harp, arpRate: 1, arpAmp: 0.11,
                                lead: \hf_glockenspiel, leadAmp: 0.09, leadOctave: 1,
                                drums: \none, chordAmp: 0.14, rev: 0.5, dly: 0.2,
                                energy: [0.25, 0.5, 0.85, 0.4], melodyFrom: 1
                        ),
                        chiptune: (
                                bpm: 140, beats: 4, scale: \pentMajor, prog: \hopeful, chordSize: 3,
                                pad: \hf_chip, bass: \hf_chip, bassPattern: \eighth,
                                arp: \hf_lead_square, arpRate: 1, arpAmp: 0.09,
                                lead: \hf_chip, leadAmp: 0.14, leadOctave: 1,
                                drums: \backbeat, snare: \hf_snare_808, chordAmp: 0.1, rev: 0.2,
                                energy: [0.4, 0.7, 1.0, 0.6], melodyFrom: 1
                        ),
                        tension: (
                                bpm: 100, beats: 4, scale: \phrygian, prog: \tension, chordSize: 3,
                                pad: \hf_pad_cinematic, bass: \hf_bass_synth, bassPattern: \eighth,
                                arp: \hf_pluck, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_lead_fm, leadAmp: 0.09, leadOctave: 0,
                                drums: \halfTime, chordAmp: 0.11, rev: 0.45, dly: 0.1,
                                energy: [0.3, 0.55, 0.9, 0.45], melodyFrom: 2
                        ),
                        horror: (
                                bpm: 66, beats: 4, scale: \hungarianMinor, prog: \tension, chordSize: 4,
                                pad: \hf_pad_cinematic, bass: \hf_bass_sub, bassPattern: \roots,
                                arp: \hf_pad_shimmer, arpRate: 0.25, arpAmp: 0.06,
                                lead: \hf_bell, leadAmp: 0.07, leadOctave: 0,
                                drums: \none, chordAmp: 0.12, rev: 0.6, dly: 0.15,
                                energy: [0.2, 0.45, 0.8, 0.35], melodyFrom: 2
                        ),
                        waltz: (
                                bpm: 132, beats: 3, scale: \major, prog: \hymn, chordSize: 3,
                                pad: \hf_music_box, strings: \hf_strings, bass: \hf_bass_pluck,
                                bassPattern: \half, arp: \hf_harp, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_music_box, leadAmp: 0.11, leadOctave: 1,
                                drums: \none, chordAmp: 0.12, rev: 0.45, dly: 0.15,
                                energy: [0.3, 0.5, 0.9, 0.45], melodyFrom: 1
                        ),
                        // ——— the creative expansion (tunings, engines, world styles) ———
                        gamelan_dreams: (
                                bpm: 84, beats: 4, scale: \pentMinor, prog: \dreamy, chordSize: 4,
                                tuning: \slendro, engine: \conv, ir: \bright_room,
                                pad: \hf_gamelan, bass: \hf_bass_pluck, bassPattern: \roots,
                                arp: \hf_kalimba, arpRate: 0.5, arpAmp: 0.12,
                                lead: \hf_gamelan, leadAmp: 0.1, leadOctave: 0,
                                drums: \handDrums, kick: \hf_djembe, snare: \hf_conga, clap: \hf_bongo,
                                hat: \hf_cabasa, hatOpen: \hf_shaker, ride: \hf_agogo,
                                chordAmp: 0.13, rev: 0.5, energy: [0.25, 0.5, 0.85, 0.4], melodyFrom: 1
                        ),
                        maqam_lament: (
                                bpm: 68, beats: 4, scale: \phrygian, prog: \bittersweet, chordSize: 4,
                                tuning: \hijaz,
                                pad: \hf_pad_cinematic, strings: \hf_choir, bass: \hf_tube_drone,
                                bassPattern: \roots, arp: \hf_sitar, arpRate: 0.25, arpAmp: 0.09,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 0,
                                drums: \none, chordAmp: 0.14, rev: 0.55, dly: 0.12,
                                energy: [0.2, 0.45, 0.8, 0.35], melodyFrom: 1
                        ),
                        celtic_myth: (
                                bpm: 94, beats: 4, scale: \dorian, prog: \journey, chordSize: 4,
                                pad: \hf_bowed_sw, strings: \hf_choir, bass: \hf_bass_pluck,
                                bassPattern: \half, arp: \hf_ks_string, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_flute, leadAmp: 0.13, leadOctave: 0,
                                drums: \handDrums, kick: \hf_djembe, snare: \hf_woodblock,
                                clap: \hf_bongo, hat: \hf_cabasa, ride: \hf_tambourine,
                                chordAmp: 0.15, rev: 0.5, energy: [0.25, 0.55, 0.95, 0.45], melodyFrom: 1
                        ),
                        post_rock: (
                                bpm: 88, beats: 4, scale: \major, prog: \hopeful, chordSize: 4,
                                pad: \hf_bowed_sw, strings: \hf_supersaw7, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_ks_string, arpRate: 0.5, arpAmp: 0.11,
                                lead: \hf_supersaw7, leadAmp: 0.11, leadOctave: 0,
                                drums: \halfTime, crashStart: true, swellOn: true,
                                chordAmp: 0.17, rev: 0.5, energy: [0.2, 0.55, 1.0, 0.55], melodyFrom: 1
                        ),
                        neon_city: (
                                bpm: 72, beats: 4, scale: \dorian, prog: \lofi, chordSize: 4,
                                pad: \hf_epiano, bass: \hf_bass_synth, bassPattern: \half,
                                arp: \hf_vibraphone, arpRate: 0.5, arpAmp: 0.08,
                                lead: \hf_lead_fm, leadAmp: 0.1, leadOctave: 0,
                                drums: \boomBap, swing: 0.22, chordAmp: 0.15, rev: 0.4, dly: 0.3,
                                energy: [0.3, 0.5, 0.8, 0.4], melodyFrom: 1
                        ),
                        industrial: (
                                bpm: 116, beats: 4, scale: \phrygian, prog: \tension, chordSize: 3,
                                pad: \hf_pad_shimmer, bass: \hf_dub_bass, bassPattern: \eighth,
                                arp: \hf_grain_stutter, arpRate: 1, arpAmp: 0.08,
                                lead: \hf_formant_lead, leadAmp: 0.11, leadOctave: 0,
                                drums: \breakbeat, kick: \hf_kick_punch, snare: \hf_snare_rock,
                                clap: \hf_clap, hat: \hf_hat_closed, tom: \hf_tom,
                                chordAmp: 0.11, rev: 0.35, dly: 0.12, energy: [0.4, 0.65, 1.0, 0.5],
                                melodyFrom: 2
                        ),
                        cosmic_drift: (
                                bpm: 58, beats: 4, scale: \lydian, prog: \dreamy, chordSize: 4,
                                tuning: \just, engine: \conv, ir: \cathedral,
                                pad: \hf_grain_shimmer, bass: \hf_bass_sub, bassPattern: \roots,
                                arp: \hf_spec_shimmer, arpRate: 0.25, arpAmp: 0.1,
                                lead: \hf_spec_vocode, leadAmp: 0.07, leadOctave: 0,
                                drums: \none, chordAmp: 0.14, rev: 0.65, dly: 0.2,
                                energy: [0.2, 0.4, 0.7, 0.3], melodyFrom: 1
                        ),
                        tribal_epic: (
                                bpm: 96, beats: 4, scale: \minor, prog: \epic, chordSize: 4,
                                pad: \hf_pad_cinematic, strings: \hf_choir, bass: \hf_bass_sub,
                                bassPattern: \half, arp: \hf_gamelan, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_brass, leadAmp: 0.13, leadOctave: 0,
                                drums: \handDrums, kick: \hf_taiko, snare: \hf_taiko,
                                clap: \hf_djembe, hat: \hf_cabasa, hatOpen: \hf_shaker,
                                ride: \hf_conga, crashStart: true, chordAmp: 0.16, rev: 0.5,
                                energy: [0.3, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        bossa_nova: (
                                bpm: 96, beats: 4, scale: \major, prog: \jazz, chordSize: 4,
                                pad: \hf_ks_string, bass: \hf_bass_pluck, bassPattern: \half,
                                arp: \hf_vibraphone, arpRate: 0.5, arpAmp: 0.06,
                                lead: \hf_flute, leadAmp: 0.1, leadOctave: 0,
                                drums: \bossa, kick: \hf_kick_punch, ride: \hf_ride,
                                rim: \hf_rim, shaker: \hf_shaker, swing: 0.08,
                                chordAmp: 0.14, rev: 0.35, dly: 0.1, energy: [0.3, 0.5, 0.8, 0.45],
                                melodyFrom: 1
                        ),
                        crystal_cave: (
                                bpm: 76, beats: 4, scale: \lydian, prog: \dreamy, chordSize: 4,
                                engine: \conv, ir: \cave,
                                pad: \hf_glass_harp, bass: \hf_bass_sub, bassPattern: \roots,
                                arp: \hf_water_drop, arpRate: 0.5, arpAmp: 0.11,
                                lead: \hf_celesta, leadAmp: 0.1, leadOctave: 1,
                                drums: \none, chordAmp: 0.13, rev: 0.6, dly: 0.25,
                                energy: [0.2, 0.45, 0.8, 0.35], melodyFrom: 1
                        ),
                        deep_ocean: (
                                bpm: 56, beats: 4, scale: \minor, prog: \bittersweet, chordSize: 4,
                                engine: \conv, ir: \underwater,
                                pad: \hf_grain_pad, bass: \hf_bass_sub, bassPattern: \roots,
                                arp: \hf_spec_shimmer, arpRate: 0.25, arpAmp: 0.09,
                                lead: \hf_formant_lead, leadAmp: 0.08, leadOctave: 0,
                                drums: \none, chordAmp: 0.13, rev: 0.6, dly: 0.15,
                                energy: [0.2, 0.4, 0.7, 0.3], melodyFrom: 1
                        ),
                        retro_horror: (
                                bpm: 62, beats: 4, scale: \hungarianMinor, prog: \tension, chordSize: 4,
                                pad: \hf_pad_cinematic, bass: \hf_bass_synth, bassPattern: \eighth,
                                arp: \hf_bell, arpRate: 0.5, arpAmp: 0.06,
                                lead: \hf_theremin, leadAmp: 0.1, leadOctave: 0,
                                drums: \halfTime, chordAmp: 0.12, rev: 0.55, dly: 0.1,
                                energy: [0.25, 0.5, 0.85, 0.4], melodyFrom: 1
                        )
                );
                // the HFBgm2 expansion (street/club, spirit, world) merges into the
                // same registry, so `bgm trap` / `bgm amapiano` / `bgm tango` just work.
                HFBgm2.initStyles.keysValuesDo { |k, v| styles.put(k, v) };
                ^styles
        }

        *styleNames { this.initStyles; ^styles.keys.asArray.sort }

        *style { |score, style, opts = nil|
                var cfg, o, duration, startTime, seed, energyOverride, sections;
                var engine, ir;
                this.initStyles;
                cfg = styles[style.asSymbol] ? styles[\cinematic];
                o = opts ? ();
                duration = o[\duration] ? score.duration;
                startTime = o[\start] ? 0;
                seed = (o[\seed] ? 42).asInteger;
                energyOverride = o[\energy];  // fixed energy for whole bed (0..1)
                // convolution reverb: style asks for it (cfg engine) or caller does
                // (opts engine). Ignored when the score already runs conv.
                engine = o[\engine] ? cfg[\engine];
                ir = o[\ir] ? cfg[\ir] ? \hall;
                if((engine == \conv) and: { score.convUsed.not }, {
                        score.useConvolution(ir ? \hall, (o[\reverb] ? cfg[\rev] ? 0.45));
                });
                sections = this.sectionPlan(startTime, duration, cfg, o);
                sections.do { |sec|
                        var so = this.sectionOpts(cfg, o, sec, seed, energyOverride);
                        so[\duration] = sec[\len];
                        this.buildSection(score, so, sec);
                };
                // arrangement intelligence: hits on the big energy jumps
                this.addTransitions(score, sections, o);
        }

        // Transition dressing between sections: rising energy gets a riser into
        // an impact; falling energy gets a downlifter — the pro editing moves.
        *addTransitions { |score, sections, o|
                var pr = HFPr((o[\seed] ? 43).asInteger + 500);
                var i = 1;
                var strength = o[\transitions] ? 0.55;  // 0 disables
                if(strength <= 0) { ^this };
                while({ i < sections.size }, {
                        var prev = sections[i - 1][\energy];
                        var next = sections[i][\energy];
                        var t = sections[i][\t0];
                        if((next - prev) > 0.18, {
                                // rise into the downbeat, land the impact ON it
                                score.instr(\hf_sfx_riser_tape, (t - 2.2).max(0),
                                        (amp: 0.3 * strength, dur: 2.2, rise: 1));
                                score.instr(\hf_sfx_impact, t - 0.04,
                                        (amp: 0.55 * strength, freq: 42, sub: 1.4, dur: 2.0));
                        });
                        if((prev - next) > 0.25, {
                                HFSfxSci.event(score, t, \downlifter,
                                        (amp: 0.3 * strength, dur: 2.2, seed: pr.next.asInteger));
                        });
                        i = i + 1;
                });
        }

        // Plan intro/build/peak/outro over the duration, always in whole bars.
        *sectionPlan { |startTime, duration, cfg, o|
                var barDur = HFMusic.barDur(cfg[\bpm] ? 90, cfg[\beats] ? 4);
                var totalBars = (duration / barDur).round(1).asInteger.max(2);
                var plan = List.new;
                var weights = o[\arc] ? [0.18, 0.27, 0.37, 0.18];
                var names = [\intro, \build, \peak, \outro];
                var energies = cfg[\energy] ? [0.2, 0.5, 0.9, 0.4];
                var t = startTime, i = 0, barsLeft = totalBars;
                var segBars;
                names.do { |nm, i|
                        var share = weights[i];
                        var bars = (totalBars * share).round(1).asInteger.max(1);
                        if(i == 3) { bars = (barsLeft).max(1) };
                        bars = bars.min(barsLeft);
                        plan.add((name: nm, t0: t, len: bars * barDur, bars: bars, energy: energies[i]));
                        t = t + (bars * barDur);
                        barsLeft = barsLeft - bars;
                        if(barsLeft < 1) { barsLeft = 1 };
                };
                ^plan.asArray
        }

        *sectionOpts { |cfg, o, sec, seed, energyOverride|
                var e = energyOverride ? sec[\energy];
                ^(
                        bpm: cfg[\bpm] ? 90,
                        beatsPerBar: cfg[\beats] ? 4,
                        root: o[\root] ? 220,
                        tuning: o[\tuning] ? cfg[\tuning],
                        scale: o[\scale] ? cfg[\scale] ? \minor,
                        seed: seed + sec[\name].hash.abs.mod(1000),
                        progression: o[\progression] ? cfg[\prog],
                        chordSize: cfg[\chordSize] ? 3,
                        pad: o[\pad] ? cfg[\pad],
                        strings: cfg[\strings],
                        chordAmp: (o[\chordAmp] ? cfg[\chordAmp] ? 0.15) * (0.6 + (e * 0.4)),
                        chordRev: cfg[\rev] ? 0.4,
                        chordDly: cfg[\dly] ? 0.1,
                        arp: cfg[\arp],
                        arpRate: cfg[\arpRate] ? 0.5,
                        arpAmp: (cfg[\arpAmp] ? 0.08) * (0.5 + (e * 0.6)),
                        arpRev: cfg[\rev] ? 0.4,
                        arpDly: cfg[\dly] ? 0.1,
                        bass: cfg[\bass],
                        bassPattern: cfg[\bassPattern] ? \roots,
                        bassAmp: (o[\bassAmp] ? 0.5) * (0.7 + (e * 0.3)),
                        lead: cfg[\lead],
                        leadAmp: (o[\leadAmp] ? cfg[\leadAmp] ? 0.12) * (0.6 + (e * 0.5)),
                        leadOctave: cfg[\leadOctave] ? 1,
                        leadRev: cfg[\rev] ? 0.35,
                        leadDly: cfg[\dly] ? 0.1,
                        drums: cfg[\drums],
                        swing: cfg[\swing] ? 0,
                        kick: cfg[\kick], snare: cfg[\snare], clap: cfg[\clap],
                        hat: cfg[\hat], hatOpen: cfg[\hatOpen], tom: cfg[\tom], ride: cfg[\ride],
                        crashStart: cfg[\crashStart] ? false,
                        density: 0.4 + (e * 0.55),
                        energy: e,
                        section: sec[\name],
                        melodyFrom: cfg[\melodyFrom] ? 1
                )
        }

        *buildSection { |score, so, sec|
                var start = sec[\t0];
                var e = so[\energy];
                var isIntro = sec[\name] == \intro;
                var drumsOn = so[\drums].notNil and: { so[\drums] != \none }
                        and: { (e > 0.45) or: { sec[\name] == \peak } } and: { isIntro.not or: { so[\drums] == \fourOnFloor } };
                var melodyOn = so[\lead].notNil and: {
                        var mf = so[\melodyFrom] ? 1;
                        (sec[\name] == \intro).not.if({
                                // build/peak/outro carry the lead once energy crosses half
                                e >= 0.5
                        }, {
                                e >= (mf * 0.6)
                        })
                };
                so[\bars] = sec[\bars];
                // swells under big sections (post-rock style lift)
                if(so[\swellInstr].notNil and: { so[\swellOn] == true } and: { e > 0.6 }) {
                        so.put(\progression, so[\progression]);  // swell follows the same changes
                        HFSeq.swell(score, start, so);
                };
                // chords carry everything from the intro
                HFSeq.chords(score, start, so);
                // bass from the build (or intro for pulse styles)
                if(so[\bass].notNil and: { e >= 0.3 }) { HFSeq.bass(score, start, so) };
                // arpeggio from the build
                if(so[\arp].notNil and: { e >= 0.45 }) { HFSeq.arp(score, start, so) };
                // drums per energy
                if(drumsOn) { HFSeq.drums(score, start, so) };
                // lead
                if(melodyOn) { HFSeq.melody(score, start, so) };
        }

        // A bed matched to story beats: sections align to (start, energy, mood) pairs.
        *show { |score, beats, opts = nil|
                var o, defaultStyle, seed, cfg0;
                this.initStyles;
                o = opts ? ();
                defaultStyle = o[\style] ? \cinematic;
                seed = (o[\seed] ? 42).asInteger;
                cfg0 = styles[defaultStyle.asSymbol] ? styles[\cinematic];
                beats.do { |b|
                        var cfg = styles[(b[\style] ? defaultStyle).asSymbol] ? cfg0;
                        var so = this.sectionOpts(cfg, o, (name: \beat, energy: b[\energy] ? 0.7), seed, nil);
                        so[\bars] = ((b[\dur] ? 15) / HFMusic.barDur(so[\bpm], so[\beatsPerBar])).round(1).asInteger.max(1);
                        so[\root] = b[\root] ? o[\root] ? 220;
                        so.putAll(b[\opts] ? ());
                        this.buildSection(score, so, (t0: b[\start] ? 0, bars: so[\bars], len: b[\dur] ? 15,
                                name: \beat, energy: b[\energy] ? 0.7));
                };
        }
}
