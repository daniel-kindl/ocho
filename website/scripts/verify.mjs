import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join, relative } from 'node:path';

const dist = join(process.cwd(), 'dist');
const siteOrigin = 'https://daniel-kindl.github.io';
const siteOrigins = new Set([siteOrigin, 'https://danielkindl.dev']);
const basePath = '/ocho';
const supportEmail = 'support@danielkindl.dev';
const socialImage = 'social/ocho-social-1200x630.png';
const expectedPages = [
  'index.html',
  'privacy-policy.html',
];
const trackingPattern = /(?:google-analytics|googletagmanager|gtag\s*\(|plausible\.io|matomo|umami|hotjar|segment\.com|mixpanel|clarity\.ms|static\.cloudflareinsights\.com|beacon\.min\.js)/i;
const errors = [];

function filesUnder(directory) {
  if (!existsSync(directory)) return [];
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name);
    return entry.isDirectory() ? filesUnder(path) : [path];
  });
}

function fail(message) {
  errors.push(message);
}

function attributeValue(tag, name) {
  return new RegExp(`\\b${name}=["']([^"']*)["']`, 'i').exec(tag)?.[1];
}

function metaContent(html, name, value) {
  const escapedValue = value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const tag = new RegExp(`<meta\\s+[^>]*${name}=["']${escapedValue}["'][^>]*>`, 'i').exec(html)?.[0];
  return tag ? /\bcontent=["']([^"']+)["']/i.exec(tag)?.[1] : undefined;
}

