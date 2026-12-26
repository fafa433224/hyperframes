// NRT smoke test: render a simple stereo blip to WAV, then check a sc3-plugin UGen
var score, def, def2;
def = SynthDef(\hf_test, {
  var env = EnvGen.ar(Env.perc(0.01, 1.5), doneAction: 2);
  Out.ar(0, SinOsc.ar(440 ! 2, 0, 0.2) * env);
});
score = Score([
  [0, [\d_recv, def.asBytes]],
  [0, [\s_new, \hf_test, 1000, 0, 0]]
]);
score.recordNRT("/tmp/hf-test.osc", "/tmp/hf-test.wav", 44100, "WAVE", "int16");

// plugin check: Greyhole (DEINDUGens from sc3-plugins)
def2 = SynthDef(\hf_test2, {
  var src = WhiteNoise.ar(0.05) * EnvGen.ar(Env.perc(0.01, 2), doneAction: 2);
  Out.ar(0, Greyhole.ar(src, delayTime: 0.5));
});
(
var score2 = Score([
  [0, [\d_recv, def2.asBytes]],
  [0, [\s_new, \hf_test2, 1000, 0, 0]]
]);
score2.recordNRT("/tmp/hf-test2.osc", "/tmp/hf-test2.wav", 44100, "WAVE", "int16");
);
"ALL-RENDERS-DONE".postln;
0.exit;
