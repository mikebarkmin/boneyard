// node tools/verify-codebude.mjs [zip]: imports the release zip into a headless Codebude
// (chromium) through the IDE's own readProject, runs the game and screenshots the stage.
// Env: CODEBUDE_DIR (default ~/Sources/openpatch/codebude) — needs its `pnpm build` output.
import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, "..");
const codebude = process.env.CODEBUDE_DIR ?? path.join(process.env.HOME, "Sources/openpatch/codebude");
const require = createRequire(path.join(codebude, "package.json"));
const { chromium } = require("playwright-core");

const zips = fs.existsSync(path.join(root, "dist"))
  ? fs.readdirSync(path.join(root, "dist")).filter(f => f.endsWith(".zip")).sort()
  : [];
const zip = process.argv[2] ?? (zips.length ? path.join(root, "dist", zips.at(-1)) : null);
if (!zip || !fs.existsSync(zip)) {
  throw new Error("no release zip found: run tools/release.sh first (or pass the zip as argument)");
}
const ide = path.join(codebude, "packages/ide/dist");
if (!fs.existsSync(path.join(ide, "standalone/codebude-ide.js"))) {
  throw new Error(`no built IDE at ${ide} — run pnpm build in ${codebude} first`);
}

const types = { ".js": "text/javascript", ".mjs": "text/javascript", ".wasm": "application/wasm",
  ".json": "application/json", ".png": "image/png", ".html": "text/html", ".css": "text/css",
  ".svg": "image/svg+xml", ".txt": "text/plain", ".ttf": "font/ttf", ".ogg": "audio/ogg" };
const server = http.createServer((req, res) => {
  const url = decodeURIComponent(new URL(req.url, "http://x").pathname);
  if (url === "/") {
    res.writeHead(200, { "content-type": "text/html" });
    res.end("<!doctype html><html><body></body></html>");
    return;
  }
  if (url === "/boneyard.zip") {
    res.writeHead(200, { "content-type": "application/zip" });
    fs.createReadStream(zip).pipe(res);
    return;
  }
  if (url.startsWith("/ide/")) {
    const file = path.join(ide, url.slice("/ide/".length));
    if (file.startsWith(ide + path.sep) && fs.existsSync(file) && fs.statSync(file).isFile()) {
      res.writeHead(200, { "content-type": types[path.extname(file)] ?? "application/octet-stream" });
      fs.createReadStream(file).pipe(res);
      return;
    }
  }
  res.writeHead(404).end("not found");
});
await new Promise(r => server.listen(0, "127.0.0.1", r));
const base = `http://127.0.0.1:${server.address().port}`;
console.log(`zip:    ${zip}\nide:    ${ide}\nserver: ${base}`);

const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1100, height: 700 } });
const problems = [];
page.on("pageerror", e => problems.push("pageerror: " + e.message));
page.on("console", m => { if (m.type() === "error") problems.push("console: " + m.text()); });

await page.goto(base + "/");
const imported = await page.evaluate(async () => {
  const mod = await import("/ide/standalone/codebude-ide.js");
  const project = await mod.readProject(await (await fetch("/boneyard.zip")).blob());
  if (!project) return { ok: false };
  document.body.innerHTML = "";
  const element = document.createElement("codebude-ide");
  element.setAttribute("libraries", "scratch");
  element.setAttribute("lang", "en");
  element.style.height = "640px";
  document.body.append(element);
  element.open(project);
  window.__ide = element;
  return { ok: true, files: Object.keys(project.files).length, assets: Object.keys(project.assets).length };
});
console.log("import:", JSON.stringify(imported));
if (!imported.ok) {
  console.log("FAILED: the IDE could not read the zip as a project");
  process.exit(1);
}

// wait until the element is ready, show the main file, then run (fire and forget)
await page.waitForFunction(() => window.__ide?.state?.ready, null, { timeout: 60000 });
await page.evaluate(() => {
  window.__ide.showFile("boneyard/game/Main.java");
  window.__runError = null;
  window.__ide.run().catch(e => { window.__runError = String(e?.stack ?? e); });
});

