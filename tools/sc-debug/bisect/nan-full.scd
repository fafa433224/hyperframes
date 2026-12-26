// build the exact "freehand bass_pluck" score to a stable path
HFScore.open(6);
HFScore.current.instr(\hf_bass_pluck, 0, (freq: 98, amp: 0.4, dur: 1, out: 0, rev: 0, dly: 0));
HFScore.current.writeOSCFile("/tmp/nan-full.osc");
"WROTE-FULL".postln;
0.exit;
