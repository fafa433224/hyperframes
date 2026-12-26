var defs, cmds;
defs = [
  SynthDef(\a, { Out.ar(0, Pan2.ar((BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 4) * LFPulse.ar(1, 0, 0.5), 0) * 0.35) }),
  SynthDef(\b, { Out.ar(0, Pan2.ar((BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 4) * EnvGen.ar(Env([0, 1, 0.9, 0], [0.3, 6.9, 0.8]), doneAction: 2), 0) * 0.35) }),
  SynthDef(\c, { Out.ar(0, Pan2.ar((BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 4) * LFPulse.ar(1, 0, 0.5) * EnvGen.ar(Env([0, 1, 0.9, 0], [0.3, 6.9, 0.8]), doneAction: 2), 0) * 0.35) }),
  SynthDef(\d, { Out.ar(0, Pan2.ar(((BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 4) * LFPulse.ar(1, 0, 0.5)) + ((BPF.ar(WhiteNoise.ar, 1900, 2.2) * EnvGen.ar(Env.perc(0.0004, 0.025, 0.8, -6)) * 4) * LFPulse.ar(1, 0.5, 0.5)), 0.1) * 0.7 * 0.5) })
];
cmds = defs.collect { |d| [0, [\d_recv, d.asBytes]] };
cmds = cmds.add([0.1, [\s_new, \a, 2001, 0, 0]]).add([2.1, [\s_new, \b, 2002, 0, 0]])
  .add([4.1, [\s_new, \c, 2003, 0, 0]]).add([6.1, [\s_new, \d, 2004, 0, 0]]);
Score(cmds).writeOSCFile("/tmp/tickdiag3.osc", 0, 8);
0.exit;
