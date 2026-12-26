// HFBgm2 — the social-first and global music expansion. Twenty-one new scored
// styles in the genres social video is actually cut to (trap, drill, afrobeats,
// amapiano, dancehall, reggaeton, disco, gospel, K-pop) plus world traditions
// (baroque, ragtime, western, koto, guzheng, bollywood, balkan brass, klezmer,
// tango, cumbia, salsa). Same engine as HFBgm: deterministic, arranged over
// intro/build/peak/outro, every instrument from the HF banks.
//
// The new groove patterns are registered into HFMusic.drumPatterns at class
// init (HFBgm2 references HFMusic, so HFMusic initializes first).

HFBgm2 {
        classvar styles;

        *initClass {
                HFMusic.drumPatterns.putAll((
                        // modern club / street grooves
                        drill: (kick: [0, 7, 10], snare: [8], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14],
                                hatOpen: [], tom: [], ride: []),
                        afrobeat: (kick: [0, 6, 10, 12], snare: [], clap: [], hat: [], hatOpen: [],
                                tom: [], ride: [], rim: [3, 7, 11], shaker: [0, 2, 4, 6, 8, 10, 12, 14],
                                conga: [2, 6, 10, 14]),
                        amapiano: (kick: [0, 6, 8, 14], snare: [], clap: [], hat: [2, 6, 10, 14],
                                hatOpen: [], tom: [], ride: [], conga: [3, 7, 11, 15], shaker: [0, 4, 8, 12]),
                        disco: (kick: [0, 4, 8, 12], snare: [], clap: [4, 12], hat: [0, 4, 8, 12],
                                hatOpen: [2, 6, 10, 14], tom: [], ride: []),
                        kpop: (kick: [0, 8, 10], snare: [4, 12], clap: [4, 12],
                                hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [14], tom: [9], ride: []),
                        // world grooves
                        bhangra: (kick: [0, 3, 8, 11], snare: [4, 12], clap: [], hat: [], hatOpen: [],
                                tom: [6, 14], ride: [], shaker: [0, 2, 4, 6, 8, 10, 12, 14]),
                        balkan: (kick: [0, 3, 6, 8, 11, 14], snare: [4, 12], clap: [], hat: [],
                                hatOpen: [], tom: [], ride: [], tamb: [0, 2, 4, 6, 8, 10, 12, 14]),
                        cumbia: (kick: [0, 8], snare: [], clap: [], hat: [], hatOpen: [], tom: [],
                                ride: [], guira: [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15],
                                conga: [4, 12], rim: [4, 12]),
                        salsa: (kick: [0, 6, 8, 14], snare: [], clap: [], hat: [], hatOpen: [],
                                tom: [], ride: [], rim: [0, 3, 6, 10, 12], conga: [2, 7, 11, 15],
                                shaker: [0, 2, 4, 6, 8, 10, 12, 14]),
                        gospel: (kick: [0, 8], snare: [4, 12], clap: [],
                                hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [], tom: [], ride: [],
                                tamb: [4, 12])
                ));
        }

        *initStyles {
                styles.notNil.if { ^styles };
                styles = (
                        // ——— street / club (the sound of social video) ———
                        trap: (
                                bpm: 140, beats: 4, scale: \minor, prog: \tension, chordSize: 3,
                                pad: \hf_pad_shimmer, bass: \hf_bass_808, bassPattern: \roots,
                                arp: \hf_bell, arpRate: 0.25, arpAmp: 0.06,
                                lead: \hf_lead_fm, leadAmp: 0.1, leadOctave: 0,
                                drums: \trap, kick: \hf_kick_trap, snare: \hf_snare_808,
                                clap: \hf_clap, hat: \hf_hat_closed, hatOpen: \hf_hat_open,
                                chordAmp: 0.09, rev: 0.35, dly: 0.18,
                                energy: [0.3, 0.55, 1.0, 0.5], melodyFrom: 2
                        ),
                        drill: (
                                bpm: 142, beats: 4, scale: \harmonicMinor, prog: \tension, chordSize: 3,
                                pad: \hf_pad_cinematic, bass: \hf_bass_808, bassPattern: \roots,
                                arp: \hf_grain_stutter, arpRate: 0.5, arpAmp: 0.05,
                                lead: \hf_lead_fm, leadAmp: 0.09, leadOctave: 0,
                                drums: \drill, kick: \hf_kick_trap, snare: \hf_clap,
                                hat: \hf_hat_closed, chordAmp: 0.09, rev: 0.4, dly: 0.15,
                                energy: [0.35, 0.6, 1.0, 0.55], melodyFrom: 2
                        ),
                        afrobeats: (
                                bpm: 104, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_epiano, bass: \hf_bass_pluck, bassPattern: \eighth,
                                arp: \hf_marimba, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 0,
                                drums: \afrobeat, kick: \hf_kick_punch, rim: \hf_rim,
                                shaker: \hf_shaker, conga: \hf_conga,
                                chordAmp: 0.13, rev: 0.4, dly: 0.12,
                                energy: [0.35, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        amapiano: (
                                bpm: 112, beats: 4, scale: \minor, prog: \dreamy, chordSize: 4,
                                pad: \hf_organ, bass: \hf_log_drum, bassPattern: \eighth,
                                arp: \hf_epiano, arpRate: 0.5, arpAmp: 0.08,
                                lead: \hf_lead_fm, leadAmp: 0.09, leadOctave: 1,
                                drums: \amapiano, kick: \hf_kick, hat: \hf_hat_closed,
                                conga: \hf_conga, shaker: \hf_shaker,
                                chordAmp: 0.12, rev: 0.45, dly: 0.22,
                                energy: [0.3, 0.55, 0.95, 0.5], melodyFrom: 1
                        ),
                        dancehall: (
                                bpm: 102, beats: 4, scale: \minor, prog: \lofi, chordSize: 3,
                                pad: \hf_epiano, bass: \hf_bass_synth, bassPattern: \roots,
                                arp: \hf_pluck, arpRate: 0.5, arpAmp: 0.08,
                                lead: \hf_lead_fm, leadAmp: 0.11, leadOctave: 0,
                                drums: \dembow, kick: \hf_kick_808, snare: \hf_snare_808,
                                hat: \hf_hat_closed, shaker: \hf_shaker,
                                chordAmp: 0.12, rev: 0.35, dly: 0.2,
                                energy: [0.35, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        reggaeton: (
                                bpm: 96, beats: 4, scale: \minor, prog: \lofi, chordSize: 3,
                                pad: \hf_epiano, bass: \hf_bass_synth, bassPattern: \eighth,
                                arp: \hf_marimba, arpRate: 1, arpAmp: 0.08,
                                lead: \hf_lead_fm, leadAmp: 0.11, leadOctave: 0,
                                drums: \dembow, kick: \hf_kick_808, snare: \hf_snare_808,
                                clap: \hf_clap, hat: \hf_hat_closed,
                                chordAmp: 0.11, rev: 0.35, dly: 0.15,
                                energy: [0.4, 0.65, 1.0, 0.55], melodyFrom: 1
                        ),
                        moombahton: (
                                bpm: 108, beats: 4, scale: \minor, prog: \synthwave, chordSize: 3,
                                pad: \hf_pad_warm, bass: \hf_dub_bass, bassPattern: \roots,
                                arp: \hf_pluck, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_lead_supersaw, leadAmp: 0.11, leadOctave: 0,
                                drums: \dembow, kick: \hf_kick_punch, snare: \hf_snare_808,
                                clap: \hf_clap, hat: \hf_hat_closed,
                                chordAmp: 0.12, rev: 0.4, dly: 0.18,
                                energy: [0.35, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        disco_funk: (
                                bpm: 118, beats: 4, scale: \dorian, prog: \journey, chordSize: 3,
                                pad: \hf_epiano, strings: \hf_strings, bass: \hf_bass_pluck,
                                bassPattern: \eighth, arp: \hf_vibraphone, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_lead_saw, leadAmp: 0.12, leadOctave: 0,
                                drums: \disco, kick: \hf_kick_punch, clap: \hf_clap,
                                hat: \hf_hat_closed, hatOpen: \hf_hat_open,
                                chordAmp: 0.14, rev: 0.35, dly: 0.2, swing: 0.06,
                                energy: [0.35, 0.6, 1.0, 0.55], melodyFrom: 1
                        ),
                        kpop: (
                                bpm: 124, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_pad_warm, strings: \hf_strings, bass: \hf_bass_synth,
                                bassPattern: \eighth, arp: \hf_pluck, arpRate: 1, arpAmp: 0.09,
                                lead: \hf_lead_supersaw, leadAmp: 0.12, leadOctave: 0,
                                drums: \kpop, kick: \hf_kick_punch, snare: \hf_snare,
                                clap: \hf_clap, hat: \hf_hat_closed, tom: \hf_tom,
                                chordAmp: 0.13, rev: 0.35, dly: 0.15,
                                energy: [0.4, 0.65, 1.0, 0.55], melodyFrom: 1
                        ),
                        // ——— spirit / vintage ———
                        gospel: (
                                bpm: 76, beats: 4, scale: \major, prog: \hymn, chordSize: 4,
                                pad: \hf_organ, strings: \hf_choir, bass: \hf_bass_sub,
                                bassPattern: \roots, arp: \hf_harp, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_voice_oo, leadAmp: 0.09, leadOctave: 0,
                                drums: \gospel, kick: \hf_kick, snare: \hf_snare_rock,
                                tamb: \hf_tambourine, crashStart: true,
                                chordAmp: 0.18, rev: 0.5, energy: [0.25, 0.55, 1.0, 0.6], melodyFrom: 1
                        ),
                        baroque: (
                                bpm: 108, beats: 4, scale: \major, prog: \hymn, chordSize: 4,
                                tuning: \meantone,
                                pad: \hf_pluck, strings: \hf_strings, bass: \hf_bass_pluck,
                                bassPattern: \walk, arp: \hf_pluck, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 1,
                                drums: \none, chordAmp: 0.13, rev: 0.5,
                                energy: [0.3, 0.55, 0.95, 0.45], melodyFrom: 1
                        ),
                        ragtime: (
                                bpm: 132, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_piano, bass: \hf_bass_pluck, bassPattern: \walk,
                                arp: \hf_piano, arpRate: 0.5, arpAmp: 0.1,
                                lead: \hf_piano, leadAmp: 0.13, leadOctave: 1,
                                drums: \backbeat, snare: \hf_sidestick, hat: \hf_hat_closed,
                                ride: \hf_ride, swing: 0.18, chordAmp: 0.12, rev: 0.3,
                                energy: [0.4, 0.65, 1.0, 0.5], melodyFrom: 1
                        ),
                        western: (
                                bpm: 84, beats: 4, scale: \dorian, prog: \journey, chordSize: 3,
                                pad: \hf_ks_string, strings: \hf_bowed_sw, bass: \hf_bass_pluck,
                                bassPattern: \half, arp: \hf_ks_string, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_flute, leadAmp: 0.13, leadOctave: 1,
                                drums: \none, chordAmp: 0.14, rev: 0.55,
                                energy: [0.2, 0.45, 0.85, 0.4], melodyFrom: 1
                        ),
                        // ——— world traditions ———
                        koto_japan: (
                                bpm: 88, beats: 4, scale: \pentMinor, prog: \dreamy, chordSize: 3,
                                tuning: \slendro,
                                pad: \hf_pluck, bass: \hf_bass_pluck, bassPattern: \roots,
                                arp: \hf_pluck, arpRate: 0.5, arpAmp: 0.1,
                                lead: \hf_pluck, leadAmp: 0.12, leadOctave: 1,
                                drums: \handDrums, kick: \hf_taiko, snare: \hf_woodblock,
                                clap: \hf_djembe, hat: \hf_cabasa, ride: \hf_temple_block,
                                chordAmp: 0.12, rev: 0.55, energy: [0.25, 0.5, 0.9, 0.4], melodyFrom: 1
                        ),
                        guzheng_china: (
                                bpm: 76, beats: 4, scale: \pentMajor, prog: \dreamy, chordSize: 3,
                                pad: \hf_pad_warm, bass: \hf_bass_pluck, bassPattern: \roots,
                                arp: \hf_harp, arpRate: 0.5, arpAmp: 0.13,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 0,
                                drums: \none, chordAmp: 0.14, rev: 0.55, dly: 0.2,
                                energy: [0.35, 0.55, 0.85, 0.4], melodyFrom: 1
                        ),
                        bollywood: (
                                bpm: 104, beats: 4, scale: \harmonicMinor, prog: \bittersweet,
                                chordSize: 4, pad: \hf_strings, bass: \hf_bass_pluck,
                                bassPattern: \eighth, arp: \hf_sitar, arpRate: 1, arpAmp: 0.1,
                                lead: \hf_sitar, leadAmp: 0.12, leadOctave: 0,
                                drums: \bhangra, kick: \hf_dhol, snare: \hf_dhol,
                                clap: \hf_tabla, tom: \hf_tabla, shaker: \hf_shaker,
                                chordAmp: 0.14, rev: 0.45, energy: [0.3, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        balkan_brass: (
                                bpm: 148, beats: 4, scale: \hungarianMinor, prog: \tension,
                                chordSize: 3, pad: \hf_brass, strings: \hf_brass,
                                bass: \hf_bass_sub, bassPattern: \eighth,
                                arp: \hf_brass, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_brass, leadAmp: 0.15, leadOctave: 0,
                                drums: \balkan, kick: \hf_taiko, snare: \hf_snare_rock,
                                tamb: \hf_tambourine, chordAmp: 0.13, rev: 0.4,
                                energy: [0.4, 0.65, 1.0, 0.55], melodyFrom: 1
                        ),
                        klezmer: (
                                bpm: 100, beats: 4, scale: \harmonicMinor, prog: \bittersweet,
                                chordSize: 3, pad: \hf_organ, strings: \hf_strings,
                                bass: \hf_bass_pluck, bassPattern: \walk,
                                arp: \hf_organ, arpRate: 0.5, arpAmp: 0.07,
                                lead: \hf_flute, leadAmp: 0.14, leadOctave: 0,
                                drums: \balkan, kick: \hf_taiko, snare: \hf_snare_rock,
                                tamb: \hf_tambourine, chordAmp: 0.12, rev: 0.4,
                                energy: [0.3, 0.55, 1.0, 0.5], melodyFrom: 1
                        ),
                        tango: (
                                bpm: 116, beats: 4, scale: \minor, prog: \bittersweet, chordSize: 4,
                                pad: \hf_piano, bass: \hf_bass_pluck, bassPattern: \walk,
                                arp: \hf_strings, arpRate: 0.5, arpAmp: 0.08,
                                lead: \hf_formant_lead, leadAmp: 0.13, leadOctave: 0,
                                drums: \none, chordAmp: 0.13, rev: 0.45,
                                energy: [0.25, 0.5, 0.95, 0.45], melodyFrom: 1
                        ),
                        cumbia: (
                                bpm: 96, beats: 4, scale: \major, prog: \hopeful, chordSize: 3,
                                pad: \hf_organ, bass: \hf_bass_pluck, bassPattern: \eighth,
                                arp: \hf_epiano, arpRate: 0.5, arpAmp: 0.09,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 0,
                                drums: \cumbia, kick: \hf_surdo, guira: \hf_guira,
                                conga: \hf_conga, rim: \hf_rim,
                                chordAmp: 0.13, rev: 0.35, energy: [0.35, 0.6, 1.0, 0.5], melodyFrom: 1
                        ),
                        salsa: (
                                bpm: 176, beats: 4, scale: \dorian, prog: \jazz, chordSize: 4,
                                pad: \hf_epiano, bass: \hf_bass_pluck, bassPattern: \walk,
                                arp: \hf_epiano, arpRate: 0.5, arpAmp: 0.1,
                                lead: \hf_flute, leadAmp: 0.12, leadOctave: 0,
                                drums: \salsa, kick: \hf_surdo, rim: \hf_rim,
                                conga: \hf_conga, shaker: \hf_shaker,
                                chordAmp: 0.12, rev: 0.35, energy: [0.4, 0.6, 1.0, 0.55], melodyFrom: 1
                        )
                );
                ^styles
        }
}
