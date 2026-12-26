var defs, cmds;
defs = [
  SynthDef(\t1, { Out.ar(0, (BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6))) ! 2) }),
  SynthDef(\t2, { Out.ar(0, ((BPF.ar(WhiteNoise.ar, 2600, 2.4) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6))) * LFPulse.ar(1, 0, 0.5)) ! 2) }),
  SynthDef(\t3, { Out.ar(0, (BPF.ar(WhiteNoise.ar, 2600, 0.5) * EnvGen.ar(Env.perc(0.0004, 0.06, 1, -6)) * 2) ! 2) }),
  SynthDef(\t4, { Out.ar(0, (HPF.ar(WhiteNoise.ar, 2000) * EnvGen.ar(Env.perc(0.0004, 0.02, 1, -6)) * 0.5) ! 2) })
];
cmds = defs.collect { |d| [0, [\d_recv, d.asBytes]] };
cmds = cmds.add([0.1, [\s_new, \t1, 2001, 0, 0]]).add([1.1, [\s_new, \t2, 2002, 0, 0]])
  .add([2.1, [\s_new, \t3, 2003, 0, 0]]).add([3.1, [\s_new, \t4, 2004, 0, 0]]);
Score(cmds).writeOSCFile("/tmp/tickdiag.osc", 0, 5);
0.exit;
