HFScore.open(20, (reverb: 0.4, delay: 0.15));
HFBgm.style(HFScore.current, \cinematic, (duration: 20, seed: 42));
HFScore.current.save;
0.exit;
