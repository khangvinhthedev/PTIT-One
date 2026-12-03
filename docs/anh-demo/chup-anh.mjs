// Chup anh demo cho bao cao Phase 1/2. Chay: node chup-anh.mjs
// Can: web dev server dang chay o VITE_API_MODE=api (goi API that), API that
// dang chay profile central,distributed.
import { chromium } from 'playwright';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const outDir = path.dirname(fileURLToPath(import.meta.url));
const BASE = 'http://localhost:5173';
const MK = 'PtitOne@2026';

const vai = [
  { ten: 'sinh-vien', user: 'B26DCCN001', sau: '/sinh-vien/dang-ky' },
  { ten: 'giang-vien', user: 'GVHCM001', sau: '/giang-vien/lop-phu-trach' },
  { ten: 'admin-co-so-hcm', user: 'admin.hcm', sau: '/quan-tri/tong-quan' },
  { ten: 'admin-co-so-hn', user: 'admin.hn', sau: '/quan-tri/tong-quan' },
  { ten: 'admin-master', user: 'admin.master', sau: '/quan-tri/danh-muc' },
  { ten: 'admin-master-tong-quan', user: 'admin.master', sau: '/quan-tri/tong-quan' },
];

const browser = await chromium.launch();
try {
  for (const v of vai) {
    const page = await browser.newPage({ viewport: { width: 1440, height: 900 } });
    await page.goto(`${BASE}/dang-nhap`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('input[name="username"]', { timeout: 15000 });
    await page.fill('input[name="username"]', v.user);
    await page.fill('input[name="password"]', MK);
    await page.click('button[type="submit"]');
    await page.waitForURL((u) => !u.pathname.includes('dang-nhap'), { timeout: 15000 });
    if (v.sau) {
      await page.goto(`${BASE}${v.sau}`, { waitUntil: 'domcontentloaded' }).catch(() => {});
    }
    // Trang co nhieu buoc tai noi tiep nhau (danh sach lop, roi dot dang ky...).
    // Doi tro sach lien tuc 2 lan cach nhau 1s moi coi la xong, khong chi 1 lan.
    const het = Date.now() + 20000;
    let sachLan = 0;
    while (Date.now() < het && sachLan < 2) {
      const conTai = await page.evaluate(() => document.body.innerText.includes('Đang tải'));
      sachLan = conTai ? 0 : sachLan + 1;
      await page.waitForTimeout(1000);
    }
    await page.screenshot({ path: path.join(outDir, `${v.ten}.png`), fullPage: true });
    console.log(`[ok] ${v.ten}`);
    await page.close();
  }
} finally {
  await browser.close();
}
