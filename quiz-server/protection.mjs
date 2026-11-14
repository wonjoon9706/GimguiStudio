import { readFileSync, writeFileSync, renameSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { isIP } from 'node:net';

export class LimitError extends Error {
  constructor(status, code) { super(code); this.status = status; }
}
const reject = code => { throw new LimitError(429, code); };

/** Single server process, one durable host-mounted file. Never reset a corrupt/missing ledger. */
export function protection({ file, maxTotal = 100, maxDaily = 30, now = Date.now, trustProxy = false } = {}) {
  let state = file ? JSON.parse(readFileSync(file, 'utf8')) :
    { version: 1, total: 0, day: '', daily: 0, odii: 0, clients: {} };
  if (state.version !== 1 || !['total', 'daily', 'odii'].every(k => Number.isSafeInteger(state[k]) && state[k] >= 0) ||
      typeof state.day !== 'string' || !state.clients || typeof state.clients !== 'object' || Array.isArray(state.clients))
    throw new Error('INVALID_USAGE_LEDGER');
  for (const value of Object.values(state.clients)) {
    if (!value || !['count', 'hour'].every(k => Number.isSafeInteger(value[k]) && value[k] >= 0))
      throw new Error('INVALID_USAGE_LEDGER');
  }
  if (![maxTotal, maxDaily].every(n => Number.isInteger(n) && n > 0)) throw new Error('INVALID_LIMIT');
  const windows = new Map();
  const identity = req => {
    // Docker gateway is not loopback: trust this header ONLY behind the loopback-bound Caddy deployment.
    const forwarded = req.headers['x-forwarded-for'];
    const ip = trustProxy && typeof forwarded === 'string' && isIP(forwarded.trim()) ?
      forwarded.trim() : req.socket.remoteAddress || 'unknown';
    return createHash('sha256').update(ip).digest('hex');
  };
  const save = next => {
    if (file) {
      try {
        writeFileSync(file + '.tmp', JSON.stringify(next), { mode: 0o600, flush: true });
        renameSync(file + '.tmp', file);
      } catch { throw new LimitError(503, 'USAGE_STORAGE_UNAVAILABLE'); }
    }
    state = next;
  };
  return {
    rate(req, route) {
      const minute = Math.floor(now() / 60000);
      for (const [key, item] of windows) if (item.minute !== minute) windows.delete(key);
      const key = identity(req) + ':' + route;
      if (!windows.has(key) && windows.size >= 4000) reject('RATE_LIMIT');
      const item = windows.get(key) || { minute, count: 0 };
      if (++item.count > (route === 'quiz' ? 10 : 60)) reject('RATE_LIMIT');
      windows.set(key, item);
    },
    reserve(req, route) {
      const day = new Date(now()).toISOString().slice(0, 10); // UTC, documented
      const next = structuredClone(state);
      if (next.day !== day) { next.day = day; next.daily = 0; next.odii = 0; next.clients = {}; }
      if (route === 'odii') {
        if (next.odii >= 800) reject('ODII_DAILY_LIMIT');
        next.odii++;
      } else {
        if (next.total >= maxTotal) reject('GENERATION_LIMIT');
        if (next.daily >= maxDaily) reject('DAILY_LIMIT');
        const key = identity(req), hour = Math.floor(now() / 3600000);
        for (const [id, item] of Object.entries(next.clients)) if (item.hour !== hour) delete next.clients[id];
        const item = next.clients[key] || { hour, count: 0 };
        if (item.count >= 5 || Object.keys(next.clients).length >= 4000) reject('CLIENT_LIMIT');
        item.count++; next.clients[key] = item;
        next.total++; next.daily++;
      }
      save(next); // Reserve BEFORE upstream call; failed/aborted calls consume budget.
    }
  };
}
