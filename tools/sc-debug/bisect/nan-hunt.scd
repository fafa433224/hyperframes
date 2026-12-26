// minimal NaN hunt: BPF+CombN vs plain-noise+CombN vs BPF alone, raw Score
var defBpfComb, defNoiseComb, defBpfOnly, cmds, score;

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

// which test? 0=bpf+comb 1=noise+comb 2=bpf only
var which = (getenv("TEST_WHICH") ? "0").asInteger;
var defs = [defBpfComb, defNoiseComb, defBpfOnly];
var names = [\t_bpfcomb, \t_noisecomb, \t_bpfonly];

cmds = [
        [0, [\d_recv, defs[which].asBytes]],
        [0, [\g_new, 1]],
        [0, [\s_new, names[which], 1000, 0, 1]],
        [3.9, [\g_freeAll, 1]]
];
score = Score(cmds);
score.writeOSCFile(getenv("HF_OSC_PATH") ? "/tmp/nan-hunt.osc", 0, 4);
"HUNT-WRITTEN".postln;
0.exit;
