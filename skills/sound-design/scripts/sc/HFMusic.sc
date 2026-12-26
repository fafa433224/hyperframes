// HFMusic — music theory and the deterministic sequencer that turns chords, motifs and
// grooves into scheduled voices on an HFScore. Everything runs on a seeded HFPr, so a
// seed plus parameters reproduces the exact same render.

HFMusic {
        // semitone layouts, 0-based scale degrees (initialized in initClass: classvar
        // initializers must be simple literals)
        classvar <>scales;
        classvar <>progressions;
        classvar <>drumPatterns;

        *initClass {
                scales = (
                        minor: [0, 2, 3, 5, 7, 8, 10],
                        major: [0, 2, 4, 5, 7, 9, 11],
                        dorian: [0, 2, 3, 5, 7, 9, 10],
                        phrygian: [0, 1, 3, 5, 7, 8, 10],
                        lydian: [0, 2, 4, 6, 7, 9, 11],
                        mixolydian: [0, 2, 4, 5, 7, 9, 10],
                        harmonicMinor: [0, 2, 3, 5, 7, 8, 11],
                        hungarianMinor: [0, 2, 3, 6, 7, 8, 11],
                        pentMinor: [0, 3, 5, 7, 10],
                        pentMajor: [0, 2, 4, 7, 9],
                        blues: [0, 3, 5, 6, 7, 10]
                );
                progressions = (
                        epic: [[0, 2], [5, 2], [2, 2], [6, 2]],
                        hopeful: [[0, 2], [4, 2], [5, 2], [3, 2]],
                        journey: [[0, 2], [6, 2], [5, 2], [4, 2]],
                        lofi: [[0, 2], [3, 2], [5, 2], [4, 2]],
                        jazz: [[1, 2], [4, 2], [0, 2], [5, 2]],
                        tension: [[0, 2], [0, 2], [3, 2], [4, 2]],
                        dreamy: [[0, 2], [2, 2], [5, 2], [3, 2]],
                        synthwave: [[0, 2], [5, 2], [3, 2], [6, 2]],
                        bittersweet: [[5, 2], [3, 2], [0, 2], [4, 2]],
                        hymn: [[0, 2], [3, 2], [4, 2], [0, 2]]
                );
                drumPatterns = (
                        fourOnFloor: (kick: [0, 4, 8, 12], snare: [], clap: [4, 12], hat: [2, 6, 10, 14], hatOpen: [], tom: [], ride: []),
                        backbeat: (kick: [0, 10], snare: [4, 12], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [6, 14], tom: [], ride: []),
                        boomBap: (kick: [0, 7, 10], snare: [4, 12], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [], tom: [], ride: []),
                        trap: (kick: [0, 6, 10], snare: [], clap: [8], hat: [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15], hatOpen: [], tom: [], ride: []),
                        rock: (kick: [0, 8], snare: [4, 12], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [], tom: [9], ride: []),
                        halfTime: (kick: [0], snare: [8], clap: [], hat: [0, 4, 8, 12], hatOpen: [14], tom: [], ride: []),
                        dnb: (kick: [0, 10], snare: [4, 12], clap: [], hat: [2, 6, 10, 14], hatOpen: [], tom: [], ride: [0, 4, 8, 12]),
                        // ——— new patterns ———
                        bossa: (kick: [0, 6, 8, 14], snare: [], clap: [], hat: [], hatOpen: [], tom: [], ride: [0, 3, 4, 7, 8, 11, 12, 15], rim: [3, 11], shaker: [0, 2, 4, 6, 8, 10, 12, 14]),
                        sonClave: (kick: [0, 3, 6, 10, 12], snare: [], clap: [], hat: [], hatOpen: [], tom: [], ride: [], rim: [0, 3, 6, 10, 12], conga: [7, 15]),
                        dembow: (kick: [0, 4, 8, 12], snare: [3, 6, 11, 14], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [], tom: [], ride: []),
                        breakbeat: (kick: [0, 10], snare: [4, 7, 12], clap: [], hat: [2, 6, 10, 14], hatOpen: [6], tom: [7, 15], ride: []),
                        liquidDnb: (kick: [0, 10], snare: [4, 12], clap: [], hat: [2, 6, 8, 10, 14], hatOpen: [], tom: [], ride: [0, 8]),
                        secondLine: (kick: [0, 6, 8, 14], snare: [4, 9, 12], clap: [], hat: [], hatOpen: [], tom: [], ride: [2, 6, 10, 14], tamb: [4, 12]),
                        shuffleGarage: (kick: [0, 7, 10], snare: [4, 12], clap: [], hat: [0, 2, 4, 6, 8, 10, 12, 14], hatOpen: [14], tom: [], ride: []),
                        waltzBeat: (kick: [0], snare: [4, 8], clap: [], hat: [], hatOpen: [], tom: [], ride: [2, 6, 10], shaker: [0, 4, 8]),
                        handDrums: (kick: [], snare: [], clap: [], hat: [], hatOpen: [], tom: [], ride: [], djembe: [0, 4, 8, 12], conga: [2, 6, 10, 14], shaker: [0, 2, 4, 6, 8, 10, 12, 14]),
                        none: (kick: [], snare: [], clap: [], hat: [], hatOpen: [], tom: [], ride: [])
                );
        }

        *semis { |scaleName|
                ^scales[scaleName] ? scales[\minor]
        }

        // frequency of a scale degree (degree may wrap octaves; 0 = root);
        // when `tuning` is set the degree maps onto that tuning's steps instead
        *degreeToFreq { |rootFreq, scaleName, degree, tuning = nil|
                var s = this.semis(scaleName);
                var n = s.size;
                var oct = floor(degree / n);
                var idx = degree.mod(n);
                if(tuning.notNil) { ^HFTuning.mapped(rootFreq, scaleName, tuning, degree) };
                ^(rootFreq * (2 ** (s[idx] / 12)) * (2 ** oct))
        }

        // chord tones as frequencies: stacked scale thirds from a degree
        *chordFreqs { |rootFreq, scaleName, degree, size = 3, tuning = nil|
                var out = List.new;
                size.do { |i| out.add(this.degreeToFreq(rootFreq, scaleName, degree + (i * 2), tuning)) };
                ^out.asArray
        }

        // ---- small helpers ---------------------------------------------------------
        *beatDur { |bpm| ^(60 / bpm) }
        *barDur { |bpm, beatsPerBar = 4| ^beatsPerBar * this.beatDur(bpm) }

        // humanize helper: jitter in seconds and dB, seeded
        *humanize { |pr, time, jitter = 0.008|
                ^(time + pr.gauss(0, jitter).max(-0.03).min(0.03))
        }
}

