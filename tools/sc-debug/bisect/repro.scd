// minimal repro: when does the ugenFunc run?
var d;
"STEP1-CREATE".postln;
d = SynthDef(\test_cc, { |strikes = 1|
        var sig = Mix.fill(strikes.asInteger, { |i|
                DelayL.ar(SinOsc.ar(830), 12, i)
        });
        Out.ar(0, sig);
});
"STEP2-CREATED".postln;
d.add;
"STEP3-ADDED".postln;
0.exit;
