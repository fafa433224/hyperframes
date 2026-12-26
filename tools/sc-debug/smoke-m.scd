HFScore.open(10);
HFSeq.melody(HFScore.current, 0, (bpm: 78, root: 440, scale: \dorian, progression: \lofi, lead: \hf_epiano));
HFScore.current.save;
0.exit;
