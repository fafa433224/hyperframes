// instrument-demo.scd — the instrument bank, one phrase per family.
//   node scripts/hf-sc.mjs render examples/instrument-demo.scd --out demo.wav --duration 30 --json
HFScore.open(30, (reverb: 0.4, delay: 0.15));

// keys: a slow chord each
[\hf_piano, \hf_epiano, \hf_music_box, \hf_vibraphone].do { |ins, i|
	var t = i * 4;
	[220, 261.6, 329.6].do { |f, j|
		HFScore.current.instr(ins, t + (j * 0.06),
			(freq: f, amp: 0.3, dur: 2.2, pan: (j - 1) * 0.4, rev: 0.35, bright: 0.6));
	};
};

// strings + pads: one wide chord
[\hf_strings, \hf_pad_cinematic, \hf_choir].do { |ins, i|
	HFScore.current.instr(ins, 16 + i,
		(freq: 110, amp: 0.2, dur: 8, rev: 0.5, pan: (i - 1) * 0.35));
};

// leads: a short motif each
[\hf_lead_supersaw, \hf_lead_fm, \hf_brass].do { |ins, i|
	[440, 494, 523].do { |f, j|
		HFScore.current.instr(ins, 16 + (i * 4) + (j * 0.5),
			(freq: f, amp: 0.22, dur: 0.45, rev: 0.3, dly: 0.2));
	};
};

// drums: one bar per kit piece
[\hf_kick, \hf_snare, \hf_clap, \hf_hat_closed, \hf_tom, \hf_crash].do { |ins, i|
	HFScore.current.instr(ins, 26 + i, (amp: 0.6, pan: (i - 2.5) * 0.2));
};

HFScore.current.save;
