// A/B: WhiteNoise+randSeed with and without Klank
var dNo = SynthDef(\k_ab_no, {
        var exc = BPF.ar(WhiteNoise.ar, 245, 0.9) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
        Out.ar(0, exc * 0.5);
});
var dKlank = SynthDef(\k_ab_klank, {
        var exc = BPF.ar(WhiteNoise.ar, 245, 0.9) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 0);
        var string = Klank.ar(`[
                [98, 196, 295],
                [1, 0.6, 0.3],
                [1.0, 0.6, 0.4]
        ], exc) * 0.35;
        Out.ar(0, HPF.ar(LPF.ar(string, 1600), 55) * EnvGen.ar(Env.perc(0.001, 0.9), doneAction: 2));
});
var defs = [dNo, dKlank];
var names = [\k_ab_no, \k_ab_klank];
4.do { |rep|
        defs.do { |d, which|
                var score = Score([
                        [0, [\d_recv, d.asBytes]], [0, [\g_new, 1]],
                        [0, [\s_new, names[which], 1000, 0, 1, \randSeed, 777]],
                        [2.9, [\g_freeAll, 1]]
                ]);
                score.writeOSCFile("/tmp/kab-%-%.osc".format(which, rep), 0, 3);
        };
};
"KAB-WRITTEN".postln;
0.exit;
