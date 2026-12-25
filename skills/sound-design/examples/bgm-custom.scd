// bgm-custom.scd — a bed the stock styles don't cover: hybrid arrangement by hand.
//   node scripts/hf-sc.mjs render examples/bgm-custom.scd --out cue.wav --duration 40 --json
HFScore.open(40, (reverb: 0.5, delay: 0.18));

// story-shaped bed: fragile -> warm -> big -> resolve
HFBgm.show(HFScore.current, [
	(start: 0,  dur: 12, energy: 0.2, style: \ambient),
	(start: 12, dur: 12, energy: 0.6, style: \jazz_lounge),
	(start: 24, dur: 10, energy: 1.0, style: \epic_trailer),
	(start: 34, dur: 6,  energy: 0.25, style: \fantasy)
], (seed: 21, root: 196));

// one custom lane on top: a glockenspiel echo of the theme
8.do { |i|
	HFScore.current.instr(\hf_glockenspiel, 24 + (i * 1.2),
		(freq: [784, 988, 1175, 1568].wrapAt(i), amp: 0.16, dur: 2.4, rev: 0.5, dly: 0.3));
};

HFScore.current.save;
