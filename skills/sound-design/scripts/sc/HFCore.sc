// HFSound — pure-code audio synthesis for HyperFrames videos (headless SuperCollider NRT).
//
// Core plumbing: bus layout, deterministic PRNG, plugin availability registry and the
// HFScore container that every voice, effect and the master chain write into.

HFBus {
        // Fixed bus layout for every HFScore render (scsynth is always started with
        // -o 2 -i 0, so private audio buses start at index 2).
        classvar <>out = 0;      // 0,1   file output
        classvar <>master = 2;   // 2,3   pre-master mix bus
        classvar <>reverb = 4;   // 4,5   reverb send/return bus
        classvar <>delay = 6;    // 6,7   delay send/return bus
}

HFPr {
        // Deterministic PRNG (xorshift32). Same seed, same audio — every render is
        // reproducible, which is what a video pipeline needs.
        var <seed, <state;

        *new { |seed = 0|
                ^this.newCopyArgs(seed).init
        }

        init {
                state = (seed.asInteger & 0x7FFFFFFF);
                if(state == 0) { state = 2463534242 & 0x7FFFFFFF };
        }

        next {
                // xorshift32; SC ints are 32-bit and wrap naturally
                state = state.bitXor(state.leftShift(13));
                state = state.bitXor(state.rightShift(17));
                state = state.bitXor(state.leftShift(5));
                state = state & 0x7FFFFFFF;
                ^(state / 2147483648.0)  // [0, 1)
        }

        range { |lo = 0.0, hi = 1.0|
                ^lo + ((hi - lo) * this.next)
        }

        int { |lo, hi|  // inclusive integer range
                ^lo + (this.next * (hi - lo + 1)).asInteger.min(hi - lo)
        }

        pick { |array|
                ^array[this.int(0, array.size - 1)]
        }

        coin { |p = 0.5|
                ^this.next < p
        }

        gauss { |mean = 0.0, dev = 1.0|
                var u1 = this.next.max(1e-9), u2 = this.next;
                ^mean + (dev * ((-2 * u1.log).sqrt * (2pi * u2).cos))
        }

        // weights: [(item, weight), ...] -> item
        wchoose { |pairs|
                var total = 0, r = 0, acc = 0;
                pairs.do { |p| total = total + p[1] };
                r = this.next * total;
                pairs.do { |p|
                        acc = acc + p[1];
                        if(r < acc) { ^p[0] }
                };
                ^pairs.last[0]
        }
}

HFRegistry {
        // Which optional plugin UGens (sc3-plugins, mi-UGens, ...) this build knows.
        // Everything in HFSound works on core UGens alone; plugins only add flavors.
        classvar <>cache;

        *hasClass { |name|
                ^name.asClass.notNil
        }

        *available {
                cache.notNil.if { ^cache };
                // NB: Dictionary.newFrom wants FLAT [key, value, ...] pairs;
                // association arrays silently mis-store (lookups return nil).
                cache = Dictionary.newFrom([
                        \MdaPiano, this.hasClass(\MdaPiano),
                        \MdaEPiano, this.hasClass(\MdaEPiano),
                        \Greyhole, this.hasClass(\Greyhole),
                        \StkClarinet, this.hasClass(\StkClarinet),
                        \StkFlute, this.hasClass(\StkFlute),
                        \DWGPlucked, this.hasClass(\DWGPlucked),
                        \DWGPlucked2, this.hasClass(\DWGPlucked2),
                        \DWGBowed, this.hasClass(\DWGBowed),
                        \MembraneSphere, this.hasClass(\MembraneSphere),
                        \AY, this.hasClass(\AY),
                        \VBAP, this.hasClass(\VBAP),
                        \OteyPiano, this.hasClass(\OteyPiano),
                        \MiBraids, this.hasClass(\MiBraids),
                        \MiClouds, this.hasClass(\MiClouds),
                        \MiRings, this.hasClass(\MiRings),
                        \MiElements, this.hasClass(\MiElements),
                        \MiVerb, this.hasClass(\MiVerb),
                        \PV_BinScramble, this.hasClass(\PV_BinScramble),
                        \PV_RandComb, this.hasClass(\PV_RandComb)
                ]);
                ^cache
        }

        *firstAvailable { |names|
                names.do { |n| if(this.available[n] == true) { ^n } };
                ^nil
        }
}

