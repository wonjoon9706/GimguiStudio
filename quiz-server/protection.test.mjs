import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, dirname } from 'node:path';
import { protection } from './protection.mjs';
import { createQuizServer } from './server.mjs';

const req = (ip = '1.2.3.4') => ({ socket: { remoteAddress: ip }, headers: {} });
function ledger(t) {
  const dir = mkdtempSync(join(tmpdir(), 'potquest-'));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const file = join(dir, 'usage.json');
  writeFileSync(file, JSON.stringify({ version: 1, total: 0, day: '', daily: 0, odii: 0, clients: {} }));
  return file;
}
test('paid attempts survive restart, failures consume budget, next day does not reset total', t => {
  const file = ledger(t);
  const now = () => Date.UTC(2026, 10, 15);
  protection({ file, maxTotal: 1, now }).reserve(req(), 'quiz');
  assert.throws(() => protection({ file, maxTotal: 1, now }).reserve(req(), 'quiz'), /GENERATION_LIMIT/);
  assert.throws(() => protection({ file, maxTotal: 1, now: () => now() + 86400000 }).reserve(req(), 'quiz'), /GENERATION_LIMIT/);
  writeFileSync(file, 'broken');
  assert.throws(() => protection({ file }));
  assert.throws(() => protection({ file: file + '.missing' }));
});
test('IP/hour, daily/global limits and spoofed forwarding headers', () => {
  const guard = protection();
  const a = req();
  for (let i = 0; i < 5; i++) guard.reserve(a, 'quiz');
  a.headers['x-forwarded-for'] = '5.6.7.8';
  assert.throws(() => guard.reserve(a, 'quiz'), /CLIENT_LIMIT/);
  const day = protection({ maxDaily: 1 });
  day.reserve(req('a'), 'quiz');
  assert.throws(() => day.reserve(req('b'), 'quiz'), /DAILY_LIMIT/);
  const rates = protection();
  for (let i = 0; i < 10; i++) rates.rate(a, 'quiz');
  assert.throws(() => rates.rate(a, 'quiz'), /RATE_LIMIT/);
});
test('storage failure blocks provider reservation', t => {
  const file = ledger(t);
  const guard = protection({ file });
  rmSync(dirname(file), { recursive: true, force: true });
  assert.throws(() => guard.reserve(req(), 'quiz'), /USAGE_STORAGE_UNAVAILABLE/);
});
test('public mode requires durable ledger and server-side Odii key', () => {
  assert.throws(() => createQuizServer({ publicDemo: true }), /PUBLIC_DEMO_REQUIRES/);
});
test('Odii whitelist, cached calls, and error responses never expose server key', async t => {
  let calls = 0;
  const s = createQuizServer({ publicDemo: true, usageFile: ledger(t), odiiKey: 'fixture-odii-secret',
    fetchImpl: async url => {
      calls++;
      assert.equal(url.origin, 'https://apis.data.go.kr');
      assert.equal(url.searchParams.get('serviceKey'), 'fixture-odii-secret');
      return new Response(JSON.stringify({ response: { header: { resultCode: '0000' }, body: { items: { item:
        [{ stid: '1', title: 'test', audioUrl: 'https://example.com/a.mp3', debugKey: 'fixture-odii-secret' }] } } } }));
    } });
  await new Promise(resolve => s.listen(0, '127.0.0.1', resolve));
  t.after(() => new Promise(resolve => s.close(resolve)));
  const base = 'http://127.0.0.1:' + s.address().port;
  for (let i = 0; i < 2; i++) {
    const r = await fetch(base + '/odii/storyLocationBasedList?mapX=129&mapY=35&radius=5000');
    assert.equal(r.status, 200);
    assert.ok(!(await r.text()).includes('fixture-odii-secret'));
  }
  assert.equal(calls, 1);
  for (const path of ['/odii/storySearchList?keyword=x&serviceKey=inject',
    '/odii/storyLocationBasedList?mapX=999&mapY=35', '/odii/storySearchList?keyword=x&keyword=y',
    '/odii/http://example.com']) assert.ok((await fetch(base + path)).status >= 400);
  assert.equal(calls, 1);
});
