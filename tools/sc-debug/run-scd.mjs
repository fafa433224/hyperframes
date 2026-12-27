// run-scd.mjs — run a .scd patch with the exact CLI environment, NRT render to wav
// usage: node run-scd.mjs patch.scd out.wav [seconds]
import { spawnSync } from "node:child_process";
import { mkdtempSync, existsSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
const HERE = fileURLToPath(new URL("../../skills/sound-design/scripts", import.meta.url));
const scdPath = process.argv[2];
const outWav = process.argv[3] || "/tmp/scd-out.wav";
const [findSC, sclangConfig, spawnEnv] = await Promise.all([
  import(HERE + "/lib/sc-env.mjs").then((m) => m.findSC),
  import(HERE + "/lib/sc-env.mjs").then((m) => m.sclangConfig),
  import(HERE + "/lib/sc-env.mjs").then((m) => m.spawnEnv),
]);
const sc = findSC();
if (!sc) {
  console.error("no SC");
  process.exit(1);
}
const dir = mkdtempSync(join(tmpdir(), "hf-run-"));
const oscPath = join(dir, "score.osc");
const conf = sclangConfig(sc, HERE + "/sc");
const env = { ...spawnEnv(sc), HF_OSC_PATH: oscPath, QT_QPA_PLATFORM: "offscreen" };
const r = spawnSync(sc.sclang, ["-l", conf, scdPath], {
  env,
  cwd: dir,
  encoding: "utf8",
  timeout: 240000,
});
const txt = (r.stdout || "") + (r.stderr || "");
if (!existsSync(oscPath)) {
  console.error("NO SCORE:\n" + txt.slice(-2500));
  process.exit(1);
}
const srv = spawnSync(
  sc.scsynth,
  [
    "-N",
    oscPath,
    "_",
    outWav,
    "48000",
    "WAVE",
    "float",
    "-o",
    "2",
    "-i",
    "0",
    ...(sc.plugins ? ["-U", sc.plugins] : []),
  ],
  {
    env: { ...spawnEnv(sc), XDG_RUNTIME_DIR: tmpdir() },
    cwd: dir,
    encoding: "utf8",
    timeout: 300000,
  },
);
console.log(
  txt
    .split("\n")
    .filter((l) => /ERROR|kernelBufSize|HF_OSC_WRITTEN|Exception|WARNING/i.test(l))
    .join("\n"),
);
if (!existsSync(outWav)) {
  console.error("NO WAV:\n" + ((srv.stderr || "") + (srv.stdout || "")).slice(-1500));
  process.exit(1);
}
console.log("RENDERED -> " + outWav);
