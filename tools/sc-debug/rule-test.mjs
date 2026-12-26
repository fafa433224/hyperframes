// rule-test.mjs — which clip-tween pattern survives the HyperFrames visibility pass?
import { chromium } from '/home/z/node_modules/playwright/index.mjs';
import { pathToFileURL } from 'node:url';
const browser = await chromium.launch({ args: ['--no-sandbox', '--disable-dev-shm-usage'] });
const page = await browser.newPage({ viewport: { width: 1080, height: 1920 } });
await page.addInitScript(() => { window.__timelines = window.__timelines || {}; });
await page.goto(pathToFileURL('/home/z/my-project/scripts/clip-rule-test.html').href, { waitUntil: 'load' });
await page.waitForTimeout(500);
for (const t of [0.5, 3, 6]) {
  const r = await page.evaluate((tt) => {
    const tl = window.__timelines['main'];
    tl.seek(tt); tl.render(tt, false, true);
    const dump = {};
    for (const id of ['a', 'b', 'c', 'ck', 'd']) {
      const el = document.getElementById(id);
      if (!el) { dump[id] = 'ABSENT'; continue; }
      const cs = getComputedStyle(el);
      dump[id] = `op=${cs.opacity} vis=${cs.visibility}`;
    }
    return dump;
  }, t);
  console.log(`t=${t}:`, JSON.stringify(r));
}
await browser.close();
