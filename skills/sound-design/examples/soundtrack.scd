// soundtrack.scd — a full film soundtrack in one patch: bed that follows the story
// and effects on their frames. The `show` command is this file, generated from JSON;
// write it by hand when the cues and the score need to share logic.
//   node scripts/hf-sc.mjs render examples/soundtrack.scd --out soundtrack.wav --duration 45 --json
var show;
show = HFShow.open(45, (reverb: 0.45, delay: 0.15));

// the story: approach (0-15), discovery (15-30), build (30-40), resolve (40-45)
show.bgmShow([
	(start: 0,  dur: 15, energy: 0.2, style: \ambient),
	(start: 15, dur: 15, energy: 0.55, style: \cinematic),
	(start: 30, dur: 10, energy: 1.0,  style: \triumphant),
	(start: 40, dur: 5,  energy: 0.3,  style: \fantasy)
], (seed: 30, root: 196));

// effects on the visible actions
show.cue(0.5, \space_ambience, (dur: 10));
show.cue(15.2, \sonar);
show.cue(17.0, \whoosh_cinematic);
show.cue(30.0, \riser_impact, (dur: 2.0), -2);
show.cue(33.5, \hit_sparkle);
show.cue(40.2, \magic);
show.cue(43.0, \bell_temple, (freq: 196));

show.save;
