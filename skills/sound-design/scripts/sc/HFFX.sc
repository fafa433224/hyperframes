// HFFX — bus effects and the master chain, all from core UGens.
//
// Signal flow: every instrument writes dry to the master bus and a scaled copy to the
// reverb/delay send buses. The three bus synths below run at the group tail, in order
// reverb, delay, master, so voices always execute before them. Each bus synth reads its
// bus, CLEARS it (ReplaceOut) so nothing rings twice, then writes its processed output
// into the master bus.

HFFX {
	*defs {
		^[
			SynthDef(\hf_rev, { |inBus = 4, outBus = 2, wet = 1.0, revTime = 3.2, damp = 0.35|
				var in, mono, wetL, wetR, out;
				in = In.ar(inBus, 2);
				ReplaceOut.ar(inBus, 0);   // read-once semantics for the send bus
				mono = (in[0] + in[1]) * 0.7;
				// Freeverb-style comb bank, decorrelated L/R
				wetL = CombN.ar(mono, 0.02,
					[0.01116, 0.01188, 0.01277, 0.01356, 0.01422, 0.01491, 0.01557, 0.01617], revTime).sum;
				wetR = CombN.ar(mono, 0.02,
					[0.01139, 0.01211, 0.01300, 0.01379, 0.01445, 0.01514, 0.01580, 0.01641], revTime).sum;
				// Series allpass diffusion (freeverb topology, feedback ~0.5 per stage)
				[0.00556, 0.00441, 0.00341, 0.00225].do { |d| wetL = AllpassN.ar(wetL, 0.01, d, d * 10) };
				[0.00579, 0.00464, 0.00364, 0.00248].do { |d| wetR = AllpassN.ar(wetR, 0.01, d, d * 10) };
				out = LPF.ar([wetL, wetR] * 0.125, 20000 - (damp * 14000));
				Out.ar(outBus, out * wet * 0.35);
			}, [\ir, \ir, nil, nil, nil]),

			SynthDef(\hf_dly, { |inBus = 6, outBus = 2, wet = 1.0, dt = 0.375, fbAmt = 0.35, tone = 5000, blur = 0.12|
				var in, sig, fb;
				in = In.ar(inBus, 2);
				ReplaceOut.ar(inBus, 0);
				fb = LocalIn.ar(2);
				// ping-pong: each side reads the opposite feedback leg
				sig = in + ([fb[1], fb[0]] * fbAmt);
				sig = DelayC.ar(sig, 2.0, dt + (LFNoise1.ar(0.13 ! 2) * blur * 0.01));
				sig = LPF.ar(HPF.ar(sig, 160), tone);
				LocalOut.ar(sig);
				Out.ar(outBus, sig * wet * 0.42);
			}, [\ir, \ir, nil, nil, nil, nil, nil]),

			SynthDef(\hf_master, { |inBus = 2, outBus = 0, drive = 0.1, tilt = 0.15, level = 1.0|
				var sig;
				sig = In.ar(inBus, 2);
				// 1. rumble/DC control
				sig = HPF.ar(sig, 22);
				// 2. gentle tonal tilt: airy top + solid low end
				sig = BHiShelf.ar(BLowShelf.ar(sig, 240, 0.5, tilt.max(0)), 5500, 0.5, tilt * 0.8);
				// 3. soft saturation
				sig = ((sig * (1 + drive))).tanh * (1 / (1 + drive)).sqrt;
				// 4. glue compression (subtle 2:1 over -12 dB)
				sig = Compander.ar(sig, sig, 0.25, 1.0, 0.5, 0.012, 0.18);
				// 5. safety limiter at -0.5 dBFS
				sig = Limiter.ar(sig * level, 0.944, 0.008);
				Out.ar(outBus, sig);
			}, [\ir, \ir, nil, nil, nil])
		]
	}
}
