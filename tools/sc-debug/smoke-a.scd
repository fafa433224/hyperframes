HFScore.open(10, (reverb: 0.4));
HFSfx.event(HFScore.current, 1.0, \whoosh, ());
HFSfx.event(HFScore.current, 4.0, \impact, ());
HFSfx.event(HFScore.current, 8.0, \magic, ());
HFScore.current.save;
0.exit;