HFSynthLib {
        // Every SynthDef HFSound can play. The score puts them all in one d_recv preamble,
        // so any preset an agent names is always defined.
        classvar <>defs = nil;

        *ensure {
                defs.notNil.if { ^this };
                defs = HFFX.defs ++ HFInstruments.defs ++ HFInstruments2.defs
                        ++ HFDrums.defs ++ HFDrums2.defs ++ HFPhysical.defs ++ HFGrain.defs
                        ++ HFSpectral.defs ++ HFSfx.defs ++ HFSfxNature.defs ++ HFSfxSci.defs
                        ++ HFSfxWorld.defs;
                ^this
        }

        *dRecvCommands {
                this.ensure;
                ^defs.collect { |d| [0, [\d_recv, d.asBytes]] }
        }
}

HFScore {
        // The one score every HFSound render builds. Holds the command list, node ids,
        // the FX/master chain and render metadata.
        var <>commands, <>duration = 30, <nextID = 2000, <rootGroup = 1000;
        var nextSeq = 0;                    // submission order: ties sort deterministically
        var <>convUsed = false;             // true once the conv reverb engine is attached
        var <>reverbAmount = 0.3, <>delayAmount = 0.15, <>masterDrive = 0.1, <>masterAir = 0.5;
        var <>tail = 4.0;          // seconds rendered past the last event (reverb ring)
        var <>bufCommands;         // buffer alloc/fill/gen — staged BEFORE all events
        var <nextBufNum = 200;     // buffer ids for generated IRs / grain sources
        var <>seedPr;               // server-side noise seeds (one per voice, deterministic)
        var customDefs;             // SynthDefs registered by the patch itself (def_)
        classvar <>current;

        *open { |duration = 30, opts = nil|
                var s = this.new;
                HFSynthLib.ensure;
                s.duration = duration;
                s.seedPr = HFPr(20260101);   // fixed master seed; --seed varies it below
                if(opts.notNil) {
                        s.reverbAmount = opts[\reverb] ? s.reverbAmount;
                        s.delayAmount = opts[\delay] ? s.delayAmount;
                        s.masterDrive = opts[\drive] ? s.masterDrive;
                        s.masterAir = opts[\air] ? s.masterAir;
                        s.tail = opts[\tail] ? s.tail;
                        // a caller-supplied seed also reseeds the server-side noise
                        if(opts[\seed].notNil) { s.seedPr = HFPr(opts[\seed].asInteger) };
                };
                s.commands = List.new;
                s.bufCommands = List.new;
                s.add(0, [\g_new, 1000]);
                // reverb engine: \free (comb bank, default) or \conv (generated-IR
                // convolution — denser, studio-grade; costs render time)
                if((opts ? ())[\reverbEngine] == \conv) {
                        HFSpaces.attachConvolution(s, (opts ? ())[\ir] ? \hall,
                                (opts ? ())[\reverb] ? 0.45);
                        s.convUsed = true;
                } {
                        s.add(0, [\s_new, \hf_rev, 1501, 1, 1000,
                                \inBus, HFBus.reverb, \outBus, HFBus.master, \wet, s.reverbAmount]);
                };
                s.add(0, [\s_new, \hf_dly, 1502, 1, 1000,
                        \inBus, HFBus.delay, \outBus, HFBus.master, \wet, s.delayAmount]);
                s.add(0, [\s_new, \hf_master, 1503, 1, 1000,
                        \inBus, HFBus.master, \outBus, HFBus.out, \drive, s.masterDrive, \air, s.masterAir]);
                current = s;
                ^s
        }

        // ---- generated-content buffers (IRs, grain sources) ----------------------
        // b_alloc + b_setn commands are staged in submission order and concatenated
        // before every timed event, so buffer state is always ready before use.
        nextBuffer {
                nextBufNum = nextBufNum + 1;
                ^nextBufNum
        }

        // Allocate a buffer and fill it with samples (chunked b_setn — OSC-safe).
        // Returns the buffer number.
        allocSamples { |samples, channels = 1|
                var bufNum = this.nextBuffer;
                var frames = (samples.size / channels).asInteger;
                var chunk = 4096;   // frames per message
                var start = 0;
                bufCommands.add([0, [\b_alloc, bufNum, frames, channels]]);
                while({ start < frames }, {
                        var endF = (start + chunk).min(frames);
                        var part = Array.new(chunk * channels);
                        var f = start;
                        while({ f < endF }, {
                                var c = 0;
                                while({ c < channels }, {
                                        part.add(samples[(f * channels) + c]);
                                        c = c + 1;
                                });
                                f = f + 1;
                        });
                        bufCommands.add([0, [\b_setn, bufNum, start, part.size] ++ part]);
                        start = start + chunk;
                });
                ^bufNum
        }

        // The full command list in strict execution order: defs, group, buffers,
        // chain, events. Same-time commands run in submission order (stable).
        finalCommands {
                var isChain = { |cmd|
                        var id = case { cmd[0] == \s_new } { cmd[2] } { cmd[0] == \n_free } { cmd[1] } { false } { -1 };
                        (id >= 1500) and: { id <= 1599 }
                };
                var head = commands.select { |c| c[2][0] == \g_new };
                var chain = commands.select { |c| (c[2][0] != \g_new) and: { isChain.value(c[2]) } };
                var rest = commands.reject { |c| (c[2][0] == \g_new) or: { isChain.value(c[2]) } };
                var strip = { |list| list.collect { |c| [c[0], c[2]] } };
                var custom = (customDefs ? List.new).collect { |d| [0, [\d_recv, d.asBytes]] };
                ^HFSynthLib.dRecvCommands ++ custom ++ strip.(head) ++ bufCommands.asArray
                        ++ strip.(chain)
                        ++ strip.(rest.asArray.sort { |a, b|
                                (a[0] < b[0]) or: { (a[0] == b[0]) and: { a[1] < b[1] } } })
        }

        add { |time, cmd|
                commands.add([time, nextSeq, cmd]);
                nextSeq = nextSeq + 1;
        }

        // Swap the free-verb bus for the convolution engine mid-build (before
        // voices are scheduled). Same-bus, same-rules: everything that sent to
        // the reverb bus now lands in the generated-IR convolution instead.
        useConvolution { |profile = \hall, wet = 0.35|
                convUsed.not.if {
                        this.add(0, [\n_free, 1501]);
                        HFSpaces.attachChain(this, profile, wet, 1504);
                        convUsed = true;
                };
        }

        newID {
                nextID = nextID + 1;
                ^nextID
        }

        // One instrument voice; args go straight to the SynthDef.
        instr { |name, time, args = nil, gainDb = 0.0|
                var id = this.newID;
                var cmd = [\s_new, name.asSymbol, id, 0, 1000];  // addToHead: voices run before FX/master
                if(args.notNil) { args.keysValuesDo { |k, v| cmd = cmd.add(k).add(v) } };
                if(gainDb != 0.0) { cmd = cmd.add(\gainDb).add(gainDb) };
                // Every voice also carries a randSeed drawn from the score's own
                // seeded PRNG, so the OSC itself is reproducible (and any server
                // build that honors randSeed gets fully deterministic noise).
                cmd = cmd.add(\randSeed).add(seedPr.int(1, 2147483000));
                this.add(time, cmd);
                ^id
        }

        // Register a custom SynthDef with this score — the freehand escape hatch.
        // A patch may define brand-new instruments inline and play them exactly like
        // the built-in bank: HFScore.current.def_(SynthDef(\my_voice, { ... })) then
        // instr(\my_voice, time, (freq: 440, amp: 0.3)). Chainable.
        def_ { |synthDef|
                if(synthDef.notNil) {
                        customDefs = customDefs ? List.new;
                        customDefs.add(synthDef);
                };
                ^this
        }

        // An SFX preset (possibly several synths / a texture stream).
        play { |time, name, args = nil|
                ^HFSfx.event(this, time, name, args ? ())
        }

        note { |name, time, freq, args = nil|
                var a = (freq: freq);
                if(args.notNil) { args.keysValuesDo { |k, v| a[k] = v } };
                ^this.instr(name, time, a)
        }

        save {
                var path = getenv("HF_OSC_PATH") ? "hf-score.osc";
                this.writeOSCFile(path)
        }

        writeOSCFile { |path|
                var score = Score(this.finalCommands);
                score.writeOSCFile(path, 0, duration + tail);
                HFSound.lastDuration = duration + tail;
                ("HF_OSC_WRITTEN " ++ path.absolutePath).postln;
        }
}

HFSound {
        // Namespace holder + shared state.
        classvar <>lastDuration = 0;
        classvar <>version = "1.0.0";
}
