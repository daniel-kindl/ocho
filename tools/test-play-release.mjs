/** Runs play-release.mjs against a local server in place of Google Play. */
import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import { createVerify, generateKeyPairSync } from 'node:crypto';
import { once } from 'node:events';
import { createServer } from 'node:http';
import { join } from 'node:path';

const { publicKey, privateKey } = generateKeyPairSync('rsa', { modulusLength: 2048 });

/** The answer of Google Play on 2026-12-26. */
const manualReview = 'Changes cannot be sent for review automatically. Please set the query parameter changesNotSentForReview to true.';

async function release({ failAt, dropAt, commitError, status = 'completed' } = {}) {
  const requests = [];
  const server = createServer(async (request, response) => {
    const body = Buffer.concat(await request.toArray()).toString();
    if (request.url === '/token') {
      const [header, claim, signature] = new URLSearchParams(body).get('assertion').split('.');
      assert(createVerify('RSA-SHA256').update(`${header}.${claim}`).verify(publicKey, signature, 'base64url'));
      return response.end('{"access_token":"test"}');
    }
    const name = `${request.method} ${request.url.replace(/^.*\/edits/, '').replace('?uploadType=media', '')}`;
    requests.push({ name, body });
    if (name === dropAt) return request.socket.destroy();
    if (commitError && name === 'POST /E:commit') return response.writeHead(400).end(commitError);
    if (name === failAt) return response.writeHead(403).end('{}');
    return response.end('{"id":"E","defaultLanguage":"en-US","versionCode":19}');
  });
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  const host = `http://127.0.0.1:${server.address().port}`;
  const account = { client_email: 'test@example.invalid', token_uri: `${host}/token`, private_key: privateKey.export({ type: 'pkcs8', format: 'pem' }) };
  const child = spawn(process.execPath, [join(import.meta.dirname, 'play-release.mjs'), import.meta.filename, '3.9.0', status, join(import.meta.dirname, '../docs/play-store')], {
    env: { ...process.env, PLAY_API: host, PLAY_SERVICE_ACCOUNT_JSON: JSON.stringify(account) },
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  const output = Promise.all([child.stdout.toArray(), child.stderr.toArray()]);
  const [exitCode] = await once(child, 'exit');
  server.close();
  return { exitCode, output: Buffer.concat((await output).flat()).toString(), requests, names: requests.map(({ name }) => name) };
}

const [sent, failed, refused, dropped, manual, manualDropped, otherError, draft, invalid] = await Promise.all([
  release(),
  release({ failAt: 'POST /E/listings/en-US/tenInchScreenshots' }),
  release({ failAt: 'POST /E:commit' }),
  release({ dropAt: 'POST /E:commit' }),
  release({ commitError: manualReview }),
  release({ commitError: manualReview, dropAt: 'POST /E:commit?changesNotSentForReview=true' }),
  release({ commitError: 'Invalid request: changesNotSentForReview must not be set.' }),
  release({ status: 'draft' }),
  release({ status: 'all' }),
]);

assert.equal(sent.exitCode, 0);
assert.equal(sent.names.at(-1), 'POST /E:commit');
assert(sent.output.includes('Sent to Google Play for review'));
assert.equal(sent.names.filter((name) => name === 'POST /E/listings/en-US/phoneScreenshots').length, 6);
const [production] = JSON.parse(sent.requests.find(({ name }) => name === 'PUT /E/tracks/production').body).releases;
assert.deepEqual([production.name, production.versionCodes, production.status], ['3.9.0', ['19'], 'completed']);

// Only the text and the video: the title and the short description stay as they are in Play Console.
const listing = JSON.parse(sent.requests.find(({ name }) => name === 'PATCH /E/listings/en-US').body);
assert.deepEqual(Object.keys(listing).sort(), ['fullDescription', 'video']);
assert.match(listing.fullDescription, /^Ocho is an interval workout timer/);
assert.match(listing.video, /^https:\/\/www\.youtube\.com\/watch\?v=[\w-]{11}$/);

assert.equal(failed.exitCode, 1);
assert(!failed.names.includes('POST /E:commit'), 'a failed upload must not reach the store');
assert.equal(failed.names.at(-1), 'DELETE /E');

assert.deepEqual([refused.exitCode, refused.output.includes('look in Play Console')], [1, false]);
assert.deepEqual([dropped.exitCode, dropped.output.includes('look in Play Console')], [1, true]);
assert.equal(refused.names.at(-1), 'DELETE /E');
assert.equal(dropped.names.at(-1), 'POST /E:commit');

assert.deepEqual([manual.exitCode, manual.output.includes('NOT in review yet')], [0, true]);
assert.deepEqual(manual.names.slice(-2), ['POST /E:commit', 'POST /E:commit?changesNotSentForReview=true']);
assert.deepEqual([otherError.exitCode, ...otherError.names.slice(-2)], [1, 'POST /E:commit', 'DELETE /E']);
assert.deepEqual([manualDropped.exitCode, manualDropped.output.includes('look in Play Console')], [1, true]);

assert.equal(JSON.parse(draft.requests.find(({ name }) => name === 'PUT /E/tracks/production').body).releases[0].status, 'draft');
assert.deepEqual([invalid.exitCode, invalid.names], [1, []]);
console.log('The Play release sends one complete edit, or nothing.');
