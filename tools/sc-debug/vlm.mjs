// vlm.js — visual QA for frames. usage: node vlm.js <img1> [img2 ...] [--q "question"]
import ZAI from "z-ai-web-dev-sdk";
import fs from "fs";

const args = process.argv.slice(2);
let q =
  "Describe this 9:16 vertical video frame precisely: text visible, layout, colors. Then answer: is anything broken, clipped, empty, overlapping badly or unreadable?";
if (args[0] === "--q") {
  q = args[1];
  args.splice(0, 2);
}

const zai = await ZAI.create();
for (const p of args) {
  const img = fs.readFileSync(p).toString("base64");
  try {
    const res = await zai.chat.completions.createVision({
      messages: [
        {
          role: "user",
          content: [
            { type: "text", text: q },
            { type: "image_url", image_url: { url: `data:image/jpeg;base64,${img}` } },
          ],
        },
      ],
      thinking: { type: "disabled" },
    });
    console.log("=== " + p + " ===");
    console.log(res.choices[0].message.content);
  } catch (e) {
    console.log("=== " + p + " === ERR " + e.message);
  }
}
