import ZAI from 'z-ai-web-dev-sdk';
import fs from 'fs';

async function main() {
  const zai = await ZAI.create();
  const img = fs.readFileSync('/home/z/my-project/video-dream/previews/pv-dream.jpg').toString('base64');
  const res = await zai.chat.completions.create({
    messages: [
      { role: 'user', content: [
        { type: 'text', text: 'Describe this 9:16 video frame briefly: what visual elements do you see? Is anything broken, empty or overlapping badly?' },
        { type: 'image_url', image_url: { url: `data:image/jpeg;base64,${img}` } }
      ]}
    ]
  });
  console.log(res.choices[0].message.content);
}
main().catch(e => console.error('ERR', e.message));