const started = Date.now();
let last = "";
let canvas = false;
while (Date.now() - started < 240000) {
  await page.waitForTimeout(5000);
  const s = await page.evaluate(() => {
    const st = window.__ide.state;
    // the IDE lives in a shadow root: query there
    const canvas = !!window.__ide.shadowRoot?.querySelector("#stage canvas");
    return { busy: st.busy, running: st.running, errors: st.errors, status: st.status,
      console: (st.console ?? "").slice(-600), runError: window.__runError, canvas };
  });
  const line = JSON.stringify({ busy: s.busy, running: s.running, errors: s.errors, status: s.status, canvas: s.canvas });
  if (line !== last) {
    console.log(`[${((Date.now() - started) / 1000).toFixed(0)}s]`, line);
    last = line;
  }
  if (s.runError) { console.log("run error:", s.runError.slice(0, 2000)); break; }
  if (s.canvas && s.running) { canvas = true; break; }
  if (s.errors > 0 && !s.busy) {
    console.log("compile errors, console tail:", s.console);
    break;
  }
}
await page.waitForTimeout(6000); // let the title screen animate
const state = await page.evaluate(() => {
  const st = window.__ide.state;
  return { running: st.running, errors: st.errors, status: st.status, frames: st.frames,
    console: (st.console ?? "").slice(-1500) };
});
const shot = path.join(root, "dist", "verify-codebude.png");
await page.screenshot({ path: shot });
console.log("canvas:", canvas, "state:", JSON.stringify(state, null, 1));
console.log("screenshot:", shot);

// phase 2: the JSON save path in the browser — a small extra main (not part of the zip)
// that checkpoints a tutorial table, loads it back and checks the shared references.
const saveCheck = `import boneyard.core.run.Tutorial;
import boneyard.game.RunSave;

public class SaveCheck {
  public static void main(String[] args) {
    var run = Tutorial.run();
    var table = Tutorial.table(run);
    table.stage(table.legalMoves(table.hand().get(0)).get(0));
    long score = table.preview().total();
    RunSave.save(table, true, null);
    RunSave save = RunSave.load();
    System.out.println("loaded: " + (save != null));
    if (save != null) {
      System.out.println("same run: " + (save.run() == save.table().run()));
      System.out.println("preview: " + (save.table().preview().total() == score));
      var stone = save.table().pending().get(0).stone();
      System.out.println("shared stone: " + save.run().bag().stream().anyMatch(s -> s == stone));
      System.out.println("tutorial: " + save.tutorial());
    }
    RunSave.clear();
    System.out.println("cleared: " + (RunSave.load() == null));
  }
}`;
await page.evaluate(code => {
  const element = window.__ide;
  const project = { files: { ...element.files, "SaveCheck.java": code }, assets: element.assets ?? {} };
  element.open(project);
}, saveCheck);
await page.waitForFunction(() => window.__ide?.state?.ready, null, { timeout: 60000 });
await page.evaluate(() => {
  window.__ide.showFile("SaveCheck.java");
  window.__ide.run().catch(e => { window.__runError = String(e?.stack ?? e); });
});
let saveOk = false;
const saveStarted = Date.now();
while (Date.now() - saveStarted < 120000) {
  await page.waitForTimeout(3000);
  const s = await page.evaluate(() => ({ console: window.__ide.state.console ?? "", running: window.__ide.state.running,
    busy: window.__ide.state.busy, errors: window.__ide.state.errors, runError: window.__runError }));
  if (s.runError) { console.log("save-check run error:", s.runError.slice(0, 2000)); break; }
  if (s.console.includes("cleared:")) {
    console.log("save-check console:\n" + s.console.slice(-1200));
    saveOk = ["loaded: true", "same run: true", "preview: true", "shared stone: true", "tutorial: true", "cleared: true"]
      .every(line => s.console.includes(line));
    break;
  }
  if (s.errors > 0 && !s.busy) { console.log("save-check compile errors:", s.console.slice(-1500)); break; }
}
console.log("save-check:", saveOk ? "OK" : "FAILED");

if (problems.length) {
  console.log("PROBLEMS:");
  for (const p of problems.slice(0, 20)) console.log("  " + p.slice(0, 400));
}
await browser.close();
server.close();
process.exit(canvas && saveOk && problems.length === 0 ? 0 : 1);
