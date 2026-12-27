// seek-test.mjs — seek the composition timeline and dump clip visibility state
import { chromium } from "playwright";
import { pathToFileURL } from "node:url";

const file = process.argv[2];
const times = (process.argv[3] || "1,6,19,33,52").split(",").map(Number);
const browser = await chromium.launch({ args: ["--no-sandbox", "--disable-dev-shm-usage"] });
const page = await browser.newPage({ viewport: { width: 1080, height: 1920 } });
await page.addInitScript(() => {
  window.__timelines = window.__timelines || {};
});
const errs = [];
page.on("pageerror", (e) => errs.push(e.message));
page.on("console", (m) => {
  if (m.type() === "error") errs.push(m.text());
});
await page.goto(pathToFileURL(file).href, { waitUntil: "load" });
await page.waitForTimeout(700);

for (const t of times) {
  const info = await page.evaluate((tt) => {
    const tl = window.__timelines && window.__timelines["main"];
    if (!tl) return { err: "no timeline" };
    tl.seek(tt, false);
    tl.render(tt, false, false);
    const out = {};
    for (const sel of [".hook", ".stat", ".chart", ".points", ".cta", "#pbar"]) {
      const el = document.querySelector(sel);
      if (!el) {
        out[sel] = "ABSENT";
        continue;
      }
      const cs = getComputedStyle(el);
      out[sel] =
        `op=${cs.opacity} disp=${cs.display} vis=${cs.visibility} y=${el.getBoundingClientRect().top.toFixed(0)} txt=${(el.textContent || "").trim().slice(0, 28)}`;
    }
    return out;
  }, t);
  console.log(`--- t=${t}s ---`, JSON.stringify(info, null, 1));
}
if (errs.length) console.log("PAGE ERRORS:", errs.slice(0, 5));
await browser.close();
