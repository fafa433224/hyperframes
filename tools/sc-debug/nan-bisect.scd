// render each new def solo (one score per def) and write per-def OSC files
var defs = [
	[\hf_ks_string, (freq: 220, amp: 0.3, dur: 2.5)],
	[\hf_kalimba, (freq: 660, amp: 0.32, dur: 1.2)],
	[\hf_glass_harp, (freq: 880, amp: 0.18, dur: 5)],
	[\hf_steelpan, (freq: 440, amp: 0.3, dur: 1.6)],
	[\hf_water_drop, (freq: 900, amp: 0.3)],
	[\hf_tube_drone, (freq: 72, amp: 0.3, dur: 8)],
	[\hf_bowed_bar, (freq: 440, amp: 0.2, dur: 4)],
	[\hf_waterphone, (freq: 440, amp: 0.2, dur: 4)],
	[\hf_cello, (freq: 220, amp: 0.22, dur: 2.5)],
	[\hf_bowed_sw, (freq: 220, amp: 0.18, dur: 4)],
	[\hf_flute, (freq: 440, amp: 0.2, dur: 2)],
	[\hf_timpani, (freq: 82, amp: 0.6, dur: 1.6)],
	[\hf_tubular, (freq: 660, amp: 0.22, dur: 4)],
	[\hf_celesta, (freq: 880, amp: 0.24, dur: 2.2)],
	[\hf_sitar, (freq: 330, amp: 0.28, dur: 2)],
	[\hf_gamelan, (freq: 440, amp: 0.3, dur: 3)],
	[\hf_theremin, (freq: 660, amp: 0.18, dur: 4)],
	[\hf_supersaw7, (freq: 330, amp: 0.2, dur: 1.5)],
	[\hf_formant_lead, (freq: 440, amp: 0.2, dur: 1.2)],
	[\hf_dub_bass, (freq: 55, amp: 0.5, dur: 1.4)],
	[\hf_grain_cloud, (freq: 660, amp: 0.16, dur: 0.35)],
	[\hf_grain_shimmer, (freq: 440, amp: 0.14, dur: 6)],
	[\hf_grain_pad, (freq: 220, amp: 0.15, dur: 8)],
	[\hf_grain_stutter, (freq: 880, amp: 0.2, dur: 0.6, rate: 16)],
	[\hf_spec_shimmer, (freq: 220, amp: 0.13, dur: 8)],
	[\hf_spec_warp, (freq: 330, amp: 0.14, dur: 5)],
	[\hf_spec_freeze, (freq: 660, amp: 0.15, dur: 3)],
	[\hf_spec_vocode, (freq: 220, amp: 0.12, dur: 10)],
	[\hf_spec_scatter, (freq: 880, amp: 0.13, dur: 4)],
	[\hf_conga, (amp: 0.6, freq: 190)],
	[\hf_djembe, (amp: 0.65)],
	[\hf_tambourine, (amp: 0.4)],
	[\hf_snare_roll, (amp: 0.5, dur: 2.0)],
	[\hf_sfx_braam_dark, (amp: 0.5)],
	[\hf_sfx_downlifter, (amp: 0.4, dur: 2.4)],
	[\hf_sfx_tape_stop, (amp: 0.5, dur: 1.0)],
	[\hf_sfx_impact_metal, (amp: 0.55)],
	[\hf_sfx_impact_wood, (amp: 0.55)],
	[\hf_sfx_sub_drop_long, (amp: 0.6, dur: 2.6)],
	[\hf_sfx_shockwave, (amp: 0.6, dur: 2.4)],
	[\hf_sfx_saber_hum, (amp: 0.35, dur: 6)],
	[\hf_sfx_warp, (amp: 0.5, dur: 1.8)],
	[\hf_sfx_tractor, (amp: 0.4, dur: 4)],
	[\hf_sfx_plasma, (amp: 0.3, dur: 5)],
	[\hf_sfx_hover, (amp: 0.35, dur: 8)],
	[\hf_sfx_memory_glitch, (amp: 0.3, dur: 1.4)],
	[\hf_sfx_heart, (amp: 0.5)]
];
var results = List.new;
defs.do { |pair|
	var name = pair[0];
	var args = pair[1];
	var path = "/tmp/nan-check/" ++ name.asString ++ ".osc";
	var score = HFScore.open(6, (reverb: 0.3, delay: 0.1));
	score.instr(name, 0.05, args);
	try {
		score.writeOSCFile(path, 0, 6);
	} { |err|
		results.add(name.asString ++ " SCORE-ERROR: " ++ err.errorString)
	};
};
("WROTE " ++ defs.size ++ " scores, errors: " ++ results.size).postln;
results.do { |r| r.postln };
0.exit;
