import { LimitError } from './protection.mjs';
const fail = (status, code) => { throw new LimitError(status, code); };
const allowedFields = ['stid', 'stlid', 'langCode', 'title', 'audioTitle', 'audioUrl', 'imageUrl', 'script', 'playTime'];
export function odiiProxy({ key, fetchImpl, guard, now = Date.now }) {
  const cache = new Map();
  let busy = false;
  return async (req, url) => {
    guard.rate(req, 'odii');
    const operation = url.pathname.slice('/odii/'.length);
    if (!['storyLocationBasedList', 'storySearchList'].includes(operation)) fail(404, 'NOT_FOUND');
    const allowed = operation === 'storySearchList' ? ['keyword'] : ['mapX', 'mapY', 'radius'];
    for (const name of url.searchParams.keys()) {
      if (!allowed.includes(name) || url.searchParams.getAll(name).length !== 1) fail(400, 'INVALID_ODII_QUERY');
    }
    const params = new URLSearchParams();
    if (operation === 'storySearchList') {
      const keyword = url.searchParams.get('keyword')?.trim();
      if (!keyword || keyword.length > 100) fail(400, 'INVALID_KEYWORD');
      params.set('keyword', keyword);
    } else {
      for (const [name, min, max] of [['mapX', -180, 180], ['mapY', -90, 90], ['radius', 1, 20000]]) {
        const raw = url.searchParams.get(name) ?? (name === 'radius' ? '5000' : '');
        if (!raw.trim() || !Number.isFinite(Number(raw)) || Number(raw) < min || Number(raw) > max) fail(400, 'INVALID_COORDINATES');
        params.set(name, String(Number(raw)));
      }
    }
    const cacheKey = operation + '?' + params;
    const hit = cache.get(cacheKey);
    if (hit && hit.expires > now()) return hit.body;
    if (!key) fail(503, 'ODII_NOT_CONFIGURED');
    if (busy) fail(429, 'ODII_BUSY');
    guard.reserve(req, 'odii');
    busy = true;
    try {
      const upstream = new URL('https://apis.data.go.kr/B551011/Odii/' + operation);
      for (const [name, value] of Object.entries({ MobileOS: 'AND', MobileApp: 'POTQUEST', _type: 'json',
        langCode: 'ko', numOfRows: '20', pageNo: '1', serviceKey: key })) upstream.searchParams.set(name, value);
      for (const [name, value] of params) upstream.searchParams.set(name, value);
      const response = await fetchImpl(upstream, { signal: AbortSignal.timeout(12000), redirect: 'error' });
      if (!response.ok) fail(502, 'ODII_UPSTREAM_FAILED');
      // Never forward raw errors/headers: they could echo the serviceKey.
      let length = 0; const chunks = [];
      for await (const chunk of response.body) {
        length += chunk.length;
        if (length > 2 * 1024 * 1024) fail(502, 'ODII_RESPONSE_TOO_LARGE');
        chunks.push(chunk);
      }
      let data;
      try { data = JSON.parse(Buffer.concat(chunks).toString('utf8')); } catch { fail(502, 'ODII_INVALID_RESPONSE'); }
      if (!['00', '0000'].includes(data?.response?.header?.resultCode)) fail(502, 'ODII_UPSTREAM_FAILED');
      const raw = data.response.body?.items?.item;
      const items = (Array.isArray(raw) ? raw : raw && typeof raw === 'object' ? [raw] : []).slice(0, 20)
        .map(item => Object.fromEntries(allowedFields.filter(k => typeof item[k] === 'string' || typeof item[k] === 'number')
          .map(k => [k, item[k]])));
      const body = { response: { header: { resultCode: '0000' }, body: { items: { item: items } } } };
      // Defensive secret scrubbing, including unexpected provider field content.
      if (JSON.stringify(body).includes(key)) fail(502, 'ODII_INVALID_RESPONSE');
      if (cache.size >= 200) cache.delete(cache.keys().next().value);
      cache.set(cacheKey, { body, expires: now() + 3600000 });
      return body;
    } finally { busy = false; }
  };
}
