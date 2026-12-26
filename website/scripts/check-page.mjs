/**
 * Opens the built home page in a real browser and scrolls through it. The clock and the
 * phone must show the same time, also when the pictures load slowly, and no window size
 * may scroll sideways. Run `npm run build` first.
 *
 *   CHROME=/path/to/chrome npm run check:page
 */
import { spawn } from 'node:child_process';
import { existsSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { extname, join, normalize } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';

const chrome = process.env.CHROME ?? 'google-chrome';
const dist = join(process.cwd(), 'dist');
const sizes = [[1440, 900], [390, 844], [360, 640], [820, 1180], [800, 360]];
const types = { '.html': 'text/html', '.css': 'text/css', '.js': 'text/javascript', '.webp': 'image/webp', '.png': 'image/png', '.ttf': 'font/ttf' };
const timeLimit = 60_000;

if (!existsSync(join(dist, 'index.html'))) throw new Error('website/dist does not exist; run npm run build first');

let frameDelay = 0;
const server = createServer(async (request, response) => {
  const path = normalize(new URL(request.url, 'http://localhost').pathname.replace(/^\/ocho\/?/, '')) || 'index.html';
  const file = join(dist, path === '.' ? 'index.html' : path);
  if (!file.startsWith(dist) || !existsSync(file)) return response.writeHead(404).end();
  if (path.startsWith('screens')) await sleep(frameDelay);
  response.writeHead(200, { 'content-type': types[extname(file)] ?? 'application/octet-stream', 'cache-control': 'no-store' }).end(readFileSync(file));
});
await new Promise((resolve) => { server.listen(0, '127.0.0.1', resolve); });
const page = `http://127.0.0.1:${server.address().port}/ocho/`;

const profile = mkdtempSync(join(tmpdir(), 'ocho-page-'));
const browser = spawn(chrome, ['--headless', '--remote-debugging-port=0', '--hide-scrollbars', `--user-data-dir=${profile}`, 'about:blank'], { stdio: ['ignore', 'ignore', 'pipe'] });
const errors = [];
let exitCode = 1;

async function stop() {
  browser.kill('SIGKILL');
  server.close();
  server.closeAllConnections();
  await sleep(200); // The helper processes of the browser write a little longer.
  rmSync(profile, { recursive: true, force: true, maxRetries: 5 });
}
const watchdog = setTimeout(async () => {
  console.error(`- no result after ${timeLimit / 1000} s`);
  await stop();
  process.exit(1);
}, timeLimit);

/** Connects to the first tab over the DevTools protocol. */
async function connect() {
  const address = await new Promise((resolve, reject) => {
    let output = '';
    browser.on('error', () => reject(new Error(`cannot start ${chrome}; set CHROME to a Chrome or Chromium binary`)));
    browser.on('exit', () => reject(new Error(`${chrome} stopped: ${output}`)));
    browser.stderr.on('data', (data) => {
      output += data;
      const match = /ws:\/\/([^/]+)\//.exec(output);
      if (match) resolve(match[1]);
    });
  });
  const [tab] = (await (await fetch(`http://${address}/json`)).json()).filter(({ type }) => type === 'page');
  const socket = new WebSocket(tab.webSocketDebuggerUrl);
  await new Promise((resolve) => { socket.onopen = resolve; });
  const waiting = new Map();
  let last = 0;
  socket.onmessage = ({ data }) => {
    const message = JSON.parse(data);
    if (message.id) waiting.get(message.id)(message.result ?? message);
    if (message.method === 'Runtime.exceptionThrown') errors.push(`script error: ${message.params.exceptionDetails.exception?.description}`);
  };
  return (method, params = {}) => new Promise((resolve) => {
    last += 1;
    waiting.set(last, resolve);
    socket.send(JSON.stringify({ id: last, method, params }));
  });
}

try {
  const send = await connect();
  const run = async (expression) => {
    const { result } = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
    return result.value;
  };
  const open = async (width, height) => {
    await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false });
    await send('Page.navigate', { url: page });
    for (let tries = 0; tries < 50 && !(await run(`location.href === '${page}' && document.readyState === 'complete'`)); tries += 1) await sleep(100);
    await run(`document.documentElement.style.scrollBehavior = 'auto'`);
  };
  const scrollTo = (y) => run(`new Promise((done) => { scrollTo(0, ${y}); requestAnimationFrame(() => requestAnimationFrame(done)); })`);
  /** The clock of each panel, with the time in the name of its frame, such as work-07.webp. */
  const pairs = () => run(`[...document.querySelectorAll('[data-frames]')].map((panel) => [panel.querySelector('[data-clock-face]').textContent, '0:' + /(\\d\\d)\\.webp$/.exec(panel.querySelector('[data-frame]').src)[1]])`);
  const compare = (where, found) => {
    for (const [index, [clock, phone]] of found.entries()) {
      if (clock !== phone) errors.push(`${where}: clock panel ${index + 1} shows ${clock}, its phone shows ${phone}`);
    }
  };

  await send('Runtime.enable');
  await send('Page.enable');

  for (const [width, height] of sizes) {
    await open(width, height);
    const sideways = await run('document.documentElement.scrollWidth - innerWidth');
    if (sideways > 0) errors.push(`${width}x${height}: the page is ${sideways} px too wide`);

    const seen = new Set();
    const length = await run('document.documentElement.scrollHeight');
    for (let y = 0; y < length; y += height / 10) {
      await scrollTo(y);
      const found = await pairs();
      compare(`${width}x${height} at ${Math.round(y)} px`, found);
      for (const [index, [clock]] of found.entries()) seen.add(`${index} ${clock}`);
    }
    if (height >= 540 && seen.size < 20) errors.push(`${width}x${height}: the clocks showed only ${seen.size} times`);
  }

  frameDelay = 200;
  await open(1440, 900);
  await scrollTo(6100);
  compare('slow pictures, just after a jump', await pairs());
  let late = await pairs();
  for (let tries = 0; tries < 80 && late[2][0] === '0:19'; tries += 1) {
    await sleep(100);
    late = await pairs();
  }
  compare('slow pictures, after they load', late);
  if (late[2][0] === '0:19') errors.push('slow pictures: the clock did not move after they loaded');

  exitCode = errors.length > 0 ? 1 : 0;
} catch (error) {
  errors.push(error.message);
}

clearTimeout(watchdog);
await stop();
if (errors.length > 0) console.error(errors.slice(0, 20).map((error) => `- ${error}`).join('\n'));
else console.log(`The clock and the phone agree at ${sizes.length} window sizes and with slow pictures.`);
process.exit(exitCode);
