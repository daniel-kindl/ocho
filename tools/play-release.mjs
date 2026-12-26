/**
 * Sends one release to Google Play: the bundle, its release notes, the description, the video link and the store images.
 *
 *   PLAY_SERVICE_ACCOUNT_JSON=... node tools/play-release.mjs <app.aab> <version> <draft|completed> <assets>
 *
 * <assets> is the docs/play-store folder of the released version.
 *
 * Everything goes into one edit. Google Play changes nothing before the commit at the end, so
 * a failure on the way leaves the store as it was. Only a lost answer to the commit itself
 * leaves the result open.
 */
import { createSign } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const packageName = 'dev.danielkindl.ocho';
const [bundlePath, version, status, assets] = process.argv.slice(2);
if (!/^\d+\.\d+\.\d+$/.test(version ?? '') || !['draft', 'completed'].includes(status) || !assets) {
  throw new Error('Usage: node tools/play-release.mjs <app.aab> <version> <draft|completed> <assets>');
}

const images = {
  featureGraphic: ['ocho-feature-graphic-1024x500'],
  phoneScreenshots: ['screenshot-01-work', 'screenshot-02-setup', 'screenshot-03-rounds', 'screenshot-04-home', 'screenshot-05-modes', 'screenshot-06-done'],
  sevenInchScreenshots: ['tablet-7-home', 'tablet-7-setup', 'tablet-7-work'],
  tenInchScreenshots: ['tablet-10-home', 'tablet-10-setup', 'tablet-10-work'],
};

// Read every local file first: a missing one must stop the release before the first request.
const bundle = readFileSync(bundlePath);
const notes = readFileSync(join(assets, 'release-notes.txt'), 'utf8').trim();
if (notes.length === 0 || notes.length > 500) throw new Error(`The release notes have ${notes.length} characters; Google Play takes 1 to 500`);
const fullDescription = readFileSync(join(assets, 'description.txt'), 'utf8').trim();
if (fullDescription.length === 0 || fullDescription.length > 4000) throw new Error(`The description has ${fullDescription.length} characters; Google Play takes 1 to 4000`);
const video = readFileSync(join(assets, 'video.txt'), 'utf8').trim();
if (!/^https:\/\/www\.youtube\.com\/watch\?v=[\w-]{11}$/.test(video)) throw new Error(`${video} is not a plain link to a YouTube video`);
const files = Object.entries(images).map(([type, names]) => [type, names.map((name) => readFileSync(join(assets, `${name}.png`)))]);

const account = JSON.parse(process.env.PLAY_SERVICE_ACCOUNT_JSON);
const host = process.env.PLAY_API ?? 'https://androidpublisher.googleapis.com';

async function send(method, url, { body, type = 'application/json', token } = {}) {
  const response = await fetch(url, {
    method,
    headers: { ...(body && { 'content-type': type }), ...(token && { authorization: `Bearer ${token}` }) },
    body,
    signal: AbortSignal.timeout(180_000),
  });
  const text = await response.text();
  if (!response.ok) {
    throw Object.assign(new Error(`${method} ${new URL(url).pathname}: ${response.status} ${text}`), { status: response.status, refused: response.status < 500 });
  }
  return text ? JSON.parse(text) : {};
}

async function accessToken() {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  const claim = `${encode({ alg: 'RS256', typ: 'JWT' })}.${encode({
    iss: account.client_email,
    scope: 'https://www.googleapis.com/auth/androidpublisher',
    aud: account.token_uri,
    iat: now,
    exp: now + 3600,
  })}`;
  const signature = createSign('RSA-SHA256').update(claim).sign(account.private_key, 'base64url');
  const body = new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion: `${claim}.${signature}` });
  return (await send('POST', account.token_uri, { body: body.toString(), type: 'application/x-www-form-urlencoded' })).access_token;
}

const token = await accessToken();
const application = `androidpublisher/v3/applications/${packageName}/edits`;
const call = (method, path, body) => send(method, `${host}/${application}${path}`, { body: body && JSON.stringify(body), token });
const upload = (path, body, type) => send('POST', `${host}/upload/${application}${path}?uploadType=media`, { body, type, token });

const { id } = await call('POST', '', {});
try {
  const { defaultLanguage } = await call('GET', `/${id}/details`);
  const { versionCode } = await upload(`/${id}/bundles`, bundle, 'application/octet-stream');
  console.log(`Bundle: version code ${versionCode}`);

  await call('PUT', `/${id}/tracks/production`, {
    track: 'production',
    releases: [{ name: version, versionCodes: [String(versionCode)], status, releaseNotes: [{ language: defaultLanguage, text: notes }] }],
  });
  console.log(`Production: ${version}, ${status}`);

  // PATCH keeps the title and the short description, which are changed in Play Console.
  await call('PATCH', `/${id}/listings/${defaultLanguage}`, { fullDescription, video });
  console.log(`Description and video, ${defaultLanguage}`);

  for (const [type, pictures] of files) {
    await call('DELETE', `/${id}/listings/${defaultLanguage}/${type}`);
    // One after the other: the store shows them in the order of the upload.
    for (const picture of pictures) await upload(`/${id}/listings/${defaultLanguage}/${type}`, picture, 'image/png');
    console.log(`Images, ${defaultLanguage}: ${pictures.length} ${type}`);
  }
} catch (error) {
  await call('DELETE', `/${id}`).catch(() => {});
  throw error;
}

/** Google Play can refuse to start the review itself, for example after it rejected a change. */
async function commit() {
  try {
    await call('POST', `/${id}:commit`);
    return 'Sent to Google Play for review';
  } catch (error) {
    if (error.status !== 400 || !error.message.includes('set the query parameter changesNotSentForReview to true')) throw error;
  }
  await call('POST', `/${id}:commit?changesNotSentForReview=true`);
  return 'Saved in Google Play, NOT in review yet. Send it for review in Play Console, under Publishing overview';
}

try {
  console.log(await commit());
} catch (error) {
  if (error.refused) {
    await call('DELETE', `/${id}`).catch(() => {});
    throw error;
  }
  throw new Error('No clear answer to the commit. The release can be in Google Play: look in Play Console before you start again', { cause: error });
}
