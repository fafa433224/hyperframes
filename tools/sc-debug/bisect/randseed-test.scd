// does s_new randSeed make WhiteNoise deterministic in NRT?
var d = SynthDef(\x_rs, {
        var exc = BPF.ar(WhiteNoise.ar, 245, 0.6) * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
        Out.ar(0, exc * 0.5);
});
// variant A: no randSeed, variant B: randSeed 777 in the s_new args
4.do { |rep|
        var scoreA = Score([
                [0, [\d_recv, d.asBytes]], [0, [\g_new, 1]],
                [0, [\s_new, \x_rs, 1000, 0, 1]],
                [1.9, [\g_freeAll, 1]]
        ]);
        scoreA.writeOSCFile("/tmp/rs-a%-.osc".format(rep), 0, 2);
        var scoreB = Score([
                [0, [\d_recv, d.asBytes]], [0, [\g_new, 1]],
                [0, [\s_new, \x_rs, 1000, 0, 1, \randSeed, 777]],
                [1.9, [\g_freeAll, 1]]
        ]);
        scoreB.writeOSCFile("/tmp/rs-b%-.osc".format(rep), 0, 2);
};
"RS-WRITTEN".postln;
0.exit;
