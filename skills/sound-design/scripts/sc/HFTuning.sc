// HFTuning — microtuning systems: just intonation, Arabic maqamat, gamelan
// scales and N-tone equal temperaments. Any HFSeq voice can opt in with
// tuning: \just (or \hijaz, \slendro, \pelog, \bayati, \edo17 ...) and the
// whole bed leaves 12-tone equal temperament behind — the creative unlock
// that stock preset libraries simply don't have.

HFTuning {
        // semitone offsets from the root; octaves always double (ratio 2).
        classvar <>tunings;

        *initClass {
                tunings = (
                        // 5-limit just intonation (major-ish, pure thirds)
                        just: [0, 2.039, 3.156, 4.980, 7.020, 8.137, 10.176],
                        just_minor: [0, 2.039, 3.156, 4.980, 7.020, 8.844, 10.176],
                        // maqamat — tempered and neutral (quarter-tone) variants
                        hijaz: [0, 1.0, 4.0, 5.0, 7.0, 8.0, 11.0],
                        hijaz_neutral: [0, 0.5, 3.5, 4.98, 7.02, 7.5, 10.5],
                        nahawand: [0, 2, 3, 5, 7, 8, 11],
                        bayati: [0, 1.5, 3, 5, 7, 8, 10],
                        kurd: [0, 1, 3, 5, 7, 8, 10],
                        // gamelan — the shimmering non-western sets
                        slendro: [0, 2.32, 4.63, 6.96, 9.31],
                        pelog: [0, 1.87, 3.56, 5.22, 6.99, 8.71, 10.35],
                        // equal divisions
                        edo17: (0..16) * (12 / 17),
                        edo19: (0..18) * (12 / 19),
                        edo24: (0..23) * 0.5,
                        // stretched/mellow sets for ambient work
                        meantone: [0, 1.932, 3.422, 5.039, 6.966, 8.614, 10.539]
                );
        }

        *names { ^tunings.keys.asArray.sort }

        // frequency of step `index` (wraps octaves) under a tuning
        *freq { |rootFreq, name, index|
                var t = tunings[name.asSymbol] ? tunings[\just];
                var oct = floor(index / t.size);
                var i = index.mod(t.size);
                ^(rootFreq * (2 ** ((t[i] + (oct * 12)) / 12)))
        }

        // a stack of thirds under a tuning — the tuned chord
        *chordFreqs { |rootFreq, name, degree, size = 3|
                var t = tunings[name.asSymbol] ? tunings[\just];
                var out = List.new;
                size.do { |i| out.add(this.freq(rootFreq, name, degree + (i * (t.size / 2).round(1).asInteger.max(2)))) };
                ^out.asArray
        }

        // Map a (scale, degree) pair from equal temperament onto a tuning —
        // used by HFSeq when opts[\tuning] is set: the melodic contour and
        // chord roots stay, the pitches bend into the new system.
        *mapped { |rootFreq, scaleName, tuningName, degree|
                var t, s, semis, oct, steps, best;
                t = tunings[tuningName.asSymbol];
                if(t.isNil) { ^HFMusic.degreeToFreq(rootFreq, scaleName, degree) };
                s = HFMusic.semis(scaleName);
                semis = s[degree.mod(s.size)];
                oct = floor(degree / s.size);
                // snap each scale semitone to the nearest tuning step
                steps = (0..(t.size - 1)).collect { |i| [i, t[i]] };
                best = steps.minItem { |p| (p[1] - semis).abs };
                ^(rootFreq * (2 ** ((t[best[0]] + (oct * 12)) / 12)))
        }
}
