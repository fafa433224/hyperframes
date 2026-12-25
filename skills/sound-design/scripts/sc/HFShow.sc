// HFShow — one full soundtrack for a video: a music bed plus timed SFX cues, rendered
// as a single deterministic file. This is what a video agent composes against a
// storyboard: HFBgm follows the story's energy, HFSfx lands on the visible actions.

HFShow {
	var <>score;
	var <>cues;   // [(time, name, args, gainDb)] — recorded for manifests

	*open { |duration = 30, opts = nil|
		^this.new.init(duration, opts)
	}

	init { |duration, opts|
		score = HFScore.open(duration, opts);
		cues = List.new;
		^this
	}

	// a music bed over the whole show, or over opts[\start]..opts[\duration]
	bgm { |style = \cinematic, opts = nil|
		HFBgm.style(score, style, (opts ? ()).put(\duration, (opts ? ())[\duration] ? score.duration));
		^this
	}

	// a music bed matched to story beats: [(start, dur, energy, style, opts), ...]
	bgmShow { |beats, opts = nil|
		HFBgm.show(score, beats, opts ? ());
		^this
	}

	// one SFX preset at an exact time. The first transient lands AT `time` by design.
	cue { |time, name, args = nil, gainDb = 0.0|
		var a = (args ? ()).put(\gainDb, gainDb);
		HFSfxSci.event(score, time, name, a);
		cues.add((time: time, name: name, args: args, gainDb: gainDb));
		^this
	}

	cuesJson {
		^cues.collect { |c|
			var obj = (t: c[\time].round(0.001), name: c[\name], gain_db: c[\gainDb]);
			if(c[\args].notNil) { obj[\params] = c[\args] };
			obj
		}
	}

	save {
		score.save
	}
}
