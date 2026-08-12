/**
 * UI smoke for historical project archive (Playwright one-off).
 * Usage: node script/shell/rpm_historical_archive_ui_smoke.mjs
 */
import { chromium } from 'playwright';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const baseUrl = process.env.RPM_UI_BASE_URL || 'http://127.0.0.1';
const outDir = path.join(__dirname, '..', '..', 'docs', '_ui_verify');
const username = process.env.RPM_UI_USER || 'admin';
const password = process.env.RPM_UI_PASSWORD || '123456';

const results = [];

function pass(name) {
  results.push({ name, ok: true });
  console.log(`  PASS: ${name}`);
}

function fail(name, err) {
  results.push({ name, ok: false, err: String(err) });
  console.error(`  FAIL: ${name} — ${err}`);
}

async function shot(page, name) {
  fs.mkdirSync(outDir, { recursive: true });
  const file = path.join(outDir, `${name}.png`);
  await page.screenshot({ path: file, fullPage: true });
  console.log(`  screenshot: ${file}`);
}

async function login(page) {
  await page.goto(`${baseUrl}/login`, { waitUntil: 'networkidle', timeout: 60000 });
  await page.locator('input[type="text"]').first().fill(username);
  await page.locator('input[type="password"]').fill(password);
  await page.getByRole('button', { name: /登录|→/ }).click();
  await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 60000 });
  pass('login');
}

async function launchBrowser() {
  for (const channel of ['chrome', 'msedge']) {
    try {
      return await chromium.launch({ channel, headless: true });
    } catch {
      /* try next */
    }
  }
  return chromium.launch({ headless: true });
}

async function main() {
  fs.mkdirSync(outDir, { recursive: true });
  const browser = await launchBrowser();
  const page = await browser.newPage({ viewport: { width: 1440, height: 900 } });

  try {
    await login(page);

    await page.goto(`${baseUrl}/rpm/archive/historicalArchive`, { waitUntil: 'networkidle', timeout: 60000 });
    await page.getByText('历史项目归档说明').waitFor({ timeout: 15000 });
    pass('historical archive page loaded');
    await shot(page, '01-list-draft');

    await page.locator('.el-radio-button').filter({ hasText: '补录草稿' }).click();
    await page.waitForTimeout(800);
    pass('draft tab visible');

    await page.getByRole('button', { name: '新建补录草稿' }).click();
    await page.getByText('新建历史项目补录').waitFor({ timeout: 15000 });
    await page.getByRole('tab', { name: '基本信息' }).waitFor();
    await page.getByRole('tab', { name: '附件与识别' }).click();
    await page.getByRole('tab', { name: '结题归档' }).click();
    pass('create draft drawer tabs');
    await shot(page, '02-create-draft-drawer');
    await page.keyboard.press('Escape');
    await page.waitForTimeout(500);

    await page.locator('.el-radio-button').filter({ hasText: '已归档历史项目' }).click();
    await page.waitForTimeout(1200);
    const archivedRow = page.locator('.el-table__body-wrapper tbody tr').first();
    await archivedRow.waitFor({ timeout: 15000 });
    pass('archived tab has rows');
    await shot(page, '03-archived-list');

    await archivedRow.getByRole('button', { name: '编辑' }).click();
    await page.getByText(/^查看：/).waitFor({ timeout: 10000 });
    pass('archived readonly editor');
    await shot(page, '04-archived-readonly');
    await page.keyboard.press('Escape');

    await page.goto(`${baseUrl}/rpm/execution/projectManage`, { waitUntil: 'networkidle', timeout: 60000 });
    await page.getByText('项目组合管理').waitFor({ timeout: 15000 });
    pass('project manage page loaded');

    const closureTab = page.locator('.el-tabs__item').filter({ hasText: '结题归档项目' });
    if (await closureTab.count()) {
      await closureTab.first().click();
      await page.locator('.el-radio-button').filter({ hasText: '表格视图' }).click();
      await page.waitForTimeout(1200);
      const supplementBtn = page.getByText('补全资料').first();
      if (await supplementBtn.count()) {
        await supplementBtn.click();
        await page.waitForURL(/historicalArchive.*mode=supplement/, { timeout: 15000 });
        await page.getByText(/^资料补全：/).waitFor({ timeout: 10000 });
        pass('supplement entry from project manage');
        await shot(page, '05-supplement-editor');
      } else {
        await page.goto(`${baseUrl}/rpm/archive/historicalArchive?projectId=490001&mode=supplement`, {
          waitUntil: 'networkidle',
          timeout: 60000
        });
        await page.getByText(/^资料补全：/).waitFor({ timeout: 15000 });
        pass('supplement editor via direct route (fallback)');
        await shot(page, '05-supplement-editor');
      }
    } else {
      fail('project manage closure tab', 'tab not found');
    }
  } catch (e) {
    fail('unexpected', e);
    await shot(page, 'error').catch(() => {});
  } finally {
    await browser.close();
  }

  const failed = results.filter((r) => !r.ok);
  console.log(`\n[rpm_ui] Summary pass=${results.filter((r) => r.ok).length} fail=${failed.length}`);
  if (failed.length) {
    failed.forEach((f) => console.error(`  - ${f.name}: ${f.err}`));
    process.exit(1);
  }
  console.log('[rpm_ui] Historical archive UI smoke passed.');
}

main();
