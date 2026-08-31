// Cloudflare Worker: CORS proxy for the adsb.lol ADS-B feed.
//
// adsb.lol serves the data we want but sends no Access-Control-Allow-Origin,
// so the browser cannot call it directly from index.html. This Worker sits in
// between, adds the CORS headers, and caches each point query for a few seconds
// so several open tabs do not hammer the upstream.
//
// Deploy:
//   npm i -g wrangler
//   wrangler deploy worker/adsb-proxy.js --name adsb-proxy --compatibility-date 2026-08-31
// Then paste the resulting https://adsb-proxy.<subdomain>.workers.dev URL into
// TFC_PROXY_URL in index.html.
//
// Usage: GET /?lat=25.0375&lon=121.5637&range=150

const UPSTREAM = 'https://api.adsb.lol/v2/point';
const MAX_RANGE_NM = 250;
const CACHE_TTL_S = 10;

// adsb.lol rejects generic User-Agents with 403 "include valid contact info".
// Put your own project URL or e-mail here.
const USER_AGENT = 'airforce-g1000-pwa/1.0 (+https://github.com/akirajnn/airforce)';

// Lock this down to your own site once deployed, e.g. ['https://akirajnn.github.io'].
// '*' keeps it working from file:// and localhost while developing.
const ALLOWED_ORIGINS = '*';

function corsHeaders(origin) {
  const allow = ALLOWED_ORIGINS === '*'
    ? '*'
    : (ALLOWED_ORIGINS.includes(origin) ? origin : ALLOWED_ORIGINS[0]);
  return {
    'Access-Control-Allow-Origin': allow,
    'Access-Control-Allow-Methods': 'GET, OPTIONS',
    'Vary': 'Origin',
  };
}

function json(body, status, origin, extra) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      'Content-Type': 'application/json',
      ...corsHeaders(origin),
      ...extra,
    },
  });
}

export default {
  async fetch(request) {
    const origin = request.headers.get('Origin') || '';

    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders(origin) });
    }
    if (request.method !== 'GET') {
      return json({ error: 'method not allowed' }, 405, origin);
    }

    const q = new URL(request.url).searchParams;
    const lat = Number(q.get('lat'));
    const lon = Number(q.get('lon'));
    const range = Number(q.get('range'));

    if (!Number.isFinite(lat) || Math.abs(lat) > 90 ||
        !Number.isFinite(lon) || Math.abs(lon) > 180 ||
        !Number.isFinite(range) || range <= 0) {
      return json({ error: 'bad lat/lon/range' }, 400, origin);
    }

    // Rounding the position also collapses nearby clients onto one cache entry.
    const url = `${UPSTREAM}/${lat.toFixed(2)}/${lon.toFixed(2)}/${Math.min(Math.round(range), MAX_RANGE_NM)}`;
    const cacheKey = new Request(url, { method: 'GET' });
    const cache = caches.default;

    let upstream = await cache.match(cacheKey);
    let cacheStatus = 'HIT';

    if (!upstream) {
      cacheStatus = 'MISS';
      try {
        upstream = await fetch(url, {
          headers: { 'Accept': 'application/json', 'User-Agent': USER_AGENT },
        });
      } catch (e) {
        return json({ ac: [], error: 'upstream unreachable' }, 502, origin);
      }
      if (!upstream.ok) {
        return json({ ac: [], error: `upstream ${upstream.status}` }, 502, origin);
      }
      upstream = new Response(upstream.body, upstream);
      upstream.headers.set('Cache-Control', `public, max-age=${CACHE_TTL_S}`);
      await cache.put(cacheKey, upstream.clone());
    }

    const out = new Response(upstream.body, upstream);
    for (const [k, v] of Object.entries(corsHeaders(origin))) out.headers.set(k, v);
    out.headers.set('X-Proxy-Cache', cacheStatus);
    return out;
  },
};
