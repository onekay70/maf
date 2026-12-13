// Ujian Fasa 2: paparan mobil (carian mobil, lajur senarai tersembunyi) dan desktop.
// Aplikasi mesti sudah berjalan dengan captcha dan MFA dimatikan:
//   APP_CAPTCHA_ENABLED=false APP_MFA_ENABLED=false
// Jalankan: BASE_URL=http://127.0.0.1:8091 node ujian-mobil.mjs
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
  await page.goto(`${BASE}/login`);
  await page.fill('input[name="username"]', 'admin');
  // DB sementara mungkin telah ditukar kata laluannya oleh ujian sebelumnya:
  // cuba kata laluan baharu dahulu, kemudian lama.
  await page.fill('input[name="password"]', LALUAN_BAHARU);
  await page.locator('form[action$="/login"] button[type="submit"]').click();
  try {
    await page.waitForURL(/\/wajib-tukar-kata-laluan|\/dashboard|\/login\?error/, { timeout: 8000 });
  } catch { /* teruskan ke semakan di bawah */ }
  if (page.url().includes('/login?error')) {
    await page.fill('input[name="password"]', LALUAN_LAMA);
    await page.locator('form[action$="/login"] button[type="submit"]').click();
    await page.waitForURL(/\/wajib-tukar-kata-laluan|\/dashboard/, { timeout: 15000 });
  }
  if (page.url().includes('wajib-tukar')) {
    await page.fill('input[name="kataLaluanSemasa"]', LALUAN_LAMA);
    await page.fill('input[name="kataLaluanBaharu"]', LALUAN_BAHARU);
    await page.fill('input[name="sahihKataLaluanBaharu"]', LALUAN_BAHARU);
    await page.locator('form[action$="/wajib-tukar-kata-laluan"] button[type="submit"]').click();
    await page.waitForURL(/\/dashboard/);
  }
}

async function main() {
  const browser = await chromium.launch(
    process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : { channel: 'chrome' }
  );
  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
  page.setDefaultTimeout(30000);
  // Abaikan CDN luar yang lambat: ujian hanya perlu HTML dan CSS tempatan.
  await page.route(/cdn\.jsdelivr\.net/, (r) => r.fulfill({ status: 200, contentType: 'text/css', body: '' }));
  try {
    await logMasuk(page);
    ok('log masuk untuk ujian mobil');

    // 1. Carian global desktop disembunyi pada mobil; butang carian mobil ada.
    // Nota: CDN Bootstrap disekat dalam ujian ini, jadi semak kelas responsif,
    // bukan keterlihatan visual. Kelas d-none d-lg-flex bermaksud tersembunyi <lg.
    const desktopSearch = page.locator('.app-header form[action$="/admin/carian"]').first();
    const kelasDesktop = (await desktopSearch.evaluate(el => el.closest('li')?.className || '')).toString();
    assert.ok(kelasDesktop.includes('d-none') && kelasDesktop.includes('d-lg-flex'), `carian desktop mesti d-none d-lg-flex, dapat: ${kelasDesktop}`);
    const butang = page.locator('button[data-bs-target="#carianMobil"]');
    assert.equal(await butang.count(), 1, 'butang carian mobil mesti ada');
    const kelasButang = (await butang.evaluate(el => el.closest('li')?.className || '')).toString();
    assert.ok(kelasButang.includes('d-lg-none'), `butang mobil mesti d-lg-none, dapat: ${kelasButang}`);
    assert.ok(await page.locator('#carianMobil').count() === 1, 'ruang carian mobil mesti ada');
    ok('carian desktop tersembunyi pada mobil, butang carian mobil ada');

    // 2. Senarai pengguna pada mobil: lajur Emel dan No. Telefon disembunyi.
    // Semak kelas responsif (CDN disekat, jadi Bootstrap tidak menyembunyikan secara visual).
    await page.goto(`${BASE}/admin/pengguna`);
    const emelTh = page.locator('th:has-text("Emel")').first();
    const telefonTh = page.locator('th:has-text("No. Telefon")').first();
    await emelTh.waitFor();
    const kelasEmel = (await emelTh.evaluate(el => el.className)).toString();
    const kelasTelefon = (await telefonTh.evaluate(el => el.className)).toString();
    assert.ok(kelasEmel.includes('d-none') && kelasEmel.includes('d-md-table-cell'), `lajur Emel mesti d-none d-md-table-cell, dapat: ${kelasEmel}`);
    assert.ok(kelasTelefon.includes('d-none') && kelasTelefon.includes('d-lg-table-cell'), `lajur No. Telefon mesti d-none d-lg-table-cell, dapat: ${kelasTelefon}`);
    ok('lajur Emel dan No. Telefon tersembunyi pada mobil');

    // 3. CSS mobil dimuat dalam halaman (blok Mobil Fasa 2 ada dalam <style>).
    const cssMobil = await page.evaluate(() => document.documentElement.innerHTML.includes('Mobil (Fasa 2)'));
    assert.ok(cssMobil, 'CSS mobil Fasa 2 mesti ada dalam halaman');
    ok('CSS mobil Fasa 2 dimuat dalam halaman');

    console.log(`\n${lulus} pemeriksaan mobil lulus.`);
  } finally {
    await browser.close();
  }
}

main().catch((e) => {
  console.error('\nGAGAL:', e.message);
  process.exit(1);
});
