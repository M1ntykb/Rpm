// 侧栏图标验证截图：登录 → 门户轨选「科研管理」→ 展开全部分组 → 截侧栏区域
import { createRequire } from 'module';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);
const { chromium } = require(path.join(__dirname, '.npm-cache/_npx/e41f203b7505f1fb/node_modules/playwright-core'));

const BASE = 'http://127.0.0.1:80';
const SHOTS = path.join(__dirname, 'shots');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const browser = await chromium.launch({ channel: 'msedge', headless: true });
const page = await browser.newPage({ viewport: { width: 1440, height: 1600 } });

try {
  fs.mkdirSync(SHOTS, { recursive: true });
  await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  await sleep(2500);
  await page.fill('input[autocomplete="username"]', 'admin');
  await page.fill('input[autocomplete="current-password"]', '123456');
  await page.locator('button.login-btn').click();
  await page.waitForURL('**/index**', { timeout: 20000 });
  await sleep(2500);
  console.log('LOGIN_OK');

  // 依次截「科研管理」「系统管理」两个域的侧栏
  const domains = ['科研管理', '系统管理'];
  for (const name of domains) {
    await page.locator('button.portal-rail__item', { hasText: name }).first().click();
    await sleep(1200);

    // 展开二级侧栏全部分组（逐个等动画，直到没有未展开项）
    for (let round = 0; round < 12; round++) {
      const closed = page.locator('.sidebar-container .el-sub-menu:not(.is-opened) > .el-sub-menu__title');
      if ((await closed.count()) === 0) break;
      await closed.first().click().catch(() => {});
      await sleep(600);
    }
    await sleep(800);

    const file = name === '科研管理' ? '06-sidebar-icons.png' : '08-sidebar-system.png';
    await page.screenshot({ path: path.join(SHOTS, file), clip: { x: 0, y: 0, width: 292, height: 1600 } });
    console.log('SHOT', name);
  }
  console.log('DONE');
} catch (err) {
  await page.screenshot({ path: path.join(SHOTS, 'error-state.png') }).catch(() => {});
  console.error('SCRIPT_ERROR:', err.message);
  process.exitCode = 1;
} finally {
  await browser.close();
}
