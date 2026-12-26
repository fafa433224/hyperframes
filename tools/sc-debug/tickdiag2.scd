var defs, cmds;
defs = [
  SynthDef(\full, { |amp = 0.5, pan = 0, dur = 8, out = 2, revBus = 4, dlyBus = 6, rev = 0.1, dly = 0, gainDb = 0|
    var tick, tock, sig;
    tick = BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 4;
    tock = BPF.ar(WhiteNoise.ar, 1900, 2.2) * EnvGen.ar(Env.perc(0.0004, 0.025, 0.8, -6)) * 4;
    sig = (tick * LFPulse.ar(1, 0, 0.5)) + (tock * LFPulse.ar(1, 0.5, 0.5));
    sig = sig * EnvGen.ar(Env([0, 1, 0.9, 0], [0.3, (dur - 1.1).max(0.1), 0.8]), doneAction: 2);
    Out.ar(0, Pan2.ar(sig * 0.7, pan + 0.1) * amp);
  })
];
cmds = defs.collect { |d| [0, [\d_recv, d.asBytes]] };
cmds = cmds.add([0.1, [\s_new, \full, 2001, 0, 0]]);
Score(cmds).writeOSCFile("/tmp/tickdiag2.osc", 0, 5);
0.exit;
