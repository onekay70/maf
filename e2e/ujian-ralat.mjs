// Ujian ralat: laluan web pulangkan HTML, laluan /api/** pulangkan JSON problem+json.
// Aplikasi mesti sudah berjalan dengan captcha dan MFA dimatikan:
//   APP_CAPTCHA_ENABLED=false APP_MFA_ENABLED=false
// Jalankan: BASE_URL=http://127.0.0.1:8087 node ujian-ralat.mjs
import { chromium } from 'playwright-core';
import assert from 'node:assert/strict';

const BASE = (process.env.BASE_URL || 'http://127.0.0.1:8087').replace(/\/$/, '');
const LALUAN_LAMA = process.env.E2E_ADMIN_LALUAN || 'admin123';
const LALUAN_BAHARU = process.env.E2E_ADMIN_LALUAN_BAHARU || 'E2eKataLaluan#2026';

let lulus = 0;
function ok(nama) {
  lulus++;
  console.log(`LULUS  ${nama}`);
}

async function baca(res) {
  return { status: res.status, ct: res.headers.get('content-type') || '', teks: await res.text() };
}

async function main() {
  // 1. API tanpa token: JSON 401, bukan kosong, bukan HTML.
  let r = await baca(await fetch(`${BASE}/api/v1/tidak-wujud`, { redirect: 'manual' }));
  let j = JSON.parse(r.teks);
  assert.equal(r.status, 401);
  assert.equal(j.status, 401);
  assert.ok(j.title && j.detail && j.path.startsWith('/api/'), 'JSON 401 mesti ada title/detail/path');
  assert.ok(r.ct.includes('application/problem+json'), 'API mesti problem+json');
  assert.ok(!r.teks.includes('<html'), 'API tidak boleh HTML');
  ok('API tanpa token pulangkan JSON 401');

  // 2. API login dengan data kosong: kekal JSON 400 daripada ApiExceptionHandler.
  r = await baca(await fetch(`${BASE}/api/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{}'
  }));
  j = JSON.parse(r.teks);
  assert.equal(r.status, 400);
  assert.equal(j.detail, 'Data tidak sah');
  ok('API login kosong pulangkan JSON 400');

  // 3. Log masuk web sebagai admin (akaun demo diarahkan tukar kata laluan dahulu).
  const browser = await chromium.launch(
    process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : { channel: 'chrome' }
  );
  const page = await browser.newPage();
  page.setDefaultTimeout(15000);
  try {
    // Cuba kata laluan baharu dahulu (DB digunakan), kemudian lama (DB segar).
    // Setiap cubaan muat semula /login supaya token CSRF baharu.
    async function cuba(pw) {
      await page.goto(`${BASE}/login`);
      await page.fill('input[name="username"]', 'admin');
      await page.fill('input[name="password"]', pw);
      await page.locator('form:has(input[name="password"]) button[type="submit"]').first().click();
      try {
        await page.waitForURL(/\/wajib-tukar-kata-laluan|\/dashboard|\/login\?error/, { timeout: 15000 });
      } catch { return null; }
      return page.url().includes('/login?error') ? null : pw;
    }
    let pwDiguna = null;
    for (const pw of [LALUAN_BAHARU, LALUAN_LAMA]) {
      pwDiguna = await cuba(pw);
      if (pwDiguna) break;
    }
    assert.ok(pwDiguna, 'log masuk web gagal untuk kedua-dua kata laluan');
    if (page.url().includes('wajib-tukar')) {
      await page.fill('input[name="kataLaluanSemasa"]', pwDiguna);
      await page.fill('input[name="kataLaluanBaharu"]', LALUAN_BAHARU);
      await page.fill('input[name="sahihKataLaluanBaharu"]', LALUAN_BAHARU);
      await page.locator('.btn-primary[type="submit"]').click();
      await page.waitForURL(/\/dashboard/);
    }
    ok('log masuk sebagai pengguna sah');

    // 4. Web 404 selepas log masuk: kekal HTML dengan gaya MyApp.
    const resp = await page.goto(`${BASE}/halaman-web-tidak-wujud`);
    assert.equal(resp.status(), 404);
    const kod = (await page.locator('.kod-ralat').textContent()).trim();
    const tajuk = (await page.locator('h1').textContent()).trim();
    assert.equal(kod, '404');
    assert.equal(tajuk, 'Halaman tidak dijumpai');
    assert.ok(resp.headers()['content-type'].includes('text/html'));
    ok('web 404 kekal HTML dengan kod dan tajuk yang betul');

    // 5. Token API supaya laluan /api/** yang tidak wujud boleh diuji sebagai 404 JSON.
    const loginApi = await fetch(`${BASE}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'admin', password: LALUAN_BAHARU })
    });
    const loginTeks = await loginApi.text();
    let token = null;
    try { const o = JSON.parse(loginTeks); token = o.jwt || o.token || o.accessToken || null; } catch {}
    assert.equal(loginApi.status, 200);
    assert.ok(token, 'login API mesti pulangkan token');
    ok('login API pulangkan token');

    const api = await baca(await fetch(`${BASE}/api/v1/tidak-wujud`, {
      headers: { Authorization: `Bearer ${token}` }
    }));
    const apiJson = JSON.parse(api.teks);
    assert.equal(api.status, 404);
    assert.equal(apiJson.status, 404);
    assert.equal(apiJson.title, 'Halaman tidak dijumpai');
    assert.equal(apiJson.path, '/api/v1/tidak-wujud');
    assert.ok(api.ct.includes('application/problem+json'));
    assert.ok(!api.teks.includes('kod-ralat'), 'API 404 tidak boleh HTML');
    ok('API dengan token pulangkan JSON 404, bukan HTML');
  } finally {
    await browser.close();
  }

  console.log(`\n${lulus} pemeriksaan ralat lulus.`);
}

main().catch((e) => {
  console.error('\nGAGAL:', e.message);
  process.exit(1);
});