HFSeq {
        // The deterministic sequencer. Each method writes voices into a score between
        // startTime and startTime + bars * barDur, following the style opts:
        //   bpm, beatsPerBar, bars, root (freq), scale, swing (0..0.5), seed,
        //   progression (name or list), density (0..1), instruments: (pad, lead, bass, arp...)

        *chords { |score, startTime = 0, opts|
                var pr = HFPr((opts[\seed] ? 1).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var root = opts[\root] ? 220, scale = opts[\scale] ? \minor;
                var tuning = opts[\tuning];
                var prog = this.resolveProgression(opts);
                var padInstr = opts[\pad] ? \hf_pad_warm;
                var strInstr = opts[\strings];
                var chordAmp = opts[\chordAmp] ? 0.2;
                var t = startTime;
                var chordSize = opts[\chordSize] ? 3;
                prog.do { |pc|
                        var deg = pc[0], bars = pc[1];
                        var freqs = HFMusic.chordFreqs(root, scale, deg, chordSize, tuning);
                        var dur = bars * HFMusic.barDur(bpm, beats);
                        var spread = (opts[\chordSpread] ? 0.0);
                        freqs.do { |f, i|
                                score.instr(padInstr, t + (i * 0.012) + (pr.next * spread),
                                        (freq: f, amp: chordAmp * pr.range(0.85, 1), dur: dur,
                                                pan: (i / freqs.size - 0.5) * (opts[\chordWidth] ? 0.6),
                                                rev: opts[\chordRev] ? 0.35, dly: opts[\chordDly] ? 0));
                        };
                        if(strInstr.notNil and: { (opts[\energy] ? 1) > 0.4 }) {
                                freqs.do { |f, i|
                                        score.instr(strInstr, t + (i * 0.02),
                                                (freq: f, amp: chordAmp * 0.6, dur: dur,
                                                        pan: (i / freqs.size - 0.5) * 0.4, rev: 0.4, bright: opts[\bright] ? 0.5));
                                };
                        };
                        t = t + dur;
                };
                ^t
        }

        *arp { |score, startTime = 0, opts|
                var pr = HFPr((opts[\seed] ? 2).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var root = opts[\root] ? 220, scale = opts[\scale] ? \minor;
                var tuning = opts[\tuning];
                var prog = this.resolveProgression(opts);
                var instr = opts[\arp] ? \hf_pluck;
                var rate = opts[\arpRate] ? 0.5;  // notes per beat
                var amp = opts[\arpAmp] ? 0.14;
                var dir = opts[\arpDir] ? \up;
                var t = startTime, chordIdx = 0;
                prog.do { |pc|
                        var deg = pc[0], bars = pc[1];
                        var freqs = HFMusic.chordFreqs(root, scale, deg, (opts[\chordSize] ? 3) + 1, tuning);
                        var noteDur = HFMusic.beatDur(bpm) / rate;
                        var n = (bars * beats / rate).asInteger;
                        var octaves = opts[\arpOctaves] ? 2;
                        var pool = List.new;
                        octaves.do { |o| freqs.do { |f| pool.add(f * (2 ** o)) } };
                        if(dir == \down) { pool = pool.reverse };
                        n.do { |i|
                                if((opts[\density] ? 1) >= pr.next) {
                                        var f = pool[i.mod(pool.size)];
                                        score.instr(instr, HFMusic.humanize(pr, t + (i * noteDur)),
                                                (freq: f, amp: amp * pr.range(0.75, 1.05), dur: noteDur * pr.range(0.8, 1.3),
                                                        pan: pr.range(-0.4, 0.4), rev: opts[\arpRev] ? 0.3,
                                                        dly: (opts[\arpDly] ? 0.2) * pr.coin(0.3).binaryValue));
                                };
                        };
                        t = t + (bars * HFMusic.barDur(bpm, beats));
                        chordIdx = chordIdx + 1;
                };
                ^t
        }

        *bass { |score, startTime = 0, opts|
                var pr = HFPr((opts[\seed] ? 3).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var root = opts[\root] ? 220, scale = opts[\scale] ? \minor;
                var tuning = opts[\tuning];
                var prog = this.resolveProgression(opts);
                var instr = opts[\bass] ? \hf_bass_synth;
                var amp = opts[\bassAmp] ? 0.5;
                var pattern = opts[\bassPattern] ? \roots;  // \roots | \eighth | \walk
                var t = startTime;
                prog.do { |pc|
                        var deg = pc[0], bars = pc[1];
                        var f = HFMusic.degreeToFreq(root * 0.25, scale, deg, tuning);
                        var beatDur = HFMusic.beatDur(bpm);
                        var total = bars * beats;
                        switch(pattern,
                                \roots, {
                                        score.instr(instr, t, (freq: f, amp: amp, dur: total * beatDur * 0.95, rev: 0.05));
                                },
                                \half, {
                                        (total / 2).asInteger.do { |i|
                                                score.instr(instr, HFMusic.humanize(pr, t + (i * 2 * beatDur)),
                                                        (freq: f, amp: amp * pr.range(0.9, 1), dur: beatDur * 1.8, rev: 0.05));
                                        };
                                },
                                \eighth, {
                                        total.do { |i|
                                                if(pr.coin(0.85)) {
                                                        score.instr(instr, HFMusic.humanize(pr, t + (i * beatDur)),
                                                                (freq: f * pr.pick([1, 1, 1, 2, 0.5]), amp: amp * pr.range(0.7, 1),
                                                                        dur: beatDur * 0.9, rev: 0.05));
                                                };
                                        };
                                },
                                \walk, {
                                        total.do { |i|
                                                var deg2 = deg + pr.pick([0, 0, 2, 4, -3, 5]);
                                                var f2 = HFMusic.degreeToFreq(root * 0.25, scale, deg2, tuning);
                                                score.instr(instr, HFMusic.humanize(pr, t + (i * beatDur)),
                                                        (freq: f2, amp: amp * pr.range(0.75, 1), dur: beatDur * 0.9, rev: 0.05));
                                        };
                                }
                        );
                        t = t + (bars * HFMusic.barDur(bpm, beats));
                };
                ^t
        }

        *melody { |score, startTime = 0, opts|
                // motif generation: a 2-bar motif, then repeat with variation; phrase ends
                // resolve toward chord tones; rests and syncopation from a seeded PRNG.
                var pr = HFPr((opts[\seed] ? 4).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var root = opts[\root] ? 440, scale = opts[\scale] ? \minor;
                var tuning = opts[\tuning];
                var prog = this.resolveProgression(opts);
                var instr = opts[\lead] ? \hf_lead_saw;
                var amp = opts[\leadAmp] ? 0.16;
                var octave = opts[\leadOctave] ? 1;
                var contour = opts[\contour] ? [\up, \arch, \wave, \rise];
                var shape = pr.pick(contour.asArray);
                var t = startTime;
                var motif = this.makeMotif(pr, shape, beats * 2);
                var phraseCount = 0;
                prog.do { |pc|
                        var deg = pc[0], bars = pc[1];
                        var chordRootDeg = deg;
                        var barsLeft = bars;
                        while({ barsLeft > 0 }, {
                                var takeMotif = if(phraseCount.even or: { pr.coin(0.7) }, { motif }, { this.varyMotif(pr, motif) });
                                var mi = 0, pos = 0;
                                if((opts[\density] ? 1) > (pr.next * 0.75)) {
                                        while({ (mi < takeMotif.size) and: { pos < (beats * 2) } }, {
                                                var m = takeMotif[mi];
                                                if(m[\deg].notNil and: { m[\rest].not }) {
                                                        var f = HFMusic.degreeToFreq(root, scale, chordRootDeg + m[\deg] + (7 * octave), tuning);
                                                        score.instr(instr, HFMusic.humanize(pr, t + pos, 0.01),
                                                                (freq: f, amp: amp * m[\acc] * pr.range(0.85, 1.05),
                                                                        dur: m[\len] * HFMusic.beatDur(bpm) * pr.range(0.85, 1.05),
                                                                        pan: pr.range(-0.25, 0.25), rev: opts[\leadRev] ? 0.25,
                                                                        dly: (opts[\leadDly] ? 0.15)));
                                                };
                                                pos = pos + m[\len];
                                                mi = mi + 1;
                                        });
                                };
                                t = t + (beats * 2 * HFMusic.beatDur(bpm));
                                barsLeft = barsLeft - 2;
                                phraseCount = phraseCount + 1;
                        });
                };
                ^t
        }

        *makeMotif { |pr, shape, totalBeats|
                // returns [(deg: int or nil(rest), len, acc), ...] with lens summing to totalBeats
                var rhythms = [
                        [1, 1, 1, 1], [1, 0.5, 0.5, 1, 1], [1.5, 0.5, 1, 1], [2, 1, 1],
                        [0.5, 0.5, 1, 0.5, 0.5, 1], [1, 1, 2], [2, 2], [0.5, 0.5, 0.5, 0.5, 1, 1]
                ];
                var rhythm = pr.pick(rhythms);
                var out = List.new, pos = 0, ri = 0, lastDeg = 0;
                while({ pos < totalBeats }, {
                        var len = rhythm[ri.mod(rhythm.size)];
                        var rest = pr.coin(0.14);
                        var step;
                        switch(shape,
                                \up, { step = pr.pick([1, 2, 1, 2, -1]) },
                                \arch, { step = pr.pick([1, 1, 2, -1, -1, -2]) },
                                \wave, { step = pr.pick([1, -1, 2, 1, -2, -1]) },
                                \rise, { step = pr.pick([1, 2, 1, 0, 2]) }
                        );
                        lastDeg = (lastDeg + step).fold(-7, 12);
                        out.add((deg: if(rest) { nil } { lastDeg }, len: len,
                                acc: if(pos.mod(4) == 0) { 1 } { pr.range(0.6, 0.9) }, rest: rest));
                        pos = pos + len;
                        ri = ri + 1;
                });
                ^out.asArray
        }

        *varyMotif { |pr, motif|
                ^motif.collect { |m|
                        var m2 = m.copy;
                        if(pr.coin(0.3) and: { m[\deg].notNil }) { m2[\deg] = m[\deg] + pr.pick([1, -1, 2]) };
                        if(pr.coin(0.15)) { m2[\rest] = m[\rest].not };
                        m2
                }
        }

        *drums { |score, startTime = 0, opts|
                var pr = HFPr((opts[\seed] ? 5).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var patternName = opts[\drums] ? \none;
                var energy = opts[\energy] ? 0.8;
                var bars = opts[\bars] ? 4;
                var swing = opts[\swing] ? 0;
                var p = HFMusic.drumPatterns[patternName] ? HFMusic.drumPatterns[\none];
                var stepDur = HFMusic.beatDur(bpm) / 4;
                var kit = (
                        kick: opts[\kick] ? \hf_kick,
                        snare: opts[\snare] ? \hf_snare,
                        clap: opts[\clap] ? \hf_clap,
                        hat: opts[\hat] ? \hf_hat_closed,
                        hatOpen: opts[\hatOpen] ? \hf_hat_open,
                        tom: opts[\tom] ? \hf_tom,
                        ride: opts[\ride] ? \hf_ride,
                        crash: opts[\crash] ? \hf_crash,
                        rim: opts[\rim] ? \hf_rim,
                        shaker: opts[\shaker] ? \hf_shaker,
                        conga: opts[\conga] ? \hf_conga,
                        bongo: opts[\bongo] ? \hf_bongo,
                        djembe: opts[\djembe] ? \hf_djembe,
                        woodblock: opts[\woodblock] ? \hf_woodblock,
                        tamb: opts[\tamb] ? \hf_tambourine,
                        cabasa: opts[\cabasa] ? \hf_cabasa,
                        agogo: opts[\agogo] ? \hf_agogo,
                        guira: opts[\guira] ? \hf_shaker
                );
                var t = startTime;
                var hitsOf = { |key| p[key] ? [] };   // patterns may omit optional slots
                // velocity curve: downbeats strongest, eighths lighter, seeded touch
                var velOf = { |step, base = 1.0, floor_ = 0.6|
                        var accent = if(step.mod(4) == 0) { 1.0 } { 0.84 };
                        base * accent * pr.range(floor_, 1.0)
                };
                if(patternName == \none) { ^t };
                bars.do { |bar|
                        16.do { |step|
                                var time = t + (step * stepDur);
                                var vel;
                                if((swing > 0) and: { step.mod(2) == 1 }) {
                                        time = time + (swing * stepDur * 0.5)
                                };
                                vel = velOf.value(step, 1.0, 0.62);
                                if(hitsOf.(\kick).includes(step) and: { pr.next < (0.55 + (energy * 0.45)) }) {
                                        score.instr(kit[\kick], time, (amp: pr.range(0.7, 1) * vel
                                                * (if(step == 0) { 1 } { 0.85 })));
                                };
                                if(hitsOf.(\snare).includes(step) and: { pr.next < (0.5 + (energy * 0.5)) }) {
                                        score.instr(kit[\snare], time, (amp: pr.range(0.6, 0.9) * vel));
                                };
                                // ghost snares: quiet off-hit just before a snare, when energetic
                                if(hitsOf.(\snare).includes(step).not and: { hitsOf.(\snare).includes(step + 1) }
                                        and: { pr.coin(energy * 0.35) }) {
                                        score.instr(kit[\snare], time + (stepDur * 0.5),
                                                (amp: pr.range(0.12, 0.22)));
                                };
                                if(hitsOf.(\clap).includes(step) and: { pr.next < (0.5 + (energy * 0.5)) }) {
                                        score.instr(kit[\clap], time, (amp: pr.range(0.5, 0.8) * vel));
                                };
                                if(hitsOf.(\hat).includes(step) and: { pr.next < (0.3 + (energy * 0.65)) }) {
                                        score.instr(kit[\hat], time,
                                                (amp: pr.range(0.25, 0.5) * vel * (if(step.mod(4) == 0) { 1.15 } { 1 }),
                                                        pan: pr.range(-0.15, 0.15)));
                                };
                                if(hitsOf.(\hatOpen).includes(step) and: { pr.next < energy }) {
                                        score.instr(kit[\hatOpen], time, (amp: pr.range(0.25, 0.4) * vel));
                                };
                                if(hitsOf.(\tom).includes(step)) {
                                        score.instr(kit[\tom], time, (amp: pr.range(0.4, 0.6) * vel, freq: pr.pick([110, 147, 98])));
                                };
                                if(hitsOf.(\ride).includes(step) and: { pr.next < (0.3 + (energy * 0.5)) }) {
                                        score.instr(kit[\ride], time, (amp: pr.range(0.18, 0.3) * vel,
                                                pan: pr.range(0.05, 0.3)));
                                };
                                if(hitsOf.(\rim).includes(step)) {
                                        score.instr(kit[\rim], time, (amp: pr.range(0.3, 0.45) * vel,
                                                pan: pr.range(-0.3, 0.1)));
                                };
                                if(hitsOf.(\shaker).includes(step) and: { pr.next < (0.4 + (energy * 0.6)) }) {
                                        score.instr(kit[\shaker], time, (amp: pr.range(0.2, 0.4) * vel,
                                                pan: pr.range(-0.2, 0.2)));
                                };
                                if(hitsOf.(\conga).includes(step)) {
                                        score.instr(kit[\conga], time, (amp: pr.range(0.3, 0.5) * vel,
                                                freq: pr.pick([150, 190, 230]), pan: pr.range(0.1, 0.4)));
                                };
                                if(hitsOf.(\bongo).includes(step)) {
                                        score.instr(kit[\bongo], time, (amp: pr.range(0.3, 0.45) * vel,
                                                freq: pr.pick([300, 380]), pan: pr.range(-0.4, 0.0)));
                                };
                                if(hitsOf.(\djembe).includes(step)) {
                                        score.instr(kit[\djembe], time, (amp: pr.range(0.4, 0.6) * vel));
                                };
                                if(hitsOf.(\woodblock).includes(step)) {
                                        score.instr(kit[\woodblock], time, (amp: pr.range(0.3, 0.45) * vel));
                                };
                                if(hitsOf.(\tamb).includes(step)) {
                                        score.instr(kit[\tamb], time, (amp: pr.range(0.25, 0.4) * vel,
                                                pan: pr.range(-0.3, 0.3)));
                                };
                                if(hitsOf.(\cabasa).includes(step) and: { pr.next < (0.3 + (energy * 0.6)) }) {
                                        score.instr(kit[\cabasa], time, (amp: pr.range(0.2, 0.35) * vel));
                                };
                                if(hitsOf.(\agogo).includes(step)) {
                                        score.instr(kit[\agogo], time, (amp: pr.range(0.25, 0.4) * vel));
                                };
                                if(hitsOf.(\guira).includes(step) and: { pr.next < (0.35 + (energy * 0.65)) }) {
                                        score.instr(kit[\guira], time, (amp: pr.range(0.18, 0.32) * vel,
                                                pan: pr.range(0.15, 0.35)));
                                };
                        };
                        // fill at the end of every 4th bar when energetic
                        if((bar.mod(4) == 3) and: { pr.next < (energy * 0.8) }) {
                                3.do { |i|
                                        score.instr(kit[\tom], t + (13 + i) * stepDur,
                                                (amp: 0.5 + (i * 0.08), freq: [160, 120, 90][i]));
                                };
                                if(energy > 0.7) {
                                        score.instr(\hf_snare_roll, t + (12 * stepDur),
                                                (amp: 0.35 + (energy * 0.2), dur: stepDur * 3));
                                };
                        };
                        t = t + (beats * HFMusic.beatDur(bpm));
                };
                if(opts[\crashStart] == true) {
                        score.instr(kit[\crash], startTime, (amp: pr.range(0.3, 0.45)));
                };
                ^t
        }

        // A dynamic swell: a chord that grows across `dur` — the cinematic "lift".
        *swell { |score, startTime = 0, opts|
                var pr = HFPr((opts[\seed] ? 6).asInteger);
                var bpm = opts[\bpm] ? 90, beats = opts[\beatsPerBar] ? 4;
                var root = opts[\root] ? 220, scale = opts[\scale] ? \minor;
                var tuning = opts[\tuning];
                var prog = this.resolveProgression(opts);
                var instr = opts[\swellInstr] ? \hf_bowed_sw;
                var amp = opts[\swellAmp] ? 0.16;
                var t = startTime;
                prog.do { |pc|
                        var deg = pc[0], bars = pc[1];
                        var freqs = HFMusic.chordFreqs(root, scale, deg, opts[\chordSize] ? 3, tuning);
                        var dur = bars * HFMusic.barDur(bpm, beats);
                        freqs.do { |f, i|
                                score.instr(instr, t + (i * 0.05),
                                        (freq: f, amp: amp * pr.range(0.8, 1.1), dur: dur,
                                                pan: (i / freqs.size - 0.5) * (opts[\chordWidth] ? 0.7),
                                                rev: opts[\chordRev] ? 0.5));
                        };
                        t = t + dur;
                };
                ^t
        }

        *resolveProgression { |opts|
                var prog = opts[\progression];
                if(prog.isNil) { ^HFMusic.progressions[\epic].deepCopy };
                if(prog.isKindOf(Symbol)) { ^HFMusic.progressions[prog].deepCopy ? HFMusic.progressions[\epic].deepCopy };
                ^prog.deepCopy
        }
}
