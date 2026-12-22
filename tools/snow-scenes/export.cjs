// Offline artwork exporter. Run from AndroidApp with node tools/snow-scenes/export.cjs
// in a development environment with playwright-core and Chrome. No app build dependency.
const fs = require("node:fs");
const { chromium } = require("playwright-core");
const groups = {
  special: [
    "ocean",
    "hacker",
    "peppermint",
    "oregon_rain",
    "lcars",
    "retro",
    "sweater",
  ],
  sky: [
    "silent_night",
    "midnight",
    "sunset",
    "sunrise",
    "twilight",
    "isle",
    "daybreak",
    "red",
  ],
};
async function exportScenes() {
  const browser = await chromium.launch({ channel: "chrome" });
  try {
    for (const [group, styles] of Object.entries(groups)) {
      const page = await browser.newPage();
      for (const name of ["texture", group])
        await page.addScriptTag({ path: __dirname + "/" + name + ".js" });
      await page.evaluate(() => {
        const canvas = document.createElement("canvas");
        canvas.width = 320;
        canvas.height = 480;
        const ctx = canvas.getContext("2d", { willReadFrequently: true });
        window.frame = ([index, t]) => {
          draw(ctx, index, t);
          // Quantize translucent effects to limit the lossless WebP alpha channel.
          const pixels = ctx.getImageData(0, 0, 320, 480);
          for (let i = 3; i < pixels.data.length; i += 4)
            pixels.data[i] = Math.round(pixels.data[i] / 17) * 17;
          ctx.putImageData(pixels, 0, 0);
          return canvas.toDataURL("image/webp", 0.76).split(",")[1];
        };
      });
      for (const [index, style] of styles.entries()) {
        if (process.argv[2] && style !== process.argv[2]) continue;
        const blocks = [];
        // First frame is the transparent landed motif. Then 76 frames at 20 fps.
        for (let i = -1; i < 76; i++) {
          const t = i < 0 ? 4.5 : (i * 50 + 20) / 1000;
          const data = Buffer.from(
            await page.evaluate((args) => window.frame(args), [index, t]),
            "base64",
          );
          if (data.toString("ascii", 8, 12) !== "WEBP") throw Error(style);
          const length = Buffer.alloc(4);
          length.writeUInt32BE(data.length);
          blocks.push(length, data);
        }
        const pack = Buffer.concat(blocks);
        fs.writeFileSync("app/src/main/assets/snow/" + style + ".frames", pack);
        console.log(style, pack.length);
      }
      await page.close();
    }
  } finally {
    await browser.close();
  }
}
exportScenes();
