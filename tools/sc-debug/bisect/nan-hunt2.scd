// NaN hunt round 2: write all test OSC files in ONE sclang run
var defBpfComb, defNoiseComb, defBpfOnly, defCombOnly, defs, names, j;

defBpfComb = SynthDef(\t_bpfcomb, {
        var exc = BPF.ar(WhiteNoise.ar, 245, 0.6)
                * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
        Out.ar(0, CombN.ar(exc, 0.03, 0.0102, 2.5) * 0.4);
});
defNoiseComb = SynthDef(\t_noisecomb, {
        var exc = WhiteNoise.ar
                * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
        Out.ar(0, CombN.ar(exc, 0.03, 0.0102, 2.5) * 0.4);
});
defBpfOnly = SynthDef(\t_bpfonly, {
        var exc = BPF.ar(WhiteNoise.ar, 245, 0.6)
                * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
        Out.ar(0, exc * 2);
});
defCombOnly = SynthDef(\t_combonly, {
        var exc = DC.ar(0) + Impulse.ar(0) * 0.8;  // single deterministic click
        Out.ar(0, CombN.ar(exc, 0.03, 0.0102, 2.5) * 0.4);
});
defs = [defBpfComb, defNoiseComb, defBpfOnly, defCombOnly];
names = [\t_bpfcomb, \t_noisecomb, \t_bpfonly, \t_combonly];

// 4 repeats per test, deterministic Exc for comb-only
j = 0;
4.do { |rep|
        defs.do { |d, which|
                var score = Score([
                        [0, [\d_recv, d.asBytes]],
                        [0, [\g_new, 1]],
                        [0, [\s_new, names[which], 1000, 0, 1]],
                        [3.9, [\g_freeAll, 1]]
                ]);
                score.writeOSCFile("/tmp/nan-t%-%.osc".format(which, rep), 0, 4);
                j = j + 1;
        };
};
("HUNT2-WRITTEN " ++ j).postln;
0.exit;
