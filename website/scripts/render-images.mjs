/**
 * Renders the images of the README, the social card and the Google Play listing from the
 * app captures in docs/images/captures.
 *
 *   CHROME=/path/to/chrome npm run images
 */
import { execFile } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { promisify } from 'node:util';

const run = promisify(execFile);
const chrome = process.env.CHROME ?? 'google-chrome';
const repository = resolve(import.meta.dirname, '../..');
const fonts = join(repository, 'website/src/assets/fonts');
const captures = join(repository, 'docs/images/captures');

const base64 = (path) => readFileSync(path).toString('base64');
const capture = (name) => `data:image/png;base64,${base64(join(captures, `${name}.png`))}`;

const style = `
  @font-face { font-family: Space; font-weight: 300 700; src: url(data:font/ttf;base64,${base64(join(fonts, 'space_grotesk.ttf'))}); }
  * { box-sizing: border-box; margin: 0; }
  body { position: relative; overflow: hidden; font-family: Space; font-weight: 700; letter-spacing: -.035em; line-height: 1; }
  .prepare { background: #e8a317; color: #0c110f; }
  .work { background: #d13b40; color: #fff; }
  .rest { background: #b0d8be; color: #0c110f; }
  .complete { background: #7160e3; color: #fff; }
  .phone { background: #0c110f; }
  .phone img { display: block; width: 100%; }
  .clock { line-height: .8; letter-spacing: -.045em; font-feature-settings: 'tnum'; white-space: nowrap; }
  .strip { display: flex; gap: .16em; }
  .strip i { flex: 1; border-radius: .2em; background: #d13b40; }
  .strip .r { background: #fff; }
`;

const phone = (name, width, extra = '') => {
  const border = Math.round(width * 0.026);
  const radius = Math.round(width * 0.125);
  return `<div class="phone" style="width:${width}px;padding:${border}px;border-radius:${radius}px;${extra}"><img style="border-radius:${radius - border}px" src="${capture(name)}"></div>`;
};

const strip = (bars) => `<div class="strip" style="height:104px;font-size:44px;margin-top:28px">${bars.map((length) => `<i class="${length < 0 ? 'r' : ''}" style="flex-grow:${Math.abs(length)}"></i>`).join('')}</div>`;

/** A store screenshot: one headline and one screen. */
const store = (file, phase, title, name) => ({
  file: `docs/play-store/${file}.png`,
  size: [1080, 1920],
  phase,
  body: `<h1 style="padding:96px 72px 0;font-size:116px">${title}</h1>${phone(name, 760, 'position:absolute;top:436px;left:160px')}`,
});

const tablet = (inches, screen, phase, title) => ({
  file: `docs/play-store/tablet-${inches}-${screen}.png`,
  size: [1200, 1920],
  phase,
  body: `<h1 style="padding:84px 80px 0;font-size:112px;white-space:nowrap">${title}</h1><div class="phone" style="position:absolute;top:290px;left:100px;width:1000px;padding:20px;border-radius:56px"><img style="border-radius:36px" src="${capture(`tablet-${inches}-${screen}`)}"></div>`,
});

const tabletSet = (inches) => [
  tablet(inches, 'home', 'prepare', 'Start with one tap.'),
  tablet(inches, 'setup', 'rest', 'Set it on the timer.'),
  tablet(inches, 'work', 'work', 'Red means work.'),
];

const readme = (name) => ({
  file: `docs/images/${name}.png`,
  size: [480, 948],
  phase: '',
  body: phone(name, 480),
});

const images = [
  {
    file: 'website/public/social/ocho-social-1200x630.png',
    size: [1200, 630],
    phase: 'work',
    body: `<div class="clock" style="position:absolute;left:44px;top:72px;font-size:380px">0:15</div>
      <h1 style="position:absolute;left:60px;bottom:56px;font-size:60px">The interval timer you<br>can read from across<br>the gym.</h1>
      ${phone('work', 300, 'position:absolute;right:56px;top:60px')}`,
  },
  {
    // The search of Google Play cuts 68 px off each side, so the clocks stay well inside.
    file: 'docs/play-store/ocho-feature-graphic-1024x500.png',
    size: [1024, 500],
    phase: '',
    body: `<div class="work" style="position:absolute;inset:0 512px 0 0"></div><div class="rest" style="position:absolute;inset:0 0 0 512px"></div>
      <div class="clock" style="position:absolute;left:17px;width:512px;top:186px;text-align:center;font-size:160px;color:#fff">0:20</div>
      <div class="clock" style="position:absolute;left:495px;width:512px;top:186px;text-align:center;font-size:160px;color:#0c110f">0:10</div>`,
  },
  store('screenshot-01-work', 'work', 'Red means<br>work.', 'work'),
  store('screenshot-02-setup', 'rest', 'Set it with<br>one thumb.', 'setup'),
  store('screenshot-03-rounds', 'work', 'Count rounds<br>without looking.', 'amrap'),
  store('screenshot-04-home', 'prepare', 'Start with<br>one tap.', 'home'),
  {
    file: 'docs/play-store/screenshot-05-modes.png',
    size: [1080, 1920],
    phase: 'rest',
    body: `<h1 style="padding:96px 72px 0;font-size:116px">Four ways<br>to suffer.</h1><div style="position:absolute;inset:auto 72px 96px;display:grid;gap:76px;font-size:108px">
      <div>EMOM${strip([1, 1, 1, 1, 1, 1])}</div><div>Tabata${strip([2, -1, 2, -1, 2, -1, 2, -1])}</div><div>AMRAP${strip([1])}</div><div>Custom${strip([3, -2, 3, -2, 3])}</div></div>`,
  },
  store('screenshot-06-done', 'complete', 'No account.<br>No tracking.', 'complete'),
  ...tabletSet(7),
  ...tabletSet(10),
  ...['home', 'setup', 'work', 'rest', 'amrap', 'complete'].map(readme),
];

const directory = mkdtempSync(join(tmpdir(), 'ocho-images-'));
try {
  for (const [index, { file, size: [width, height], phase, body }] of images.entries()) {
    const page = join(directory, `${index}.html`);
    writeFileSync(page, `<!doctype html><meta charset="utf-8"><style>${style} body { width: ${width}px; height: ${height}px; }</style><body class="${phase}">${body}</body>`);
    await run(chrome, [
      '--headless', '--hide-scrollbars', '--force-device-scale-factor=1', '--default-background-color=00000000',
      `--window-size=${width},${height}`, `--screenshot=${join(repository, file)}`, `file://${page}`,
    ]);
    console.log(file);
  }
} finally {
  rmSync(directory, { recursive: true });
}