function canonicalHref(html) {
  const tag = /<link\s+[^>]*rel=["']canonical["'][^>]*>/i.exec(html)?.[0];
  return tag ? /\bhref=["']([^"']+)["']/i.exec(tag)?.[1] : undefined;
}

function expectedCanonical(file) {
  const page = file === 'index.html' ? '' : file;
  return `${siteOrigin}${basePath}/${page}`;
}

function isInternalSiteUrl(url) {
  return siteOrigins.has(url.origin)
    && (url.pathname === basePath || url.pathname.startsWith(`${basePath}/`));
}

function verifyExternalAnchorTargets(html, pageFile) {
  for (const match of html.matchAll(/<a\b[^>]*>/gi)) {
    const tag = match[0];
    const href = attributeValue(tag, 'href');
    if (!href || !/^https?:\/\//i.test(href)) continue;

    let url;
    try {
      url = new URL(href);
    } catch {
      continue;
    }
    if (isInternalSiteUrl(url)) continue;

    const target = attributeValue(tag, 'target');
    const rel = new Set((attributeValue(tag, 'rel') ?? '').toLowerCase().split(/\s+/).filter(Boolean));
    if (target !== '_blank') fail(`${pageFile}: external link must use target="_blank": ${href}`);
    if (!rel.has('noopener') || !rel.has('noreferrer')) {
      fail(`${pageFile}: external link must use rel="noopener noreferrer": ${href}`);
    }
  }
}

/** Mail to a wrong address is lost, and nobody sees an error. */
function verifySupportEmail(html, pageFile) {
  for (const [address] of html.matchAll(/[\w.+-]+@[\w-]+(?:\.[\w-]+)+/g)) {
    if (address !== supportEmail) fail(`${pageFile}: email address is ${address}, expected ${supportEmail}`);
  }
  const links = [...html.matchAll(/<a\s(?:[^>]*\s)?href=["']mailto:([^"'?]+)/gi)].map((match) => match[1]);
  if (pageFile === 'privacy-policy.html' && !links.includes(supportEmail)) {
    fail(`${pageFile}: link to ${supportEmail} is missing`);
  }
}

/** A file from another host shows that host each visitor, which the site promises not to do. */
function verifyNoRemoteFiles(html, pageFile) {
  for (const match of html.matchAll(/<(?:img|script|iframe|source|video|audio|link)\b[^>]*>/gi)) {
    const tag = match[0];
    if (/^<link/i.test(tag) && /\brel=["']canonical["']/i.test(tag)) continue;
    for (const name of ['src', 'srcset', 'href']) {
      const value = attributeValue(tag, name) ?? '';
      for (const file of name === 'srcset' ? value.split(',') : [value]) verifyLocalFile(file.trim(), pageFile);
    }
  }
}

function verifyLocalFile(file, source) {
  if (/^(?:https?:)?\/\//i.test(file) && !file.startsWith(`${siteOrigin}${basePath}/`)) {
    fail(`${source}: file from another host: ${file}`);
  }
}

/** The README shows files of the repository. */
function verifyReadmeImages() {
  const repository = join(process.cwd(), '..');
  const readme = readFileSync(join(repository, 'README.md'), 'utf8');
  for (const match of readme.matchAll(/<img\s+[^>]*src="([^"]+)"/gi)) {
    if (!/^https?:/i.test(match[1]) && !existsSync(join(repository, match[1]))) fail(`README.md: missing image ${match[1]}`);
  }
}

function distPathForUrl(raw, pageFile) {
  if (!raw || raw.startsWith('#') || raw.startsWith('data:') || raw.startsWith('mailto:') || raw.startsWith('tel:') || raw.startsWith('javascript:')) return null;

  let url;
  try {
    const pageUrl = new URL(`${siteOrigin}${basePath}/${pageFile === 'index.html' ? '' : pageFile}`);
    url = new URL(raw, pageUrl);
  } catch {
    fail(`${pageFile}: invalid URL ${raw}`);
    return null;
  }

  if (url.origin !== siteOrigin) return null;
  if (url.pathname !== basePath && !url.pathname.startsWith(`${basePath}/`)) {
    fail(`${pageFile}: internal URL is outside ${basePath}: ${raw}`);
    return null;
  }

  let path = url.pathname.slice(basePath.length).replace(/^\//, '');
  if (!path || path.endsWith('/')) path = `${path}index.html`;
  return join(dist, path);
}

if (!existsSync(dist)) fail('website/dist does not exist; run npm run build first');

for (const page of expectedPages) {
  const path = join(dist, page);
  if (!existsSync(path)) {
    fail(`missing production page: ${page}`);
    continue;
  }

  const html = readFileSync(path, 'utf8');
  const canonical = canonicalHref(html);
  if (canonical !== expectedCanonical(page)) {
    fail(`${page}: canonical URL is ${canonical ?? 'missing'}, expected ${expectedCanonical(page)}`);
  }

  const canonicalTags = html.match(/<link\s+rel=["']canonical["'][^>]*>/gi) ?? [];
  if (canonicalTags.length !== 1) fail(`${page}: expected exactly one canonical link`);

  const expectedImage = `${siteOrigin}${basePath}/${socialImage}`;
  if (metaContent(html, 'property', 'og:image') !== expectedImage) {
    fail(`${page}: OpenGraph image is missing or incorrect`);
  }
  if (metaContent(html, 'name', 'twitter:image') !== expectedImage) {
    fail(`${page}: Twitter image is missing or incorrect`);
  }
  if (metaContent(html, 'name', 'twitter:card') !== 'summary_large_image') {
    fail(`${page}: Twitter card is not summary_large_image`);
  }

  verifyExternalAnchorTargets(html, page);
  verifyNoRemoteFiles(html, page);
  verifySupportEmail(html, page);

  const references = [...html.matchAll(/\b(?:href|src)=["']([^"']+)["']/gi)].map((match) => match[1]);
  for (const match of html.matchAll(/\bdata-frames=["']([^"']+)["']/gi)) {
    const frames = match[1].split(' ');
    for (const frame of frames) verifyLocalFile(frame, page);
    references.push(...frames);
  }
  for (const reference of references) {
    const target = distPathForUrl(reference, page);
    if (target && !existsSync(target)) fail(`${page}: missing referenced output ${reference}`);
  }
}

verifyReadmeImages();

const socialPath = join(dist, socialImage);
if (!existsSync(socialPath)) {
  fail(`missing social image: ${socialImage}`);
} else {
  const bytes = readFileSync(socialPath);
  const isPng = bytes.length >= 24 && bytes.readUInt32BE(0) === 0x89504e47 && bytes.readUInt32BE(4) === 0x0d0a1a0a;
  const width = isPng ? bytes.readUInt32BE(16) : 0;
  const height = isPng ? bytes.readUInt32BE(20) : 0;
  if (!isPng || width !== 1200 || height !== 630) fail(`social image must be a 1200x630 PNG, got ${width}x${height}`);
}

for (const file of filesUnder(dist)) {
  const extension = file.split('.').pop()?.toLowerCase();
  if (!['html', 'js', 'css'].includes(extension)) continue;
  const contents = readFileSync(file, 'utf8');
  if (trackingPattern.test(contents)) {
    fail(`${relative(dist, file)}: known tracking script or beacon found in production output`);
  }

  if (extension === 'css') {
    for (const match of contents.matchAll(/url\(["']?([^"')]+)["']?\)/gi)) {
      const sourcePath = relative(dist, file).replace(/\\/g, '/');
      verifyLocalFile(match[1], sourcePath);
      const target = distPathForUrl(match[1], sourcePath);
      if (target && !existsSync(target)) fail(`${relative(dist, file)}: missing referenced asset ${match[1]}`);
    }
  }
}

if (errors.length > 0) {
  console.error(errors.map((error) => `- ${error}`).join('\n'));
  process.exit(1);
}

console.log(`Verified ${expectedPages.length} production pages, canonical metadata, social metadata, assets, links, external-link behavior, and tracking-script absence.`);
