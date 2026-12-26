// minimal-def score: fx chain + bass_pluck only (no 250-def preamble)
HFSynthLib.ensure;
HFSynthLib.defs = HFFX.defs ++ (HFInstruments.defs.select { |d| d.name == \hf_bass_pluck });
HFScore.open(6);
HFScore.current.instr(\hf_bass_pluck, 0, (freq: 98, amp: 0.4, dur: 1));
HFScore.current.writeOSCFile("/tmp/min-bp.osc");
"MIN-WRITTEN".postln;
0.exit;
