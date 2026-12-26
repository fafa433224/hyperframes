// does a comb synth NaN when d_recv'd after the full 250-def preamble?
HFScore.open(6);
HFScore.current.instr(\hf_bass_pluck, 0, (freq: 98, amp: 0.4, dur: 1));
// ALSO poke the reverb: loud click into the bus at t=0 to excite any garbage
HFScore.current.instr(\hf_tom, 0.05, (amp: 0.8, freq: 80, decay: 0.4, rev: 0.9));
HFScore.current.writeOSCFile("/tmp/revtest.osc");
"REV-WRITTEN".postln;
0.exit;
