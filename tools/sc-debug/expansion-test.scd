// compile + smoke test of the expansion (run with sclang -l conf)
"HF-EXPANSION-TEST-BEGIN".postln;

// 1. class library compiles: catalogs are reachable
("sfx catalog size: " ++ HFSfxSci.catalog.size);
("bgm styles: " ++ HFBgm.styleNames.size);
("instruments: " ++ (HFSynthLib.ensure; HFSynthLib.defs.size));

// 2. new drum patterns registered?
("drill pattern kicks: " ++ HFMusic.drumPatterns[\drill][\kick].size);
("cumbia guira steps: " ++ HFMusic.drumPatterns[\cumbia][\guira].size);

// 3. smoke render: one new SFX (world) + one new BGM style (trap)
HFScore.open(12, (reverb: 0.35, delay: 0.15));
HFSfxSci.event(HFScore.current, 0, \city_day, (dur: 6, amp: 0.5));
HFSfxSci.event(HFScore.current, 0.3, \crowd_cheer, (dur: 4, amp: 0.5));
HFSfxSci.event(HFScore.current, 1.0, \door_creak, ());
HFSfxSci.event(HFScore.current, 2.0, \footsteps_gravel, (steps: 5));
HFSfxSci.event(HFScore.current, 3.0, \horse_gallop, (dur: 2, amp: 0.5));
HFSfxSci.event(HFScore.current, 4.0, \avalanche, (amp: 0.5));
HFSfxSci.event(HFScore.current, 6.0, \phone_ring, ());
HFSfxSci.event(HFScore.current, 8.0, \train_pass, (amp: 0.5));
HFScore.current.save;
"HF-SFX-OK".postln;

HFScore.open(16, (reverb: 0.4, delay: 0.18));
HFBgm.style(HFScore.current, \trap, (duration: 14, seed: 7));
HFScore.current.save;
"HF-TRAP-OK".postln;

HFScore.open(16, (reverb: 0.45, delay: 0.2));
HFBgm.style(HFScore.current, \amapiano, (duration: 14, seed: 7));
HFScore.current.save;
"HF-AMAPIANO-OK".postln;

HFScore.open(16, (reverb: 0.5, delay: 0.15));
HFBgm.style(HFScore.current, \bollywood, (duration: 14, seed: 7));
HFScore.current.save;
"HF-BOLLYWOOD-OK".postln;

"HF-EXPANSION-TEST-END".postln;
0.exit;
