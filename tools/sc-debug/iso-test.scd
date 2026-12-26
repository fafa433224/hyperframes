// isolate: calcBufSize? forBy? xorshift?
"step1".postln;
var kbs = PartConv.calcBufSize(38400, 1024);
("calcBufSize ok: " ++ kbs).postln;
"step2".postln;
var count = 0;
0.forBy(38400, 4096, { |i| count = count + 1 });
("forBy(38400,4096) ran " ++ count ++ " times").postln;
var count2 = 0;
0.forBy(10, 2, { |i| count2 = count2 + 1 });
("0.forBy(10,2) ran " ++ count2 ++ " times").postln;
"step3".postln;
0.exit;
