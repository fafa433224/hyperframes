HFScore.open(8);
HFSfxSci.event(HFScore.current, 0, \crowd_murmur, (dur: 4, amp: 0.5));
HFScore.current.writeOSCFile("/tmp/murmur-file.osc");
"MURMUR-WRITTEN".postln;
0.exit;
