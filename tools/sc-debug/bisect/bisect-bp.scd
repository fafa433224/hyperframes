// bisect bass_pluck internals: exact copy, then variants with pieces removed
var defs;

// 1: exact copy of hf_bass_pluck
var d1 = SynthDef(\x_exact, {
        var exc, string, sig, env;
        env = EnvGen.ar(Env([0, 1, 0], [0.001, 1.max(0.2)]), doneAction: 2);
        exc = BPF.ar(WhiteNoise.ar, 98 * 2.5, 0.6) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9));
        string = CombN.ar(exc, 0.03, 98.reciprocal.clip(0.0005, 0.028), 2.5);
        sig = HPF.ar(LPF.ar(string, 1600), 55) * env;
        Out.ar(0, sig * 0.64);
});
// 2: no BPF — raw noise into comb
var d2 = SynthDef(\x_nobpf, {
        var exc, string, sig, env;
        env = EnvGen.ar(Env([0, 1, 0], [0.001, 1.max(0.2)]), doneAction: 2);
        exc = WhiteNoise.ar * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9));
        string = CombN.ar(exc, 0.03, 98.reciprocal.clip(0.0005, 0.028), 2.5);
        sig = HPF.ar(LPF.ar(string, 1600), 55) * env;
        Out.ar(0, sig * 0.64);
});
// 3: no comb — BPF only through the rest
var d3 = SynthDef(\x_nocomb, {
        var exc, sig, env;
        env = EnvGen.ar(Env([0, 1, 0], [0.001, 1.max(0.2)]), doneAction: 2);
        exc = BPF.ar(WhiteNoise.ar, 98 * 2.5, 0.6) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9));
        sig = HPF.ar(LPF.ar(exc, 1600), 55) * env;
        Out.ar(0, sig * 0.64 * 8);
});

defs = [d1, d2, d3];
4.do { |rep|
        defs.do { |d, which|
                var score = Score([
                        [0, [\d_recv, d.asBytes]],
                        [0, [\g_new, 1]],
                        [0, [\s_new, [\x_exact, \x_nobpf, \x_nocomb][which], 1000, 0, 1]],
                        [3.9, [\g_freeAll, 1]]
                ]);
                score.writeOSCFile("/tmp/bis-b%-%.osc".format(which, rep), 0, 4);
        };
};
"BISECT-WRITTEN".postln;
0.exit;
