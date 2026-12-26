// direct: build score with ONLY the bass_pluck, no FX chain at all
var s = HFScore.open(6);
// strip the FX chain: keep only group + the synth
s.commands = List.new;
s.add(0, [\g_new, 1000]);
s.instr(\hf_bass_pluck, 0, (freq: 98, amp: 0.4, dur: 1, out: 0));
s.save;
0.exit;
