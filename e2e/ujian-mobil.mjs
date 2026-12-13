// Ujian Fasa 2: paparan mobil dan desktop sebenar (keterlihatan visual).

// Aplikasi mesti sudah berjalan dengan captcha dan MFA dimatikan:

//   APP_CAPTCHA_ENABLED=false APP_MFA_ENABLED=false

// CDN Bootstrap/AdminLTE mesti boleh dicapai; ujian gagal jika CDN tidak

// dimuat, bukan lulus secara senyap. Jalankan:

//   BASE_URL=http://127.0.0.1:8091 node ujian-mobil.mjs

import { chromium } from 'playwright-core';

import assert from 'node:assert/strict';



const BASE = (process.env.BASE_URL || 'http://127.0.0.1:8091').replace(/\/$/, '');

const LALUAN_LAMA = process.env.E2E_ADMIN_LALUAN || 'admin123';

const LALUAN_BAHARU = process.env.E2E_ADMIN_LALUAN_BAHARU || 'E2eKataLaluan#2026';



let lulus = 0;

function ok(nama) {

  lulus++;

  console.log(`LULUS  ${nama}`);

}



async function logMasuk(page) {
  // Cuba kata laluan baharu dahulu (DB telah digunakan), kemudian lama (DB segar).
  // Setiap cubaan muat semula /login supaya token CSRF baharu.
  async function cuba(pw) {
    await page.goto(`${BASE}/login`);
    await page.fill('input[name="username"]', 'admin');
    await page.fill('input[name="password"]', pw);
    await page.locator('form:has(input[name="password"]) button[type="submit"]').first().click();
    try {
      await page.waitForURL(/\/wajib-tukar-kata-laluan|\/dashboard|\/login\?error/, { timeout: 15000 });
    } catch { return false; }
    return !page.url().includes('/login?error');
  }
  let pwDiguna = null;
  for (const pw of [LALUAN_BAHARU, LALUAN_LAMA]) {
    if (await cuba(pw)) { pwDiguna = pw; break; }
  }
  if (!pwDiguna) {
    const alerts = await page.locator('.alert').allInnerTexts().catch(() => []);
    throw new Error(`log masuk gagal kedua-dua kata laluan. Semak: ${alerts.join(' | ') || page.url()}`);
  }
  if (page.url().includes('wajib-tukar')) {
    await page.fill('input[name="kataLaluanSemasa"]', pwDiguna);
    await page.fill('input[name="kataLaluanBaharu"]', LALUAN_BAHARU);
    await page.fill('input[name="sahihKataLaluanBaharu"]', LALUAN_BAHARU);
    await page.locator('.btn-primary[type="submit"]').click();
    await page.waitForURL(/\/dashboard/);
  }
}



// Bootstrap mesti dimuat: utiliti d-none/d-lg-* hanya berfungsi dengannya.

async function sahkanCss(page) {

  const ada = await page.evaluate(() => {

    const probe = document.createElement('div');

    probe.className = 'd-none';

    document.body.appendChild(probe);

    const gaya = getComputedStyle(probe).display;

    probe.remove();

    return gaya === 'none';

  });

  assert.equal(ada, true, 'CSS Bootstrap tidak dimuat; semakan paparan sebenar tidak sah');

}



async function main() {

  const browser = await chromium.launch(

    process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : { channel: 'chrome' }

  );

  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });

  page.setDefaultTimeout(30000);

  try {

    await logMasuk(page);

    ok('log masuk untuk ujian mobil');

    await sahkanCss(page);

    ok('CSS Bootstrap dimuat (semakan paparan sebenar sah)');



    // 1. Mobil: carian desktop tersembunyi, butang mobil dan ruang carian kelihatan.

    const cariDesktop = page.locator('header form[action$="/admin/carian"] input[name="q"], .app-header form[action$="/admin/carian"] input[name="q"]').first();

    assert.equal(await cariDesktop.isVisible(), false, 'input carian desktop mesti tersembunyi pada mobil');



    const butang = page.locator('button[data-bs-target="#carianMobil"]');

    assert.equal(await butang.isVisible(), true, 'butang carian mobil mesti kelihatan pada mobil');

    await butang.click();

    const mobilInput = page.locator('#carianMobil input[name="q"]');

    await mobilInput.waitFor({ state: 'visible' });

    ok('butang carian mobil membuka ruang carian pada mobil');



    await mobilInput.fill('pengguna');

    await mobilInput.press('Enter');

    await page.waitForURL(/\/admin\/carian/);

    ok('carian mobil menghantar ke halaman carian');



    // 2. Mobil: lajur Emel dan No. Telefon tersembunyi; butang tindakan cukup besar.

    await page.goto(`${BASE}/admin/pengguna`);

    const emelTh = page.locator('th:has-text("Emel")').first();

    const telefonTh = page.locator('th:has-text("No. Telefon")').first();

        await emelTh.waitFor({ state: 'attached' });
    assert.equal(await emelTh.isVisible(), false, 'lajur Emel mesti tersembunyi pada mobil');
    assert.equal(await telefonTh.isVisible(), false, 'lajur No. Telefon mesti tersembunyi pada mobil');
    ok('lajur Emel dan No. Telefon tersembunyi pada mobil');
    const tindakan = page.locator('.table tbody .btn:visible').first();
    if (await tindakan.count() > 0) {
      const box = await tindakan.boundingBox();
      assert.ok(box && box.height >= 38, `butang tindakan terlalu kecil: ${box && box.height}px`);
      ok('butang tindakan sekurang-kurangnya 38px pada mobil');
    }

    // 3. Desktop: semua kelihatan semula.

    await page.setViewportSize({ width: 1280, height: 800 });

    await page.goto(`${BASE}/dashboard`);

    assert.equal(await page.locator('button[data-bs-target="#carianMobil"]').isVisible(), false,

      'butang carian mobil mesti tersembunyi pada desktop');

    assert.equal(await page.locator('header form[action$="/admin/carian"] input[name="q"], .app-header form[action$="/admin/carian"] input[name="q"]').first().isVisible(), true,

      'carian desktop mesti kelihatan pada desktop');



    await page.goto(`${BASE}/admin/pengguna`);

    assert.equal(await page.locator('th:has-text("Emel")').first().isVisible(), true,

      'lajur Emel mesti kelihatan pada desktop');

    assert.equal(await page.locator('th:has-text("No. Telefon")').first().isVisible(), true,

      'lajur No. Telefon mesti kelihatan pada desktop');

    ok('carian dan lajur kelihatan pada desktop');



    console.log(`\n${lulus} pemeriksaan mobil lulus.`);

  } finally {

    await browser.close();

  }

}



main().catch((e) => {

  console.error('\nGAGAL:', e.message);

  process.exit(1);

});
