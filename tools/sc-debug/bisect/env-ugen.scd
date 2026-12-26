// does Env accept UGen times in 3.13?
var ok1, ok2;
ok1 = SynthDef(\t_envugen, { |strikes = 2|
        var e = EnvGen.ar(Env([1, 1, 0], [(strikes - 1) * 1.1 + 0.7, 0.3]), doneAction: 2);
        Out.ar(0, SinOsc.ar(830) * e);
});
"ENV-UGEN-TIMES-OK".postln;
ok2 = SynthDef(\t_maskedmix, { |strikes = 2|
        var strike = SinOsc.ar(830) * EnvGen.ar(Env.perc(0.002, 1.8), doneAction: 0);
        var sig = Mix.fill(4, { |i| DelayL.ar(strike * (i < strikes), 12, i * 1.1) })
                * strikes.max(1).sqrt.reciprocal;
        Out.ar(0, sig);
});
"MASKED-MIX-OK".postln;
0.exit;
