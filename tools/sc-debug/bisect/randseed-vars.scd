// which randSeed delivery actually works in NRT?
var mk = { |sym, args, extra|
        var d = SynthDef(sym, {
                var exc = BPF.ar(WhiteNoise.ar, 245, 0.9)
                        * EnvGen.ar(Env.perc(0.0005, 0.012, 0.9), doneAction: 2);
                Out.ar(0, exc * 0.5);
        });
        var cmds = [
                [0, [\d_recv, d.asBytes]],
                [0, [\g_new, 1]]
        ];
        cmds = cmds.add([0, [\s_new, sym, 1000, 0, 1] ++ args]);
        if(extra.notNil) { cmds = cmds.add([0, extra]) };
        cmds = cmds.add([2.9, [\g_freeAll, 1]]);
        Score(cmds);   // last expression: the function's value
};
// A: no seed. B: seed first. C: seed last. D: n_set after. E: seed via s_new pre-target?
mk.value(\v_a, nil, nil).writeOSCFile("/tmp/v_a.osc", 0, 3);
mk.value(\v_b, [\randSeed, 777], nil).writeOSCFile("/tmp/v_b.osc", 0, 3);
mk.value(\v_c, [\dummy, 1, \randSeed, 777], nil).writeOSCFile("/tmp/v_c.osc", 0, 3);
mk.value(\v_d, nil, [\n_set, 1000, \randSeed, 777]).writeOSCFile("/tmp/v_d.osc", 0, 3);
"VARS-WRITTEN".postln;
0.exit;
