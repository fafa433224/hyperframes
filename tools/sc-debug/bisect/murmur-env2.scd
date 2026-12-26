HFScore.open(6, (reverb: 0.35, delay: 0.1, seed: 42));
HFSfxSci.event(HFScore.current, 0, "crowd_murmur", (dur: 4));
HFScore.current.save;
