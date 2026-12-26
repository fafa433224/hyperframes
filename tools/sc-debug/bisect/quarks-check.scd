try { var missing = List.new; [Vowel, Fb, StageLimiter, Sum3].do { |c| c.isNil.if { missing.add(c.asString) } }; missing.isEmpty.if { "QUARKS-OK".postln } { ("QUARKS-MISSING: " ++ missing).postln }; } { |err| ("QUARKS-FAIL: " ++ err.errorString).postln };
0.exit;
