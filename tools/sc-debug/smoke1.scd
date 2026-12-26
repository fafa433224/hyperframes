// Smoke test: one SFX + one short BGM bed, full pipeline through master chain
HFScore.open(16, (reverb: 0.4, delay: 0.15));
HFSfx.event(HFScore.current, 1.0, \whoosh, ());
HFSfx.event(HFScore.current, 4.0, \impact, ());
HFSfx.event(HFScore.current, 8.0, \magic, ());
HFBgm.style(HFScore.current, \lofi, (duration: 14, seed: 3));
HFScore.current.save;
0.exit;
