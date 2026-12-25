// sfx-tour.scd — every SFX family in one render; drop or edit any line.
//   node scripts/hf-sc.mjs render examples/sfx-tour.scd --out sfx-tour.wav --duration 24 --json
HFScore.open(24, (reverb: 0.4, delay: 0.12));

HFScore.current.play(0.5, \whoosh);
HFScore.current.play(2.0, \impact_bass_1);
HFScore.current.play(4.0, \click_soft);
HFScore.current.play(4.5, \blip, (freq: 1320, amp: 0.4));
HFScore.current.play(6.0, \laser);
HFScore.current.play(7.5, \teleport);
HFScore.current.play(9.0, \riser_impact, (dur: 2.2));
HFScore.current.play(12.0, \magic);
HFScore.current.play(14.5, \sword_swing);
HFScore.current.play(16.0, \water_drop, (freq: 1100));
HFScore.current.play(18.0, \heartbeat, (dur: 4, rate: 1.1));
HFScore.current.play(21.0, \wind, (dur: 3, intensity: 0.7));

HFScore.current.save;
