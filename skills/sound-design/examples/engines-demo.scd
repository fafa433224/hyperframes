// engines-demo.scd — the creative engines in one continuous tour: granular,
// spectral, physical modeling, microtuning and the generated-IR convolution
// reverb.
//   node scripts/hf-sc.mjs render examples/engines-demo.scd --out engines.wav --duration 48 --json
HFScore.open(48, (reverbEngine: \conv, ir: \cave, reverb: 0.5, delay: 0.18));

// ---- 1. granular: a cosmic cloud that shimmers (grain engine) --------------
HFGrain.cloud(HFScore.current, 0.5, 12, (freq: 660, spread: 0.6, amp: 0.16, rev: 0.6));
HFScore.current.instr(\hf_grain_shimmer, 1.0, (freq: 440, amp: 0.13, dur: 9, rate: 6, rev: 0.65));
HFScore.current.instr(\hf_grain_pad, 2.0, (freq: 165, amp: 0.17, dur: 12, rev: 0.6));

// ---- 2. spectral: freeze a bell mid-air, then a vocoder choir --------------
HFScore.current.instr(\hf_spec_freeze, 12.5, (freq: 660, amp: 0.18, dur: 3.2, rev: 0.6));
HFScore.current.instr(\hf_spec_shimmer, 15.0, (freq: 220, amp: 0.14, dur: 8, rev: 0.65));
HFScore.current.instr(\hf_spec_vocode, 20.0, (freq: 196, amp: 0.14, dur: 10, rev: 0.6));

// ---- 3. physical: glass harp, kalimba and a bowed bar, microtuned ----------
// (HFTuning.mapped bends equal-tempered degrees into pelog)
[0, 2, 4, 6].do { |deg, i|
	var f = HFTuning.mapped(392, \major, \pelog, deg);
	HFScore.current.instr(\hf_glass_harp, 29.0 + (i * 0.8),
		(freq: f, amp: 0.16, dur: 5, pan: (i - 1.5) * 0.3, rev: 0.6));
	HFScore.current.instr(\hf_kalimba, 30.6 + (i * 0.4),
		(freq: f * 2, amp: 0.24, dur: 1.2, pan: (1.5 - i) * 0.3, rev: 0.45));
};
HFScore.current.instr(\hf_bowed_bar, 33.0, (freq: 98, amp: 0.2, dur: 9, rev: 0.55));

// ---- 4. gamelan ombak: paired detuned metallophones beat against each other -
[220, 277.2, 329.6].do { |f, i|
	HFScore.current.instr(\hf_gamelan, 40.0 + (i * 1.5),
		(freq: f, amp: 0.3, dur: 3.4, ombak: 0.008, pan: (i - 1) * 0.35, rev: 0.5));
};
// closing cascade: tuned drops and a gamelan chord that rings to the end
[0, 2, 4, 7, 9, 12].do { |deg, i|
	HFScore.current.instr(\hf_water_drop, 43.0 + (i * 0.45),
		(freq: 660 * (2 ** (deg / 12)), amp: 0.22, pan: (i - 2.5) * 0.25, rev: 0.5));
};
[220, 277.2, 329.6, 440].do { |f, i|
	HFScore.current.instr(\hf_gamelan, 46.0,
		(freq: f, amp: 0.26, dur: 3.2, ombak: 0.007, pan: (i - 1.5) * 0.4, rev: 0.55));
};

HFScore.current.save;
