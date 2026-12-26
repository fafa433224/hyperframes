// PartConv NRT test — end to end, deterministic command staging.
var bufCmds = List.new;   // executes first, in order, before all events
var evCmds = List.new;    // sorted by time
var sr = 48000;
var irSecs = 0.8;
var irFrames = (sr * irSecs).asInteger;
var fftSize = 1024;
var irBufL = 200;
var irBufR = 201;
var kBufL = 202;
var kBufR = 203;
var kernelBufSize = fftSize * ((irFrames / (fftSize div: 2)).ceil.asInteger);
var chunk = 4096;
var start = 0;
var pr = HFPr(31);
var pr2 = HFPr(77);
var last = 0.0;
var defs = [
        SynthDef(\t_conv, { |inBus = 2, outBus = 0, wet = 1.0|
                var in = In.ar(inBus, 2);
                var mono = Mix.ar(in);
                var wetL = PartConv.ar(mono, 1024, 202);
                var wetR = PartConv.ar(mono, 1024, 203);
                Out.ar(outBus, [wetL, wetR] * wet * 0.6)
        }),
        SynthDef(\t_click, { |out = 2|
                var e = EnvGen.ar(Env.perc(0.001, 0.02), doneAction: 2);
                Out.ar(out, Impulse.ar(0) * e * 0.8)
        })
];
var mkIR = { |p, decayPow, coef, gain|
        var l = 0.0;
        Array.fill(irFrames, { |i|
                var env = (1 - (i / irFrames)) ** decayPow;
                l = l + (coef * ((env * p.range(-1, 1)) - l));
                l * gain
        })
};
var irL = mkIR.value(pr, 2.2, 0.18, 3.5);
var irR = mkIR.value(pr2, 2.4, 0.15, 3.5);
var setIR = { |bufNum, data|
        start = 0;
        while({ start < irFrames }, {
                var endF = (start + chunk).min(irFrames);
                var part = data.copyRange(start, endF - 1);
                bufCmds.add([0, [\b_setn, bufNum, start, part.size] ++ part]);
                start = start + chunk;
        });
};

bufCmds.add([0, [\b_alloc, irBufL, irFrames, 1]]);
bufCmds.add([0, [\b_alloc, irBufR, irFrames, 1]]);
bufCmds.add([0, [\b_alloc, kBufL, kernelBufSize, 1]]);
bufCmds.add([0, [\b_alloc, kBufR, kernelBufSize, 1]]);
setIR.value(irBufL, irL);
setIR.value(irBufR, irR);
bufCmds.add([0, [\b_gen, kBufL, \PreparePartConv, irBufL, fftSize]]);
bufCmds.add([0, [\b_gen, kBufR, \PreparePartConv, irBufR, fftSize]]);

evCmds.add([0, [\g_new, 1000]]);
defs.do { |d| evCmds.add([0, [\d_recv, d.asBytes]]) };
evCmds.add([0, [\s_new, \t_conv, 1501, 1, 1000]]);
evCmds.add([0.1, [\s_new, \t_click, 2001, 0, 1000]]);
evCmds.add([1.1, [\s_new, \t_click, 2002, 0, 1000]]);
evCmds.add([2.1, [\s_new, \t_click, 2003, 0, 1000]]);

("kernelBufSize: %  irFrames: %".format(kernelBufSize, irFrames)).postln;
// d_recv first, then g_new, then buffers, then events — explicit order, no stable-sort reliance
Score(
        (defs.collect { |d| [0, [\d_recv, d.asBytes]] })
        ++ [[0, [\g_new, 1000]]]
        ++ bufCmds.asArray
        ++ evCmds.reject { |c| c[1][0] == \g_new or: { c[1][0] == \d_recv } }.asArray.sort { |a, b| a[0] < b[0] }
).writeOSCFile("/tmp/pc6.osc", 0, 4);
("OSC WRITTEN").postln;
0.exit;
