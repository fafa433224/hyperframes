// Final verification: OSC with explicit duration + sc3-plugins UGen (Greyhole)
var score, def, def2;
def = SynthDef(\hf_test, {
  var env = EnvGen.ar(Env.perc(0.01, 1.5), doneAction: 2);
  Out.ar(0, SinOsc.ar(440 ! 2, 0, 0.2) * env);
});
def2 = SynthDef(\hf_grey, {
  var src = WhiteNoise.ar(0.05) * EnvGen.ar(Env.perc(0.01, 2.2), doneAction: 2);
  Out.ar(0, Greyhole.ar(src, delayTime: 0.5, feedback: 0.8));
});
score = Score([
  [0, [\d_recv, def.asBytes]],
  [0, [\d_recv, def2.asBytes]],
  [0, [\s_new, \hf_test, 1000, 0, 0]],
  [3, [\s_new, \hf_grey, 1001, 0, 0]],
]);
score.writeOSCFile("/tmp/hf-final.osc", 0, 9.5);
"WROTE-OSC".postln;
0.exit;
