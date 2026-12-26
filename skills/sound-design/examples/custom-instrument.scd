// custom-instrument.scd — total freedom in one file: define a brand-new
// instrument with def_, play it through the studio chain, mastered like a record.
//   node scripts/hf-sc.mjs render examples/custom-instrument.scd --out custom.wav --duration 10
HFScore.open(10, (reverb: 0.5, delay: 0.25, air: 0.6));

// a bell-like crystal that doesn't exist in the bank — invented here, in code
HFScore.current.def_(
        SynthDef(\crystal, { |freq = 660, amp = 0.3, dur = 2.5, out = 2, revBus = 4,
                        dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0|
                var env, tone, shimmer, sig;
                env = EnvGen.ar(Env.perc(0.004, dur, 1, -3), doneAction: 2);
                tone = SinOsc.ar(freq) + (SinOsc.ar(freq * 2.756) * 0.4);
                shimmer = Ringz.ar(Impulse.ar(0), freq * 3.1, dur * 0.9) * 0.3;
                sig = Pan2.ar((tone + shimmer) * env * 0.5,
                        SinOsc.kr(0.3).range(-0.6, 0.6));
                HFOut.mix(sig, out, revBus, dlyBus, amp, rev, dly, gainDb);
        })
);

// an arpeggio on it — pentatonic, rising, each note ringing into the next
[392, 466.2, 523.3, 587.3, 698.5, 784].do { |f, i|
        HFScore.current.instr(\crystal, 0.3 + (i * 0.55),
                (freq: f, amp: 0.28, dur: 3));
};

// and a low answer from the bank — custom and built-in side by side
HFScore.current.instr(\hf_bass_sub, 0.3, (freq: 98, amp: 0.4, dur: 4));

HFScore.current.save;
