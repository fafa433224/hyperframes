// bisect b: + writeOSCFile
var score, def;
def = SynthDef(\hf_test, {
  var env = EnvGen.ar(Env.perc(0.01, 1.5), doneAction: 2);
  Out.ar(0, SinOsc.ar(440 ! 2, 0, 0.2) * env);
});
score = Score([
  [0, [\d_recv, def.asBytes]],
  [0, [\s_new, \hf_test, 1000, 0, 0]]
]);
score.writeOSCFile("/tmp/hf-b.osc", 0, nil);
"B-DONE".postln;
0.exit;
