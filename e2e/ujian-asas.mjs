// Ujian hujung-ke-hujung dengan pelayar Chrome sebenar (Playwright).
// Aplikasi mesti sudah berjalan dengan captcha dan MFA dimatikan:
//   APP_CAPTCHA_ENABLED=false APP_MFA_ENABLED=false
// Jalankan: BASE_URL=http://127.0.0.1:8087 node ujian-asas.mjs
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

async function main() {
  const browser = await chromium.launch(
    process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : { channel: 'chrome' }
  );
  const page = await browser.newPage();
  page.setDefaultTimeout(15000);

  try {
    // 1. Halaman log masuk.
    await page.goto(`${BASE}/login`);
    await page.getByRole('heading', { name: 'Log Masuk' }).waitFor();
    assert.equal(await page.locator('input[name="username"]').count(), 1);
    assert.equal(await page.locator('input[name="password"]').count(), 1);
    ok('halaman log masuk dipaparkan');

    // 2. Kata laluan salah ditolak.
    await page.fill('input[name="username"]', 'admin');
    await page.fill('input[name="password"]', 'salah-sekali');
    await page.locator('form[action$="/login"] button[type="submit"]').click();
    await page.waitForURL(/\/login\?error/);
    await page.locator('.alert-danger').first().waitFor();
    ok('kata laluan salah ditolak');

    // 3. Log masuk: cuba kata laluan baharu dahulu (DB telah digunakan),
    // kemudian lama (DB segar). Setiap cubaan muat semula /login supaya
    // token CSRF baharu, seperti ujian mobil dan ujian ralat.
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
    assert.ok(pwDiguna, 'log masuk gagal untuk kedua-dua kata laluan');

    if (page.url().includes('wajib-tukar')) {
      // DB segar: akaun demo diarahkan tukar kata laluan dahulu.
      ok('akaun demo diarahkan tukar kata laluan');

      // 4. Tukar kata laluan.
      await page.fill('input[name="kataLaluanSemasa"]', pwDiguna);
      await page.fill('input[name="kataLaluanBaharu"]', LALUAN_BAHARU);
      await page.fill('input[name="sahihKataLaluanBaharu"]', LALUAN_BAHARU);
      await page.locator('form[action$="/wajib-tukar-kata-laluan"] button[type="submit"]').click();
      await page.waitForURL(/\/dashboard/);
      await page.locator('.app-sidebar').waitFor();
      ok('kata laluan ditukar dan dashboard dibuka');
    } else {
      // DB telah digunakan: kata laluan baharu sudah dipakai pada larian lepas
      // dan penanda tukar kata laluan sudah dibersihkan.
      await page.waitForURL(/\/dashboard/);
      ok('log masuk dengan kata laluan baharu pada DB telah digunakan');
    }

    // 5. Pengguna yang ditanda tidak boleh kembali ke borang tukar kata laluan.
    await page.goto(`${BASE}/wajib-tukar-kata-laluan`);
    await page.waitForURL(/\/dashboard/);
    ok('penanda tukar kata laluan dibersihkan');

    // 6. Health check.
    const res = await page.request.get(`${BASE}/actuator/health`);
    assert.equal(res.status(), 200);
    const body = await res.json();
    assert.equal(body.status, 'UP');
    ok('/actuator/health melaporkan UP');

    console.log(`\n${lulus} pemeriksaan lulus.`);
  } finally {
    await browser.close();
  }
}

main().catch((e) => {
  console.error('\nGAGAL:', e.message);
  process.exit(1);
});
