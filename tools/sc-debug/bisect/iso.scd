// isolate: bass_pluck synth alone, direct to output, no master chain
var code = "
HFScore.open(6);
HFScore.current.commands = List.new;
HFScore.current.add(0, [\\g_new, 1000]);
HFScore.current.instr(\\hf_bass_pluck, 0, (freq: 98, amp: 0.4, dur: 1));
HFScore.current.save;
";
"ISO-START".postln;
code.interpret;
"ISO-DONE".postln;
0.exit;
