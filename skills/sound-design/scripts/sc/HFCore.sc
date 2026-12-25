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
                cache = Dictionary.newFrom([
                        \MdaPiano -> this.hasClass(\MdaPiano),
                        \MdaEPiano -> this.hasClass(\MdaEPiano),
                        \Greyhole -> this.hasClass(\Greyhole),
                        \StkClarinet -> this.hasClass(\StkClarinet),
                        \DWGPluck -> this.hasClass(\DWGPluck),
                        \DWGPlucked2 -> this.hasClass(\DWGPlucked2),
                        \MembraneSphere -> this.hasClass(\MembraneSphere),
                        \AY -> this.hasClass(\AY),
                        \VBAP -> this.hasClass(\VBAP),
                        \OteyPiano -> this.hasClass(\OteyPiano)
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
                defs = HFFX.defs ++ HFInstruments.defs ++ HFDrums.defs ++ HFSfx.defs ++ HFSfxNature.defs;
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
        var <>reverbAmount = 0.3, <>delayAmount = 0.15, <>masterDrive = 0.1;
        var <>tail = 4.0;          // seconds rendered past the last event (reverb ring)
        classvar <>current;

        *open { |duration = 30, opts = nil|
                var s = this.new;
                HFSynthLib.ensure;
                s.duration = duration;
                if(opts.notNil) {
                        s.reverbAmount = opts[\reverb] ? s.reverbAmount;
                        s.delayAmount = opts[\delay] ? s.delayAmount;
                        s.masterDrive = opts[\drive] ? s.masterDrive;
                        s.tail = opts[\tail] ? s.tail;
                };
                s.commands = List.new;
                s.commands.add([0, [\g_new, 1000]]);
                s.commands.add([0, [\s_new, \hf_rev, 1501, 1, 1000,
                        \inBus, HFBus.reverb, \outBus, HFBus.master, \wet, s.reverbAmount]]);
                s.commands.add([0, [\s_new, \hf_dly, 1502, 1, 1000,
                        \inBus, HFBus.delay, \outBus, HFBus.master, \wet, s.delayAmount]]);
                s.commands.add([0, [\s_new, \hf_master, 1503, 1, 1000,
                        \inBus, HFBus.master, \outBus, HFBus.out, \drive, s.masterDrive]]);
                current = s;
                ^s
        }

        // The full command list in strict execution order: defs, group, chain, events.
        finalCommands {
                var head = commands.select { |c| c[1][0] == \g_new };
                var chain = commands.select { |c| (c[1][0] == \s_new) and: { (c[1][2] >= 1500) and: { c[1][2] <= 1599 } } };
                var rest = commands.reject { |c| (c[1][0] == \g_new) or: { (c[1][0] == \s_new) and: { (c[1][2] >= 1500) and: { c[1][2] <= 1599 } } } };
                ^HFSynthLib.dRecvCommands ++ head ++ chain
                        ++ rest.asArray.sort { |a, b| a[0] < b[0] }
        }

        add { |time, cmd|
                commands.add([time, cmd]);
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
                this.add(time, cmd);
                ^id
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
