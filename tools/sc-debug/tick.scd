HFScore.open(10, (reverb: 0.35, delay: 0.1));
HFSfx.event(HFScore.current, 0, \clock_tick, ());
HFScore.current.save;
0.exit;
